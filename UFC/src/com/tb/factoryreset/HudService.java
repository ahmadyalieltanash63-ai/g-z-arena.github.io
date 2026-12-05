package com.tb.factoryreset;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.os.BatteryManager;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * The in-game plugin layer: crosshair, guide lines, a tap counter and a small panel with the frame
 * rate, the battery temperature and free memory, plus screenshot and screen recording.
 *
 * Everything here is drawn by this app and nothing is injected into the game. The numbers are read
 * from the phone: the frame rate from SurfaceFlinger over this app's adb session (the same reading
 * the FPS overlay uses), the temperature from the battery, free memory from the system.
 */
public class HudService extends Service {
  static final String CHANNEL = "game_hud";
  static final int NOTIF = 4102;
  static final String ACTION_START = "com.tb.factoryreset.HUD_START";
  static final String ACTION_STOP = "com.tb.factoryreset.HUD_STOP";
  static volatile boolean RUNNING = false;
  static volatile boolean RECORDING = false;

  static final int[] COLORS = {0xFF00E676, 0xFFFF1744, 0xFF2979FF, 0xFFFFFFFF, 0xFFFFD600};
  static final String[] COLOR_NAMES = {"green", "red", "blue", "white", "yellow"};
  static final String[] STYLE_NAMES = {"dot", "cross", "circle", "T", "chevron"};

  private WindowManager wm;
  private View crossView, guidesView, counterView, panelView;
  private WindowManager.LayoutParams crossLp, guidesLp, counterLp, panelLp;
  private TextView counterText, panelText;
  private Thread worker;

  // ------------------------------------------------------------------ settings

  static SharedPreferences p(Context c) { return c.getSharedPreferences("hud", 0); }

  static boolean crossFollow(Context c) { return p(c).getBoolean("cross_follow", true); }
  static boolean crossOn(Context c) { return p(c).getBoolean("cross_on", false); }
  static void setCrossOn(Context c, boolean v) { p(c).edit().putBoolean("cross_on", v).commit(); }
  static int crossStyle(Context c) { return p(c).getInt("cross_style", 1); }
  static int crossColor(Context c) { return p(c).getInt("cross_color", 0); }
  static int crossSize(Context c) { return p(c).getInt("cross_size", 14); }
  static void setCrossStyle(Context c, int v) { p(c).edit().putInt("cross_style", Math.max(0, v % STYLE_NAMES.length)).commit(); reapply(); }
  static void setCrossColor(Context c, int v) { p(c).edit().putInt("cross_color", Math.max(0, v % COLORS.length)).commit(); reapply(); }
  static void setCrossSize(Context c, int v) { p(c).edit().putInt("cross_size", Math.max(4, Math.min(60, v))).commit(); reapply(); }

  /** The live service, so a settings change is drawn at once instead of at the next restart. */
  private static volatile HudService LIVE;

  /** Redraws the plugins from their settings when one of them was changed. */
  static void reapply() {
    final HudService s = LIVE;
    if (s == null) return;
    new android.os.Handler(android.os.Looper.getMainLooper()).post(s::refresh);
  }
  static boolean guidesOn(Context c) { return p(c).getBoolean("guides_on", false); }
  static void setGuidesOn(Context c, boolean v) { p(c).edit().putBoolean("guides_on", v).commit(); }

  static boolean counterOn(Context c) { return p(c).getBoolean("counter_on", false); }
  static void setCounterOn(Context c, boolean v) { p(c).edit().putBoolean("counter_on", v).commit(); }
  static boolean panelOn(Context c) { return p(c).getBoolean("panel_on", false); }
  static int counterValue(Context c) {
    return p(c).getInt("count:" + GameBoost.game(c), 0);
  }
  static void addCounter(Context c, int by) {
    p(c).edit().putInt("count:" + GameBoost.game(c), Math.max(0, counterValue(c) + by)).commit();
  }

  static int posX(Context c, String key, int def) { return p(c).getInt(key + "_x", def); }
  static int posY(Context c, String key, int def) { return p(c).getInt(key + "_y", def); }
  static void setPos(Context c, String key, int x, int y) { p(c).edit().putInt(key + "_x", x).putInt(key + "_y", y).commit(); }

  // ------------------------------------------------------------------ capture

  /** Saves a screenshot with the shell user, so it works with the game in front. */
  static String screenshot(Context c) {
    AdbManager m = Adb.get(c);
    if (!Shell.ready(m)) return "No adb connection: " + Adb.lastError;
    String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
    String path = "/sdcard/Pictures/Screenshots/TAB_" + ts + ".png";
    String r = Shell.run(m, "mkdir -p /sdcard/Pictures/Screenshots; screencap -p " + path + "; ls -l " + path);
    if (r == null || r.contains("No such file") || r.trim().isEmpty()) return "The screenshot did not save.";
    return "Saved: " + path;
  }

  // ---- screen recording: one budget, 480p by default, 100 MB per hour ----

  /** 230 kbit/s is about 100 MB an hour; the higher step is about 400 MB an hour. */
  static final int[] REC_BPS = {230000, 960000};
  static final String[] REC_NAMES = {"100 MB per hour (480p, 230 kbit/s)", "400 MB per hour (480p, 960 kbit/s)"};
  static final int REC_SIZE_W = 854, REC_SIZE_H = 480;
  static final long REC_CAP_MB = 100;

  static int recStep(Context c) { return Math.max(0, Math.min(REC_BPS.length - 1, p(c).getInt("rec_step", 0))); }
  static void setRecStep(Context c, int v) { p(c).edit().putInt("rec_step", Math.max(0, Math.min(REC_BPS.length - 1, v))).commit(); }

  /** What the setting costs, in the phone's own numbers, so the choice is not a guess. */
  static String recLine(Context c) {
    int bps = REC_BPS[recStep(c)];
    double mbPerMin = bps * 60.0 / 8.0 / 1024.0 / 1024.0;
    return REC_SIZE_W + "x" + REC_SIZE_H + " at " + (bps / 1000) + " kbit/s: about "
      + String.format(Locale.US, "%.1f", mbPerMin) + " MB per minute, about "
      + Math.round(mbPerMin * 60) + " MB per hour. It stops by itself at " + REC_CAP_MB + " MB.";
  }

  /** Records the screen with the system's own screenrecord, as the shell user, inside the budget. */
  static String startRecording(Context c) {
    if (RECORDING) return "Already recording.";
    final AdbManager m = Adb.get(c);
    if (!Shell.ready(m)) return "No adb connection: " + Adb.lastError;
    final Context app = c.getApplicationContext();
    final int bps = REC_BPS[recStep(app)];
    RECORDING = true;
    REC_LAST = "Recording started. " + recLine(app);
    new Thread(() -> {
      String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
      Shell.run(m, "mkdir -p /sdcard/Movies; pkill -INT screenrecord 2>/dev/null; true");
      int part = 1;
      while (RECORDING) {
        String path = "/sdcard/Movies/TAB_" + ts + "_" + part + ".mp4";
        // One segment at a time: screenrecord caps a single run at three minutes, so a long recording
        // is several files in the same folder, each within the same bitrate budget.
        String r = Shell.run(m, "screenrecord --bit-rate " + bps + " --size " + REC_SIZE_W + "x" + REC_SIZE_H
          + " --time-limit 180 " + path + " 2>&1", 200000);
        REC_LAST = "Segment " + part + " finished: " + path + (r == null || r.trim().isEmpty() ? "" : " (" + r.trim().replace('\n', ' ') + ")");
        long mb = totalMb(m);
        if (mb >= REC_CAP_MB) {
          RECORDING = false;
          REC_LAST = "Recording stopped at " + mb + " MB, the " + REC_CAP_MB + " MB budget. The files are in Movies.";
          break;
        }
        part++;
        if (!RECORDING) break;
      }
    }, "screen-record").start();
    return REC_LAST;
  }

  static volatile String REC_LAST = "";

  /** How much this app's recordings take, in whole megabytes, read from the phone. */
  static long totalMb(AdbManager m) {
    try {
      String r = Shell.run(m, "du -sm /sdcard/Movies 2>/dev/null | cut -f1").trim();
      return r.isEmpty() ? 0 : Long.parseLong(r);
    } catch (Throwable e) { Trace.swallow("rec.mb", e); return 0; }
  }

  static String stopRecording(Context c) {
    RECORDING = false;
    AdbManager m = Adb.get(c);
    if (!Shell.ready(m)) return "No adb connection: " + Adb.lastError;
    Shell.run(m, "pkill -INT screenrecord; true");
    REC_LAST = "Recording stopped. The files are in Movies.";
    return REC_LAST;
  }

  // ------------------------------------------------------------------ lifecycle

  @Override public void onCreate() {
    super.onCreate();
    LIVE = this;
    wm = (WindowManager) getSystemService(WINDOW_SERVICE);
    RUNNING = true;
    startInForeground();
    refresh();
    worker = new Thread(this::loop, "hud");
    worker.setDaemon(true);
    worker.start();
  }

  @Override public int onStartCommand(Intent intent, int flags, int startId) {
    if (intent != null && ACTION_STOP.equals(intent.getAction())) { stopSelf(); return START_NOT_STICKY; }
    refresh();
    return START_STICKY;
  }

  @Override public void onDestroy() {
    RUNNING = false;
    for (View v : new View[]{crossView, guidesView, counterView, panelView}) {
      try { if (v != null) wm.removeView(v); } catch (Throwable ignored) { Trace.swallow("HudService:147", ignored); }
    }
    crossView = guidesView = counterView = panelView = null;
    try { if (worker != null) worker.interrupt(); } catch (Throwable ignored) { Trace.swallow("HudService:150", ignored); }
    super.onDestroy();
  }

  @Override public IBinder onBind(Intent i) { return null; }

  private void startInForeground() {
    NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
    nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Game plugins", NotificationManager.IMPORTANCE_LOW));
    Intent stop = new Intent(this, HudService.class).setAction(ACTION_STOP);
    PendingIntent pi = PendingIntent.getService(this, 7, stop,
      PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_IMMUTABLE : 0));
    Notification n = new Notification.Builder(this, CHANNEL)
      .setSmallIcon(android.R.drawable.ic_menu_camera)
      .setContentTitle("Game plugins running")
      .setContentText("Crosshair, guides, counter and the small panel.")
      .setOngoing(true)
      .addAction(new Notification.Action.Builder(null, "Stop", pi).build())
      .build();
    try {
      if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIF, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
      else startForeground(NOTIF, n);
    } catch (Throwable e) { Activator.log("Game plugins could not go to the foreground: " + e.getMessage()); }
  }

  int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

  private WindowManager.LayoutParams params(boolean touchable, int x, int y) {
    int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      : WindowManager.LayoutParams.TYPE_PHONE;
    int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
    if (!touchable) flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
    WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, type, flags,
      PixelFormat.TRANSLUCENT);
    lp.gravity = Gravity.TOP | Gravity.START;
    lp.x = x;
    lp.y = y;
    return lp;
  }

  /** Rebuilds every plugin from the saved settings. Called on start and whenever a switch changes. */
  void refresh() {
    if (wm == null) return;
    // crosshair
    if (crossOn(this)) {
      if (crossView == null) {
        Cross c = new Cross(this);
        crossView = c;
        crossLp = params(false, posX(this, "cross", 0), posY(this, "cross", 0));
        crossLp.width = dp(crossSize(this) * 3);
        crossLp.height = dp(crossSize(this) * 3);
        if (crossLp.x == 0) crossLp.x = (getResources().getDisplayMetrics().widthPixels - crossLp.width) / 2;
        if (crossLp.y == 0) crossLp.y = (int) (getResources().getDisplayMetrics().heightPixels * 0.45f);
        try { wm.addView(crossView, crossLp); } catch (Throwable e) { crossView = null; }
      } else {
        ((Cross) crossView).invalidate();
        crossLp.width = dp(crossSize(this) * 3);
        crossLp.height = dp(crossSize(this) * 3);
        try { wm.updateViewLayout(crossView, crossLp); } catch (Throwable ignored) { Trace.swallow("HudService:209", ignored); }
      }
    } else if (crossView != null) {
      try { wm.removeView(crossView); } catch (Throwable ignored) { Trace.swallow("HudService:212", ignored); }
      crossView = null;
    }
    // guide lines
    if (guidesOn(this)) {
      if (guidesView == null) {
        guidesView = new Guides(this);
        guidesLp = params(false, 0, 0);
        guidesLp.width = WindowManager.LayoutParams.MATCH_PARENT;
        guidesLp.height = WindowManager.LayoutParams.MATCH_PARENT;
        try { wm.addView(guidesView, guidesLp); } catch (Throwable e) { guidesView = null; }
      }
    } else if (guidesView != null) {
      try { wm.removeView(guidesView); } catch (Throwable ignored) { Trace.swallow("HudService:225", ignored); }
      guidesView = null;
    }
    // counter
    if (counterOn(this)) {
      if (counterView == null) {
        counterText = new TextView(this);
        counterText.setTextColor(0xFFFFFFFF);
        counterText.setTextSize(16);
        counterText.setPadding(dp(12), dp(6), dp(12), dp(6));
        counterText.setBackgroundColor(0xAA000000);
        counterText.setText("0");
        counterView = counterText;
        counterLp = params(true, posX(this, "count", dp(16)), posY(this, "count", dp(220)));
        counterView.setOnClickListener(v -> { addCounter(this, 1); updateCounter(); });
        counterView.setOnLongClickListener(v -> { addCounter(this, -counterValue(this)); updateCounter(); return true; });
        drag(counterView, counterLp, "count");
        try { wm.addView(counterView, counterLp); } catch (Throwable e) { counterView = null; }
      }
      updateCounter();
    } else if (counterView != null) {
      try { wm.removeView(counterView); } catch (Throwable ignored) { Trace.swallow("HudService:246", ignored); }
      counterView = null;
    }
    // panel
    if (panelOn(this)) {
      if (panelView == null) buildPanel();
    } else if (panelView != null) {
      try { wm.removeView(panelView); } catch (Throwable ignored) { Trace.swallow("HudService:253", ignored); }
      panelView = null;
    }
  }

  private void updateCounter() {
    if (counterText != null) counterText.setText(String.valueOf(counterValue(this)));
  }

  private void buildPanel() {
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setBackgroundColor(0xCC000000);
    box.setPadding(dp(10), dp(8), dp(10), dp(8));
    panelText = new TextView(this);
    panelText.setTextColor(0xFFFFFFFF);
    panelText.setTextSize(12);
    panelText.setTypeface(android.graphics.Typeface.MONOSPACE);
    panelText.setText("FPS  --\n--°C\n-- free");
    box.addView(panelText);
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.addView(mini("Shot", v -> toast(screenshot(this))));
    row.addView(mini("Rec", v -> {
      String r = RECORDING ? stopRecording(this) : startRecording(this);
      toast(r);
    }));
    row.addView(mini("Hide", v -> stopSelf()));
    box.addView(row);
    panelView = box;
    panelLp = params(true, posX(this, "panel", dp(16)), posY(this, "panel", dp(120)));
    drag(panelView, panelLp, "panel");
    try { wm.addView(panelView, panelLp); } catch (Throwable e) { panelView = null; }
  }

  private Button mini(String label, View.OnClickListener c) {
    Button b = new Button(this);
    b.setText(label);
    b.setAllCaps(false);
    b.setTextSize(10);
    b.setPadding(dp(6), 0, dp(6), 0);
    b.setMinWidth(0);
    b.setMinimumWidth(0);
    b.setOnClickListener(c);
    return b;
  }

  private void drag(final View v, final WindowManager.LayoutParams lp, final String key) {
    v.setOnTouchListener(new View.OnTouchListener() {
      int dx, dy;
      public boolean onTouch(View view, MotionEvent e) {
        switch (e.getActionMasked()) {
          case MotionEvent.ACTION_DOWN:
            dx = (int) e.getRawX() - lp.x;
            dy = (int) e.getRawY() - lp.y;
            return false;   // let taps through to the buttons and the counter
          case MotionEvent.ACTION_MOVE:
            lp.x = (int) e.getRawX() - dx;
            lp.y = (int) e.getRawY() - dy;
            try { wm.updateViewLayout(v, lp); } catch (Throwable ignored) { Trace.swallow("HudService:312", ignored); }
            setPos(HudService.this, key, lp.x, lp.y);
            return true;
        }
        return false;
      }
    });
  }

  private void toast(final String s) {
    android.os.Handler h = new android.os.Handler(getMainLooper());
    h.post(() -> android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_LONG).show());
  }

  // ------------------------------------------------------------------ the numbers

  private void loop() {
    while (RUNNING) {
      try {
        if (panelView != null) {
          String pkg = GameBoost.game(this);
          String fps = "--";
          AdbManager a = Adb.get(this);
          if (a != null && pkg != null && !pkg.isEmpty()) {
            GameBoost.Fps r = GameBoost.fpsNow(a, pkg);
            if (r.ok()) fps = String.valueOf(Math.round(r.fps));
          }
          String temp = "--";
          try {
            Intent st = registerReceiver(null, new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (st != null) {
              int tenths = st.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
              if (tenths > 0) temp = String.valueOf(Math.round(tenths / 10f));
            }
          } catch (Throwable ignored) { Trace.swallow("HudService:346", ignored); }
          String ram = "--";
          try {
            ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            ram = String.format(Locale.US, "%.1f GB free", mi.availMem / 1073741824.0);
          } catch (Throwable ignored) { Trace.swallow("HudService:353", ignored); }
          final String text = "FPS  " + fps + "\n" + temp + "°C\n" + ram;
          final TextView tv = panelText;
          if (tv != null) new android.os.Handler(getMainLooper()).post(() -> tv.setText(text));
        }
      } catch (Throwable ignored) { Trace.swallow("HudService:358", ignored); }
      try { Thread.sleep(2000); } catch (InterruptedException e) { return; }
    }
  }

  // ------------------------------------------------------------------ drawing

  /** The crosshair itself. Four styles, one colour, one size, drawn with no image files. */
  static class Cross extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    Cross(Context c) { super(c); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2f); }

    @Override protected void onDraw(Canvas cv) {
      HudService s = (HudService) getContext();
      int style = crossStyle(s);
      paint.setColor(crossFollow(s) ? Theme.palette(s, true).acc : COLORS[crossColor(s)]);
      float cx = getWidth() / 2f, cy = getHeight() / 2f;
      float r = s.dp(crossSize(s));
      paint.setStrokeWidth(Math.max(2f, r / 7f));
      if (style == 0) {
        paint.setStyle(Paint.Style.FILL);
        cv.drawCircle(cx, cy, Math.max(3f, r / 3f), paint);
      } else if (style == 1) {
        paint.setStyle(Paint.Style.STROKE);
        cv.drawLine(cx - r, cy, cx - r / 3f, cy, paint);
        cv.drawLine(cx + r / 3f, cy, cx + r, cy, paint);
        cv.drawLine(cx, cy - r, cx, cy - r / 3f, paint);
        cv.drawLine(cx, cy + r / 3f, cx, cy + r, paint);
      } else if (style == 2) {
        paint.setStyle(Paint.Style.STROKE);
        cv.drawCircle(cx, cy, r * 0.75f, paint);
        cv.drawLine(cx, cy - r / 3f, cx, cy + r / 3f, paint);
      } else if (style == 3) {
        paint.setStyle(Paint.Style.STROKE);
        cv.drawLine(cx - r * 0.7f, cy - r * 0.7f, cx + r * 0.7f, cy - r * 0.7f, paint);
        cv.drawLine(cx, cy - r * 0.7f, cx, cy + r * 0.5f, paint);
      } else {
        // chevron: a small ^ over the point, with nothing under it, so it never hides a low target
        paint.setStyle(Paint.Style.STROKE);
        cv.drawLine(cx - r * 0.8f, cy + r * 0.2f, cx, cy - r * 0.7f, paint);
        cv.drawLine(cx, cy - r * 0.7f, cx + r * 0.8f, cy + r * 0.2f, paint);
        paint.setStyle(Paint.Style.FILL);
        cv.drawCircle(cx, cy + r * 0.55f, Math.max(2f, r / 6f), paint);
      }
    }
  }

  /** Thin lines at the thirds of the screen, for lining shots up on a fixed reference. */
  static class Guides extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    Guides(Context c) {
      super(c);
      paint.setColor(0x40FFFFFF);
      paint.setStrokeWidth(2f);
      paint.setStyle(Paint.Style.STROKE);
    }

    @Override protected void onDraw(Canvas cv) {
      int w = getWidth(), h = getHeight();
      cv.drawLine(w / 3f, 0, w / 3f, h, paint);
      cv.drawLine(2 * w / 3f, 0, 2 * w / 3f, h, paint);
      cv.drawLine(0, h / 2f, w, h / 2f, paint);
    }
  }
}
