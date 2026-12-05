package com.tb.factoryreset;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

/**
 * Small draggable frame-rate readout over the game, plus the safety net for the screen changes.
 *
 * The number comes from the system's own frame timings ("dumpsys SurfaceFlinger --latency" for the
 * game's layer) over this app's adb session. It is a short sample taken every 1.5 seconds, so it
 * lags a stutter by a moment and it is not the game's internal counter.
 *
 * While this runs it also watches which app is in front, over the same session. When the game is no
 * longer in front, or after 25 minutes, it puts the resolution and colour settings back.
 */
public class FpsOverlayService extends Service {
  static final String ACTION_STOP = "com.tb.factoryreset.STOP_OVERLAY";
  static final String ACTION_EDIT = "com.tb.factoryreset.EDIT_MAP";
  /** The game is opened from here, not from the screen, so a display change cannot restart the app mid-launch. */
  static final String ACTION_LAUNCH = "com.tb.factoryreset.LAUNCH_GAME";
  static final String EXTRA_PKG = "pkg";
  private static final String CHANNEL = "overlay";
  private static final int NOTIF = 4712;

  private WindowManager wm;
  private TextView view;
  private WindowManager.LayoutParams lp;
  private TextView tab;
  private WindowManager.LayoutParams tabLp;
  private LinearLayout panel;
  private android.widget.ScrollView panelScroll;
  private LinearLayout content;
  private WindowManager.LayoutParams panelLp;
  private TextView panelStatus;
  static volatile boolean RUNNING = false;
  private final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
  private FrameLayout editView;
  private FrameLayout markerLayer;
  private View lineView;
  private Button typeBtn;
  private int editType = 0, pendingX2 = -1, pendingY2 = -1, pendingType = 0;
  private float gDx, gDy, gMx, gMy;
  private boolean gDown = false;
  private TextView editHint;
  private boolean editLook = false;
  private int pendingX = -1, pendingY = -1;
  private volatile boolean running = true;
  private Thread worker;

  private TextView fpsVal, fpsNote;
  private Button modeBtn;
  private boolean panelOpen = false;
  private long panelOpenedAt = 0;
  private boolean openAtDown = false;
  private int lastFpsColor = 0xFF8A94A6;

  static boolean floatingToo(Context c) { return c.getSharedPreferences("overlay", 0).getBoolean("floating", true); }

  private GradientDrawable glass(int radiusDp, int c1, int c2, int stroke) {
    GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
    g.setCornerRadius(dp(radiusDp));
    g.setStroke(dp(1), stroke);
    return g;
  }

  private int fpsColor(int fps) { return fps >= 55 ? 0xFF38E8A0 : fps >= 30 ? 0xFFFFC857 : 0xFFFF6B6B; }

  int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

  @Override public IBinder onBind(Intent i) { return null; }

  /** Swiping the app away from recents must not take the drawer with it. */
  @Override public void onTaskRemoved(Intent rootIntent) {
    // The service keeps running; its windows belong to it, not to the app screen. If the system takes
    // it down anyway, an alarm brings it back while it is still wanted.
  }

  @Override public int onStartCommand(Intent intent, int flags, int startId) {
    if (intent != null && ACTION_STOP.equals(intent.getAction())) { Background.setOverlayWanted(this, false); stopSelf(); return START_NOT_STICKY; }
    if (intent != null && ACTION_EDIT.equals(intent.getAction())) {
      startInForeground();
      startControlsEditor(-1, -1);
      return START_NOT_STICKY;
    }
    if (intent != null && ACTION_LAUNCH.equals(intent.getAction())) {
      RUNNING = true;
      startInForeground();
      if (view == null) addOverlay();
      if (worker == null) { worker = new Thread(this::loop, "fps-overlay"); worker.setDaemon(true); worker.start(); }
      final String p = intent.getStringExtra(EXTRA_PKG);
      new Thread(() -> launchGame(p), "game-launch").start();
      return START_NOT_STICKY;
    }
    RUNNING = true;
    installKeySink();
    if (intent == null || !ACTION_EDIT.equals(intent.getAction())) Background.setOverlayWanted(this, true);
    startInForeground();
    if (view == null) addOverlay();
    if (worker == null) { worker = new Thread(this::loop, "fps-overlay"); worker.setDaemon(true); worker.start(); }
    return START_NOT_STICKY;
  }

  private void startInForeground() {
    NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
    nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Game overlay", NotificationManager.IMPORTANCE_LOW));
    Intent stop = new Intent(this, FpsOverlayService.class).setAction(ACTION_STOP);
    PendingIntent pi = PendingIntent.getService(this, 3, stop,
      PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_IMMUTABLE : 0));
    Notification n = new Notification.Builder(this, CHANNEL)
      .setSmallIcon(android.R.drawable.ic_media_play)
      .setContentTitle("Game overlay running")
      .setContentText("Frame rate and the side drawer. Tap to stop.")
      .setOngoing(true)
      .addAction(new Notification.Action.Builder(null, "Stop", pi).build())
      .build();
    try {
      if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIF, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
      else startForeground(NOTIF, n);
    } catch (Throwable e) {
      Activator.log("Overlay service could not go to the foreground: " + e.getMessage());
    }
  }

  private void addOverlay() {
    wm = (WindowManager) getSystemService(WINDOW_SERVICE);
    view = new TextView(this);
    view.setText("FPS  --");
    view.setTextColor(0xFFFFFFFF);
    view.setTextSize(13);
    view.setTypeface(Typeface.DEFAULT);
    view.setBackground(glass(14, 0xE60B1220, 0xE61B2A41, 0x5538BDF8));
    view.setPadding(dp(14), dp(8), dp(14), dp(8));
    view.setElevation(dp(6));
    view.setTextIsSelectable(false);
    int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      : WindowManager.LayoutParams.TYPE_PHONE;
    lp = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.WRAP_CONTENT, type,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
      PixelFormat.TRANSLUCENT);
    lp.gravity = Gravity.TOP | Gravity.START;
    lp.x = dp(16); lp.y = dp(140);
    view.setOnTouchListener(new View.OnTouchListener() {
      float downX, downY; int startX, startY;
      @Override public boolean onTouch(View v, MotionEvent e) {
        switch (e.getActionMasked()) {
          case MotionEvent.ACTION_DOWN:
            downX = e.getRawX(); downY = e.getRawY(); startX = lp.x; startY = lp.y; return true;
          case MotionEvent.ACTION_MOVE:
            lp.x = startX + (int) (e.getRawX() - downX);
            lp.y = startY + (int) (e.getRawY() - downY);
            try { wm.updateViewLayout(view, lp); } catch (Throwable t) { Trace.swallow("FpsOverlayService:165", t); }
            return true;
        }
        return false;
      }
    });
    if (floatingToo(this)) {
      try { wm.addView(view, lp); }
      catch (Throwable e) { Activator.log("Overlay could not be added: " + e.getMessage()); stopSelf(); }
    }
    addTab();
    buildPanel();
  }

  /**
   * The drawer tab: a thin handle on the right edge. Dragging moves it up and down, a tap opens the
   * panel. It is deliberately small and translucent so it does not sit over the game's controls.
   */
  private void addTab() {
    tab = new TextView(this);
    tab.setText("\u25C0");
    tab.setTextColor(0xFFFFFFFF);
    tab.setTextSize(16);
    tab.setGravity(Gravity.CENTER);
    GradientDrawable tg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xCC1B2A41, 0xCC0B1220});
    tg.setCornerRadii(new float[]{dp(14), dp(14), 0, 0, 0, 0, dp(14), dp(14)});
    tg.setStroke(dp(1), 0x6638BDF8);
    tab.setBackground(tg);
    int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      : WindowManager.LayoutParams.TYPE_PHONE;
    tabLp = new WindowManager.LayoutParams(dp(34), dp(110), type,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
      PixelFormat.TRANSLUCENT);
    tabLp.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
    tabLp.x = 0; tabLp.y = 0;
    tab.setOnTouchListener(new View.OnTouchListener() {
      float downX, downY; int startY; boolean mode; // 0 undecided, 1 vertical move, 2 pulling out
      int decided = 0;
      @Override public boolean onTouch(View v, MotionEvent e) {
        switch (e.getActionMasked()) {
          case MotionEvent.ACTION_DOWN:
            downX = e.getRawX(); downY = e.getRawY(); startY = tabLp.y; decided = 0; openAtDown = panelOpen; return true;
          case MotionEvent.ACTION_MOVE: {
            float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
            if (decided == 0 && (Math.abs(dx) > dp(8) || Math.abs(dy) > dp(8))) decided = (-dx > Math.abs(dy)) ? 2 : 1;
            if (decided == 1) {
              tabLp.y = startY + (int) dy;
              try { wm.updateViewLayout(tab, tabLp); } catch (Throwable t) { Trace.swallow("FpsOverlayService:213", t); }
            } else if (decided == 2) {
              // The panel follows the finger: it is fully out after one panel width of pulling.
              if (panel != null && panel.getParent() == null) { panel.setTranslationX(dp(276)); showPanelNoAnim(); }
              if (panel != null) panel.setTranslationX(Math.max(0, dp(276) + dx));
            }
            return true;
          }
          case MotionEvent.ACTION_UP:
            if (decided == 0) { if (openAtDown) hidePanel(); else showPanel(); }
            else if (decided == 2) {
              float shown = panel == null ? 0 : 1f - panel.getTranslationX() / dp(276);
              if (shown > 0.35f) slideIn(); else slideOut();
            }
            return true;
          case MotionEvent.ACTION_CANCEL:
            // A drag that is interrupted never leaves the panel half way: it goes back to the edge.
            if (decided == 2) slideOut();
            return true;
        }
        return false;
      }
    });
    try { wm.addView(tab, tabLp); }
    catch (Throwable e) { Activator.log("Drawer tab could not be added: " + e.getMessage()); tab = null; }
  }

  /** The panel itself: four real actions plus the state line, built once and shown on demand. */
  private void buildPanel() {
    panel = new LinearLayout(this);
    content = new LinearLayout(this);
    content.setOrientation(LinearLayout.VERTICAL);
    final int maxH = (int) (getResources().getDisplayMetrics().heightPixels * 0.92f);
    android.widget.ScrollView sv = new android.widget.ScrollView(this) {
      @Override protected void onMeasure(int w, int h) { super.onMeasure(w, View.MeasureSpec.makeMeasureSpec(maxH - dp(28), View.MeasureSpec.AT_MOST)); }
    };
    panelScroll = sv;
    sv.setVerticalScrollBarEnabled(true);
    sv.setOverScrollMode(View.OVER_SCROLL_ALWAYS);
    sv.addView(content, new android.widget.FrameLayout.LayoutParams(android.widget.FrameLayout.LayoutParams.MATCH_PARENT, android.widget.FrameLayout.LayoutParams.WRAP_CONTENT));
    panel.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    panel.setOrientation(LinearLayout.VERTICAL);
    panel.setBackground(glass(20, 0xF00B1220, 0xF01B2A41, 0x6638BDF8));
    panel.setPadding(dp(14), dp(14), dp(14), dp(14));
    panel.setElevation(dp(12));
    // The frame counter lives in the panel: big number, colour by speed, a dash and the reason when there is no reading.
    LinearLayout fpsCard = new LinearLayout(this);
    fpsCard.setOrientation(LinearLayout.VERTICAL);
    fpsCard.setBackground(glass(14, 0x3338BDF8, 0x1138BDF8, 0x4438BDF8));
    fpsCard.setPadding(dp(12), dp(8), dp(12), dp(8));
    TextView cap = new TextView(this); cap.setText("FRAMES PER SECOND"); cap.setTextColor(0xFF8FA3BF); cap.setTextSize(10); cap.setLetterSpacing(0.12f);
    fpsVal = new TextView(this); fpsVal.setText("0"); fpsVal.setTextSize(38); fpsVal.setTypeface(Typeface.DEFAULT_BOLD); fpsVal.setTextColor(lastFpsColor);
    fpsNote = new TextView(this); fpsNote.setText("waiting for a reading"); fpsNote.setTextColor(0xFFBDC8D8); fpsNote.setTextSize(11);
    fpsCard.addView(cap); fpsCard.addView(fpsVal);
    content.addView(fpsCard, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    modeBtn = new Button(this);
    modeBtn.setAllCaps(false); modeBtn.setTextSize(12); styleButton(modeBtn, true);
    modeBtn.setText(floatingToo(this) ? "Counter: in the panel and outside" : "Counter: in the panel only");
    modeBtn.setOnClickListener(v -> toggleCounterMode());
    content.addView(modeBtn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    TextView title = new TextView(this);
    title.setText("DRAWER");
    title.setTextColor(0xFFFFFFFF);
    title.setTextSize(12);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    LinearLayout head = new LinearLayout(this);
    head.setOrientation(LinearLayout.HORIZONTAL);
    head.setGravity(Gravity.CENTER_VERTICAL);
    head.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
    TextView x = new TextView(this); x.setText("\u2715"); x.setTextColor(0xFFFFFFFF); x.setTextSize(20); x.setGravity(Gravity.CENTER);
    x.setBackground(glass(18, 0x33FFFFFF, 0x33FFFFFF, 0x00000000));
    x.setOnClickListener(v -> hidePanel());
    head.addView(x, new LinearLayout.LayoutParams(dp(40), dp(40)));
    content.addView(head, 0);
    panelStatus = new TextView(this);
    panelStatus.setTextColor(0xFFBDBDBD);
    panelStatus.setTextSize(11);
    panelStatus.setText("Ready.");
    // Screen recording lives in the drawer too, so it can be started while the game is in front.
    recBtn = new Button(this);
    recBtn.setAllCaps(false); recBtn.setTextSize(12); styleButton(recBtn, false);
    recBtn.setText(HudService.RECORDING ? "Stop the screen recording" : "Record the screen");
    recBtn.setOnClickListener(v -> {
      new Thread(() -> {
        String r = HudService.RECORDING ? HudService.stopRecording(FpsOverlayService.this)
          : HudService.startRecording(FpsOverlayService.this);
        new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
          if (recBtn != null) recBtn.setText(HudService.RECORDING ? "Stop the screen recording" : "Record the screen");
          if (recNote != null) recNote.setText(r + "\n" + HudService.recLine(FpsOverlayService.this));
          setPanelStatus(r);
        });
      }, "drawer-record").start();
    });
    content.addView(recBtn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    recNote = smallText(HudService.recLine(this));
    recNote.setTextColor(0xFFBDC8D8);
    content.addView(recNote, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

    content.addView(panelStatus, new LinearLayout.LayoutParams(
      LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    addPanelButton("Clear app caches", "cache");
    addPanelButton("Free RAM", "ram");
    addPanelButton("Close background apps", "close");
    addPanelButton("Frame counter test", "proof");
    addPanelButton("Processor load", "cpu");
    addPanelButton("Optimize (before / after)", "opt");
    addPanelButton("Put the screen back", "display");
    buildSwapSection();
    buildControlsSection();
    buildRecoilSection();
    buildSnapSection();
    buildOneHandSection();
    buildMacroSection();
    buildSensSection();
    buildMouseSection();
    buildAppsSection();
    addPanelButton("Stop the drawer", "stop");
    // Swipe right on the panel closes it; a tap anywhere outside closes it too.
    panel.setOnTouchListener(new View.OnTouchListener() {
      float dx0, dy0; boolean swiping;
      @Override public boolean onTouch(View v, MotionEvent e) {
        switch (e.getActionMasked()) {
          case MotionEvent.ACTION_OUTSIDE: {
            // A press on the edge tab is the tab's business (it toggles by itself); a press right after
            // opening is the same finger that opened it. Both used to close and re-open the drawer.
            int sw = getResources().getDisplayMetrics().widthPixels;
            boolean onTab = e.getRawX() > sw - dp(44);
            if (!onTab && System.currentTimeMillis() - panelOpenedAt > 400) hidePanel();
            return true;
          }
          case MotionEvent.ACTION_DOWN: dx0 = e.getRawX(); dy0 = e.getRawY(); swiping = false; return false;
          case MotionEvent.ACTION_MOVE:
            if (e.getRawX() - dx0 > dp(40) && Math.abs(e.getRawY() - dy0) < dp(60)) { swiping = true; slideOut(); return true; }
            return false;
        }
        return false;
      }
    });
    int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      : WindowManager.LayoutParams.TYPE_PHONE;
    panelLp = new WindowManager.LayoutParams(dp(230), WindowManager.LayoutParams.WRAP_CONTENT, type,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
      PixelFormat.TRANSLUCENT);
    panelLp.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
    // The panel window sits left of the edge tab so it never covers the tab's touch area.
    panelLp.x = dp(40);
  }

  private LinearLayout keysBox;
  private Button keysToggle, gestureBtn;
  private LinearLayout keysList;

  /** Mapping controls inside the drawer: edit on screen, pick the gesture type, see each saved key and delete it. All applied through the same bridge as the editor. */
  // ---- controls: the pad, the click points, the buttons, the swipe, the drag and the recoil circle ----

  private LinearLayout ctrlBox, ctrlList;
  private Button ctrlToggle;
  private TextView ctrlSum, advOut;

  private String cleaningLabel(String what) {
    if ("cache".equals(what)) return "Clearing app caches";
    if ("ram".equals(what)) return "Freeing RAM";
    if ("close".equals(what)) return "Closing background apps";
    if ("opt".equals(what)) return "Optimizing";
    return "Cleaning";
  }

  /** The one line the rocket carries when the work is done: the first line of the result, plus the memory change when there is one. */
  private String shortLine(String res) {
    if (res == null || res.trim().isEmpty()) return "Done.";
    String first = "";
    for (String ln : res.split("\n")) { if (!ln.trim().isEmpty()) { first = ln.trim(); break; } }
    int i = res.indexOf("then ");
    if (i > 0) {
      String tail = res.substring(i + 5).trim();
      int sp = tail.indexOf(' ');
      if (sp > 0) first = first + " " + tail.substring(0, sp + 3).trim();
    }
    if (first.length() > 96) first = first.substring(0, 94) + "..";
    return first;
  }

  // ---- swapping one game's settings for another's, by hand or by itself ----

  private LinearLayout swapBox, swapList;
  private Button swapToggle;
  private TextView swapNow;
  private String lastSwitched = "";

  /** The whole mouse-and-keyboard set, moved from one game to another in one tap, or by itself. */
  private void buildSwapSection() {
    swapToggle = new Button(this);
    swapToggle.setAllCaps(false); swapToggle.setTextSize(13); styleButton(swapToggle, true);
    swapToggle.setText("Swap the settings");
    content.addView(swapToggle, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    swapBox = new LinearLayout(this);
    swapBox.setOrientation(LinearLayout.VERTICAL);
    swapBox.setVisibility(View.GONE);
    swapNow = smallText("");
    swapNow.setTextColor(0xFFFFFFFF);
    swapBox.addView(swapNow, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    Button nextBtn = new Button(this);
    nextBtn.setAllCaps(false); nextBtn.setTextSize(12); styleButton(nextBtn, true);
    nextBtn.setText("Switch to the next game");
    nextBtn.setOnClickListener(v -> {
      String to = Profiles.next(this);
      if (to == null || to.isEmpty()) { setPanelStatus("No game has settings saved yet, so there is nothing to switch to."); return; }
      String r = Profiles.apply(this, to);
      lastSwitched = to;
      for (String ln : r.split("\n")) Activator.log("Switched by hand: " + ln);
      setPanelStatus("Switched to " + Profiles.label(this, to) + ". " + Profiles.summary(this, to) + ".");
      refreshSwap();
      refreshControls();
    });
    swapBox.addView(nextBtn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    android.widget.ScrollView sv = new android.widget.ScrollView(this);
    swapList = new LinearLayout(this);
    swapList.setOrientation(LinearLayout.VERTICAL);
    sv.addView(swapList);
    swapBox.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(150)));
    swapBox.addView(smallText("Every game you have set up is here. One tap puts that game's whole set on: its controls, its look area, its pointer speed and natural scrolling. Its saved screen values are applied when the game opens, not now, because changing them restarts whatever is in front."),
      new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    content.addView(swapBox, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    swapToggle.setOnClickListener(v -> {
      boolean open = swapBox.getVisibility() != View.VISIBLE;
      swapBox.setVisibility(open ? View.VISIBLE : View.GONE);
      if (open) refreshSwap();
    });
    refreshSwap();
  }

  private void refreshSwap() {
    if (swapList == null) return;
    swapList.removeAllViews();
    final String cur = GameBoost.game(this);
    if (swapNow != null) {
      swapNow.setText(cur == null || cur.isEmpty() ? "Now on: nothing chosen yet."
        : "Now on: " + Profiles.label(this, cur) + " - " + Profiles.summary(this, cur) + ".");
    }
    java.util.List<String> all = Profiles.known(this);
    if (all.isEmpty()) {
      swapList.addView(smallText("No game has settings saved yet. Set one up in the controls editor and it appears here."));
      return;
    }
    for (int i = 0; i < all.size(); i++) {
      final String p = all.get(i);
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(Gravity.CENTER_VERTICAL);
      TextView t = new TextView(this);
      t.setText(Profiles.label(this, p) + "\n" + Profiles.summary(this, p));
      t.setTextColor(p.equals(cur) ? 0xFFFACC15 : 0xFFFFFFFF);
      t.setTextSize(11);
      row.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
      Button use = new Button(this);
      use.setAllCaps(false); use.setTextSize(10); styleButton(use, false);
      use.setText(p.equals(cur) ? "On now" : "Use");
      use.setOnClickListener(v -> {
        if (p.equals(GameBoost.game(this))) { setPanelStatus("These are the settings already on."); return; }
        String r = Profiles.apply(this, p);
        lastSwitched = p;
        for (String ln : r.split("\n")) Activator.log("Switched by hand: " + ln);
        setPanelStatus("Switched to " + Profiles.label(this, p) + ". " + Profiles.summary(this, p) + ".");
        refreshSwap();
        refreshControls();
      });
      row.addView(use, new LinearLayout.LayoutParams(dp(64), dp(34)));
      swapList.addView(row);
    }
  }

  /** Everything this game has, in one place: the list, the editor and one line of state. */
  private void buildControlsSection() {
    ctrlToggle = new Button(this);
    ctrlToggle.setAllCaps(false); ctrlToggle.setTextSize(13); styleButton(ctrlToggle, false);
    ctrlToggle.setText("Controls for this game");
    content.addView(ctrlToggle, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    ctrlBox = new LinearLayout(this);
    ctrlBox.setOrientation(LinearLayout.VERTICAL);
    ctrlBox.setVisibility(View.GONE);
    ctrlSum = smallText("");
    ctrlSum.setTextColor(0xFFFFFFFF);
    ctrlBox.addView(ctrlSum, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    Button edit = new Button(this);
    edit.setAllCaps(false); edit.setTextSize(12); styleButton(edit, true);
    edit.setText("Edit the controls on the game screen");
    edit.setOnClickListener(v -> {
      String pkg = GameBoost.game(this);
      if (pkg == null || pkg.isEmpty()) { setPanelStatus("Choose the game in GAMING first."); return; }
      if (!MappingBridge.running()) { setPanelStatus("The bridge is not running. Start it in GAMING first."); return; }
      hidePanelNow();
      MappingBridge.mode(true);
      startControlsEditor(-1, -1);
    });
    ctrlBox.addView(edit, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    Button place2 = new Button(this);
    place2.setAllCaps(true); place2.setTextSize(14); styleButton(place2, true);
    place2.setText("PUT RECOIL");
    place2.setOnClickListener(v -> placeRecoilNow());
    ctrlBox.addView(place2, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));
    Button adv = new Button(this);
    adv.setAllCaps(false); adv.setTextSize(12); styleButton(adv, false);
    adv.setText("Set this game up by rules");
    adv.setOnClickListener(v -> {
      String pkg = GameBoost.game(this);
      if (pkg == null || pkg.isEmpty()) { setPanelStatus("Choose the game in GAMING first."); return; }
      Advisor.Plan p = Advisor.plan(this, pkg);
      String rep = Advisor.report(this, p);
      if (p.hasWork()) {
        String done = Advisor.apply(this, p);
        rep = rep + "\n\nDone:\n" + done;
        for (String ln : done.split("\n")) Activator.log("Rules set up " + pkg + ": " + ln);
      }
      if (advOut != null) advOut.setText(rep);
      setPanelStatus(p.hasWork() ? "Filled what was missing for " + Profiles.label(this, pkg) + "." : "Nothing is missing for this game.");
      refreshControls();
    });
    ctrlBox.addView(adv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    advOut = smallText("");
    ctrlBox.addView(advOut, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    android.widget.ScrollView sv = new android.widget.ScrollView(this);
    ctrlList = new LinearLayout(this);
    ctrlList.setOrientation(LinearLayout.VERTICAL);
    sv.addView(ctrlList);
    ctrlBox.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(150)));
    Button all = new Button(this);
    all.setAllCaps(false); all.setTextSize(11); styleButton(all, false);
    all.setText("Delete every control for this game");
    all.setOnClickListener(v -> {
      String pkg = GameBoost.game(this);
      if (pkg == null || pkg.isEmpty()) { setPanelStatus("Choose the game in GAMING first."); return; }
      Controls.save(this, pkg, new java.util.ArrayList<Controls.C>());
      if (MappingBridge.running()) MappingBridge.send("CTRL ");
      setPanelStatus("Every control for " + pkg + " is deleted.");
      refreshControls();
    });
    ctrlBox.addView(all, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    content.addView(ctrlBox, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    ctrlToggle.setOnClickListener(v -> {
      boolean open = ctrlBox.getVisibility() != View.VISIBLE;
      ctrlBox.setVisibility(open ? View.VISIBLE : View.GONE);
      if (open) refreshControls();
    });
    refreshControls();
  }

  private void refreshControls() {
    if (ctrlList == null) return;
    ctrlList.removeAllViews();
    final String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) {
      if (ctrlSum != null) ctrlSum.setText("No game chosen in GAMING.");
      ctrlList.addView(smallText("Choose a game in GAMING first."));
      return;
    }
    final java.util.List<Controls.C> list = Controls.load(this, pkg);
    if (ctrlSum != null) {
      ctrlSum.setText(list.size() + (list.size() == 1 ? " control" : " controls") + " for " + pkg
        + ". Look area: " + GameBoost.mapLook(this, pkg).replace(",", ", ") + ".");
    }
    if (list.isEmpty()) {
      ctrlList.addView(smallText("Nothing saved yet. Open the editor, pick a type, place it and bind a key."));
      return;
    }
    for (int i = 0; i < list.size(); i++) {
      final int idx = i;
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(Gravity.CENTER_VERTICAL);
      TextView t = new TextView(this);
      t.setText(Controls.line(list.get(i)));
      t.setTextColor(0xFFFFFFFF); t.setTextSize(11);
      t.setOnClickListener(x -> {
        String p = GameBoost.game(this);
        if (p == null || p.isEmpty()) { setPanelStatus("Choose the game in GAMING first."); return; }
        if (!MappingBridge.running()) { setPanelStatus("The bridge is not running. Start it in GAMING first."); return; }
        hidePanelNow();
        MappingBridge.mode(true);
        startControlsEditor(idx, -1);
      });
      row.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
      TextView del = new TextView(this);
      del.setText("\u2715"); del.setTextColor(0xFFFF8A8A); del.setTextSize(18); del.setGravity(Gravity.CENTER);
      del.setOnClickListener(x -> {
        java.util.List<Controls.C> now = Controls.load(this, pkg);
        String gone = idx < now.size() ? Controls.SHORT[now.get(idx).type] : "control";
        if (idx < now.size()) now.remove(idx);
        Controls.save(this, pkg, now);
        if (MappingBridge.running()) MappingBridge.send("CTRL " + Controls.serialize(now));
        setPanelStatus("Deleted the " + gone + ". " + now.size() + " left for this game.");
        refreshControls();
      });
      row.addView(del, new LinearLayout.LayoutParams(dp(36), dp(36)));
      ctrlList.addView(row);
    }
  }

  // ---- the recoil circle: a circle he places, pulling down inside it, through the same bridge ----

  private LinearLayout recoilBox, recoilList;
  private TextView recoilInj, recNote;
  private final android.os.Handler pullH = new android.os.Handler(android.os.Looper.getMainLooper());
  private Runnable pullRun;
  private boolean pullOn;
  private Button recBtn;
  private Button recoilToggle;
  private TextView recoilDistTv, recoilStrTv, recoilNote;

  // ---- snap points: fixed moves of the view, never tracking ----

  private LinearLayout snapBox;
  private LinearLayout snapList;
  private TextView snapNote;
  private final java.util.List<View> snapViews = new java.util.ArrayList<>();
  private String snapSig = "";
  private Snaps.S bindingSnap;
  private int bindingSecond = -1;
  private int bindingSens = -1;
  private LinearLayout macroBox;
  private LinearLayout macroList;
  private TextView macroNote;
  private LinearLayout sensBox;
  private LinearLayout sensList;
  private TextView sensNote;

  /** The package a snap belongs to: the game chosen in GAMING, or the app in front. */
  private String snapPkg() {
    String pkg = GameBoost.game(this);
    String front = frontPkg;
    if (front != null && !front.isEmpty() && !ignorableFront(front)) pkg = front;
    return pkg == null ? "" : pkg;
  }

  private void buildSnapSection() {
    Button head = new Button(this);
    head.setAllCaps(false); head.setTextSize(13); styleButton(head, false);
    head.setText("Snap points (fixed moves)");
    content.addView(head, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    snapBox = new LinearLayout(this);
    snapBox.setOrientation(LinearLayout.VERTICAL);
    snapBox.setVisibility(View.GONE);
    snapBox.addView(smallText("A snap point is a fixed move, not tracking: pressing it drags the view from the middle of the screen to a place you put, by the same distance every time. Nothing here looks at the game, nothing follows anything that moves, and nothing fires by itself."),
      new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    Button add = new Button(this);
    add.setAllCaps(true); add.setTextSize(13); styleButton(add, true);
    add.setText("ADD A SNAP POINT");
    add.setOnClickListener(v -> addSnapNow());
    snapBox.addView(add, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));
    Button back = new Button(this);
    back.setAllCaps(false); back.setTextSize(12); styleButton(back, false);
    back.setText("SNAP BACK (undo the last snap)");
    back.setOnClickListener(v -> new Thread(() -> {
      final String pkg = snapPkg();
      int w = getResources().getDisplayMetrics().widthPixels, h = getResources().getDisplayMetrics().heightPixels;
      final String r = Snaps.back(FpsOverlayService.this, pkg, w / 2, h / 2);
      Activator.log("Snap back: " + r);
      new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> snapSay(r));
    }, "snap-back").start());
    snapBox.addView(back, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    snapList = new LinearLayout(this);
    snapList.setOrientation(LinearLayout.VERTICAL);
    snapBox.addView(snapList, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    snapNote = new TextView(this);
    snapNote.setTextColor(0xFFFFC46B);
    snapNote.setTextSize(12);
    snapBox.addView(snapNote, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    snapBox.addView(smallText("Rename a point in GAMING > Snap points. Drag its handle on the screen to move it; tap the handle to snap."),
      new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    content.addView(snapBox, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    head.setOnClickListener(v -> {
      boolean show = snapBox.getVisibility() != View.VISIBLE;
      snapBox.setVisibility(show ? View.VISIBLE : View.GONE);
      if (show) refreshSnaps();
    });
    refreshSnaps();
  }

  // ---- one-handed layout ----

  private void buildOneHandSection() {
    Button head = new Button(this);
    head.setAllCaps(false); head.setTextSize(13); styleButton(head, false);
    head.setText("One-handed layout");
    content.addView(head, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    final LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setVisibility(View.GONE);
    box.addView(smallText("One thumb, one side: this pulls every spot, pad and button for this game into the bottom-right of the screen, where your thumb already is. The layout keeps its shape; only its place and spread change. Nothing else about the controls changes."),
      new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    final Button on = new Button(this);
    on.setAllCaps(false); on.setTextSize(12); styleButton(on, false);
    on.setText("One-handed mode: " + (GameBoost.oneHand(this) ? "on" : "off"));
    on.setOnClickListener(v -> {
      GameBoost.setOneHand(FpsOverlayService.this, !GameBoost.oneHand(FpsOverlayService.this));
      on.setText("One-handed mode: " + (GameBoost.oneHand(FpsOverlayService.this) ? "on" : "off"));
      setPanelStatus(GameBoost.oneHand(FpsOverlayService.this)
        ? "One-handed mode on. Bring the controls over when you are ready; nothing moves until you press it."
        : "One-handed mode off.");
    });
    box.addView(on, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    Button move = new Button(this);
    move.setAllCaps(true); move.setTextSize(12); styleButton(move, true);
    move.setText("BRING EVERY CONTROL TO ONE THUMB");
    move.setOnClickListener(v -> {
      final String pkg = gamePkg();
      if (pkg.isEmpty()) { setPanelStatus("Choose the game in GAMING first."); return; }
      int n = Controls.reach(FpsOverlayService.this, pkg);
      if (MappingBridge.running()) MappingBridge.push(FpsOverlayService.this, pkg);
      refreshControls();
      snapSig = "";
      syncSnaps();
      setPanelStatus(n == 0 ? "No controls to move yet." : n + " control(s) moved into the bottom-right, where one thumb reaches.");
    });
    box.addView(move, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));
    box.addView(smallText("The drawer panel itself opens from the floating ball, which you can drag anywhere on the screen, so it can sit on the same side."),
      new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    content.addView(box, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    head.setOnClickListener(v -> box.setVisibility(box.getVisibility() != View.VISIBLE ? View.VISIBLE : View.GONE));
  }

  // ---- macros ----

  private void buildMacroSection() {
    Button head = new Button(this);
    head.setAllCaps(false); head.setTextSize(13); styleButton(head, false);
    head.setText("Macros (short sequences)");
    content.addView(head, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    macroBox = new LinearLayout(this);
    macroBox.setOrientation(LinearLayout.VERTICAL);
    macroBox.setVisibility(View.GONE);
    macroBox.addView(smallText("A macro is a short list of your own snap points, run in order when you press it. It runs once per press, it never repeats, and nothing in it looks at the game: every step is a place you put yourself."),
      new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    Button add = new Button(this);
    add.setAllCaps(true); add.setTextSize(12); styleButton(add, true);
    add.setText("ADD A MACRO FROM MY SNAP POINTS");
    add.setOnClickListener(v -> {
      final String pkg = gamePkg();
      if (pkg.isEmpty()) { setPanelStatus("Choose the game in GAMING first."); return; }
      java.util.List<Snaps.S> points = Snaps.load(this, pkg);
      if (points.isEmpty()) { setPanelStatus("There are no snap points yet, and a macro is built from them."); return; }
      java.util.List<Macros.M> list = Macros.load(this, pkg);
      Macros.M m = new Macros.M();
      m.name = "Macro " + (list.size() + 1);
      for (Snaps.S s : points) m.steps.add(s.name);
      list.add(m);
      Macros.save(this, pkg, list);
      refreshMacros();
      setPanelStatus("\"" + m.name + "\" added with " + m.steps.size() + " step(s), in the order your snap points are listed.");
    });
    macroBox.addView(add, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));
    macroList = new LinearLayout(this);
    macroList.setOrientation(LinearLayout.VERTICAL);
    macroBox.addView(macroList, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    macroNote = new TextView(this);
    macroNote.setTextColor(0xFFFFC46B); macroNote.setTextSize(12);
    macroBox.addView(macroNote, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    content.addView(macroBox, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    head.setOnClickListener(v -> {
      boolean show = macroBox.getVisibility() != View.VISIBLE;
      macroBox.setVisibility(show ? View.VISIBLE : View.GONE);
      if (show) refreshMacros();
    });
    refreshMacros();
  }

  private void refreshMacros() {
    if (macroList == null) return;
    macroList.removeAllViews();
    final String pkg = gamePkg();
    if (pkg.isEmpty()) { macroList.addView(smallText("No game chosen in GAMING, and nothing in front.")); return; }
    java.util.List<Macros.M> list = Macros.load(this, pkg);
    if (list.isEmpty()) { macroList.addView(smallText("No macro yet.")); return; }
    for (final Macros.M m : list) {
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(Gravity.CENTER_VERTICAL);
      TextView tv = new TextView(this);
      tv.setText(Macros.line(m)); tv.setTextColor(0xFFFFFFFF); tv.setTextSize(11);
      row.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
      Button run = new Button(this);
      run.setAllCaps(false); run.setTextSize(11); styleButton(run, false);
      run.setText("RUN");
      run.setOnClickListener(v -> new Thread(() -> {
        final String r = Macros.run(FpsOverlayService.this, pkg, m);
        Activator.log("Macro: " + r);
        new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> { if (macroNote != null) macroNote.setText(r); setPanelStatus(r); });
      }, "macro-run").start());
      row.addView(run, new LinearLayout.LayoutParams(dp(70), dp(40)));
      TextView del = new TextView(this);
      del.setText("\u2715"); del.setTextColor(0xFFFF8A8A); del.setTextSize(18); del.setGravity(Gravity.CENTER);
      del.setOnClickListener(x -> {
        java.util.List<Macros.M> now = Macros.load(FpsOverlayService.this, pkg);
        for (int i = 0; i < now.size(); i++) { if (now.get(i).name.equals(m.name)) { now.remove(i); break; } }
        Macros.save(FpsOverlayService.this, pkg, now);
        refreshMacros();
        if (macroNote != null) macroNote.setText("\"" + m.name + "\" deleted.");
      });
      row.addView(del, new LinearLayout.LayoutParams(dp(36), dp(36)));
      macroList.addView(row);
    }
  }

  // ---- sensitivity profiles, one per weapon he switches to ----

  private void buildSensSection() {
    Button head = new Button(this);
    head.setAllCaps(false); head.setTextSize(13); styleButton(head, false);
    head.setText("Sensitivity per weapon (you switch it)");
    content.addView(head, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    sensBox = new LinearLayout(this);
    sensBox.setOrientation(LinearLayout.VERTICAL);
    sensBox.setVisibility(View.GONE);
    sensBox.addView(smallText("A saved sensitivity for each weapon you use, switched by its own key or by tapping it. The app cannot see which weapon you are holding, so this is yours to press: nothing here reads the game or changes by itself."),
      new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    Button add = new Button(this);
    add.setAllCaps(true); add.setTextSize(12); styleButton(add, true);
    add.setText("ADD A SENSITIVITY PROFILE");
    add.setOnClickListener(v -> {
      final String pkg = gamePkg();
      if (pkg.isEmpty()) { setPanelStatus("Choose the game in GAMING first."); return; }
      java.util.List<Sens.P> list = Sens.load(this, pkg);
      Sens.P p = new Sens.P();
      p.name = "Weapon " + (list.size() + 1);
      p.value = 1.2f;
      list.add(p);
      Sens.save(this, pkg, list);
      refreshSens();
      sensSay("\"" + p.name + "\" added at 1.20x. Tap the value to change it, KEY to bind it.");
    });
    sensBox.addView(add, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));
    sensList = new LinearLayout(this);
    sensList.setOrientation(LinearLayout.VERTICAL);
    sensBox.addView(sensList, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    sensNote = new TextView(this);
    sensNote.setTextColor(0xFFFFC46B); sensNote.setTextSize(12);
    sensBox.addView(sensNote, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    content.addView(sensBox, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    head.setOnClickListener(v -> {
      boolean show = sensBox.getVisibility() != View.VISIBLE;
      sensBox.setVisibility(show ? View.VISIBLE : View.GONE);
      if (show) refreshSens();
    });
    refreshSens();
  }

  private void sensSay(String s) {
    if (sensNote != null) sensNote.setText(s);
    setPanelStatus(s);
  }

  private void refreshSens() {
    if (sensList == null) return;
    sensList.removeAllViews();
    final String pkg = gamePkg();
    if (pkg.isEmpty()) { sensList.addView(smallText("No game chosen in GAMING, and nothing in front.")); return; }
    java.util.List<Sens.P> list = Sens.load(this, pkg);
    if (list.isEmpty()) { sensList.addView(smallText("No profile yet.")); return; }
    for (int i = 0; i < list.size(); i++) {
      final int idx = i;
      final Sens.P p = list.get(i);
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(Gravity.CENTER_VERTICAL);
      TextView tv = new TextView(this);
      tv.setText(Sens.line(p)); tv.setTextColor(0xFFFFFFFF); tv.setTextSize(11);
      row.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
      Button use = new Button(this);
      use.setAllCaps(false); use.setTextSize(11); styleButton(use, false);
      use.setText("USE");
      use.setOnClickListener(v -> useSens(pkg, p));
      row.addView(use, new LinearLayout.LayoutParams(dp(62), dp(40)));
      Button up = new Button(this);
      up.setAllCaps(false); up.setTextSize(11); styleButton(up, false);
      up.setText("+");
      up.setOnClickListener(v -> {
        java.util.List<Sens.P> now = Sens.load(FpsOverlayService.this, pkg);
        if (idx < now.size()) { now.get(idx).value = Math.min(3f, Math.round((now.get(idx).value + 0.1f) * 10f) / 10f); Sens.save(FpsOverlayService.this, pkg, now); }
        refreshSens();
      });
      row.addView(up, new LinearLayout.LayoutParams(dp(40), dp(40)));
      Button dn = new Button(this);
      dn.setAllCaps(false); dn.setTextSize(11); styleButton(dn, false);
      dn.setText("\u2212");
      dn.setOnClickListener(v -> {
        java.util.List<Sens.P> now = Sens.load(FpsOverlayService.this, pkg);
        if (idx < now.size()) { now.get(idx).value = Math.max(0.1f, Math.round((now.get(idx).value - 0.1f) * 10f) / 10f); Sens.save(FpsOverlayService.this, pkg, now); }
        refreshSens();
      });
      row.addView(dn, new LinearLayout.LayoutParams(dp(40), dp(40)));
      Button key = new Button(this);
      key.setAllCaps(false); key.setTextSize(10); styleButton(key, false);
      key.setText(p.key > 0 ? "key " + p.key : "KEY");
      key.setOnClickListener(v -> { bindingSens = idx; bindingSnap = null; sensSay("Press the key you want for \"" + p.name + "\" now."); });
      row.addView(key, new LinearLayout.LayoutParams(dp(74), dp(40)));
      TextView del = new TextView(this);
      del.setText("\u2715"); del.setTextColor(0xFFFF8A8A); del.setTextSize(18); del.setGravity(Gravity.CENTER);
      del.setOnClickListener(x -> {
        java.util.List<Sens.P> now = Sens.load(FpsOverlayService.this, pkg);
        if (idx < now.size()) now.remove(idx);
        Sens.save(FpsOverlayService.this, pkg, now);
        refreshSens();
      });
      row.addView(del, new LinearLayout.LayoutParams(dp(34), dp(34)));
      sensList.addView(row);
    }
  }

  /** Applies one profile: the same LOOK line the drawer already sends, with this sensitivity. */
  private void useSens(final String pkg, final Sens.P p) {
    String[] f = GameBoost.mapLook(this, pkg).split(",");
    int cx = 540, cy = 1200, rad = 300;
    try { cx = Integer.parseInt(f[0].trim()); cy = Integer.parseInt(f[1].trim()); rad = Integer.parseInt(f[2].trim()); } catch (Throwable e) { Trace.swallow("sens.look", e); }
    GameBoost.setMapLook(this, pkg, cx, cy, rad, p.value);
    if (MappingBridge.running()) MappingBridge.send("LOOK " + cx + "," + cy + "," + rad + "," + p.value);
    sensSay("\"" + p.name + "\" is live: sensitivity " + String.format(java.util.Locale.US, "%.2f", p.value) + "x"
      + (MappingBridge.running() ? "." : ", but the helper is not connected, so the mouse look does not run yet."));
  }

  private void snapSay(String s) {
    if (snapNote != null) snapNote.setText(s);
    setPanelStatus(s);
  }

  private void refreshSnaps() {
    if (snapList == null) return;
    snapList.removeAllViews();
    final String pkg = snapPkg();
    if (pkg.isEmpty()) { snapList.addView(smallText("No game chosen in GAMING, and nothing in front.")); return; }
    java.util.List<Snaps.S> list = Snaps.load(this, pkg);
    if (list.isEmpty()) {
      snapList.addView(smallText("No snap point yet. ADD A SNAP POINT puts one in the middle of the screen; drag it where you want it."));
      return;
    }
    for (final Snaps.S s : list) {
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(Gravity.CENTER_VERTICAL);
      TextView tv = new TextView(this);
      tv.setText(Snaps.line(s));
      tv.setTextColor(0xFFFFFFFF);
      tv.setTextSize(11);
      row.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
      Button go = new Button(this);
      go.setAllCaps(false); go.setTextSize(11); styleButton(go, false);
      go.setText("SNAP");
      go.setOnClickListener(v -> fireSnap(pkg, s));
      row.addView(go, new LinearLayout.LayoutParams(dp(70), dp(40)));
      Button key = new Button(this);
      key.setAllCaps(false); key.setTextSize(10); styleButton(key, false);
      key.setText(bindingSnap == s ? "press a key" : "KEY");
      key.setOnClickListener(v -> { bindingSnap = s; snapSay("Press the key you want for \"" + s.name + "\" now."); refreshSnaps(); });
      row.addView(key, new LinearLayout.LayoutParams(dp(88), dp(40)));
      TextView del = new TextView(this);
      del.setText("\u2715"); del.setTextColor(0xFFFF8A8A); del.setTextSize(18); del.setGravity(Gravity.CENTER);
      del.setOnClickListener(x -> {
        java.util.List<Snaps.S> now = Snaps.load(FpsOverlayService.this, pkg);
        for (int i = 0; i < now.size(); i++) { if (now.get(i).name.equals(s.name)) { now.remove(i); break; } }
        Snaps.save(FpsOverlayService.this, pkg, now);
        snapSig = "";
        refreshSnaps();
        syncSnaps();
        snapSay("\"" + s.name + "\" deleted.");
      });
      row.addView(del, new LinearLayout.LayoutParams(dp(36), dp(36)));
      snapList.addView(row);
    }
  }

  private void addSnapNow() {
    final String pkg = snapPkg();
    if (pkg.isEmpty()) { snapSay("Choose the game in GAMING first, or open it."); return; }
    int w = getResources().getDisplayMetrics().widthPixels, h = getResources().getDisplayMetrics().heightPixels;
    java.util.List<Snaps.S> list = Snaps.load(this, pkg);
    Snaps.S s = new Snaps.S();
    s.x = w / 2;
    s.y = h / 2;
    int n = 1;
    for (Snaps.S o : list) if (o.name.startsWith("Point ")) n++;
    s.name = "Point " + n;
    list.add(s);
    Snaps.save(this, pkg, list);
    snapSig = "";
    refreshSnaps();
    syncSnaps();
    snapSay("\"" + s.name + "\" added in the middle. Drag its handle where you want it, then bind a key.");
  }

  private void fireSnap(final String pkg, final Snaps.S s) {
    new Thread(() -> {
      int w = getResources().getDisplayMetrics().widthPixels, h = getResources().getDisplayMetrics().heightPixels;
      final String r = Snaps.fire(FpsOverlayService.this, pkg, s, w / 2, h / 2);
      Activator.log("Snap \"" + s.name + "\": " + r);
      new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> snapSay(s.name + ": " + r));
    }, "snap-fire").start();
  }

  /** One small handle per point, so a snap can be triggered and moved with a finger alone. */
  private void syncSnaps() {
    final String pkg = snapPkg();
    java.util.List<Snaps.S> list = pkg.isEmpty() ? new java.util.ArrayList<Snaps.S>() : Snaps.load(this, pkg);
    StringBuilder sig = new StringBuilder(pkg).append('|').append(editView == null).append('|');
    for (Snaps.S s : list) sig.append(s.name).append(s.x).append(',').append(s.y).append(';');
    if (sig.toString().equals(snapSig)) return;
    snapSig = sig.toString();
    for (View v : snapViews) {
      try { if (v.getParent() != null) wm.removeView(v); } catch (Throwable ignored) { Trace.swallow("snap.remove", ignored); }
    }
    snapViews.clear();
    if (editView != null) return;
    for (Snaps.S s : list) addSnapHandle(pkg, s);
  }

  private void addSnapHandle(final String pkg, final Snaps.S s) {
    final TextView v = new TextView(this);
    v.setText(s.name);
    v.setTextSize(11);
    v.setTextColor(0xFFFFFFFF);
    v.setGravity(Gravity.CENTER);
    v.setPadding(dp(10), dp(6), dp(10), dp(6));
    android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
    bg.setColor(0x66FF8A3D);
    bg.setStroke(dp(2), 0xFFFF8A3D);
    bg.setCornerRadius(dp(999));
    v.setBackground(bg);
    int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      : WindowManager.LayoutParams.TYPE_PHONE;
    final WindowManager.LayoutParams p = new WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, type,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT);
    p.gravity = Gravity.TOP | Gravity.START;
    p.x = Math.max(0, s.x - dp(30));
    p.y = Math.max(0, s.y - dp(16));
    final float[] from = new float[2];
    final boolean[] moved = {false};
    v.setOnTouchListener(new View.OnTouchListener() {
      @Override public boolean onTouch(View vv, MotionEvent e) {
        switch (e.getActionMasked()) {
          case MotionEvent.ACTION_DOWN:
            from[0] = e.getRawX(); from[1] = e.getRawY(); moved[0] = false;
            return true;
          case MotionEvent.ACTION_MOVE:
            float dx = e.getRawX() - from[0], dy = e.getRawY() - from[1];
            if (Math.abs(dx) > dp(8) || Math.abs(dy) > dp(8)) moved[0] = true;
            if (moved[0]) {
              p.x = Math.max(0, (int) (s.x - dp(30) + dx));
              p.y = Math.max(0, (int) (s.y - dp(16) + dy));
              try { wm.updateViewLayout(vv, p); } catch (Throwable ignored) { Trace.swallow("snap.drag", ignored); }
            }
            return true;
          case MotionEvent.ACTION_UP:
            if (moved[0]) {
              int nx = p.x + dp(30), ny = p.y + dp(16);
              java.util.List<Snaps.S> list = Snaps.load(FpsOverlayService.this, pkg);
              for (Snaps.S o : list) if (o.name.equals(s.name)) { o.x = nx; o.y = ny; }
              Snaps.save(FpsOverlayService.this, pkg, list);
              snapSig = "";
              refreshSnaps();
              snapSay("\"" + s.name + "\" moved to " + nx + "," + ny + ".");
            } else {
              fireSnap(pkg, s);
            }
            return true;
          default:
            return true;
        }
      }
    });
    try { wm.addView(v, p); snapViews.add(v); } catch (Throwable e) { Trace.swallow("snap.add", e); }
  }

  /** One key sink for the whole service: the editor's key capture, then a snap point's key. */
  private void installKeySink() {
    MappingBridge.keySink = (code, down) -> {
      if (editView != null) { if (down) onEditKey(code); return; }
      if (!down) return;
      if (bindingSnap != null) {
        final Snaps.S s = bindingSnap;
        bindingSnap = null;
        final String pkg = snapPkg();
        java.util.List<Snaps.S> list = Snaps.load(this, pkg);
        for (Snaps.S o : list) if (o.name.equals(s.name)) o.key = code;
        Snaps.save(this, pkg, list);
        snapSig = "";
        refreshSnaps();
        snapSay("\"" + s.name + "\" now answers to key " + code + ".");
        return;
      }
      // A snap point's own key. The helper reads the key and sends it here, so this works with a game
      // in front; the handle on the screen does the same thing with a finger when it is not running.
      final String pkg = snapPkg();
      for (Snaps.S o : Snaps.load(this, pkg)) {
        if (o.key >= 0 && o.key == code) { fireSnap(pkg, o); return; }
      }
      for (Sens.P p : Sens.load(this, pkg)) {
        if (p.key > 0 && p.key == code) { useSens(pkg, p); return; }
      }
    };
  }

  private void buildRecoilSection() {
    recoilToggle = new Button(this);
    recoilToggle.setAllCaps(false); recoilToggle.setTextSize(13); styleButton(recoilToggle, false);
    recoilToggle.setText("Recoil circle");
    content.addView(recoilToggle, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    recoilBox = new LinearLayout(this);
    recoilBox.setOrientation(LinearLayout.VERTICAL);
    recoilBox.setVisibility(View.GONE);
    Button trigger = new Button(this);
    trigger.setAllCaps(false); trigger.setTextSize(12); styleButton(trigger, false);
    trigger.setText(triggerLabel());
    trigger.setOnClickListener(v -> {
      GameBoost.setRecoilMode(this, GameBoost.recoilMode(this) == 1 ? 0 : 1);
      trigger.setText(triggerLabel());
      recoilTouchSig = "";
      syncRecoilTouch();
      recoilSay("Trigger: " + (GameBoost.recoilMode(this) == 1
        ? "touch. A finger on the circle starts the pull; no key and no mapping needed."
        : "key. The circle pulls while its bound key is held."));
    });
    recoilBox.addView(trigger, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

    recoilInj = smallText(Injector.line(this));
    recoilInj.setTextColor(0xFFBDC8D8);
    recoilBox.addView(recoilInj, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    recoilRoute = smallText(routeLine());
    recoilRoute.setTextColor(0xFF7DD3FC);
    recoilBox.addView(recoilRoute, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    Button injBtn = new Button(this);
    injBtn.setAllCaps(false); injBtn.setTextSize(12); styleButton(injBtn, false);
    injBtn.setText("REPAIR THE BRIDGE");
    injBtn.setOnClickListener(v -> {
      recoilSay("Repairing the bridge. Each step is printed when it finishes.");
      new Thread(() -> {
        String r = MappingBridge.start(FpsOverlayService.this);
        for (String ln : r.split("\n")) Activator.log("Repair: " + ln);
        new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
          if (recoilInj != null) recoilInj.setText(r);
          recoilSay(MappingBridge.running() ? "The bridge is connected."
            : "The bridge is still not connected. The steps above say where it stopped.");
        });
      }, "bridge-repair").start();
    });
    recoilBox.addView(injBtn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

    Button place = new Button(this);
    place.setAllCaps(true); place.setTextSize(15); styleButton(place, true);
    place.setText("PUT RECOIL");
    place.setOnClickListener(v -> placeRecoilNow());
    recoilBox.addView(place, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)));
    recoilNote = new TextView(this);
    recoilNote.setTextColor(0xFFFF8A8A);
    recoilNote.setTextSize(12);
    recoilBox.addView(recoilNote, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    recoilBox.addView(smallText("A circle you place on the screen, the way Red Magic does it. While its key is held, a finger in the middle of the circle travels straight down by the distance below, at the strength below, and stays there until you let go. It never leaves the circle: the distance is capped at the circle's radius."), new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

    LinearLayout dRow = new LinearLayout(this);
    dRow.setOrientation(LinearLayout.HORIZONTAL);
    dRow.setGravity(Gravity.CENTER_VERTICAL);
    recoilDistTv = smallText("Pull distance");
    recoilDistTv.setTextColor(0xFFFFFFFF);
    dRow.addView(recoilDistTv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
    Button dDown = new Button(this); dDown.setText("-"); dDown.setAllCaps(false); styleButton(dDown, false);
    Button dUp = new Button(this); dUp.setText("+"); dUp.setAllCaps(false); styleButton(dUp, false);
    dDown.setOnClickListener(v -> { setRecoilDist(GameBoost.recoilDist(this) - 25); });
    dUp.setOnClickListener(v -> { setRecoilDist(GameBoost.recoilDist(this) + 25); });
    dRow.addView(dDown, new LinearLayout.LayoutParams(dp(48), dp(40)));
    dRow.addView(dUp, new LinearLayout.LayoutParams(dp(48), dp(40)));
    recoilBox.addView(dRow, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

    LinearLayout sRow = new LinearLayout(this);
    sRow.setOrientation(LinearLayout.HORIZONTAL);
    sRow.setGravity(Gravity.CENTER_VERTICAL);
    recoilStrTv = smallText("Strength");
    recoilStrTv.setTextColor(0xFFFFFFFF);
    sRow.addView(recoilStrTv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
    Button sDown = new Button(this); sDown.setText("-"); sDown.setAllCaps(false); styleButton(sDown, false);
    Button sUp = new Button(this); sUp.setText("+"); sUp.setAllCaps(false); styleButton(sUp, false);
    sDown.setOnClickListener(v -> setRecoilStrength(GameBoost.recoilStrength(this) - 20));
    sUp.setOnClickListener(v -> setRecoilStrength(GameBoost.recoilStrength(this) + 20));
    sRow.addView(sDown, new LinearLayout.LayoutParams(dp(48), dp(40)));
    sRow.addView(sUp, new LinearLayout.LayoutParams(dp(48), dp(40)));
    recoilBox.addView(sRow, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

    android.widget.Switch rep = new android.widget.Switch(this);
    rep.setText("Hold steady while firing (pulls again and again while the key is held)");
    rep.setTextSize(12);
    rep.setTextColor(0xFFFFFFFF);
    rep.setChecked(GameBoost.recoilRepeat(this));
    rep.setOnCheckedChangeListener((b, on) -> { GameBoost.setRecoilRepeat(this, on); applyRecoilToCircles(on ? "Repeating pull" : "One pull per press"); recoilSummary(); });
    recoilBox.addView(rep, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

    Button dirBtn = new Button(this);
    dirBtn.setAllCaps(false); dirBtn.setTextSize(12); styleButton(dirBtn, false);
    dirBtn.setText("Pull: " + Controls.DIRS[GameBoost.recoilDir(this)]);
    dirBtn.setOnClickListener(v -> {
      int d = (GameBoost.recoilDir(this) + 1) % 3;
      GameBoost.setRecoilDir(this, d);
      dirBtn.setText("Pull: " + Controls.DIRS[d]);
      applyRecoilToCircles("Pull direction: " + Controls.DIRS[d]);
    });
    recoilBox.addView(dirBtn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    recoilBox.addView(smallText("Down is the default. Up pulls the other way. Both pulls down and then up again inside the same circle while the key is held. The app never looks at the game or at where the head is: up is a pull you tune, not aiming at anything."),
      new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));


    android.widget.ScrollView sv = new android.widget.ScrollView(this);
    recoilList = new LinearLayout(this);
    recoilList.setOrientation(LinearLayout.VERTICAL);
    sv.addView(recoilList);
    recoilBox.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(110)));
    content.addView(recoilBox, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    recoilToggle.setOnClickListener(v -> {
      boolean open = recoilBox.getVisibility() != View.VISIBLE;
      recoilBox.setVisibility(open ? View.VISIBLE : View.GONE);
      if (open) {
        recoilSummary();
        refreshRecoil();
        final View box = recoilBox;
        if (panelScroll != null) panelScroll.post(() -> { try { panelScroll.smoothScrollTo(0, Math.max(0, box.getTop() - dp(8))); } catch (Throwable e) { Trace.swallow("panel.scroll", e); } });
        setPanelStatus("Recoil circle: the place button is the first button in this section.");
      }
    });
    recoilSummary();
  }

  /**
   * Places a recoil circle now, in the middle of the screen, with the distance and strength he set,
   * and only then opens the editor on it so he can drag it where he wants. Every step is logged, so
   * a placement that did not happen leaves a line saying which guard stopped it.
   */
  // ---- touch recoil: a finger on the circle starts the pull, with no key and no mapping step ----

  private View recoilTouch;
  private String recoilTouchSig = "";
  private TextView recoilRoute;

  /** Which way the pull goes right now, in the app, so it never has to be guessed. */
  private String routeLine() {
    if (MappingBridge.running()) return "Route: the bridge helper, which streams the pull and reads the key.";
    String how = Injector.name(this);
    return "Route: " + how + ", because the helper is not connected. One command per pull, and the "
      + "circle itself is the trigger: put a finger on it.";
  }

  /**
   * Arms the circle for touch: a transparent area exactly over it, so a finger landing on the circle
   * starts the pull straight away. It is rebuilt only when something it depends on changes, and it
   * is taken away when the mode is "key" or when no circle is saved for the app in front.
   */
  private void syncRecoilTouch() {
    String pkg = GameBoost.game(this);
    String front = frontPkg;
    if (front != null && !front.isEmpty() && !ignorableFront(front)) pkg = front;
    int mode = GameBoost.recoilMode(this);
    java.util.List<Controls.C> list = (pkg == null || pkg.isEmpty()) ? new java.util.ArrayList<Controls.C>() : Controls.load(this, pkg);
    int idx = -1;
    for (int i = 0; i < list.size(); i++) if (list.get(i).isRecoil()) { idx = i; break; }
    String sig = mode + "|" + pkg + "|" + idx + "|"
      + (idx < 0 ? "-" : list.get(idx).cx + "," + list.get(idx).cy + "," + list.get(idx).r + "," + list.get(idx).p[3])
      + "|" + Injector.path(this) + "|" + (editView == null);
    if (sig.equals(recoilTouchSig)) return;
    recoilTouchSig = sig;
    removeRecoilTouch();
    // With the helper connected, a key drives the pull and mode 1 means a finger does. Without the
    // helper there is no key to read at all, so the circle itself is the trigger and the pull goes
    // out as the phone's own input command. Either way the route is printed on the control.
    boolean helper = MappingBridge.running();
    if ((mode != 1 && helper) || idx < 0 || !Injector.any(this) || editView != null) return;
    final int index = idx;
    Controls.C c = list.get(idx);
    View v = new View(this);
    v.setClickable(true);
    final Controls.C circle = c;
    v.setOnTouchListener((vv, e) -> {
      int a = e.getActionMasked();
      if (a == MotionEvent.ACTION_DOWN) {
        if (MappingBridge.running()) MappingBridge.recoil(index, true);
        else startPull(circle);
        return true;
      }
      if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
        if (MappingBridge.running()) MappingBridge.recoil(index, false);
        else stopPull();
        return true;
      }
      return true;
    });
    int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      : WindowManager.LayoutParams.TYPE_PHONE;
    WindowManager.LayoutParams p = new WindowManager.LayoutParams(
      Math.max(dp(48), c.r * 2), Math.max(dp(48), c.r * 2), type,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT);
    p.gravity = Gravity.TOP | Gravity.START;
    p.x = Math.max(0, c.cx - c.r);
    p.y = Math.max(0, c.cy - c.r);
    try {
      wm.addView(v, p);
      recoilTouch = v;
      Activator.log("Touch recoil armed on " + pkg + " at (" + c.cx + "," + c.cy + "): a finger on the circle pulls "
        + Controls.DIRS[Math.max(0, Math.min(2, c.p[3]))] + " " + c.p[0] + " px at " + c.p[1] + " px/s, no key needed.");
    } catch (Throwable e) {
      Activator.log("Touch recoil could not arm: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage()));
    }
  }

  /**
   * The same pull without the helper: one swipe command per pull, and a swipe moves continuously for
   * the time it is given, so the aim travels instead of jumping. While the finger stays down it repeats.
   */
  private void startPull(final Controls.C c) {
    stopPull();
    final int dist = Math.min(c.r, Math.max(10, GameBoost.recoilDist(this)));
    final int dir = Math.max(0, Math.min(2, GameBoost.recoilDir(this)));
    final boolean repeat = GameBoost.recoilRepeat(this);
    // The pull takes the time the strength says: distance in pixels over pixels per second.
    final int strength = Math.max(40, GameBoost.recoilStrength(this));
    final int ms = Math.max(80, Math.min(800, dist * 1000 / strength));
    pullOn = true;
    pullRun = new Runnable() {
      @Override public void run() {
        if (!pullOn) return;
        boolean drew;
        if (dir == 1) drew = Injector.stroke(FpsOverlayService.this, c.cx, c.cy, c.cx, c.cy - dist, ms);
        else drew = Injector.stroke(FpsOverlayService.this, c.cx, c.cy, c.cx, c.cy + dist, ms);
        if (dir == 2) Injector.stroke(FpsOverlayService.this, c.cx, c.cy, c.cx, c.cy - dist, ms);
        if (!drew) {
          Activator.log("A pull could not be sent: the input command refused it.");
          pullOn = false;
          return;
        }
        if (repeat) pullH.postDelayed(this, ms + 60);
      }
    };
    new Thread(pullRun, "recoil-pull").start();
    final String sent = "input swipe " + c.cx + " " + c.cy + " " + c.cx + " " + (dir == 1 ? c.cy - dist : c.cy + dist) + " " + ms;
    Activator.log("Recoil pull: " + sent + " (" + Controls.DIRS[dir] + ", " + dist + " px, " + ms + " ms"
      + (repeat ? ", again and again while held" : ", once per touch") + ", route: " + Injector.name(this) + ").");
    recoilSay("Pull sent: " + sent + "\n" + routeLine());
  }

  private void stopPull() {
    pullOn = false;
    if (pullRun != null) { pullH.removeCallbacks(pullRun); pullRun = null; }
  }

  private void removeRecoilTouch() {
    if (recoilTouch == null) return;
    try { if (recoilTouch.getParent() != null) wm.removeView(recoilTouch); } catch (Throwable ignored) { Trace.swallow("recoilTouch.remove", ignored); }
    recoilTouch = null;
  }

  /** The answer to PUT RECOIL, in the section itself first, then the panel line and the toast. */
  private void recoilSay(String s) {
    if (recoilNote != null) recoilNote.setText(s);
    setPanelStatus(s);
    say(s);
  }

  private void placeRecoilNow() {
    String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) {
      // Nothing chosen is no reason to refuse: the app in front is the one he is looking at, and it
      // is very likely the game he means. It is named in the answer so nothing is silent.
      String front = frontPkg;
      if (front != null && !front.isEmpty() && !ignorableFront(front)) {
        pkg = front;
        GameBoost.setGame(this, pkg);
        Activator.log("Recoil circle: no game was chosen, so the app in front is used: " + pkg + " (" + Profiles.label(this, pkg) + ").");
      }
    }
    if (pkg == null || pkg.isEmpty()) {
      recoilSay("Recoil circle not placed: open the game first, or choose it in GAMING.");
      return;
    }
    if (!Injector.any(this)) {
      recoilSay("Recoil circle not placed for " + Profiles.label(this, pkg) + ": there is no way to touch the screen. "
        + "Press REPAIR THE BRIDGE in the keyboard and mouse card, then try again.");
      return;
    }
    int w = getResources().getDisplayMetrics().widthPixels;
    int h = getResources().getDisplayMetrics().heightPixels;
    java.util.List<Controls.C> list = Controls.load(this, pkg);
    Controls.C c = Controls.fresh(Controls.RECOIL, w, h);
    c.p[0] = Math.min(c.r, Math.max(10, GameBoost.recoilDist(this)));
    c.p[1] = GameBoost.recoilStrength(this);
    c.p[2] = GameBoost.recoilRepeat(this) ? 1 : 0;
    c.p[3] = GameBoost.recoilDir(this);
    list.add(c);
    Controls.save(this, pkg, list);
    if (MappingBridge.running()) MappingBridge.push(this, pkg);
    int idx = list.size() - 1;
    recoilSay("Recoil circle placed at (" + c.cx + "," + c.cy + "), " + c.r + " px across, for " + Profiles.label(this, pkg)
      + ". It will pull through " + Injector.name(this) + ". Drag it where you want it.");
    refreshRecoil();
    refreshControls();
    hidePanelNow();
    MappingBridge.mode(true);
    startControlsEditor(idx, Controls.RECOIL);
  }

  private void setRecoilDist(int v) {
    GameBoost.setRecoilDist(this, v);
    applyRecoilToCircles("Pull distance");
    recoilSummary();
  }

  private void setRecoilStrength(int v) {
    GameBoost.setRecoilStrength(this, v);
    applyRecoilToCircles("Strength");
    recoilSummary();
  }

  private String triggerLabel() {
    return GameBoost.recoilMode(this) == 1 ? "Trigger: touch (finger on the circle)" : "Trigger: key";
  }

  private void recoilSummary() {
    if (recoilDistTv != null) recoilDistTv.setText("Pull distance: " + GameBoost.recoilDist(this) + " px");
    if (recoilStrTv != null) recoilStrTv.setText("Strength: " + GameBoost.recoilStrength(this) + " px/s");
  }

  /** Pushes the new numbers into every recoil circle saved for this game, so tuning needs no re-placing. */
  private void applyRecoilToCircles(final String what) {
    final String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) { setPanelStatus("Choose the game in GAMING first."); return; }
    java.util.List<Controls.C> list = Controls.load(this, pkg);
    int n = 0;
    for (Controls.C c : list) {
      if (!c.isRecoil()) continue;
      c.p[0] = Math.min(c.r, Math.max(10, GameBoost.recoilDist(this)));
      c.p[1] = GameBoost.recoilStrength(this);
      c.p[2] = GameBoost.recoilRepeat(this) ? 1 : 0;
      c.p[3] = GameBoost.recoilDir(this);
      n++;
    }
    Controls.save(this, pkg, list);
    if (MappingBridge.running()) MappingBridge.send("CTRL " + Controls.serialize(list));
    setPanelStatus(what + ": " + (n == 0 ? "saved. It applies to the next circle you place." : "applied to " + n + " circle" + (n == 1 ? "" : "s") + "."));
    refreshRecoil();
  }

  private void refreshRecoil() {
    if (recoilRoute != null) recoilRoute.setText(routeLine());
    if (recoilList == null) return;
    recoilList.removeAllViews();
    final String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) { recoilList.addView(smallText("No game chosen in GAMING.")); return; }
    int n = 0;
    for (final Controls.C c : Controls.load(this, pkg)) {
      if (!c.isRecoil()) continue;
      n++;
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(Gravity.CENTER_VERTICAL);
      TextView tv = new TextView(this);
      tv.setText(Controls.line(c)); tv.setTextColor(0xFFFFFFFF); tv.setTextSize(11);
      row.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
      TextView del = new TextView(this);
      del.setText("\u2715"); del.setTextColor(0xFFFF8A8A); del.setTextSize(18); del.setGravity(Gravity.CENTER);
      del.setOnClickListener(x -> {
        java.util.List<Controls.C> now = Controls.load(this, pkg);
        for (int i = 0; i < now.size(); i++) { if (now.get(i) == c) { now.remove(i); break; } }
        Controls.save(this, pkg, now);
        if (MappingBridge.running()) MappingBridge.send("CTRL " + Controls.serialize(now));
        setPanelStatus("Recoil circle deleted.");
        refreshRecoil(); refreshControls();
      });
      row.addView(del, new LinearLayout.LayoutParams(dp(36), dp(36)));
      recoilList.addView(row);
    }
    if (n == 0) recoilList.addView(smallText("No recoil circle yet. Place one and bind its key."));
  }

  // ---- mouse and keyboard settings, all in one place (GG Mouse style) ----
  private LinearLayout mouseBox;
  private TextView mouseSummary;
  private Button mouseToggle;

  private TextView smallText(String t) {
    TextView v = new TextView(this); v.setText(t); v.setTextColor(0xFFBDC8D8); v.setTextSize(11); return v;
  }

  private String gamePkg() { String p = GameBoost.game(this); return p == null ? "" : p; }

  private String mouseSummaryText() {
    String pkg = gamePkg();
    if (pkg.isEmpty()) return "No game chosen in GAMING.";
    int sp = GameBoost.inSpeed(this, pkg), nat = GameBoost.inNatural(this, pkg);
    String[] look = GameBoost.mapLook(this, pkg).split(",");
    return "Game: " + pkg + "\nPointer speed: " + (sp > 0 ? sp + " of 7" : "phone default")
      + "\nNatural scroll: " + (nat < 0 ? "phone default" : nat == 1 ? "on" : "off")
      + "\nCamera sensitivity: " + (look.length > 3 ? look[3] : "?") + "   area radius: " + (look.length > 2 ? look[2] : "?") + " px, centre " + (look.length > 1 ? look[0] + "," + look[1] : "?")
      + "\nKeys saved: " + GameBoost.mapCount(this, pkg);
  }

  private void applyMouse(final String what) {
    final String pkg = gamePkg();
    new Thread(() -> {
      String r = "";
      try {
        if (!pkg.isEmpty()) {
          r = GameBoost.applyInput(this, pkg);
          // One call, the same one every other screen uses: it sends the live controls (CTRL) and the
          // look area. The old "MAP" line here was a command the helper no longer reads.
          if (MappingBridge.running()) MappingBridge.push(this, pkg);
        }
      } catch (Throwable e) { r = "failed: " + e.getClass().getName() + " - " + e.getMessage(); }
      final String fin = what + (r.isEmpty() ? "" : ". Phone: " + r) + (MappingBridge.running() ? "" : ". Bridge not running, so it applies when the bridge starts");
      ui.post(() -> { setPanelStatus(fin); if (mouseSummary != null) mouseSummary.setText(mouseSummaryText()); refreshControls(); });
    }, "mouse-apply").start();
  }

  private LinearLayout stepRow(String label, final Runnable dec, final Runnable inc) {
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    TextView t = smallText(label); t.setTextColor(0xFFFFFFFF);
    row.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
    Button m = new Button(this); m.setText("-"); m.setAllCaps(false); styleButton(m, false); m.setOnClickListener(v -> dec.run());
    Button p = new Button(this); p.setText("+"); p.setAllCaps(false); styleButton(p, false); p.setOnClickListener(v -> inc.run());
    row.addView(m, new LinearLayout.LayoutParams(dp(48), dp(40)));
    row.addView(p, new LinearLayout.LayoutParams(dp(48), dp(40)));
    return row;
  }

  private void buildMouseSection() {
    mouseToggle = new Button(this);
    mouseToggle.setAllCaps(false); mouseToggle.setTextSize(13); styleButton(mouseToggle, false);
    mouseToggle.setText("Mouse and keyboard settings");
    content.addView(mouseToggle, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    mouseBox = new LinearLayout(this);
    mouseBox.setOrientation(LinearLayout.VERTICAL);
    mouseBox.setVisibility(View.GONE);
    mouseSummary = smallText(mouseSummaryText());
    mouseBox.addView(mouseSummary);
    mouseBox.addView(stepRow("Pointer speed", () -> {
      String pkg = gamePkg(); if (pkg.isEmpty()) { setPanelStatus("Choose the game in GAMING first."); return; }
      int v = GameBoost.inSpeed(this, pkg); GameBoost.setInSpeed(this, pkg, Math.max(0, v - 1)); applyMouse("Pointer speed " + Math.max(0, v - 1) + (v - 1 <= 0 ? " (0 = phone default)" : ""));
    }, () -> {
      String pkg = gamePkg(); if (pkg.isEmpty()) { setPanelStatus("Choose the game in GAMING first."); return; }
      int v = GameBoost.inSpeed(this, pkg); GameBoost.setInSpeed(this, pkg, Math.min(7, v + 1)); applyMouse("Pointer speed " + Math.min(7, v + 1));
    }));
    mouseBox.addView(stepRow("Natural scroll (off / on / default)", () -> {
      String pkg = gamePkg(); if (pkg.isEmpty()) return;
      int v = GameBoost.inNatural(this, pkg); int n = v <= -1 ? 1 : v - 1; GameBoost.setInNatural(this, pkg, n); applyMouse("Natural scroll " + (n < 0 ? "default" : n == 1 ? "on" : "off"));
    }, () -> {
      String pkg = gamePkg(); if (pkg.isEmpty()) return;
      int v = GameBoost.inNatural(this, pkg); int n = v >= 1 ? -1 : v + 1; GameBoost.setInNatural(this, pkg, n); applyMouse("Natural scroll " + (n < 0 ? "default" : n == 1 ? "on" : "off"));
    }));
    mouseBox.addView(stepRow("Camera sensitivity", () -> lookStep(0, -0.1f), () -> lookStep(0, 0.1f)));
    mouseBox.addView(stepRow("Camera area radius", () -> lookStep(-50, 0), () -> lookStep(50, 0)));
    Button smoothRow = new Button(this);
    smoothRow.setAllCaps(false); smoothRow.setTextSize(12); styleButton(smoothRow, false);
    smoothRow.setText("Movement smoothing: " + GameBoost.smooth(this) + "% (0 = raw, tap for the next step)");
    smoothRow.setOnClickListener(v -> {
      int next = GameBoost.smooth(FpsOverlayService.this) + 10;
      if (next > 90) next = 0;
      GameBoost.setSmooth(FpsOverlayService.this, next);
      smoothRow.setText("Movement smoothing: " + next + "% (0 = raw, tap for the next step)");
      MappingBridge.send("SMOOTH " + next);
      setPanelStatus(next == 0 ? "Movement smoothing off: the raw movement is sent."
        : "Movement smoothing " + next + "%: the helper damps the small fast moves before they become movement.");
    });
    mouseBox.addView(smoothRow, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    Button aimRow = new Button(this);
    aimRow.setAllCaps(false); aimRow.setTextSize(12); styleButton(aimRow, false);
    aimRow.setText("Aim sensitivity key: " + (GameBoost.aimHold(this) ? "drops while held, restores on release" : "switches on each press"));
    aimRow.setOnClickListener(v -> {
      GameBoost.setAimHold(FpsOverlayService.this, !GameBoost.aimHold(FpsOverlayService.this));
      aimRow.setText("Aim sensitivity key: " + (GameBoost.aimHold(FpsOverlayService.this) ? "drops while held, restores on release" : "switches on each press"));
      MappingBridge.send("AIMHOLD " + (GameBoost.aimHold(FpsOverlayService.this) ? 1 : 0));
      setPanelStatus("Aim sensitivity key: " + (GameBoost.aimHold(FpsOverlayService.this) ? "hold" : "switch"));
    });
    mouseBox.addView(aimRow, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    mouseBox.addView(smallText(MappingBridge.running()
      ? "Smoothing and the aim key both run in the helper, which is connected now, so they are live."
      : "Smoothing and the aim key both run in the helper, and the helper is not connected: these two do nothing until it is. Everything else on this page is the app's own."),
      new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    mouseBox.addView(smallText("Pointer speed, natural scrolling and camera sensitivity for this game. Every key and every spot is in Controls, above."));
    content.addView(mouseBox, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    mouseToggle.setOnClickListener(v -> {
      boolean open = mouseBox.getVisibility() != View.VISIBLE;
      mouseBox.setVisibility(open ? View.VISIBLE : View.GONE);
      if (open) { mouseSummary.setText(mouseSummaryText()); if (ctrlBox != null && ctrlBox.getVisibility() != View.VISIBLE) { ctrlBox.setVisibility(View.VISIBLE); } refreshControls(); }
    });
  }

  private void lookStep(int dr, float ds) {
    String pkg = gamePkg(); if (pkg.isEmpty()) { setPanelStatus("Choose the game in GAMING first."); return; }
    String[] f = GameBoost.mapLook(this, pkg).split(",");
    int cx = 540, cy = 1200, rad = 300; float sens = 1.2f;
    try { cx = Integer.parseInt(f[0].trim()); cy = Integer.parseInt(f[1].trim()); rad = Integer.parseInt(f[2].trim()); sens = Float.parseFloat(f[3].trim()); } catch (Throwable e) { Trace.swallow("lookStep", e); }
    rad = Math.max(100, Math.min(900, rad + dr));
    sens = Math.max(0.2f, Math.min(5f, Math.round((sens + ds) * 10f) / 10f));
    GameBoost.setMapLook(this, pkg, cx, cy, rad, sens);
    applyMouse("Camera sensitivity " + sens + ", radius " + rad);
  }

  // ---- apps list: add, remove, stop (any app, system apps included) ----
  private LinearLayout appsBox, appsList, pickList;
  private Button appsToggle;
  private boolean pickSystem = false;

  private java.util.List<String> myApps() {
    java.util.ArrayList<String> l = new java.util.ArrayList<>();
    String v = getSharedPreferences("drawer", 0).getString("apps", "");
    for (String x : v.split("\n")) if (!x.trim().isEmpty() && !l.contains(x.trim())) l.add(x.trim());
    return l;
  }
  private void saveApps(java.util.List<String> l) { getSharedPreferences("drawer", 0).edit().putString("apps", android.text.TextUtils.join("\n", l)).commit(); }

  private String appLabel(String pkg) {
    try { return String.valueOf(getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0))); } catch (Throwable e) { return pkg; }
  }

  private void buildAppsSection() {
    appsToggle = new Button(this);
    appsToggle.setAllCaps(false); appsToggle.setTextSize(13); styleButton(appsToggle, false);
    appsToggle.setText("My apps (add, remove, stop)");
    content.addView(appsToggle, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    appsBox = new LinearLayout(this);
    appsBox.setOrientation(LinearLayout.VERTICAL);
    appsBox.setVisibility(View.GONE);
    Button add = new Button(this); add.setText("Add an app"); add.setAllCaps(false); add.setTextSize(12); styleButton(add, true);
    Button sys = new Button(this); sys.setAllCaps(false); sys.setTextSize(12); styleButton(sys, false); sys.setText("List: apps with an icon");
    pickList = new LinearLayout(this); pickList.setOrientation(LinearLayout.VERTICAL);
    final android.widget.ScrollView psv = new android.widget.ScrollView(this);
    psv.addView(pickList);
    psv.setVisibility(View.GONE);
    add.setOnClickListener(v -> { boolean open = psv.getVisibility() != View.VISIBLE; psv.setVisibility(open ? View.VISIBLE : View.GONE); if (open) fillPicker(); });
    sys.setOnClickListener(v -> { pickSystem = !pickSystem; sys.setText(pickSystem ? "List: ALL packages, system too" : "List: apps with an icon"); if (psv.getVisibility() == View.VISIBLE) fillPicker(); });
    appsBox.addView(add, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    appsBox.addView(sys, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    appsBox.addView(psv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(170)));
    appsList = new LinearLayout(this); appsList.setOrientation(LinearLayout.VERTICAL);
    appsBox.addView(appsList);
    Button front = new Button(this); front.setText("Stop the app in front"); front.setAllCaps(false); front.setTextSize(12); styleButton(front, false);
    front.setOnClickListener(v -> stopApp(frontPkg == null ? "" : frontPkg));
    appsBox.addView(front, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    content.addView(appsBox, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    appsToggle.setOnClickListener(v -> { boolean open = appsBox.getVisibility() != View.VISIBLE; appsBox.setVisibility(open ? View.VISIBLE : View.GONE); if (open) refreshApps(); });
  }

  private void fillPicker() {
    pickList.removeAllViews();
    pickList.addView(smallText("Loading ..."));
    new Thread(() -> {
      final java.util.ArrayList<String[]> rows = new java.util.ArrayList<>();
      try {
        android.content.pm.PackageManager pm = getPackageManager();
        java.util.HashSet<String> seen = new java.util.HashSet<>();
        if (pickSystem) {
          for (android.content.pm.ApplicationInfo ai : pm.getInstalledApplications(0)) if (seen.add(ai.packageName)) rows.add(new String[]{String.valueOf(pm.getApplicationLabel(ai)), ai.packageName});
        } else {
          Intent li = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
          for (android.content.pm.ResolveInfo ri : pm.queryIntentActivities(li, 0)) if (seen.add(ri.activityInfo.packageName)) rows.add(new String[]{String.valueOf(ri.loadLabel(pm)), ri.activityInfo.packageName});
        }
        java.util.Collections.sort(rows, (a, b) -> a[0].compareToIgnoreCase(b[0]));
      } catch (Throwable e) { rows.clear(); rows.add(new String[]{"Could not list apps: " + e.getClass().getSimpleName(), ""}); }
      ui.post(() -> {
        pickList.removeAllViews();
        for (final String[] r : rows) {
          TextView t = new TextView(this); t.setText(r[0] + (pickSystem ? "\n" + r[1] : "")); t.setTextColor(0xFFFFFFFF); t.setTextSize(12); t.setPadding(dp(4), dp(8), dp(4), dp(8));
          if (!r[1].isEmpty()) t.setOnClickListener(v -> {
            java.util.List<String> l = myApps();
            if (l.contains(r[1])) { setPanelStatus(r[0] + " is already in the list."); return; }
            l.add(r[1]); saveApps(l);
            setPanelStatus("Added " + r[0] + " (" + r[1] + "). List now has " + myApps().size() + ".");
            refreshApps();
          });
          pickList.addView(t);
        }
      });
    }, "app-picker").start();
  }

  private void refreshApps() {
    if (appsList == null) return;
    appsList.removeAllViews();
    java.util.List<String> l = myApps();
    if (l.isEmpty()) { appsList.addView(smallText("Your list is empty. Press Add an app.")); return; }
    for (final String pkg : l) {
      LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
      TextView t = new TextView(this); t.setText(appLabel(pkg)); t.setTextColor(0xFFFFFFFF); t.setTextSize(12);
      row.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
      Button st = new Button(this); st.setText("Stop"); st.setAllCaps(false); st.setTextSize(11); styleButton(st, false); st.setOnClickListener(v -> stopApp(pkg));
      TextView del = new TextView(this); del.setText("\u2715"); del.setTextColor(0xFFFF8A8A); del.setTextSize(18); del.setGravity(Gravity.CENTER);
      del.setOnClickListener(v -> { java.util.List<String> m = myApps(); m.remove(pkg); saveApps(m); setPanelStatus("Removed " + appLabel(pkg) + " from the list (the app itself is untouched)."); refreshApps(); });
      row.addView(st, new LinearLayout.LayoutParams(dp(64), dp(40)));
      row.addView(del, new LinearLayout.LayoutParams(dp(36), dp(36)));
      appsList.addView(row);
    }
  }

  /** am force-stop on any package, system ones too, then a read back with pidof. */
  private void stopApp(final String pkg) {
    if (pkg == null || pkg.isEmpty()) { setPanelStatus("No app to stop (nothing is in front, or this is the launcher)."); return; }
    setPanelStatus("Stopping " + pkg + " ...");
    new Thread(() -> {
      String res;
      try {
        AdbManager m = Adb.get(this);
        if (!Shell.ready(m)) { res = "No shell: " + (Adb.lastError == null ? "no adb and no Shizuku" : Adb.lastError); }
        else {
          String out = Shell.run(m, "am force-stop " + pkg + "; echo \"[exit=$?]\"", 15000);
          sleep(500);
          String pid = Shell.run(m, "pidof " + pkg + "; echo \"[exit=$?]\"", 8000);
          String body = pid == null ? "" : pid.replaceAll("\\[exit=\\d+\\]", "").trim();
          res = "force-stop " + pkg + ": " + (out == null ? "no answer" : out.trim().replace('\n', ' ')) + "\nRead back: " + (body.isEmpty() ? "no process is running now" : "STILL RUNNING, pid " + body + " (Android restarted it or refused)");
        }
      } catch (Throwable e) { res = "force-stop failed: " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage()); }
      final String fin = res;
      try { Activator.log("Drawer: " + fin.replace('\n', ' ')); } catch (Throwable ignored) { Trace.swallow("stopApp.log", ignored); }
      setPanelStatus(fin);
    }, "stop-app").start();
  }

  private void addPanelButton(String label, final String what) {
    Button b = new Button(this);
    b.setText(label);
    b.setAllCaps(false);
    b.setTextSize(13);
    styleButton(b, false);
    b.setOnClickListener(v -> runAction(what));
    content.addView(b, new LinearLayout.LayoutParams(
      LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
  }

  private void styleButton(Button b, boolean accent) {
    b.setTextColor(0xFFFFFFFF);
    b.setBackground(glass(12, accent ? 0x5538BDF8 : 0x33FFFFFF, accent ? 0x3338BDF8 : 0x22FFFFFF, accent ? 0x8838BDF8 : 0x33FFFFFF));
    b.setStateListAnimator(null);
  }

  private void showPanelNoAnim() {
    try { if (ctrlBox != null && ctrlBox.getVisibility() == View.VISIBLE) refreshControls(); } catch (Throwable e) { Trace.swallow("FpsOverlayService.keys", e); }
    try { if (panel.getParent() == null) wm.addView(panel, panelLp); } catch (Throwable e) { Activator.log("Drawer could not open: " + e.getMessage()); }
  }

  private void showPanel() {
    if (panel == null) return;
    panel.setTranslationX(dp(276));
    showPanelNoAnim();
    slideIn();
  }

  private void slideIn() {
    if (panel == null) return;
    panelOpen = true;
    panelOpenedAt = System.currentTimeMillis();
    panel.animate().cancel();
    panel.animate().translationX(0).setDuration(260).setInterpolator(new OvershootInterpolator(0.8f)).start();
    if (tab != null) tab.setText("\u25B6");
  }

  private void slideOut() {
    if (panel == null || panel.getParent() == null) { panelOpen = false; return; }
    panelOpen = false;
    if (tab != null) tab.setText("\u25C0");
    panel.animate().cancel();
    panel.animate().translationX(dp(276)).setDuration(200).setInterpolator(new DecelerateInterpolator())
      .withEndAction(() -> { try { if (!panelOpen && panel.getParent() != null) wm.removeView(panel); } catch (Throwable ignored) { Trace.swallow("FpsOverlayService:369", ignored); } }).start();
  }

  private void hidePanel() { slideOut(); }

  private void hidePanelNow() {
    panelOpen = false;
    try { if (panel != null) { panel.animate().cancel(); if (panel.getParent() != null) wm.removeView(panel); } } catch (Throwable ignored) { Trace.swallow("FpsOverlayService:376", ignored); }
  }

  private void toggleCounterMode() {
    boolean both = !floatingToo(this);
    getSharedPreferences("overlay", 0).edit().putBoolean("floating", both).commit();
    try {
      if (both) { if (view != null && view.getParent() == null) wm.addView(view, lp); }
      else if (view != null && view.getParent() != null) wm.removeView(view);
    } catch (Throwable e) { setPanelStatus("Could not change the counter: " + e.getClass().getSimpleName()); return; }
    modeBtn.setText(both ? "Counter: in the panel and outside" : "Counter: in the panel only");
    setPanelStatus(both ? "The counter shows in the panel and floats on screen." : "The counter shows only inside this panel.");
  }

  private void setPanelStatus(final String s) {
    if (panelStatus == null) return;
    panelStatus.post(() -> { try { panelStatus.setText(s); } catch (Throwable ignored) { Trace.swallow("FpsOverlayService:392", ignored); } });
  }

  /**
   * The four drawer actions. Every one of them is a real action on this phone, run off the UI thread
   * because each talks to the system over the adb session, and each reports what actually happened.
   */
  private void runAction(final String what) {
    if ("stop".equals(what)) { stopSelf(); return; }
    // The cleaning buttons close the drawer and show the rocket in the middle of the screen, the way
    // he asked. The drawer is put away first so nothing of it is left behind the rocket.
    final boolean cleaning = "cache".equals(what) || "ram".equals(what) || "close".equals(what) || "opt".equals(what);
    if (cleaning) {
      hidePanel();
      Rocket.show(this, cleaningLabel(what));
    }
    setPanelStatus("Working ...");
    new Thread(() -> {
      String res;
      try {
        AdbManager m = Adb.get(this);
        if (!Shell.ready(m)) { res = "No adb connection: " + (Adb.lastError == null ? "unknown reason" : Adb.lastError); }
        else if ("cache".equals(what)) {
          long before = availMb();
          String r = Adb.run(this, GameBoost.clearCacheCmd());
          long after = availMb();
          res = "App caches trimmed (no app lost its data)." + (r == null || r.trim().isEmpty() ? "" : "\nThe phone said: " + r)
            + "\nFree RAM: " + before + " MB, then " + after + " MB";
        } else if ("ram".equals(what)) {
          long before = availMb();
          String r = Adb.run(this, GameBoost.closeBackgroundCmd());
          sleep(1200);
          long after = availMb();
          res = "Android closed the background apps it could close safely." + (r == null || r.trim().isEmpty() ? "" : "\nIt said: " + r)
            + "\nFree RAM: " + before + " MB, then " + after + " MB";
        } else if ("close".equals(what)) {
          java.util.List<String> cmds = GameBoost.stopCmds(this);
          if (cmds.isEmpty()) {
            res = "No apps chosen. Pick them in GAMING > Background apps first, or use Free RAM.";
          } else {
            StringBuilder sb = new StringBuilder();
            for (String cmd : cmds) {
              String r = Adb.run(this, cmd);
              String what2 = cmd.startsWith("am kill-all") ? "Android's own safe close" : cmd.replace("am force-stop ", "Closed ");
              sb.append(what2).append(": ")
                .append(r == null ? "no connection" : (r.trim().isEmpty() ? "done" : r.trim())).append('\n');
            }
            res = sb.toString().trim();
          }
        } else if ("proof".equals(what)) {
          res = GameBoost.fpsProof(m, GameBoost.game(this));
          try {
            for (String line : res.split("\n")) Activator.log(line);
            final String fin = res;
            ui.post(() -> { try { ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(android.content.ClipData.newPlainText("frame counter test", fin)); } catch (Throwable e) { Activator.log("Clipboard refused: " + e.getClass().getSimpleName()); } });
          } catch (Throwable e) { Trace.swallow("proof", e); }
          int idx = res.indexOf("=== RESULT ===");
          res = "Copied the full report.\n" + (idx >= 0 ? res.substring(idx) : res);
        } else if ("cpu".equals(what)) {
          res = Cpu.sample(this, m);
        } else if ("opt".equals(what)) {
          res = Cpu.optimize(this, m);
        } else if ("display".equals(what)) {
          String r = DisplayTweaks.restoreAll(m, this);
          if (!DisplayTweaks.modified(this)) { GameBoost.setDres(this, 100); }
          res = r == null || r.trim().isEmpty() ? "The screen is back to normal." : r.trim();
        } else {
          res = "Unknown action.";
        }
      } catch (Throwable e) {
        res = "Failed: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
      }
      final String fin = res;
      if (cleaning) {
        Activator.log("Cleaning (" + what + ") from the drawer: " + fin.replace('\n', ' '));
        Rocket.finish(shortLine(fin));
      }
      setPanelStatus(res);
    }, "drawer-" + what).start();
  }

  /**
   * Everything that happens before a game is entered, in the order he asked for: the screen values saved
   * for this game, then game mode, then the launch actions, then Do Not Disturb, and only then the game
   * itself. It runs here rather than in the app because changing the screen size recreates the app in
   * front, and a service is not recreated by that.
   */
  private void launchGame(final String pkg) {
    if (pkg == null || pkg.isEmpty()) { Activator.log("Launch: no game was named."); return; }
    long before = availMb();
    StringBuilder sb = new StringBuilder();
    AdbManager m = Adb.get(this);
    Activator.log("Opening " + pkg + " ...");
    if (!Shell.ready(m)) {
      sb.append("Launch steps not run: ").append(Adb.lastError);
    } else {
      int pct = GameBoost.profileDres(this, pkg), dpi = GameBoost.profileDden(this, pkg);
      sb.append("Screen: ").append(DisplayTweaks.applyProfile(m, this, pct, dpi)).append('\n');
      sb.append(GameBoost.gameMode(this) ? GameBoost.closeEverythingElse(m, this, pkg) : "Game mode: off.").append('\n');
      String launch = GameBoost.runLaunch(this, m, pkg);
      sb.append(launch.isEmpty() ? "Game launch actions: none switched on." : launch).append('\n');
      sb.append("Free RAM ").append(before).append(" -> ").append(availMb()).append(" MB");
    }
    if (GameBoost.dndAuto(this)) {
      int was = GameBoost.dndFilter(this);
      GameBoost.setDndPrior(this, was);
      String d = GameBoost.dnd(this, true);
      GameBoost.setDndByApp(this, "priority only".equals(d));
      sb.append("\nDo Not Disturb: ").append(d).append(" (the phone was on ").append(GameBoost.dndName(was))
        .append("; that is what comes back when you leave)");
    } else {
      sb.append("\nDo Not Disturb: off for launch (switch is off).");
    }
    GameBoost.setSession(this, pkg);
    GameBoost.setLaunchDone(this, pkg);
    restoredFor = null;
    final String msg = sb.toString();
    Activator.log("Before " + pkg + ": " + msg.replace('\n', ' '));
    ui.post(() -> {
      try {
        Intent li = getPackageManager().getLaunchIntentForPackage(pkg);
        if (li == null) { Activator.log("Could not open " + pkg + ": it has no screen that can be opened."); return; }
        li.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(li);
        Activator.log("Opened " + pkg + ".");
      } catch (Throwable e) {
        Activator.log("Could not open " + pkg + ": " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage()));
      }
    });
  }

  /** The game whose screen and Do Not Disturb were already put back, so it is not done again on every tick. */
  private volatile String restoredFor = null;

  /** Free memory in MB, read the same way the app's own monitor reads it. */
  private long availMb() {
    try {
      android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE);
      android.app.ActivityManager.MemoryInfo mi = new android.app.ActivityManager.MemoryInfo();
      am.getMemoryInfo(mi);
      return mi.availMem / (1024L * 1024L);
    } catch (Throwable e) { return -1; }
  }

  /**
   * The spot editor. It is a translucent layer over the game: tap where a button should be, then
   * press the key on the keyboard. The key arrives from the shell helper, not from this window, so
   * the game keeps the focus the whole time.
   */
  /**
   * The control editor, over the game. A control is placed, dragged, sized and given a key here. The
   * key presses arrive from the shell helper, not from this window, so the game keeps the focus the
   * whole time and no press is swallowed.
   */
  private java.util.List<Controls.C> ctrlData = new java.util.ArrayList<>();
  private int selIdx = -1, newType = 0, bindSlot = 0, dragIdx = -1;
  private boolean binding = false;
  private float dragOffX, dragOffY;
  private Button ctrlTypeBtn;
  private View editCanvas;
  private TextView editStrip;
  private Runnable drawChips, drawSheet;

  /** The one-line debug strip: app, config, count, what is selected, bridge and look area. */
  private void updateStrip() {
    if (editStrip == null) return;
    String pkg = GameBoost.game(this);
    String sel = (selIdx >= 0 && selIdx < ctrlData.size())
      ? Controls.SHORT[ctrlData.get(selIdx).type] + " " + Controls.keysText(ctrlData.get(selIdx))
      : "none";
    editStrip.setText((pkg == null || pkg.isEmpty() ? "no app" : Profiles.label(this, pkg))
      + "  |  config " + (Controls.activePage(this, pkg) + 1) + "/" + Controls.pageCount(this, pkg)
      + "  |  " + ctrlData.size() + (ctrlData.size() == 1 ? " control" : " controls")
      + "  |  sel: " + sel
      + "  |  bridge " + (MappingBridge.running() ? "on" : "off")
      + (pkg == null || pkg.isEmpty() ? "" : "  |  look " + GameBoost.mapLook(this, pkg).replace(",", "/")));
  }

  private void startControlsEditor(int select, int addType) {
    if (editView != null) {
      // A leftover editor is closed first, so a second press always opens a fresh one instead of
      // doing nothing at all.
      try { if (editView.getParent() != null) wm.removeView(editView); } catch (Throwable ignored) { Trace.swallow("editor.stale", ignored); }
      editView = null; editCanvas = null; editHint = null;
      Activator.log("The control editor was already open; it was closed and opened again.");
    }
    if (!android.provider.Settings.canDrawOverlays(this)) {
      setPanelStatus("The editor needs the display over other apps permission.");
      say("The editor was not opened: display over other apps is not allowed.");
      return;
    }
    final String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) {
      setPanelStatus("Choose the game in GAMING first.");
      say("The editor was not opened: no game is chosen in GAMING.");
      return;
    }
    ctrlData = Controls.load(this, pkg);
    selIdx = select >= 0 && select < ctrlData.size() ? select : -1;
    dragIdx = -1; binding = false; bindSlot = 0;
    if (addType >= 0) newType = addType;
    installKeySink();
    editView = new FrameLayout(this);
    editView.setBackgroundColor(0x66000000);

    editCanvas = new View(this) {
      @Override protected void onDraw(android.graphics.Canvas cv) { drawControls(cv); }
    };
    editCanvas.setOnTouchListener((v, e) -> {
      float x = e.getRawX(), y = e.getRawY();
      int a = e.getActionMasked();
      if (a == MotionEvent.ACTION_DOWN) {
        int badge = hitBadge(x, y);
        if (badge >= 0) {
          selIdx = badge;
          deleteSelected();
          v.invalidate();
          return true;
        }
        int hit = hitControl(x, y);
        if (hit >= 0) {
          selIdx = hit; dragIdx = hit;
          dragOffX = x - ctrlData.get(hit).cx; dragOffY = y - ctrlData.get(hit).cy;
          hint(Controls.line(ctrlData.get(hit)) + ". Drag to move, Size - / + to resize, Bind a key.");
        } else if (editLook) {
          setLookAt((int) x, (int) y);
          editLook = false;
        } else {
          selIdx = -1;
          hint("Nothing selected. Tap a control to change it, or Add to place a new one.");
        }
        v.invalidate();
        return true;
      }
      if (a == MotionEvent.ACTION_MOVE && dragIdx >= 0 && dragIdx < ctrlData.size()) {
        Controls.C c = ctrlData.get(dragIdx);
        c.cx = Math.max(0, Math.round(x - dragOffX));
        c.cy = Math.max(0, Math.round(y - dragOffY));
        v.invalidate();
        return true;
      }
      if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
        if (dragIdx >= 0 && dragIdx < ctrlData.size()) {
          Controls.C c = ctrlData.get(dragIdx);
          saveControls(Controls.SHORT[c.type] + " is at (" + c.cx + "," + c.cy + ").", false);
        }
        dragIdx = -1;
        v.invalidate();
        return true;
      }
      return false;
    });
    editView.addView(editCanvas, new FrameLayout.LayoutParams(
      FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

    editHint = new TextView(this);
    editHint.setTextColor(0xFFFFFFFF);
    editHint.setTextSize(13);
    editHint.setBackgroundColor(0xCC000000);
    editHint.setPadding(dp(12), dp(8), dp(12), dp(8));
    if (selIdx >= 0 && selIdx < ctrlData.size() && addType >= 0) {
      Controls.C sel = ctrlData.get(selIdx);
      editHint.setText(Controls.SHORT[sel.type] + " placed at (" + sel.cx + "," + sel.cy + "). Drag it where you want it, Size - / + for its size, then Bind a key.");
    } else {
      editHint.setText(Controls.WHAT[newType] + "  Pick a type, Add, drag it where you want it, then Bind a key.");
    }
    FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(
      FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
    hp.gravity = Gravity.TOP | Gravity.START;
    hp.topMargin = dp(20); hp.leftMargin = dp(12);
    editView.addView(editHint, hp);

    editStrip = new TextView(this);
    editStrip.setTextColor(0xFF9FB0C4);
    editStrip.setTextSize(10);
    editStrip.setBackgroundColor(0xCC000000);
    editStrip.setPadding(dp(8), dp(4), dp(8), dp(4));
    FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(
      FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
    sp.gravity = Gravity.TOP | Gravity.END;
    sp.topMargin = dp(20); sp.rightMargin = dp(12);
    editView.addView(editStrip, sp);

    LinearLayout bar = new LinearLayout(this);
    bar.setOrientation(LinearLayout.HORIZONTAL);
    bar.setBackgroundColor(0xCC000000);
    bar.setPadding(dp(6), dp(6), dp(6), dp(6));
    ctrlTypeBtn = new Button(this);
    ctrlTypeBtn.setAllCaps(false); ctrlTypeBtn.setTextSize(11);
    ctrlTypeBtn.setText("New: " + Controls.NAMES[newType]);
    ctrlTypeBtn.setOnClickListener(v -> {
      newType = (newType + 1) % Controls.NAMES.length;
      ctrlTypeBtn.setText("New: " + Controls.NAMES[newType]);
      hint(Controls.WHAT[newType]);
    });
    Button add = new Button(this); add.setAllCaps(false); add.setTextSize(11); add.setText("Add");
    add.setOnClickListener(v -> addControl());
    Button bind = new Button(this); bind.setAllCaps(false); bind.setTextSize(11); bind.setText("Bind a key");
    bind.setOnClickListener(v -> {
      if (selIdx < 0 || selIdx >= ctrlData.size()) { hint("Tap the control you want first, then press Bind a key."); return; }
      binding = true; bindSlot = 0;
      hint(bindHint());
    });
    Button down = new Button(this); down.setAllCaps(false); down.setTextSize(11); down.setText("Size -");
    down.setOnClickListener(v -> resize(-1));
    Button up = new Button(this); up.setAllCaps(false); up.setTextSize(11); up.setText("Size +");
    up.setOnClickListener(v -> resize(1));
    Button del = new Button(this); del.setAllCaps(false); del.setTextSize(11); del.setText("Delete");
    del.setOnClickListener(v -> deleteSelected());
    Button look = new Button(this); look.setAllCaps(false); look.setTextSize(11); look.setText("Look area");
    look.setOnClickListener(v -> { editLook = true; hint("Tap where the middle of the mouse look area should be."); });
    Button done = new Button(this); done.setAllCaps(false); done.setTextSize(11); done.setText("Done");
    done.setOnClickListener(v -> finishControlsEditor());

    // The component grid: one tile per kind of component, instead of cycling the type button.
    final LinearLayout gridBox = new LinearLayout(this);
    gridBox.setOrientation(LinearLayout.VERTICAL);
    gridBox.setBackgroundColor(0xE60E1319);
    gridBox.setPadding(dp(8), dp(8), dp(8), dp(8));
    gridBox.setVisibility(View.GONE);
    for (int row = 0; row < 2; row++) {
      LinearLayout line = new LinearLayout(this);
      line.setOrientation(LinearLayout.HORIZONTAL);
      for (int col = 0; col < 3; col++) {
        final int t = row * 3 + col;
        if (t >= Controls.NAMES.length) break;
        Button tile = new Button(this);
        tile.setAllCaps(false);
        tile.setTextSize(11);
        tile.setText(Controls.SHORT[t] + "\n" + Controls.NAMES[t].split(" ")[0]);
        tile.setBackgroundColor(0xFF1D2733);
        tile.setTextColor(0xFFFFFFFF);
        tile.setOnClickListener(v -> {
          newType = t;
          if (ctrlTypeBtn != null) ctrlTypeBtn.setText("New: " + Controls.NAMES[t]);
          addControl();
          gridBox.setVisibility(View.GONE);
        });
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, dp(56), 1f);
        tp.setMargins(dp(3), dp(3), dp(3), dp(3));
        line.addView(tile, tp);
      }
      gridBox.addView(line, new LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    // The config sheet: every control in this config, its key, and one button that captures a new one.
    final LinearLayout sheetBox = new LinearLayout(this);
    sheetBox.setOrientation(LinearLayout.VERTICAL);
    sheetBox.setBackgroundColor(0xE60E1319);
    sheetBox.setPadding(dp(8), dp(8), dp(8), dp(8));
    sheetBox.setVisibility(View.GONE);
    final LinearLayout sheetList = new LinearLayout(this);
    sheetList.setOrientation(LinearLayout.VERTICAL);
    android.widget.ScrollView sheetScroll = new android.widget.ScrollView(this);
    sheetScroll.addView(sheetList);
    sheetBox.addView(sheetScroll, new LinearLayout.LayoutParams(
      LinearLayout.LayoutParams.MATCH_PARENT, dp(210)));
    drawSheet = new Runnable() {
      @Override public void run() {
        sheetList.removeAllViews();
        if (ctrlData.isEmpty()) {
          TextView t = new TextView(FpsOverlayService.this);
          t.setText("This config has nothing in it yet. Use Grid to add a component.");
          t.setTextColor(0xFFBDC8D8); t.setTextSize(11);
          sheetList.addView(t);
          return;
        }
        for (int i = 0; i < ctrlData.size(); i++) {
          final int idx = i;
          final Controls.C cc = ctrlData.get(i);
          LinearLayout row = new LinearLayout(FpsOverlayService.this);
          row.setOrientation(LinearLayout.HORIZONTAL);
          row.setGravity(Gravity.CENTER_VERTICAL);
          TextView name = new TextView(FpsOverlayService.this);
          name.setText(Controls.SHORT[cc.type] + "  " + Controls.keysText(cc));
          name.setTextColor(0xFFFFFFFF); name.setTextSize(11);
          row.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
          Button hot = new Button(FpsOverlayService.this);
          hot.setAllCaps(false); hot.setTextSize(10); hot.setText("HotKey");
          hot.setBackgroundColor(0xFF2A3442); hot.setTextColor(0xFFFFFFFF);
          hot.setOnClickListener(v -> {
            selIdx = idx; bindSlot = 0; binding = true;
            hint("Press the key or mouse button for this " + Controls.SHORT[cc.type] + " now.");
            drawSheet.run();
            if (editCanvas != null) editCanvas.invalidate();
          });
          row.addView(hot, new LinearLayout.LayoutParams(dp(72), dp(34)));
          if (cc.type == Controls.COMBO) {
            Button second = new Button(FpsOverlayService.this);
            second.setAllCaps(false); second.setTextSize(10); second.setText(cc.p[0] > 0 ? "2nd " + cc.p[0] : "2nd");
            second.setBackgroundColor(0xFF2A3442); second.setTextColor(0xFFFFFFFF);
            second.setOnClickListener(v -> {
              selIdx = idx; bindingSecond = idx; binding = false; bindingSnap = null; bindingSens = -1;
              hint("Press the key of the control this one presses with it: the aim, or the fire.");
              drawSheet.run();
            });
            row.addView(second, new LinearLayout.LayoutParams(dp(64), dp(34)));
          }
          Button kill = new Button(FpsOverlayService.this);
          kill.setAllCaps(false); kill.setTextSize(10); kill.setText("X");
          kill.setBackgroundColor(0xFF3A2226); kill.setTextColor(0xFFFF8A8A);
          kill.setOnClickListener(v -> { selIdx = idx; deleteSelected(); drawSheet.run(); });
          row.addView(kill, new LinearLayout.LayoutParams(dp(40), dp(34)));
          sheetList.addView(row);
        }
      }
    };

    Button gridBtn = new Button(this); gridBtn.setAllCaps(false); gridBtn.setTextSize(11); gridBtn.setText("Grid");
    gridBtn.setOnClickListener(v -> {
      boolean open = gridBox.getVisibility() != View.VISIBLE;
      sheetBox.setVisibility(View.GONE);
      gridBox.setVisibility(open ? View.VISIBLE : View.GONE);
      hint(open ? "Pick a component: it lands in the middle, then drag it where you want it." : "Grid closed.");
    });
    Button keysBtn = new Button(this); keysBtn.setAllCaps(false); keysBtn.setTextSize(11); keysBtn.setText("Keys");
    keysBtn.setOnClickListener(v -> {
      boolean open = sheetBox.getVisibility() != View.VISIBLE;
      gridBox.setVisibility(View.GONE);
      sheetBox.setVisibility(open ? View.VISIBLE : View.GONE);
      if (open) { drawSheet.run(); hint("Every control in this config. HotKey captures the next key for it; X removes it."); }
      else hint("Keys closed.");
    });
    bar.addView(ctrlTypeBtn); bar.addView(add); bar.addView(gridBtn); bar.addView(keysBtn);
    bar.addView(bind); bar.addView(down);
    bar.addView(up); bar.addView(del); bar.addView(look); bar.addView(done);
    // One-thumb targets in the editor bar: 44 dp minimum, 4 dp apart, 12 sp so the label reads at
    // tablet distance. The bar sits in a horizontal scroll view, so a narrow screen never clips one.
    for (int i = 0; i < bar.getChildCount(); i++) {
      android.view.View ch = bar.getChildAt(i);
      ch.setMinimumWidth(dp(44)); ch.setMinimumHeight(dp(44));
      if (ch instanceof Button) ((Button) ch).setTextSize(12);
      android.view.ViewGroup.LayoutParams chp = ch.getLayoutParams();
      if (chp instanceof LinearLayout.LayoutParams) {
        LinearLayout.LayoutParams llp = (LinearLayout.LayoutParams) chp;
        llp.leftMargin = dp(4); llp.rightMargin = dp(4);
        ch.setLayoutParams(llp);
      }
    }
    android.widget.HorizontalScrollView barScroll = new android.widget.HorizontalScrollView(this);
    barScroll.setHorizontalScrollBarEnabled(false);
    barScroll.addView(bar);
    FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(
      FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
    bp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
    bp.bottomMargin = dp(18);
    editView.addView(barScroll, bp);

    // Config chips: one chip per saved config page, plus a + to add another. Tapping a chip shows and
    // edits that page; the page that is open is the one the game gets.
    final LinearLayout chips = new LinearLayout(this);
    chips.setOrientation(LinearLayout.HORIZONTAL);
    chips.setBackgroundColor(0xCC000000);
    chips.setPadding(dp(6), dp(4), dp(6), dp(4));
    android.widget.HorizontalScrollView chipScroll = new android.widget.HorizontalScrollView(this);
    chipScroll.setHorizontalScrollBarEnabled(false);
    chipScroll.addView(chips);
    FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(
      FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
    cp.gravity = Gravity.BOTTOM | Gravity.START;
    cp.bottomMargin = dp(66); cp.leftMargin = dp(8);
    editView.addView(chipScroll, cp);

    FrameLayout.LayoutParams gp = new FrameLayout.LayoutParams(
      FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
    gp.gravity = Gravity.BOTTOM | Gravity.START;
    gp.bottomMargin = dp(112); gp.leftMargin = dp(8);
    editView.addView(gridBox, gp);
    FrameLayout.LayoutParams shp = new FrameLayout.LayoutParams(dp(300), FrameLayout.LayoutParams.WRAP_CONTENT);
    shp.gravity = Gravity.BOTTOM | Gravity.START;
    shp.bottomMargin = dp(112); shp.leftMargin = dp(8);
    editView.addView(sheetBox, shp);

    drawChips = new Runnable() {
      @Override public void run() {
        chips.removeAllViews();
        final String pk = GameBoost.game(FpsOverlayService.this);
        int pages = Controls.pageCount(FpsOverlayService.this, pk);
        final int active = Controls.activePage(FpsOverlayService.this, pk);
        for (int i = 0; i < pages; i++) {
          final int page = i;
          Button chip = new Button(FpsOverlayService.this);
          chip.setAllCaps(false);
          chip.setTextSize(11);
          chip.setText("Config " + (i + 1));
          chip.setTextColor(page == active ? 0xFF101418 : 0xFFFFFFFF);
          chip.setBackgroundColor(page == active ? 0xFFFACC15 : 0xFF2A3442);
          chip.setOnClickListener(v -> {
            String p2 = GameBoost.game(FpsOverlayService.this);
            if (p2 == null || p2.isEmpty()) { hint("Choose the app first."); return; }
            Controls.save(FpsOverlayService.this, p2, page, ctrlData);
            Controls.setActivePage(FpsOverlayService.this, p2, page);
            ctrlData = Controls.load(FpsOverlayService.this, p2, page);
            selIdx = -1;
            if (MappingBridge.running()) MappingBridge.push(FpsOverlayService.this, p2);
            hint("Config " + (page + 1) + ": " + ctrlData.size() + " control(s). This is the page the game gets.");
            drawChips.run();
            if (editCanvas != null) editCanvas.invalidate();
          });
          chips.addView(chip, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, dp(38)));
        }
        Button plus = new Button(FpsOverlayService.this);
        plus.setAllCaps(false); plus.setTextSize(12); plus.setText("+");
        plus.setBackgroundColor(0xFF2A3442); plus.setTextColor(0xFFFFFFFF);
        plus.setOnClickListener(v -> {
          String p2 = GameBoost.game(FpsOverlayService.this);
          if (p2 == null || p2.isEmpty()) { hint("Choose the app first."); return; }
          int now = Controls.pageCount(FpsOverlayService.this, p2);
          if (now >= Controls.MAX_PAGES) { hint("Six configs is the most one game can hold. Delete one first."); return; }
          Controls.save(FpsOverlayService.this, p2, Controls.activePage(FpsOverlayService.this, p2), ctrlData);
          Controls.setActivePage(FpsOverlayService.this, p2, now);
          ctrlData = new java.util.ArrayList<>();
          Controls.save(FpsOverlayService.this, p2, now, ctrlData);
          selIdx = -1;
          hint("Config " + (now + 1) + " is empty. Place what this config should send.");
          drawChips.run();
          if (editCanvas != null) editCanvas.invalidate();
        });
        chips.addView(plus, new LinearLayout.LayoutParams(dp(44), dp(38)));
      }
    };
    drawChips.run();

    int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      : WindowManager.LayoutParams.TYPE_PHONE;
    WindowManager.LayoutParams ep = new WindowManager.LayoutParams(
      WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, type,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT);
    try { wm.addView(editView, ep); }
    catch (Throwable e) {
      say("The editor could not open: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage()));
      editView = null; editCanvas = null; editHint = null;
      setPanelStatus("The editor could not open over the game: " + e.getClass().getSimpleName());
      return;
    }
    Activator.log("The control editor opened over " + pkg + " with " + ctrlData.size() + " control(s), "
      + Controls.SHORT[newType] + " as the type for the next one.");
    try { Toast.makeText(this, "Editor open: " + ctrlData.size() + " control(s) for " + Profiles.label(this, pkg), Toast.LENGTH_SHORT).show(); } catch (Throwable e) { Trace.swallow("editor.toast", e); }
    updateStrip();
    editCanvas.invalidate();
  }

  /** Says it on the screen too, not only in the log: a service can raise a toast without any permission. */
  private void say(final String s) {
    Activator.log(s);
    try { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); } catch (Throwable e) { Trace.swallow("service.toast", e); }
  }

  private void hint(final String s) {
    if (editHint != null) editHint.setText(s);
    updateStrip();
    setPanelStatus(s);
  }

  /** Nearest control to the touch, so a small button is easy to grab. */
  private int hitControl(float x, float y) {
    int best = -1;
    double bestD = Double.MAX_VALUE;
    for (int i = 0; i < ctrlData.size(); i++) {
      Controls.C c = ctrlData.get(i);
      double d = Math.hypot(x - c.cx, y - c.cy);
      double reach = Math.max(c.r, dp(34));
      if (d <= reach && d < bestD) { bestD = d; best = i; }
    }
    return best;
  }

  /** One keycap: a rounded cap with a bevel, the key's name on it and a small X to take it away. */
  private void drawKeycap(android.graphics.Canvas cv, android.graphics.Paint fill,
                          android.graphics.Paint edge, android.graphics.Paint txt,
                          Controls.C c, boolean sel) {
    int r = Math.max(dp(26), c.r);
    float rad = dp(12);
    android.graphics.RectF box = new android.graphics.RectF(c.cx - r, c.cy - r, c.cx + r, c.cy + r);
    fill.setStyle(android.graphics.Paint.Style.FILL);
    android.graphics.RectF low = new android.graphics.RectF(box);
    low.offset(0, dp(4));
    fill.setColor(0xFF05080C);
    cv.drawRoundRect(low, rad, rad, fill);
    fill.setColor(sel ? 0xFF33421B : 0xFF1D2733);
    cv.drawRoundRect(box, rad, rad, fill);
    edge.setStyle(android.graphics.Paint.Style.STROKE);
    edge.setStrokeWidth(dp(sel ? 3 : 2));
    edge.setColor(sel ? 0xFFFACC15 : 0xFF39D98A);
    cv.drawRoundRect(box, rad, rad, edge);

    String key = c.isPad() ? Controls.keysText(c) : (c.keys[0] == 0 ? "no key" : Keys.label(c.keys[0]));
    txt.setColor(0xFFFFFFFF);
    txt.setTextSize(Math.max(dp(11), Math.min(dp(17), r / 2.1f)));
    float kw = txt.measureText(key);
    cv.drawText(key, c.cx - kw / 2, c.cy + txt.getTextSize() / 3, txt);
    txt.setColor(0xFF9FB0C4);
    txt.setTextSize(dp(9));
    String ty = Controls.SHORT[c.type];
    float tw = txt.measureText(ty);
    cv.drawText(ty, c.cx - tw / 2, c.cy + r - dp(7), txt);

    // The X badge, the same one GG Mouse Pro puts on a keycap to remove it.
    float bx = c.cx + r - dp(4), by = c.cy - r + dp(4);
    fill.setColor(0xE6E5484D);
    cv.drawCircle(bx, by, dp(12), fill);
    edge.setColor(0xFFFFFFFF);
    edge.setStrokeWidth(dp(2));
    cv.drawLine(bx - dp(4), by - dp(4), bx + dp(4), by + dp(4), edge);
    cv.drawLine(bx + dp(4), by - dp(4), bx - dp(4), by + dp(4), edge);
  }

  /** The X badge of the keycap under a touch, or -1. */
  private int hitBadge(float x, float y) {
    for (int i = 0; i < ctrlData.size(); i++) {
      Controls.C c = ctrlData.get(i);
      int r = Math.max(dp(26), c.r);
      float bx = c.cx + r - dp(4), by = c.cy - r + dp(4);
      if (Math.hypot(x - bx, y - by) <= dp(16)) return i;
    }
    return -1;
  }

  private void drawControls(android.graphics.Canvas cv) {
    android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    android.graphics.Paint txt = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    txt.setColor(0xFFFFFFFF); txt.setTextSize(dp(13));
    txt.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
    txt.setShadowLayer(4, 0, 1, 0xFF000000);
    String pkg = GameBoost.game(this);
    if (pkg != null && !pkg.isEmpty()) {
      String[] lf = GameBoost.mapLook(this, pkg).split(",");
      try {
        int lx = Integer.parseInt(lf[0].trim()), ly = Integer.parseInt(lf[1].trim()), lr = Integer.parseInt(lf[2].trim());
        p.setStyle(android.graphics.Paint.Style.STROKE); p.setStrokeWidth(dp(2)); p.setColor(0x5538BDF8);
        cv.drawCircle(lx, ly, lr, p);
        txt.setColor(0xAA38BDF8);
        cv.drawText("look area", lx - dp(32), ly - lr - dp(6), txt);
        txt.setColor(0xFFFFFFFF);
      } catch (Throwable e) { Trace.swallow("editor.look", e); }
    }
    if (ctrlData.isEmpty()) {
      txt.setColor(0xFFFFFFFF);
      cv.drawText("No control yet. Press Add at the bottom to place one.", dp(24), dp(80), txt);
    }
    // The swipe and drag guides go under the caps, so a cap is never hidden by its own line.
    for (int i = 0; i < ctrlData.size(); i++) {
      Controls.C c = ctrlData.get(i);
      if (c.type == Controls.SWIPE || c.type == Controls.DRAG) {
        p.setStyle(android.graphics.Paint.Style.STROKE); p.setStrokeWidth(dp(2)); p.setColor(0xFF38BDF8);
        cv.drawLine(c.cx, c.cy, c.p[0], c.p[1], p);
        cv.drawCircle(c.p[0], c.p[1], dp(7), p);
      }
      if (c.isRecoil()) {
        int d = Math.min(c.r, Math.max(10, c.p[0]));
        int dir = Math.max(0, Math.min(2, c.p[3]));
        p.setStyle(android.graphics.Paint.Style.STROKE); p.setStrokeWidth(dp(2)); p.setColor(0xFFFF6B6B);
        if (dir != 1) { cv.drawLine(c.cx, c.cy, c.cx, c.cy + d, p); cv.drawCircle(c.cx, c.cy + d, dp(7), p); }
        if (dir != 0) { cv.drawLine(c.cx, c.cy, c.cx, c.cy - d, p); cv.drawCircle(c.cx, c.cy - d, dp(7), p); }
      }
    }
    android.graphics.Paint fill = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    android.graphics.Paint edge = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    for (int i = 0; i < ctrlData.size(); i++) {
      drawKeycap(cv, fill, edge, txt, ctrlData.get(i), i == selIdx);
    }
  }

  private void addControl() {
    int w = getResources().getDisplayMetrics().widthPixels;
    int h = getResources().getDisplayMetrics().heightPixels;
    Controls.C c = Controls.fresh(newType, w, h);
    if (c.isRecoil()) {
      c.p[0] = Math.min(c.r, GameBoost.recoilDist(this));
      c.p[1] = GameBoost.recoilStrength(this);
      c.p[2] = GameBoost.recoilRepeat(this) ? 1 : 0;
    }
    ctrlData.add(c);
    selIdx = ctrlData.size() - 1;
    saveControls(Controls.NAMES[newType] + " placed in the middle. Drag it where you want it, then press Bind a key.", true);
  }

  private void resize(int dir) {
    if (selIdx < 0 || selIdx >= ctrlData.size()) { hint("Tap a control first, then Size - or Size +."); return; }
    Controls.C c = ctrlData.get(selIdx);
    c.r = Math.max(dp(24), Math.min(dp(300), c.r + dir * dp(10)));
    if (c.isRecoil()) c.p[0] = Math.min(c.r, Math.max(10, c.p[0]));
    saveControls(Controls.SHORT[c.type] + " is " + c.r + " px across.", true);
  }

  private void deleteSelected() {
    if (selIdx < 0 || selIdx >= ctrlData.size()) { hint("Tap the control you want to delete first."); return; }
    String gone = Controls.SHORT[ctrlData.get(selIdx).type];
    ctrlData.remove(selIdx);
    selIdx = -1;
    saveControls("Deleted the " + gone + ". " + ctrlData.size() + " left for this game.", true);
  }

  private String bindHint() {
    Controls.C c = ctrlData.get(selIdx);
    if (c.isPad()) {
      String[] d = {"up", "down", "left", "right"};
      return "Press the key for " + d[Math.min(3, bindSlot)] + " (the pad takes four keys).";
    }
    return "Press the key or mouse button for this " + Controls.SHORT[c.type] + ".";
  }

  private void onEditKey(int code) {
    if (bindingSecond >= 0 && bindingSecond < ctrlData.size()) {
      Controls.C c = ctrlData.get(bindingSecond);
      c.p[0] = code;
      bindingSecond = -1;
      saveControls("Aim and fire: this spot now presses key " + code + " with it.", true);
      if (drawSheet != null) drawSheet.run();
      return;
    }
    if (bindingSens >= 0) {
      final String pkg = GameBoost.game(this);
      java.util.List<Sens.P> list = Sens.load(this, pkg);
      if (bindingSens < list.size()) list.get(bindingSens).key = code;
      Sens.save(this, pkg, list);
      bindingSens = -1;
      refreshSens();
      sensSay("That profile now answers to key " + code + ".");
      return;
    }
    String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) return;
    if (binding && selIdx >= 0 && selIdx < ctrlData.size()) {
      Controls.C c = ctrlData.get(selIdx);
      c.keys[Math.min(3, bindSlot)] = code;
      bindSlot++;
      boolean done = bindSlot >= c.keyCount();
      if (done) binding = false;
      saveControls("Saved and applied: " + Controls.line(c) + (done ? "" : ". " + bindHint()), true);
      if (done && drawSheet != null) drawSheet.run();
      return;
    }
    if (selIdx >= 0 && selIdx < ctrlData.size()) {
      binding = true; bindSlot = 0;
      hint("Press the key or mouse button for this " + Controls.SHORT[ctrlData.get(selIdx).type] + ".");
    }
  }

  private void setLookAt(int x, int y) {
    String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) return;
    String look = GameBoost.mapLook(this, pkg);
    String[] f = look.split(",");
    int r = 300;
    float sens = 1.2f;
    try { r = Integer.parseInt(f[2].trim()); sens = Float.parseFloat(f[3].trim()); } catch (Throwable e) { Trace.swallow("editor.setLook", e); }
    GameBoost.setMapLook(this, pkg, x, y, r, sens);
    if (MappingBridge.running()) MappingBridge.send("LOOK " + GameBoost.mapLook(this, pkg));
    hint("Look area set at " + x + "," + y + ".");
    if (editCanvas != null) editCanvas.invalidate();
  }

  private void saveControls(String note, boolean redraw) {
    String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) return;
    Controls.save(this, pkg, ctrlData);
    if (MappingBridge.running()) MappingBridge.send("CTRL " + Controls.serialize(ctrlData));
    hint(note);
    if (redraw && editCanvas != null) editCanvas.invalidate();
    refreshControls();
  }

  private void finishControlsEditor() {
    installKeySink();
    try { if (editView != null) wm.removeView(editView); } catch (Throwable ignored) { Trace.swallow("editor.finish", ignored); }
    editView = null;
    editCanvas = null;
    editHint = null;
    dragIdx = -1;
    binding = false;
    String pkg = GameBoost.game(this);
    if (pkg != null && !pkg.isEmpty()) {
      MappingBridge.push(this, pkg);
      MappingBridge.mode(false);
      Activator.log("Controls for " + pkg + " saved: " + Controls.load(this, pkg).size() + " control(s).");
    }
    refreshControls();
    if (!RUNNING) { stopSelf(); return; }
    setText("FPS  0");
  }
  private String lastLoggedNote = "";
  private String lastLaunched = null;
  private void setText(final String s) {
    if (view == null && fpsVal == null) return;
    String first = s, note = "";
    int nl = s.indexOf('\n');
    if (nl >= 0) { first = s.substring(0, nl); note = s.substring(nl + 1).replace('\n', ' '); }
    final boolean has = first.replace("FPS", "").trim().matches("[0-9]+");
    final String val = has ? first.replace("FPS", "").trim() : "0";
    final String nt = "";
    if (!has && !note.isEmpty() && !note.equals(lastLoggedNote)) { lastLoggedNote = note; try { Activator.log("FPS: no reading - " + note); } catch (Throwable ignored) { Trace.swallow("fps.log", ignored); } }
    final int col = has ? fpsColor(Integer.parseInt(val)) : 0xFF8A94A6;
    lastFpsColor = col;
    Runnable r = () -> {
      try {
        if (view != null) {
          String top = val + "  FPS";
          String all = nt.isEmpty() ? top : top + "\n" + nt;
          SpannableString sp = new SpannableString(all);
          sp.setSpan(new AbsoluteSizeSpan(26, true), 0, val.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
          sp.setSpan(new StyleSpan(Typeface.BOLD), 0, val.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
          sp.setSpan(new ForegroundColorSpan(col), 0, val.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
          sp.setSpan(new ForegroundColorSpan(0xFF8FA3BF), val.length(), top.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
          if (!nt.isEmpty()) sp.setSpan(new ForegroundColorSpan(0xFFBDC8D8), top.length(), all.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
          view.setText(sp);
        }
        if (fpsVal != null) { fpsVal.setText(val); fpsVal.setTextColor(col); }
      } catch (Throwable ignored) { Trace.swallow("FpsOverlayService:690", ignored); }
    };
    android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
    h.post(r);
  }

  private volatile String frontPkg = null;
  private String launcherPkg = null;

  private boolean ignorableFront(String p) {
    if (p.equals(getPackageName()) || p.equals("com.android.systemui")) return true;
    try {
      if (launcherPkg == null) {
        Intent h = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        android.content.pm.ResolveInfo ri = getPackageManager().resolveActivity(h, 0);
        launcherPkg = ri == null || ri.activityInfo == null ? "" : ri.activityInfo.packageName;
      }
    } catch (Throwable e) { launcherPkg = ""; }
    return p.equals(launcherPkg);
  }

  private void loop() {
    String pkg = GameBoost.game(this);
    String lastInput = null;
    int away = 0, tick = 0;
    while (running) {
      try {
        if (!Adb.connected()) setText("FPS  --\nconnecting adb ...");
        AdbManager a = Adb.get(this);
        if (a == null) {
          setText("FPS  --\nno adb: " + shortReason(Adb.lastError));
          sleep(5000);
          continue;
        }
        pkg = GameBoost.game(this);
        // The reading follows what is actually on screen: the app in front, unless that is the launcher,
        // the system UI or this app. Only then does it fall back to the game chosen in GAMING.
        String target = (frontPkg != null && !frontPkg.isEmpty() && !ignorableFront(frontPkg)) ? frontPkg : pkg;
        if (target == null || target.isEmpty()) {
          setText("FPS  --\nopen a game (nothing is in front)");
        } else {
          GameBoost.Fps r = GameBoost.fpsNow(a, target);
          if (r.ok()) setText("FPS  " + Math.round(r.fps) + "\n" + shortName(target) + " - " + (r.source == null ? "SurfaceFlinger" : r.source));
          else setText("FPS  --\n" + shortName(target) + ": " + shortReason(r.note));
        }

        // Every ~6 seconds: which app is in front, so that app's mouse settings can be applied. The
        // screen settings are never put back from here any more: leaving a game used to undo them,
        // which is exactly what made the graphics settings look like they switch off by themselves.
        if (tick % 4 == 0) {
          String top = null;
          top = GameBoost.resumedPackage(Activator.sh(a, "dumpsys activity activities").trim());
          frontPkg = top;
          if (top != null && !top.isEmpty() && !ignorableFront(top)) GameBoost.setLastFront(this, top);
          if (pkg != null && !pkg.isEmpty()) {
            if (top != null && !top.equals(pkg)) away++; else away = 0;
          }
          String front = top == null ? pkg : top;
          if (front != null && !front.isEmpty() && !front.equals(lastInput)) {
            lastInput = front;
            // A game he set up gets its whole set the moment it comes to the front, with no tap.
            // The editor is left alone: it is changing those values right now.
            String sw = editView == null ? Profiles.auto(this, front, lastSwitched) : null;
            if (sw != null) {
              lastSwitched = front;
              for (String ln : sw.split("\n")) Activator.log("Switch by itself: " + ln);
            } else {
              // A game he never set up can be filled by the rules, once, when he switched that on.
              String adv = editView == null ? Advisor.auto(this, front) : null;
              if (adv != null) for (String ln : adv.split("\n")) Activator.log("Rules set up " + front + ": " + ln);
              String r = GameBoost.applyInput(this, front);
              if (r != null && !r.startsWith("no mouse settings")) Activator.log("Mouse settings for " + front + ": " + r);
            }
            // The bridge only sends touches while the game itself is in front. Everywhere else it
            // stays out of the way, so a key press never lands as a tap in another app.
            if (front.equals(pkg)) GameBoost.addPlaytime(this, pkg, 6);
            if (front.equals(pkg) && !front.equals(lastLaunched)) {
              lastLaunched = front;
              // Opening a game from GAMING already ran these before the game was entered, so they are
              // not run a second time here. When a game is opened from anywhere else, this is the
              // first moment the app can see it, and the actions run now, each one logged.
              if (GameBoost.launchDoneRecently(this, front)) {
                Activator.log("Game launch actions: already run on the way into " + front + ".");
              } else {
                String lr = GameBoost.runLaunch(this, a, front);
                if (!lr.isEmpty()) for (String ln : lr.split("\n")) Activator.log(ln);
                else Activator.log("Game launch actions: none switched on for " + front + ".");
              }
            } else if (!front.equals(pkg)) lastLaunched = null;
            // Leaving the game puts the screen back to the phone's own values and turns Do Not Disturb
            // off if this app turned it on. Both read back and both logged, once per game.
            if (pkg != null && !pkg.isEmpty() && !pkg.equals(front) && !pkg.equals(restoredFor)) {
              boolean did = false;
              if (DisplayTweaks.modified(this)) {
                String rr = DisplayTweaks.restoreResolution(a, this);
                if (!DisplayTweaks.modified(this)) GameBoost.setDres(this, 100);
                Activator.log("Screen after leaving " + pkg + ": " + rr.replace('\n', ' '));
                did = true;
              }
              if (GameBoost.dndByApp(this)) {
                String d = GameBoost.dndRestore(this);
                GameBoost.setDndByApp(this, false);
                Activator.log("Do Not Disturb after leaving " + pkg + ": " + d);
                did = true;
              }
              if (did) restoredFor = pkg;
            }
            if (pkg != null && pkg.equals(front)) restoredFor = null;
            if (MappingBridge.running()) {
              if (front.equals(pkg)) {
                MappingBridge.push(this, pkg);
                MappingBridge.mode(false);
              } else {
                MappingBridge.mode(true);
              }
              // A circle is saved against the app it was placed on, so every time that app comes to
              // the front its circles and controls are sent to the bridge again, with no tap.
              if (!front.equals(pkg) && !Controls.load(this, front).isEmpty()) {
                MappingBridge.push(this, front);
                Activator.log("Controls for " + front + " (" + Profiles.label(this, front) + ") sent again: "
                  + Controls.load(this, front).size() + " control(s), because that app is in front.");
              }
            }
          }
        }
        try { syncRecoilTouch(); } catch (Throwable e) { Trace.swallow("recoilTouch.sync", e); }
        try { syncSnaps(); } catch (Throwable e) { Trace.swallow("snaps.sync", e); }
        tick++;
      } catch (Throwable e) {
        setText("FPS  --\n" + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage()));
      }
      sleep(1500);
    }
  }

  /** Keeps a failure note short enough for a small overlay box. */
  static String shortReason(String note) {
    if (note == null || note.trim().isEmpty()) return "no frame timing data";
    String t = note.trim().replace('\n', ' ');
    return t.length() > 70 ? t.substring(0, 67) + "..." : t;
  }

  private String shortName(String pkg) {
    try { return getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0)).toString(); }
    catch (Throwable e) { return pkg; }
  }



  private void sleep(long ms) {
    try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); running = false; }
  }

  @Override public void onDestroy() {
    running = false;
    RUNNING = false;
    hidePanelNow();
    finishControlsEditor();
    try { if (wm != null && view != null && view.getParent() != null) wm.removeView(view); } catch (Throwable e) { Trace.swallow("FpsOverlayService:796", e); }
    try { if (wm != null && tab != null) wm.removeView(tab); } catch (Throwable e) { Trace.swallow("FpsOverlayService:797", e); }
    view = null;
    tab = null;
    // The per-game mouse settings go back to what the phone had. The screen settings are left alone:
    // stopping the drawer is not a reason to undo them, and Restore display is one tap away.
    try { GameBoost.restoreInput(this); } catch (Throwable ignored) { Trace.swallow("FpsOverlayService:802", ignored); }
    super.onDestroy();
  }
}
