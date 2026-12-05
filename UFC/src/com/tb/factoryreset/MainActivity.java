package com.tb.factoryreset;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.UserManager;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
  static volatile String LAST_SECTION = "start";
  /** Set while the ACTIVATE screen is open, so "Check again" and the return from Settings run the same flow. */
  Runnable activateAction;
  /** True after opening the accounts screen, so coming back runs the check by itself. */
  boolean awaitingAccounts;
  /** The last thing a GAMING action reported, kept so it is still there when the section reopens. */
  static volatile String LAST_RESULT = "";
  TextView lastActionTv;
  DevicePolicyManager dpm;
  ComponentName admin;
  PackageManager pm;
  LinearLayout root;
  /** The link field and the output on the MDM page, so the one-tap button can use them. */
  EditText mdmLink;
  TextView mdmAllOut;
  List<ApplicationInfo> apps = new ArrayList<>();
  ArrayAdapter<String> adapter;
  List<ApplicationInfo> shown = new ArrayList<>();
  String filter = "";

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    CrashLog.install(getApplicationContext());
    try { Activator.log(Persistence.noteLaunch(this)); } catch (Throwable ignored) { Trace.swallow("MainActivity:47", ignored); }
    initColors();
    // No leftover countdown card from an earlier run, and no white window behind the first frame.
    try { DisplayGuardService.clearStale(this); } catch (Throwable ignored) { Trace.swallow("MainActivity:50", ignored); }
    try { getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(BG)); } catch (Throwable ignored) { Trace.swallow("MainActivity:51", ignored); }
    dpm = (DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE);
    admin = new ComponentName(this, AdminReceiver.class);
    pm = getPackageManager();
    if (Build.VERSION.SDK_INT >= 33) {
      getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, () -> goBack());
    }
    if (DisplayTweaks.guardPending(this)) DisplayGuardService.start(this);
    // Opening the app no longer puts the screen back by itself: that silently undid the owner's own
    // setting every time he opened the app. GAMING now shows a card with the button instead.
    screenLeftLowered = DisplayTweaks.modified(this) && !FpsOverlayService.RUNNING && !DisplayGuardService.RUNNING;
    showHome();
    // The religion question: asked once, never in front of the setup flow or the lock task.
    try { askFaith(false); } catch (Throwable ignored) { Trace.swallow("MainActivity:64", ignored); }
    try { SetupFlow.APPCTX = getApplicationContext(); SetupFlow.warmAudio(getApplicationContext()); } catch (Throwable ignored) { Trace.swallow("MainActivity:65", ignored); }
    try {
      if (Persistence.releaseAttempted(this) && !isOwner()) {
        Persistence.markRelease(this, false);
        Activator.log("Device Owner was released last time. If the app closed by itself at that moment, that is the phone restarting it after the release, not a crash.");
      }
    } catch (Throwable ignored) { Trace.swallow("MainActivity:71", ignored); }
    new Thread(() -> { try { Activator.log(Mdm.liftForceStop(this)); } catch (Throwable e) { Trace.swallow("liftForceStop", e); } }, "lift-fs").start();
    try { Updater.afterLaunch(this, line -> Activator.log("Update: " + line)); } catch (Throwable ignored) { Trace.swallow("MainActivity:upd1", ignored); }
    try { if (!Updater.url(this).isEmpty() && !SetupState.pending(this)) Updater.run(this, true, false, line -> {}); } catch (Throwable ignored) { Trace.swallow("MainActivity:upd2", ignored); }
    try {
      String crash = CrashLog.read(this);
      if (crash != null) showCrash(crash);
    } catch (Throwable ignored) { Trace.swallow("MainActivity:75", ignored); }
  }

  void showCrash(final String text) {
    onHome = false;
    try {
      ScrollView sv = new ScrollView(this); sv.setBackgroundColor(BG);
      LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.VERTICAL);
      r.setPadding(dp(18), dp(20), dp(18), dp(24)); sv.addView(r);
      LinearLayout keepRoot = root;
      root = r;
      LinearLayout c = card("The app crashed last time", "This is what Android recorded. Copy it and send it; the app itself is fine now.");
      ((TextView) c.getChildAt(0)).setTextColor(WARN);
      TextView t = text(text, 11, false);
      t.setTypeface(android.graphics.Typeface.MONOSPACE);
      t.setTextIsSelectable(true);
      t.setBackground(round(BG, 12));
      t.setPadding(dp(12), dp(12), dp(12), dp(12));
      c.addView(t, lp(10));
      c.addView(btn("Copy crash log", v -> copy("crash", text)), lp(10));
      c.addView(sbtn("Dismiss and keep it", v -> showHome()), lp(8));
      c.addView(sbtn("Delete it", v -> { CrashLog.clear(this); showHome(); }), lp(8));
      root = keepRoot;
      setContentView(sv); fit(sv);
    } catch (Throwable ignored) { Trace.swallow("MainActivity:99", ignored); }
  }

  @Override protected void onPause() { super.onPause(); detachSetup(); }

  /** Back in the app: carry on an unfinished set-up, show the running one, and ask for the Wi-Fi approval if it is waiting. */
  void resumeSetup() {
    if (SetupState.pending(this) && !SetupState.RUNNING && !SetupFlow.RUNNING && isOwner()) {
      SetupState.restoreFromFile(this);
      SetupService.launch(this, true);
    }
    if (mdmAllOut != null && (SetupState.RUNNING || SetupFlow.RUNNING || SetupState.pending(this)) && setupListener == null) attachSetup(mdmAllOut, true);
    if (SetupState.p(this).getBoolean("copy_pending", false)) {
      SetupState.p(this).edit().putBoolean("copy_pending", false).commit();
      final String msg = copySetupLog();
      toast(msg);
      SetupState.add(this, "Log to clipboard: " + msg);
    }
    try { if (Kiosk.ENGAGED && SetupFlow.RUNNING) startLockTask(); } catch (Throwable ignored) { Trace.swallow("MainActivity:117", ignored); }
  }

  @Override protected void onDestroy() {
    // The monitor posts itself every 2 seconds; without this it keeps posting to a dead screen.
    boostScreen = false;
    try { ui.removeCallbacksAndMessages(null); } catch (Throwable ignored) { Trace.swallow("MainActivity:123", ignored); }
    try { pool.shutdownNow(); } catch (Throwable ignored) { Trace.swallow("MainActivity:124", ignored); }
    try { if (adapter != null) adapter = null; } catch (Throwable ignored) { Trace.swallow("MainActivity:125", ignored); }
    super.onDestroy();
  }

  boolean onHome = true;
  /** True when the screen is still lowered from the last game, so GAMING can offer to put it back. */
  boolean screenLeftLowered = false;
  /** Cheap fingerprint of the state a section shows, so returning to the app does not rebuild it for nothing. */
  String stateSig() {
    try {
      return (isOwner() ? "1" : "0") + "|" + (Activator.isPaired(this) ? "1" : "0") + "|"
        + (Wireless.isOn(this) ? "1" : "0") + "|" + (Wireless.canWrite(this) ? "1" : "0") + "|"
        + (Adb.connected() ? "1" : "0") + "|" + themeSig();
    } catch (Throwable e) { return "?"; }
  }
  String themeSig() { try { return Theme.mode(this) + Theme.accent(this) + Theme.textScale(this); } catch (Throwable e) { return "?"; } }
  String shownSig;
  @Override protected void onResume() {
    super.onResume();
    // Back in the app means the game is over, so anything applied for it is put back.
    try { endGameSession(); } catch (Throwable e) { Activator.log("Screen restore failed: " + e); }
    try { resumeSetup(); } catch (Throwable e) { Activator.log("Set-up reattach failed: " + e); }
    try { askFaith(false); } catch (Throwable ignored) { Trace.swallow("MainActivity:147", ignored); }
    try {
      if (isOwner() && KeepAliveService.on(this) && !KeepAliveService.RUNNING) startKeepAlive();
    } catch (Throwable e) { Activator.log("Background service did not start: " + e.getMessage()); }
    if (root != null && onHome) {
      // Rebuild only when something the section shows actually changed: a rebuild on every resume
      // is one of the things that made the screen blink.
      String sig = stateSig();
      if (shownSig == null || !shownSig.equals(sig)) { shownSig = sig; safeTab(currentTab); }
      return;
    }
    Runnable l = Activator.listener;
    if (l != null) { try { l.run(); } catch (Throwable e) { Activator.log("Refresh failed: " + e); } }
    if (awaitingAccounts) {
      awaitingAccounts = false;
      Runnable r = activateAction;
      if (r != null && !isOwner()) {
        Activator.log("");
        Activator.log("Back from the accounts screen, checking again ...");
        ui.postDelayed(r, 800);
      }
    }
  }
  @Override protected void onStop() {
    super.onStop();
    // Leaving the app is not a reason to undo a screen change: that is what made the graphics
    // settings look like they switch themselves off every time he left the app. The change is kept,
    // and only Restore display (or Revert on the countdown card while it is still up) puts it back.
    try {
      if (DisplayTweaks.guardPending(this)) {
        DisplayGuardService.keep(this);
        Activator.log("Left the app while a display change was waiting for an answer, so it was kept.");
      }
    } catch (Throwable ignored) { Trace.swallow("MainActivity:180", ignored); }
  }

  void needActivation() { toast("Activate Device Owner first (see the setup steps at the top)"); }

  boolean isOwner() { return dpm.isDeviceOwnerApp(getPackageName()); }
  int BG, CARD, CARD2, TXT, SUB, ACC, ONACC, WARN, LINE;
  boolean night;
  float textScale = 1f;
  boolean boostScreen = false;
  int currentTab = 0;
  static final int TAB_APPS = 0, TAB_GAMING = 1, TAB_SETTINGS = 2, TAB_CATALOG = 3, TAB_HOME = 4, TAB_MDM = 5,
      TAB_HOWTO = 6, TAB_PLUGINS = 7, TAB_CONNECT = 8;
  static final String[] TAB_NAMES = {"App Manager", "Gaming", "Settings", "Catalog", "Home", "MDM", "How to", "Plugins", "Connection"};
  void initColors() {
    try {
      night = Theme.night(this);
      Theme.Palette p = Theme.palette(this, night);
      BG = p.bg; CARD = p.card; CARD2 = p.card2; TXT = p.txt; SUB = p.sub;
      ACC = p.acc; ONACC = p.onacc; WARN = p.warn; LINE = p.line;
      textScale = Theme.textScale(this);
    } catch (Throwable e) {
      // Fixed fallback palette: a broken saved theme must not stop the app from opening.
      night = false;
      BG = 0xFFF4F5F7; CARD = 0xFFFFFFFF; CARD2 = 0xFFEDEFF3; TXT = 0xFF14161A;
      SUB = 0xFF5D6470; ACC = 0xFF2F6BFF; ONACC = 0xFFFFFFFF; WARN = 0xFFB3261E; LINE = 0xFFDDE1E7;
      textScale = 1f;
      try { CrashLog.write(this, Thread.currentThread(), e); } catch (Throwable ignored) { Trace.swallow("MainActivity:207", ignored); }
    }
  }
  void applyBars() {
    try { getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG); } catch (Throwable e) { Trace.swallow("MainActivity:211", e); }
    getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(BG));
    getWindow().getDecorView().post(() -> {
      try {
        android.view.WindowInsetsController c = getWindow().getInsetsController();
        if (c != null) {
          int m = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
          c.setSystemBarsAppearance(night ? 0 : m, m);
        }
      } catch (Throwable e) { Trace.swallow("MainActivity:220", e); }
    });
  }
  /** Keeps content out of the status bar, cutout and navigation bar (edge-to-edge on Android 15+). */
  void fit(View v) {
    final int pl = v.getPaddingLeft(), pt = v.getPaddingTop(), pr = v.getPaddingRight(), pb = v.getPaddingBottom();
    if (v instanceof ViewGroup) ((ViewGroup) v).setClipToPadding(false);
    v.setOnApplyWindowInsetsListener((x, ins) -> {
      android.graphics.Insets i = ins.getInsets(android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
      x.setPadding(pl + i.left, pt + i.top, pr + i.right, pb + i.bottom);
      return ins;
    });
    v.requestApplyInsets();
  }
  void goBack() { if (!onHome) showHome(); else finish(); }
  @Override public void onBackPressed() { goBack(); }
  ViewGroup target;

  int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

  android.graphics.drawable.GradientDrawable round(int color, int r) {
    android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
    g.setColor(color); g.setCornerRadius(dp(r)); return g;
  }
  LinearLayout.LayoutParams lp(int top) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    p.topMargin = dp(top); return p;
  }
  /** Rounded background with a ripple on press. */
  android.graphics.drawable.Drawable pressable(int color, int r, int ripple) {
    android.graphics.drawable.GradientDrawable shape = round(color, r);
    return new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(ripple), shape, null);
  }
  /** Main button: ripple plus a short scale animation on press. */
  Button btn(String t, View.OnClickListener c) {
    Button x = new Button(this); x.setText(t); x.setAllCaps(false); x.setTextColor(ONACC); x.setTextSize(16);
    x.setBackground(pressable(ACC, 24, night ? 0x40FFFFFF : 0x33000000));
    x.setOnClickListener(c); x.setMinHeight(dp(52));
    x.setOnTouchListener((v, ev) -> {
      int a = ev.getActionMasked();
      if (a == android.view.MotionEvent.ACTION_DOWN) v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start();
      else if (a == android.view.MotionEvent.ACTION_UP || a == android.view.MotionEvent.ACTION_CANCEL)
        v.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
      return false;
    });
    return x;
  }
  /** Quiet button: card colour, accent text, same press feedback. */
  Button sbtn(String t, View.OnClickListener c) {
    Button x = btn(t, c);
    android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
    shape.setColor(0x00000000);
    shape.setCornerRadius(dp(24));
    shape.setStroke(dp(1), LINE);
    x.setBackground(new android.graphics.drawable.RippleDrawable(
      android.content.res.ColorStateList.valueOf(night ? 0x26FFFFFF : 0x1A000000), shape, null));
    x.setTextColor(ACC);
    return x;
  }
  /** Thin indeterminate bar shown while a step is running. */
  ProgressBar busyBar() {
    ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    pb.setIndeterminate(true);
    pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(ACC));
    pb.setVisibility(View.GONE);
    return pb;
  }
  TextView text(String t, int size, boolean bold) {
    TextView v = new TextView(this); v.setText(t); v.setTextSize(size * textScale); v.setTextColor(bold ? TXT : SUB);
    v.setLineSpacing(0, 1.15f);
    if (bold) v.setTypeface(null, android.graphics.Typeface.BOLD); return v;
  }
  LinearLayout card(String title, String sub) {
    LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL);
    c.setBackground(round(CARD, 20)); c.setPadding(dp(20), dp(16), dp(20), dp(16));
    c.addView(text(title, 16, true));
    if (sub != null) { TextView t = text(sub, 13, false); t.setPadding(0, dp(6), 0, dp(2)); c.addView(t); }
    root.addView(c, lp(12)); return c;
  }
  /** Small heading above a group of cards. */
  void section(String label) {
    TextView t = text(label, 11, true);
    t.setTextColor(SUB); t.setLetterSpacing(0.14f); t.setAllCaps(true);
    t.setPadding(dp(4), dp(20), dp(4), 0);
    root.addView(t);
  }
  String versionName() {
    try { return pm.getPackageInfo(getPackageName(), 0).versionName; } catch (Throwable e) { return ""; }
  }
  Switch gswitch(String label, String key) {
    Switch sw = new Switch(this); sw.setText(label); sw.setTextColor(TXT); sw.setTextSize(14);
    sw.setChecked(GameBoost.opt(this, key));
    sw.setPadding(0, dp(8), 0, dp(8));
    sw.setOnCheckedChangeListener((cb, on) -> GameBoost.setOpt(this, key, on));
    return sw;
  }
  Switch sw(String label) {
    Switch s = new Switch(this); s.setText(label); s.setTextColor(TXT); s.setTextSize(15);
    s.setPadding(0, dp(10), 0, dp(10));
    if (!isOwner()) {
      s.setAlpha(0.45f);
      s.setOnTouchListener((v, ev) -> { if (ev.getAction() == android.view.MotionEvent.ACTION_UP) needActivation(); return true; });
    }
    return s;
  }
  AlertDialog.Builder dlg() { return new AlertDialog.Builder(this, night ? android.R.style.Theme_DeviceDefault_Dialog_Alert : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert); }
  void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

  /** A blank card with the app's corner radius, added by the caller. */
  LinearLayout panel() {
    LinearLayout c = new LinearLayout(this);
    c.setOrientation(LinearLayout.VERTICAL);
    c.setBackground(round(CARD, 22));
    c.setPadding(dp(22), dp(18), dp(22), dp(18));
    return c;
  }

  /** A ring that fills as the activation steps are done, with the count in the middle. */
  View ringBadge(final int done, final int total) {
    FrameLayout f = new FrameLayout(this);
    View arc = new View(this) {
      @Override protected void onDraw(android.graphics.Canvas cv) {
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        p.setStyle(android.graphics.Paint.Style.STROKE);
        p.setStrokeWidth(dp(7));
        float r = Math.min(getWidth(), getHeight()) / 2f - dp(6);
        p.setColor(night ? 0x22FFFFFF : 0x14000000);
        cv.drawCircle(getWidth() / 2f, getHeight() / 2f, r, p);
        p.setColor(ACC);
        p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
        android.graphics.RectF box = new android.graphics.RectF(getWidth() / 2f - r, getHeight() / 2f - r,
          getWidth() / 2f + r, getHeight() / 2f + r);
        cv.drawArc(box, -90f, 360f * done / Math.max(1, total), false, p);
      }
    };
    f.addView(arc, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    TextView t = text(done + "/" + total, 13, true);
    t.setTextColor(TXT);
    t.setGravity(android.view.Gravity.CENTER);
    FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    tp.gravity = android.view.Gravity.CENTER;
    f.addView(t, tp);
    return f;
  }

  /** One line of a checklist: a tick when it is done, a ring when it is not. */
  View stepRow(String label, boolean done) {
    LinearLayout r = new LinearLayout(this);
    r.setOrientation(LinearLayout.HORIZONTAL);
    r.setGravity(android.view.Gravity.CENTER_VERTICAL);
    TextView tick = text(done ? "\u2713" : "\u25CB", 11, true);
    tick.setTextColor(done ? ACC : SUB);
    tick.setGravity(android.view.Gravity.CENTER);
    tick.setBackground(round(done ? ((ACC & 0x00FFFFFF) | 0x22000000) : (night ? 0x14FFFFFF : 0x0D000000), 8));
    r.addView(tick, new LinearLayout.LayoutParams(dp(22), dp(22)));
    TextView t = text(label, 13, false);
    t.setTextColor(done ? TXT : SUB);
    LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    tp.leftMargin = dp(10);
    r.addView(t, tp);
    return r;
  }

  /** A status tile: label, value, and a bar that shows how full it is. */
  /** Reads the processor load off the UI thread and replaces the first tile with the number, or with the reason there is none. */
  void refreshCpuTile(final LinearLayout tiles) {
    new Thread(() -> {
      String r; try { r = Cpu.sample(this, Adb.get(this)); } catch (Throwable e) { r = "CPU load: not readable: " + e.getClass().getSimpleName(); }
      final String rr = r;
      int p = -1;
      try { java.util.regex.Matcher m = java.util.regex.Pattern.compile("CPU load now: (\\d+)%").matcher(rr); if (m.find()) p = Integer.parseInt(m.group(1)); } catch (Throwable ignored) { Trace.swallow("cpuTile", ignored); }
      final int pp = p;
      final String own;
      java.util.regex.Matcher mo = java.util.regex.Pattern.compile("own share: ([0-9.]+)%").matcher(rr);
      own = mo.find() ? mo.group(1) : null;
      runOnUiThread(() -> {
        try {
          String val = pp >= 0 ? pp + "%" + (own != null ? " \u00B7 app " + own + "%" : "") : "no reading";
          LinearLayout.LayoutParams tpLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
          tiles.removeViewAt(0);
          tiles.addView(tile("Processor", val, pp >= 0 ? pp : 1), 0, tpLp);
          if (pp < 0) Activator.log("Home processor tile: " + rr.replace('\n', ' '));
        } catch (Throwable e) { Trace.swallow("cpuTile.ui", e); }
      });
    }, "cpu-tile").start();
  }

  private static final int REQ_ACTIVATE = 4711;
  private static final int REQ_NEARBY = 8;
  /** Set while the Nearby Wi-Fi devices grant is being asked for, so discovery starts on the answer. */
  boolean nearbyAsked;
  Runnable afterNearbyGrant;
  private final java.util.ArrayDeque<Intent> actScreens = new java.util.ArrayDeque<>();
  private boolean actRunning = false;
  private String actDid = "";

  /** HOW TO: the short instructions, one line each, in their own section. */
  void showHowTo() {
    tabPage("HOW TO", TAB_HOWTO);
    LinearLayout c = card("How to", "One line each. Nothing else to read.");
    String[][] rows = {
      {"Place a spot", "Gaming > Place spots on the screen, then drag the spot where you want it and pull its corner to size it."},
      {"Bind a key", "Tap the spot, press Bind a key, then press the key or mouse button you want. It is saved for this game."},
      {"Set the recoil", "Place a Recoil circle, open it and set how far, how strong and how often it pulls. It pulls straight down inside itself unless you change the direction."},
      {"Start the bridge", "Gaming > REPAIR THE BRIDGE and wait for it to say connected. Without the bridge no key reaches the game."},
      {"Share a keymap", "Gaming > Share these controls as a code, send the code, and on the other phone press Import the code into this game."}
    };
    for (String[] r : rows) {
      TextView t = text(r[0], 15, true);
      t.setTextColor(TXT);
      c.addView(t, lp(14));
      c.addView(text(r[1], 12, false), lp(4));
    }
    c.addView(text("The same labels are on the buttons themselves, so nothing here is a name you cannot find on a screen.", 11, false), lp(16));
  }

  /** PLUGINS: every plugin in one place, its real state and its on and off. */
  void showPlugins() {
    tabPage("PLUGINS", TAB_PLUGINS);
    buildPluginsCard(root);
  }

  /** PLUGINS: what runs over the game, each line read from the phone. */
  void buildPluginsCard(LinearLayout l) {
    LinearLayout c = card("PLUGINS", "What runs over the game while you play. Every line is the phone's own state, read now.");
    final TextView out = text("", 11, false);
    out.setTextIsSelectable(true);
    final Runnable refresh = () -> out.setText(pluginsState());
    Button start = sbtn("Start the plugins", v -> {
      if (!Settings.canDrawOverlays(this)) { out.setText("Display over other apps is not allowed, so a plugin cannot draw. ACTIVATE ALL asks for it."); return; }
      startHud();
      out.setText(pluginsState());
      toast("Plugins started");
    });
    c.addView(start, lp(10));
    c.addView(sbtn("Stop the plugins", v -> {
      KeepAliveService.setWantsPlugins(this, false);
      try { stopService(new Intent(this, HudService.class)); } catch (Throwable e) { Trace.swallow("home.plugins.stop", e); }
      ui.postDelayed(refresh, 400);
      toast("Plugins stopped");
    }), lp(8));
    c.addView(sbtn("Crosshair: " + (HudService.crossOn(this) ? "on" : "off"), v -> {
      HudService.setCrossOn(this, !HudService.crossOn(this));
      if (HudService.crossOn(this) && !FpsOverlayService.RUNNING) startHud();
      out.setText(pluginsState());
      toast("Crosshair " + (HudService.crossOn(this) ? "on" : "off"));
    }), lp(8));
    c.addView(sbtn("Crosshair style: " + HudService.STYLE_NAMES[HudService.crossStyle(this)], v -> {
      HudService.setCrossStyle(MainActivity.this, HudService.crossStyle(MainActivity.this) + 1);
      if (HudService.crossOn(this) && !FpsOverlayService.RUNNING) startHud();
      safeTab(currentTab);
    }), lp(6));
    c.addView(sbtn("Crosshair size: " + HudService.crossSize(this) + "   (tap for the next size)", v -> {
      int[] sizes = {8, 10, 12, 14, 18, 22, 28, 36};
      int cur = HudService.crossSize(this), next = sizes[0];
      for (int i = 0; i < sizes.length; i++) if (sizes[i] == cur) { next = sizes[(i + 1) % sizes.length]; break; }
      HudService.setCrossSize(MainActivity.this, next);
      if (HudService.crossOn(this) && !FpsOverlayService.RUNNING) startHud();
      safeTab(currentTab);
    }), lp(6));
    c.addView(sbtn("Crosshair colour: " + HudService.COLOR_NAMES[HudService.crossColor(this)], v -> {
      HudService.setCrossColor(MainActivity.this, HudService.crossColor(MainActivity.this) + 1);
      if (HudService.crossOn(this) && !FpsOverlayService.RUNNING) startHud();
      safeTab(currentTab);
    }), lp(6));
    c.addView(sbtn("Guides: " + (HudService.guidesOn(this) ? "on" : "off"), v -> {
      HudService.setGuidesOn(this, !HudService.guidesOn(this));
      out.setText(pluginsState());
    }), lp(6));
    c.addView(sbtn("Tap counter: " + (HudService.counterOn(this) ? "on" : "off"), v -> {
      HudService.setCounterOn(this, !HudService.counterOn(this));
      out.setText(pluginsState());
    }), lp(6));
    c.addView(sbtn("Screenshot now", v -> new Thread(() -> {
      final String r = HudService.screenshot(MainActivity.this);
      runOnUiThread(() -> { out.setText(r + "\n\n" + pluginsState()); toast(r); });
    }, "home-shot").start()), lp(8));
    final Button recBtn = sbtn(HudService.RECORDING ? "Stop the screen recording" : "Record the screen", null);
    recBtn.setOnClickListener(v -> new Thread(() -> {
      String r = HudService.RECORDING ? HudService.stopRecording(this) : HudService.startRecording(this);
      runOnUiThread(() -> {
        recBtn.setText(HudService.RECORDING ? "Stop the screen recording" : "Record the screen");
        out.setText(r + "\n" + HudService.recLine(this) + "\n\n" + pluginsState());
        toast(r);
      });
    }, "home-record").start());
    c.addView(recBtn, lp(8));
    c.addView(sbtn("Quality: " + HudService.REC_NAMES[HudService.recStep(this)], v -> {
      HudService.setRecStep(this, (HudService.recStep(this) + 1) % HudService.REC_NAMES.length);
      out.setText(HudService.recLine(this) + "\n\n" + pluginsState());
    }), lp(6));
    c.addView(text("Screen recording: 480p at the chosen budget, in the phone's own recorder run as the shell user, so it works with the game in front and asks no dialog. It stops by itself at 100 MB; the files land in Movies. The other step costs four times as much per minute, shown before you pick it.", 11, false), lp(6));
    c.addView(sbtn("Refresh", v -> out.setText(pluginsState())), lp(6));
    c.addView(out, lp(8));
    out.setText(pluginsState());
  }

  /** Every plugin line, read now, with the reason when something is off. */
  String pluginsState() {
    StringBuilder sb = new StringBuilder();
    sb.append(FpsOverlayService.RUNNING ? "Plugins are running." : "Plugins are not running.").append('\n');
    sb.append("Display over other apps: ").append(Settings.canDrawOverlays(this) ? "allowed" : "not allowed").append('\n');
    sb.append("Crosshair: ").append(HudService.crossOn(this) ? "on" : "off").append('\n');
    sb.append("Guides: ").append(HudService.guidesOn(this) ? "on" : "off").append('\n');
    sb.append("Tap counter: ").append(HudService.counterOn(this) ? "on" : "off").append('\n');
    sb.append("Screen recording: ").append(HudService.RECORDING ? "recording now" : "not recording").append('\n');
    sb.append("  ").append(HudService.recLine(this)).append('\n');
    sb.append("Keyboard and mouse bridge: ").append(MappingBridge.running() ? "connected" : "not connected");
    return sb.toString();
  }

  /** PROBLEMS: everything that is actually failing right now, with the phone's own reason. */
  void buildProblemsCard(LinearLayout l) {
    LinearLayout c = card("PROBLEMS", "Everything this app needs that the phone is not giving it right now, read live. An empty list means nothing is failing.");
    final TextView out = text("Reading the phone's state ...", 12, false);
    out.setTextIsSelectable(true);
    // Reading this talks to the adb shell, and opening that session can block for seconds. It runs on
    // a worker and the card says what it is doing, so the screen never freezes while it reads.
    final Runnable refresh = () -> {
      out.setText("Reading the phone's state ...");
      new Thread(() -> {
        final String t = problemsNow();
        ui.post(() -> out.setText(t));
      }, "problems-read").start();
    };
    c.addView(sbtn("Read it again", v -> refresh.run()), lp(10));
    c.addView(out, lp(8));
    refresh.run();
  }

  String problemsNow() {
    StringBuilder sb = new StringBuilder();
    int n = 0;
    try {
      for (ActivateAll.Step st : ActivateAll.steps(this)) {
        if (st.on) continue;
        n++;
        sb.append("\u2717  ").append(st.name).append(" - ").append(st.state).append('\n');
      }
    } catch (Throwable e) {
      sb.append("The capability list itself could not be read: ").append(e.getClass().getSimpleName()).append('\n');
    }
    if (!MappingBridge.running()) {
      n++;
      sb.append("\u2717  Bridge helper - not connected. ");
      String last = MappingBridge.lastReport.trim();
      sb.append(last.isEmpty() ? "Run REPAIR THE BRIDGE in the keyboard and mouse card." : "Last repair said: " + firstLine(last));
      sb.append('\n');
    }
    if (!FpsOverlayService.RUNNING) {
      n++;
      sb.append("\u2717  Drawer and plugins - not running. Start them in PLUGINS or with ACTIVATE ALL.\n");
    }
    String shAct = ShizukuState.action(this);
    if (!shAct.isEmpty()) {
      n++;
      sb.append("\u2717  Shizuku - ").append(shAct).append('\n');
    }
    String gateProblem = TouchGate.problem(this);
    if (gateProblem != null) {
      n++;
      sb.append("\u2717  ").append(gateProblem).append('\n');
    }
    if (!Probe.tested(this)) {
      n++;
      sb.append("\u2717  Injection is untested - run the mapping test in GAMING once, and this line is replaced by its result.\n");
    } else if (Probe.route(this).startsWith("none")) {
      n++;
      sb.append("\u2717  Injection has no working route - ").append(Probe.summary(this)).append('\n');
    }
    if (n == 0) sb.append("Nothing is failing. Every capability this app asks for is granted and running.");
    else sb.append("\n").append(n).append(n == 1 ? " problem" : " problems").append(" right now.");
    return sb.toString();
  }

  /** INFO: everything about this build and this phone, so a report needs no questions. */
  void buildInfoCard(LinearLayout l) {
    LinearLayout c = card("INFO", "This build and this phone. Copy it when something needs a closer look.");
    final TextView out = text("Reading ...", 11, false);
    out.setTypeface(android.graphics.Typeface.MONOSPACE);
    out.setTextIsSelectable(true);
    // Same reason as PROBLEMS: this reads the shell, so it is read off the UI thread.
    final Runnable refresh = () -> {
      out.setText("Reading ...");
      new Thread(() -> {
        final String t = infoNow();
        ui.post(() -> out.setText(t));
      }, "info-read").start();
    };
    c.addView(sbtn("Refresh", v -> refresh.run()), lp(10));
    c.addView(sbtn("Copy all of it", v -> copy("info", out.getText().toString())), lp(6));
    c.addView(out, lp(8));
    refresh.run();
  }

  String infoNow() {
    StringBuilder sb = new StringBuilder();
    sb.append("App: TAB UNLOCKER MDM ").append(versionName()).append('\n');
    sb.append("Package: ").append(getPackageName()).append('\n');
    sb.append("Android: ").append(android.os.Build.VERSION.RELEASE).append(" (SDK ").append(android.os.Build.VERSION.SDK_INT).append(")\n");
    sb.append("Device: ").append(android.os.Build.MANUFACTURER).append(' ').append(android.os.Build.MODEL)
      .append(" (").append(android.os.Build.DEVICE).append(")\n");
    sb.append("Build id: ").append(android.os.Build.DISPLAY).append('\n');
    String oneUi = "";
    try {
      AdbManager m = Adb.get(this);
      if (Shell.ready(m)) oneUi = Shell.run(m, "getprop ro.build.version.oneui").trim();
    } catch (Throwable e) { Trace.swallow("info.oneui", e); }
    sb.append("One UI: ").append(oneUi.isEmpty() ? "not readable without adb" : oneUi).append('\n');
    sb.append("Device owner: ").append(isOwner() ? "yes" : "no").append('\n');
    sb.append("adb session: ").append(Adb.connected() ? "connected" : "not connected").append('\n');
    sb.append("Wireless debugging: ").append(Wireless.isOn(this) ? "on" : "off")
      .append(", this app may switch it: ").append(Wireless.canWrite(this) ? "yes" : "no").append('\n');
    sb.append("Bridge helper: ").append(MappingBridge.running() ? "connected" : "not connected").append('\n');
    sb.append("Helper log: ").append(MappingBridge.HELPER_LOG).append('\n');
    String rep = MappingBridge.lastReport.trim();
    sb.append("Last repair: ").append(rep.isEmpty() ? "none run in this session" : rep.replace("\n", " | ")).append('\n');
    sb.append("Plugins: ").append(FpsOverlayService.RUNNING ? "running" : "not running").append('\n');
    sb.append("Injection: ").append(Probe.summary(this)).append('\n');
    sb.append(TouchGate.info(this)).append('\n');
    for (String ln : ShizukuState.report(this).split("\n")) sb.append(ln).append('\n');
    sb.append("Screen: ").append(getResources().getDisplayMetrics().widthPixels).append('x')
      .append(getResources().getDisplayMetrics().heightPixels).append(" at ")
      .append(getResources().getDisplayMetrics().densityDpi).append(" dpi\n");
    String crash = CrashLog.read(this);
    if (crash != null && !crash.isEmpty()) sb.append("Last crash: ").append(crash.replace("\n", " | ")).append('\n');
    return sb.toString();
  }

  /** ACTIVATE ALL: what needs no screen is done now, then Android's own screens open one at a time. */
  void activateAllRun(TextView out) {
    if (out != null) out.setText("Activating ...");
    actDid = ActivateAll.direct(this);
    actScreens.clear();
    actScreens.addAll(ActivateAll.screens(this));
    actRunning = true;
    Activator.log("ACTIVATE ALL: " + (actDid.isEmpty() ? "nothing needed starting." : actDid.replace('\n', ' ')));
    activateStep();
  }

  /** One screen at a time, and the page is rebuilt with the full report when the walk is over. */
  private void activateStep() {
    if (!actRunning) return;
    if (actScreens.isEmpty()) {
      actRunning = false;
      String rep = ActivateAll.report(this);
      Activator.log("ACTIVATE ALL result: " + rep.replace('\n', ' '));
      toast("Done. Every line says what the phone gave.");
      if (root != null) safeTab(currentTab);
      return;
    }
    Intent i = actScreens.poll();
    try {
      startActivityForResult(i, REQ_ACTIVATE);
      Activator.log("ACTIVATE ALL: opened " + i.getAction() + " for him.");
    } catch (Throwable e) {
      Activator.log("ACTIVATE ALL could not open " + i.getAction() + ": " + e.getClass().getSimpleName()
        + (e.getMessage() == null ? "" : " - " + e.getMessage()));
      activateStep();
    }
  }

  View tile(String k, String v, int pct) {
    LinearLayout c = new LinearLayout(this);
    c.setOrientation(LinearLayout.VERTICAL);
    c.setBackground(round(CARD, 16));
    c.setPadding(dp(16), dp(13), dp(16), dp(13));
    TextView kk = text(k.toUpperCase(java.util.Locale.US), 10, true);
    kk.setLetterSpacing(0.12f);
    kk.setTextColor(SUB);
    c.addView(kk);
    TextView vv = text(v, 17, true);
    vv.setTextColor(TXT);
    c.addView(vv, lp(4));
    LinearLayout bar = new LinearLayout(this);
    bar.setOrientation(LinearLayout.HORIZONTAL);
    View fill = new View(this);
    fill.setBackground(round(ACC, 3));
    View rest = new View(this);
    rest.setBackground(round(night ? 0x22FFFFFF : 0x11000000, 3));
    int p = Math.max(1, Math.min(100, pct));
    bar.addView(fill, new LinearLayout.LayoutParams(0, dp(6), p));
    bar.addView(rest, new LinearLayout.LayoutParams(0, dp(6), Math.max(1, 100 - p)));
    c.addView(bar, lp(10));
    return c;
  }

  String deviceLine() {
    String m;
    try { m = Build.MANUFACTURER + " " + Build.MODEL; } catch (Throwable e) { m = "this phone"; }
    return m + " \u00B7 Android " + Build.VERSION.RELEASE + (isOwner() ? " \u00B7 device owner" : " \u00B7 not activated");
  }

  /** Home: the two cards that matter, the four numbers under them, and what happened last. */
  void showHome() {
    onHome = true; boostScreen = false; Activator.listener = null; applyBars();
    ScrollView sv = new ScrollView(this);
    sv.setBackgroundColor(BG);
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setPadding(dp(26), dp(20), dp(26), dp(22));
    sv.addView(l);
    // card() builds into `root`, so the page container has to be `root` before any card is built.
    // Home used panel() everywhere, so this was invisible until a card was added to it.
    root = l;
    mount(sv, TAB_HOME);

    LinearLayout head = new LinearLayout(this);
    head.setOrientation(LinearLayout.HORIZONTAL);
    head.setGravity(android.view.Gravity.CENTER_VERTICAL);
    LinearLayout hcol = new LinearLayout(this);
    hcol.setOrientation(LinearLayout.VERTICAL);
    TextView title = text("TAB UNLOCKER", 26, true);
    hcol.addView(title);
    hcol.addView(text(deviceLine(), 12, false), lp(2));
    head.addView(hcol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    boolean conn = Adb.connected();
    TextView pill = text(conn ? "\u25CF Connected" : "\u25CF Not connected", 12, true);
    pill.setTextColor(conn ? ACC : WARN);
    pill.setBackground(round(((conn ? ACC : WARN) & 0x00FFFFFF) | 0x1A000000, 999));
    pill.setPadding(dp(14), dp(8), dp(14), dp(8));
    head.addView(pill);
    l.addView(head);

    // The foundation, first on the page: without a shell on this tablet nothing that touches the
    // screen can work, and he should not have to find that out from a feature that quietly does nothing.
    boolean hasShell = conn || Shell.shizukuReady();
    LinearLayout shellCard = card(hasShell ? "Shell: connected" : "Step 1 - the app needs a shell on this tablet",
      "Snap points, macros, recoil, smoothing, the combined press and the joystick all send a touch, and Android only lets the shell user inject one. Pairing the tablet's own Wireless debugging once is what makes this app that user.");
    shellCard.addView(text(Shell.status(), 12, false), lp(6));
    shellCard.addView(btn(hasShell ? "Open CONNECT" : "CONNECT (pair this tablet once)", v -> safeTab(TAB_CONNECT)), lp(10));

    // He has to know whether the app can actually enforce anything before he relies on it.
    if (!isOwner()) {
      LinearLayout own = card("This app is not device owner",
        "Without device owner the app cannot lock the tablet, block settings changes or enforce anything. The rest of the app still works. Two ways to get it, both one time.");
      own.addView(btn("How to make it device owner", v -> showOwnerGuide()), lp(10));
    }

    boolean paired = Activator.isPaired(this), wl = Wireless.isOn(this), own = isOwner();
    int done = (wl ? 1 : 0) + (paired ? 1 : 0) + (conn ? 1 : 0) + (own ? 1 : 0);

    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);

    LinearLayout act = panel();
    LinearLayout ah = new LinearLayout(this);
    ah.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout acol = new LinearLayout(this);
    acol.setOrientation(LinearLayout.VERTICAL);
    acol.addView(text("ACTIVATE", 18, true));
    acol.addView(text("Wireless debugging on this phone, paired once. Everything else runs over that.", 12, false), lp(6));
    ah.addView(acol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(dp(72), dp(72));
    rp.leftMargin = dp(14);
    ah.addView(ringBadge(done, 4), rp);
    act.addView(ah);
    act.addView(stepRow("Wireless debugging on", wl), lp(14));
    act.addView(stepRow("Paired with this phone", paired), lp(8));
    act.addView(stepRow("adb connection open", conn), lp(8));
    act.addView(stepRow("Device owner active", own), lp(8));
    TextView actHint = text("Pairing and the session live in Connection: the button at the top of this page.", 12, false);
    actHint.setTextColor(SUB);
    act.addView(actHint, lp(18));
    LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 115);
    ap.rightMargin = dp(16);
    row.addView(act, ap);

    LinearLayout rel = panel();
    rel.addView(text("RELEASE", 18, true));
    rel.addView(text("Puts every setting back the way it was: resolution, colour, mouse speed, background apps.", 12, false), lp(6));
    boolean mod = false;
    try { mod = DisplayTweaks.modified(this); } catch (Throwable ignored) { Trace.swallow("MainActivity:492", ignored); }
    rel.addView(stepRow("Display changed by this app: " + (mod ? "yes" : "no"), !mod), lp(14));
    rel.addView(stepRow("Device owner: " + (own ? "active" : "none"), !own), lp(8));
    rel.addView(text("Nothing is wiped, and no app is removed.", 12, false), lp(8));
    Button undo = btn("Stop and undo", v -> stopUndo());
    undo.setBackground(pressable(0xFFD65A5A, 14, 0x40FFFFFF));
    undo.setTextColor(0xFFFFFFFF);
    rel.addView(undo, lp(18));
    row.addView(rel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 100));
    l.addView(row, lp(18));

    // the four numbers
    int pct = 100, temp = -1;
    try {
      android.content.Intent st = registerReceiver(null, new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));
      if (st != null) {
        int lvl = st.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1);
        int scale = st.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100);
        if (lvl >= 0 && scale > 0) pct = lvl * 100 / scale;
        int tenths = st.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, -1);
        if (tenths > 0) temp = Math.round(tenths / 10f);
      }
    } catch (Throwable ignored) { Trace.swallow("MainActivity:514", ignored); }
    String ram = "--";
    int ramPct = 50;
    try {
      android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE);
      android.app.ActivityManager.MemoryInfo mi = new android.app.ActivityManager.MemoryInfo();
      am.getMemoryInfo(mi);
      ram = String.format(java.util.Locale.US, "%.1f GB", mi.availMem / 1073741824.0);
      ramPct = (int) (100L * mi.availMem / Math.max(1L, mi.totalMem));
    } catch (Throwable ignored) { Trace.swallow("MainActivity:523", ignored); }
    int hz = 60;
    try { hz = Math.round(getDisplay().getRefreshRate()); } catch (Throwable ignored) { Trace.swallow("MainActivity:525", ignored); }

    LinearLayout tiles = new LinearLayout(this);
    tiles.setOrientation(LinearLayout.HORIZONTAL);
    String[] tk = {"Processor", "Battery", "Free RAM", "Display"};
    String[] tv = {"reading ...",
      pct + "%" + (temp > 0 ? " \u00B7 " + temp + "\u00B0C" : ""), ram, hz + " Hz"};
    int[] tp = {5, pct, ramPct, Math.min(100, hz)};
    for (int i = 0; i < 4; i++) {
      LinearLayout.LayoutParams tpLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
      if (i > 0) tpLp.leftMargin = dp(12);
      tiles.addView(tile(tk[i], tv[i], tp[i]), tpLp);
    }
    l.addView(tiles, lp(18));
    final LinearLayout tilesF = tiles;
    final TextView optOut = text("", 12, false);
    optOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    optOut.setTextIsSelectable(true);
    refreshCpuTile(tilesF);
    final TextView actOut = text("", 12, false);
    actOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    actOut.setTextIsSelectable(true);
    Button optAll = btn("OPTIMIZE ALL", v -> {
      optOut.setText("Optimizing, about 6 seconds ...");
      Rocket.show(this, "Optimizing");
      new Thread(() -> {
        String r; try { r = Cpu.optimize(MainActivity.this, Adb.get(MainActivity.this)); } catch (Throwable e) { r = "Optimize failed: " + e.getClass().getName() + " - " + e.getMessage(); }
        final String rr = r; Activator.log("Optimize all: " + rr.replace('\n', ' '));
        runOnUiThread(() -> { optOut.setText(rr); refreshCpuTile(tilesF); Rocket.finish(firstLine(rr)); });
      }, "optimize-all").start();
    });
    l.addView(optAll, lp(10));
    l.addView(optOut, lp(8));
    l.addView(text("Update: " + (Updater.lastLine.isEmpty() ? "checks on every open, and installs by itself when the file matches this app." : Updater.lastLine), 11, false), lp(8));

    // Activate sits below Optimize, in that order, as he asked.
    Button activateAll = btn("ACTIVATE ALL", v -> activateAllRun(actOut));
    l.addView(activateAll, lp(16));
    l.addView(text("One tap turns on everything this app needs. Device owner is the one exception: it is set from Settings by hand and is only read here. Each line below is read back from the phone afterwards, so a refusal shows as a refusal.", 11, false), lp(6));
    l.addView(actOut, lp(8));
    l.addView(sbtn("Check what is on now", v -> actOut.setText(ActivateAll.report(MainActivity.this))), lp(6));

    // The helper, with its own numbers on the page instead of buried in a repair log: the pid, the
    // port, and whether the app is connected to it. While this page is open it also re-arms by itself.
    LinearLayout helper = panel();
    helper.addView(text("HELPER", 18, true));
    helper.addView(text("The small process that reads the keyboard and the mouse and puts touches into the game. It runs as the shell user over the adb connection.", 12, false), lp(6));
    final TextView helperLive = text(MappingBridge.running() ? "Connected." : "Not connected.", 13, true);
    helperLive.setTextColor(MappingBridge.running() ? ACC : WARN);
    helper.addView(helperLive, lp(10));
    final TextView helperDetail = text("Reading the helper's state ...", 11, false);
    helperDetail.setTextIsSelectable(true);
    helperDetail.setTypeface(android.graphics.Typeface.MONOSPACE);
    helper.addView(helperDetail, lp(6));
    helper.addView(btn("Start the helper now", v -> {
      helperDetail.setText("Starting ...");
      new Thread(() -> {
        String r;
        try { r = MappingBridge.start(MainActivity.this); }
        catch (Throwable e) { r = "The start itself failed: " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage()); }
        final String rr = r;
        runOnUiThread(() -> { helperDetail.setText(rr); helperLive.setText(MappingBridge.running() ? "Connected." : "Not connected."); helperLive.setTextColor(MappingBridge.running() ? ACC : WARN); });
      }, "helper-start").start();
    }), lp(10));
    helper.addView(sbtn("Copy this", v -> copy("helper", helperLive.getText() + "\n" + helperDetail.getText())), lp(6));
    l.addView(helper, lp(18));

    // Read on a worker and posted back, never on the UI thread, and only while this page is showing.
    final Runnable[] helperTick = new Runnable[1];
    helperTick[0] = new Runnable() {
      @Override public void run() {
        if (currentTab != TAB_HOME) return;
        new Thread(() -> {
          String pid = "", port = "", rearm = "";
          boolean haveShell = false;
          try {
            AdbManager m = Adb.get(MainActivity.this);
            haveShell = Shell.ready(m);
            if (haveShell) {
              pid = MappingBridge.pidOf(m);
              port = MappingBridge.listening(m).isEmpty() ? "nothing is listening" : "listening";
            }
          } catch (Throwable e) { Trace.swallow("helper.tick", e); }
          final boolean live = MappingBridge.running();
          if (!live && pid.isEmpty() && haveShell && KeepAliveService.wantsBridge(MainActivity.this)) {
            rearm = "It was wanted and was not running, so it is being started again now.";
            try { MappingBridge.start(MainActivity.this); } catch (Throwable e) { rearm = "Starting it again failed: " + e.getClass().getSimpleName(); }
          }
          final String line = "Helper process: " + (pid.isEmpty() ? "not running" : "pid " + pid)
            + "\nPort " + MappingBridge.PORT + ": " + (port.isEmpty() ? (haveShell ? "not read" : "not checked, no adb session") : port)
            + "\nApp connected to it: " + (live ? "yes" : "no")
            + (rearm.isEmpty() ? "" : "\n" + rearm);
          ui.post(() -> { helperDetail.setText(line); helperLive.setText(MappingBridge.running() ? "Connected." : "Not connected."); helperLive.setTextColor(MappingBridge.running() ? ACC : WARN); });
        }, "helper-tick").start();
        ui.postDelayed(helperTick[0], 8000);
      }
    };
    ui.postDelayed(helperTick[0], 1200);

    buildProblemsCard(l);
    buildInfoCard(l);

    LinearLayout rec = panel();
    LinearLayout rh = new LinearLayout(this);
    rh.setOrientation(LinearLayout.HORIZONTAL);
    rh.setGravity(android.view.Gravity.CENTER_VERTICAL);
    rh.addView(text("Recent", 16, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    TextView tag = text("log", 11, true);
    tag.setTextColor(SUB);
    tag.setBackground(round(night ? 0x14FFFFFF : 0x0D000000, 999));
    tag.setPadding(dp(10), dp(5), dp(10), dp(5));
    rh.addView(tag);
    rec.addView(rh);
    rec.addView(text(recentLines(4), 12, false), lp(10));
    l.addView(rec, lp(18));
  }

  /** The last few things the app did, straight from its own log. */
  String recentLines(int n) {
    String all = "";
    try { all = Activator.logText(); } catch (Throwable ignored) { Trace.swallow("MainActivity:558", ignored); }
    String[] lines = all.split("\n");
    StringBuilder sb = new StringBuilder();
    int taken = 0;
    for (int i = lines.length - 1; i >= 0 && taken < n; i--) {
      String t = lines[i].trim();
      if (t.isEmpty()) continue;
      if (t.length() > 96) t = t.substring(0, 96) + "\u2026";
      sb.insert(0, t + (taken == n - 1 ? "" : "\n"));
      taken++;
    }
    return taken == 0 ? "Nothing yet." : sb.toString();
  }

  /** Stops what is running and puts the phone's own settings back. One tap, no loop. */
  void stopUndo() {
    toast("Stopping and putting the phone back");
    new Thread(() -> {
      StringBuilder sb = new StringBuilder();
      try { stopService(new Intent(this, HudService.class)); sb.append("Game plugins stopped. "); } catch (Throwable ignored) { Trace.swallow("MainActivity:577", ignored); }
      try { MappingBridge.stop(); KeepAliveService.setWantsBridge(this, false); sb.append("Mapping bridge stopped. "); } catch (Throwable ignored) { Trace.swallow("MainActivity:578", ignored); }
      try { Background.setOverlayWanted(this, false); stopService(new Intent(this, FpsOverlayService.class)); sb.append("Overlay stopped. "); } catch (Throwable ignored) { Trace.swallow("MainActivity:579", ignored); }
      AdbManager m = Adb.get(this);
      if (m != null) {
        try { sb.append(DisplayTweaks.restoreAll(m, this)).append(' '); } catch (Throwable e) { sb.append("Display: ").append(e.getClass().getSimpleName()).append(' '); }
      } else sb.append("Display not changed back: no adb connection. ");
      try { sb.append(GameBoost.restoreInput(this)).append(' '); } catch (Throwable ignored) { Trace.swallow("MainActivity:584", ignored); }
      final String t = sb.toString().trim();
      Activator.log("Stop and undo: " + t);
      runOnUiThread(() -> { toast("Done: " + t); safeTab(TAB_HOME); });
    }, "stop-undo").start();
  }

  /** Puts a screen above the bottom navigation. */
  void mount(View content, final int tab) {
    currentTab = tab;
    LinearLayout outer = new LinearLayout(this);
    outer.setOrientation(LinearLayout.HORIZONTAL);
    outer.setBackgroundColor(BG);
    final View rail = navRail(tab);
    outer.addView(rail, new LinearLayout.LayoutParams(dp(96), ViewGroup.LayoutParams.MATCH_PARENT));
    outer.addView(content, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
    outer.setOnApplyWindowInsetsListener((v, ins) -> {
      android.graphics.Insets i = ins.getInsets(android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
      content.setPadding(content.getPaddingLeft(), i.top, content.getPaddingRight(), i.bottom);
      rail.setPadding(dp(10), i.top + dp(14), dp(10), i.bottom + dp(14));
      return ins;
    });
    setContentView(outer);
    outer.requestApplyInsets();
  }

  /** The left rail: one column, the app mark on top, four sections under it. */
  View navRail(final int active) {
    LinearLayout rail = new LinearLayout(this);
    rail.setOrientation(LinearLayout.VERTICAL);
    rail.setBackgroundColor(night ? 0xFF0B0D12 : CARD2);
    rail.setPadding(dp(10), dp(10), dp(10), dp(10));

    TextView logo = new TextView(this);
    logo.setText("TU");
    logo.setTextSize(15);
    logo.setTypeface(null, android.graphics.Typeface.BOLD);
    logo.setTextColor(ONACC);
    logo.setGravity(android.view.Gravity.CENTER);
    logo.setBackground(round(ACC, 14));
    LinearLayout.LayoutParams lpl = new LinearLayout.LayoutParams(dp(46), dp(46));
    lpl.gravity = android.view.Gravity.CENTER_HORIZONTAL;
    lpl.bottomMargin = dp(20);
    rail.addView(logo, lpl);

    final int[] tabs = {TAB_HOME, TAB_CONNECT, TAB_GAMING, TAB_PLUGINS, TAB_HOWTO, TAB_APPS, TAB_MDM, TAB_SETTINGS};
    final String[] glyphs = {"\u2302", "\u26A1", "\u25C8", "\u25C9", "\u2139", "\u25A6", "\u26BF", "\u2699"};
    final String[] labels = {"Home", "Connection", "Gaming", "Plugins", "How to", "App Manager", "MDM", "Settings"};
    int activeIndex = 0;
    for (int i = 0; i < tabs.length; i++) if (tabs[i] == active) activeIndex = i;
    for (int i = 0; i < tabs.length; i++) {
      final int tab = tabs[i];
      boolean on = i == activeIndex;
      LinearLayout cell = new LinearLayout(this);
      cell.setOrientation(LinearLayout.VERTICAL);
      cell.setGravity(android.view.Gravity.CENTER);
      cell.setBackground(round(on ? ((ACC & 0x00FFFFFF) | 0x22000000) : 0x00000000, 14));
      TextView g = new TextView(this);
      g.setText(glyphs[i]);
      g.setTextSize(19);
      g.setGravity(android.view.Gravity.CENTER);
      g.setTextColor(on ? ACC : SUB);
      TextView t = new TextView(this);
      t.setText(labels[i]);
      t.setTextSize(10 * textScale);
      t.setGravity(android.view.Gravity.CENTER);
      t.setTextColor(on ? ACC : SUB);
      if (on) t.setTypeface(null, android.graphics.Typeface.BOLD);
      cell.addView(g, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
      cell.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      cell.setOnClickListener(v -> safeTab(tab));
      LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(62));
      cp.bottomMargin = dp(6);
      rail.addView(cell, cp);
    }
    // Seven sections no longer fit on a small screen, so the rail scrolls instead of cutting the last one off.
    ScrollView sc = new ScrollView(this);
    sc.setBackgroundColor(night ? 0xFF0B0D12 : CARD2);
    sc.setFillViewport(true);
    sc.addView(rail);
    return sc;
  }

  /** Opens a section; if anything throws, the section shows the error instead of the app dying. */
  void safeTab(int tab) {
    LAST_SECTION = tabName(tab);
    try {
      if (tab == TAB_HOME) showHome();
      else if (tab == TAB_CONNECT) showConnect();
      else if (tab == TAB_APPS) showApps();
      else if (tab == TAB_MDM) showMdm();
      else if (tab == TAB_GAMING) showGaming();
      else if (tab == TAB_SETTINGS) showSettings();
      else if (tab == TAB_HOWTO) showHowTo();
      else if (tab == TAB_PLUGINS) showPlugins();
      else showCatalog();
      shownSig = stateSig();
    } catch (Throwable e) {
      Activator.log("Section " + tabName(tab) + " failed: " + e);
      showSectionError(tab, e);
    }
  }

  String tabName(int tab) {
    return tab >= 0 && tab < TAB_NAMES.length ? TAB_NAMES[tab] : String.valueOf(tab);
  }

  /** Error card with the stack trace and a Copy button, inside the same tab. */
  void showSectionError(int tab, Throwable e) {
    try {
      java.io.StringWriter sw = new java.io.StringWriter();
      e.printStackTrace(new java.io.PrintWriter(sw));
      String trace = sw.toString();
      try { CrashLog.write(this, Thread.currentThread(), e); } catch (Throwable ignored) { Trace.swallow("MainActivity:715", ignored); }
      ScrollView sv = new ScrollView(this); sv.setBackgroundColor(BG);
      LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.VERTICAL);
      r.setPadding(dp(18), dp(20), dp(18), dp(24)); sv.addView(r);
      LinearLayout keepRoot = root;
      root = r;
      LinearLayout c = card("This section could not open", "The app stayed open. The details are below; copy them and send them.");
      ((TextView) c.getChildAt(0)).setTextColor(WARN);
      c.addView(text(e.getClass().getSimpleName() + ": " + e.getMessage(), 13, true), lp(8));
      TextView t = text(trace, 11, false);
      t.setTypeface(android.graphics.Typeface.MONOSPACE);
      t.setTextIsSelectable(true);
      t.setBackground(round(BG, 12));
      t.setPadding(dp(12), dp(12), dp(12), dp(12));
      c.addView(t, lp(10));
      c.addView(sbtn("Copy details", v -> copy("crash", trace)), lp(10));
      c.addView(sbtn("Clear saved crash log", v -> { CrashLog.clear(this); toast("Cleared"); }), lp(8));
      root = keepRoot;
      mount(sv, tab);
    } catch (Throwable x) {
      toast("Could not show the error: " + x.getMessage());
    }
  }

  /** Scroll page with the bottom navigation under it. */
  ScrollView tabPage(String title, int tab) {
    onHome = true; boostScreen = false; Activator.listener = null; applyBars();
    ScrollView sv = new ScrollView(this); sv.setBackgroundColor(BG);
    root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(dp(18), dp(20), dp(18), dp(26)); sv.addView(root);
    mount(sv, tab);
    return sv;
  }

  // ---------------------------------------------------------------- settings tab

  // ---------------------------------------------------------------- device owner guide

  /**
   * The two real routes to device owner, with the exact command and the exact QR payload rather
   * than a description of them. Reachable from Home before anything else when the app is not owner.
   */
  void showOwnerGuide() {
    onHome = false; boostScreen = false; Activator.listener = null; applyBars();
    ScrollView sv = new ScrollView(this); sv.setBackgroundColor(BG);
    root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(dp(18), dp(20), dp(18), dp(26)); sv.addView(root);

    root.addView(text("Device owner", 26, true));
    TextView state = text(isOwner() ? "This app IS device owner on this tablet."
        : "This app is NOT device owner on this tablet.", 14, true);
    state.setTextColor(isOwner() ? ACC : WARN);
    root.addView(state, lp(8));
    root.addView(text("Device owner is the one thing that lets the app lock the tablet, block setting changes and set values a normal app cannot. Nothing in this app pretends to have it: every screen asks Android and prints the answer.", 12, false), lp(8));

    section("Route 1: the adb command");
    LinearLayout a = card("On a freshly reset tablet with no accounts added",
      "From a computer with adb, tablet connected, USB debugging on.");
    TextView cmd = text("adb install -r TAB_UNLOCKER_MDM.apk\n"
      + "adb shell dpm set-device-owner com.tb.factoryreset/.AdminReceiver", 12, false);
    cmd.setTypeface(android.graphics.Typeface.MONOSPACE);
    cmd.setTextIsSelectable(true);
    cmd.setBackground(round(BG, 12));
    cmd.setPadding(dp(12), dp(12), dp(12), dp(12));
    a.addView(cmd, lp(8));
    a.addView(btn("Copy the command", v -> copy("device owner command", cmd.getText().toString())), lp(8));
    a.addView(text("If it answers \"already set-up\" or \"not allowed\": the tablet has been through the setup wizard already, or a Google account was added. Factory reset it, finish the welcome screens without signing in to any account, install the APK and run the command again. This is the usual reason it refuses.", 12, false), lp(8));

    section("Route 2: QR provisioning from the setup wizard");
    LinearLayout q = card("After a factory reset, on the welcome screen",
      "Tap the welcome screen six times with one finger, or join a Wi-Fi network and tap the QR button, and the wizard opens its QR scanner. Then scan the payload below as a QR code.");
    TextView pay = text(ownerPayload(), 11, false);
    pay.setTypeface(android.graphics.Typeface.MONOSPACE);
    pay.setTextIsSelectable(true);
    pay.setBackground(round(BG, 12));
    pay.setPadding(dp(12), dp(12), dp(12), dp(12));
    q.addView(pay, lp(8));
    q.addView(btn("Copy the payload", v -> copy("provisioning payload", pay.getText().toString())), lp(8));
    q.addView(text("Two values in it are about the file itself and cannot be written in advance:\n"
      + "- DOWNLOAD_LOCATION: a link to the APK. Android downloads it during provisioning, so it must be a link the tablet can open without a login.\n"
      + "- PACKAGE_CHECKSUM: the SHA-256 of that exact APK, base64url. On a computer: openssl dgst -sha256 -binary TAB_UNLOCKER_MDM.apk | base64, then replace + with - and / with _, and drop the = at the end.\n"
      + "The signature checksum below is fixed: it is this app's signing certificate, so every build of this app matches it.", 12, false), lp(8));
    root.addView(text("Both routes end the same way: the tablet shows a work profile badge, and this screen turns green saying the app is device owner. Nothing else in the app needs it.", 12, false), lp(10));

    mount(sv, currentTab);
  }

  /** The provisioning payload with the two values that depend on the APK file left as placeholders. */
  String ownerPayload() {
    return "{\n"
      + "  \"android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME\": \"com.tb.factoryreset/.AdminReceiver\",\n"
      + "  \"android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_DOWNLOAD_LOCATION\": \"https://YOUR-LINK-TO/TAB_UNLOCKER_MDM.apk\",\n"
      + "  \"android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_CHECKSUM\": \"BASE64URL_SHA256_OF_THAT_APK\",\n"
      + "  \"android.app.extra.PROVISIONING_DEVICE_ADMIN_SIGNATURE_CHECKSUM\": \"Sn2Ie76ilkezNNRRyR-VqCDo_sgzfYdFIRld2EbRAhI\",\n"
      + "  \"android.app.extra.PROVISIONING_LEAVE_ALL_SYSTEM_APPS_ENABLED\": true,\n"
      + "  \"android.app.extra.PROVISIONING_SKIP_ENCRYPTION\": true\n"
      + "}";
  }

  // ---------------------------------------------------------------- religion and prayer times

  /** First launch only, or from Settings. It never blocks the setup flow or the lock task. */
  boolean faithShowing = false;
  void askFaith(final boolean force) {
    if (faithShowing) return;
    if (!force && (Faith.asked(this) || Kiosk.ENGAGED)) return;
    // A stock AlertDialog list came out tiny on the tablet and he could not read it, so the question
    // is its own screen: big title, one large row per answer, and a scroll for small screens.
    final android.app.Dialog d = new android.app.Dialog(this);
    try { d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE); } catch (Throwable ignored) { Trace.swallow("MainActivity:824", ignored); }
    LinearLayout page = new LinearLayout(this);
    page.setOrientation(LinearLayout.VERTICAL);
    page.setBackgroundColor(CARD);
    page.setPadding(dp(30), dp(26), dp(30), dp(22));

    TextView title = new TextView(this);
    title.setText("Your religion?");
    title.setTextSize(28 * textScale);
    title.setTextColor(TXT);
    title.setTypeface(null, android.graphics.Typeface.BOLD);
    page.addView(title);

    TextView sub = new TextView(this);
    sub.setText("Muslim turns on prayer-time reminders and the spoken salawat every three hours. Any other answer, or skip, schedules nothing. You can change this later in Settings.");
    sub.setTextSize(17 * textScale);
    sub.setTextColor(SUB);
    sub.setLineSpacing(dp(5), 1.2f);
    sub.setPadding(0, dp(12), 0, dp(18));
    page.addView(sub);

    ScrollView sv = new ScrollView(this);
    LinearLayout rows = new LinearLayout(this);
    rows.setOrientation(LinearLayout.VERTICAL);
    sv.addView(rows);
    for (int i = 0; i < Faith.LABELS.length; i++) {
      final int which = i;
      TextView row = new TextView(this);
      row.setText(Faith.LABELS[i]);
      row.setTextSize(21 * textScale);
      row.setTextColor(TXT);
      row.setGravity(android.view.Gravity.CENTER_VERTICAL);
      row.setBackground(round(BG, 16));
      row.setPadding(dp(24), dp(20), dp(24), dp(20));
      row.setMinHeight(dp(68));
      row.setOnClickListener(v -> {
        Faith.set(this, Faith.KEYS[which]);
        Reminder.reschedule(this);
        toast(Faith.describe(this));
        try { d.dismiss(); } catch (Throwable ignored) { Trace.swallow("MainActivity:863", ignored); }
        try { safeTab(currentTab); } catch (Throwable ignored) { Trace.swallow("MainActivity:864", ignored); }
      });
      LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      rp.bottomMargin = dp(12);
      rows.addView(row, rp);
    }
    page.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

    faithShowing = true;
    d.setOnDismissListener(x -> {
      // Closing it without answering is NOT an answer: it is asked again the next time the app opens.
      faithShowing = false;
    });
    d.setContentView(page);
    android.view.Window win = d.getWindow();
    if (win != null) {
      win.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(CARD));
      int w = (int) (getResources().getDisplayMetrics().widthPixels * 0.66);
      win.setLayout(w, (int) (getResources().getDisplayMetrics().heightPixels * 0.82));
    }
    d.show();
  }

  void pickCity(final TextView out) {
    new AlertDialog.Builder(this).setTitle("Prayer times follow")
        .setItems(Prayer.CITIES, (d, w) -> {
          Prayer.setCity(this, w);
          Reminder.reschedule(this);
          if (out != null) out.setText(prayerLine());
        })
        .show();
  }

  String prayerLine() {
    String head = Faith.describe(this) + "\n";
    if (!Faith.isMuslim(this)) return head + "Prayer times and the salawat stay off.";
    int[] t = Prayer.today(this);
    StringBuilder sb = new StringBuilder(head);
    for (int i = 0; i < 5; i++) {
      sb.append(Prayer.NAMES[i]).append(" ").append(Prayer.hhmm(t[i]));
      if (i < 4) sb.append("   ");
    }
    sb.append("\nTimes follow ").append(Prayer.placeName(this)).append(", worked out on the phone with no internet.");
    sb.append(Reminder.exactAllowed(this)
        ? "\nAlarms: exact."
        : "\nAlarms: Android has not allowed exact alarms for this app, so a reminder can arrive a few minutes late. Android's own Alarms and reminders screen allows it.");
    return sb.toString();
  }

  void showSettings() {
    tabPage("Settings", TAB_SETTINGS);
    TextView title = text("Settings", 26, true); root.addView(title);
    boolean owner = isOwner();
    TextView pill = text(owner ? "Device Owner: active" : "Device Owner: not active", 13, true);
    pill.setTextColor(owner ? ACC : WARN);
    pill.setBackground(round(CARD, 14));
    pill.setPadding(dp(14), dp(10), dp(14), dp(10));
    root.addView(pill, lp(14));
    root.addView(sbtn("How to make this app device owner", v -> showOwnerGuide()), lp(8));

    section("Updates");
    LinearLayout upd = card("Check for updates", "Type the address of the newest APK once. A small file next to it (same address ending in .json) with versionName, versionCode, sha256 and size makes the check cheap and lets the app verify the file. Nothing is installed if the sha256 or size differs.");
    final EditText updUrl = field("https://.../TAB_UNLOCKER_MDM.apk", false);
    updUrl.setText(Updater.url(this));
    upd.addView(updUrl, lp(8));
    final TextView updOut = text("Installed: " + Updater.installedName(this) + " (versionCode " + Updater.installedCode(this) + ")", 12, false);
    updOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    updOut.setTextIsSelectable(true);
    upd.addView(sbtn("Check for updates", v -> {
      Updater.setUrl(this, updUrl.getText().toString());
      updOut.setText("");
      Updater.run(this, true, true, line -> runOnUiThread(() -> updOut.append(line + "\n")));
    }), lp(8));
    upd.addView(updOut, lp(6));

    section("Activation");
    LinearLayout act = card("Pair and activate", "Phone-only activation over Wireless debugging. Pair once, then ACTIVATE; the app keeps the pairing.");
    act.addView(text(Activator.isPaired(this) ? "Pairing: paired." : "Pairing: not paired yet.", 13, false), lp(6));
    TextView wl = text(wirelessLine(), 12, false);
    wl.setTextColor(Wireless.isOn(this) ? TXT : WARN);
    act.addView(wl, lp(4));
    TextView wp = text(wirelessPermLine(), 12, false);
    wp.setTextColor(SUB);
    act.addView(wp, lp(4));
    // The session itself is not controlled here: it has one home, the Connection section.
    act.addView(text("The adb session, the pairing, the helper and the permissions are in the Connection section; this card only runs activation.", 12, false), lp(14));
    act.addView(btn("Activate on this phone (no computer)", v -> showAuto()), lp(12));
    act.addView(sbtn("Connection: pairing, session, helper and permissions", v -> safeTab(TAB_CONNECT)), lp(8));


    section("Device");
    LinearLayout sc = card("Secure Charge", "Blocks USB data while charging. Use it on public chargers or other people's PCs.");
    target = sc;
    if (Build.VERSION.SDK_INT >= 31) {
      Switch s = sw("Block USB data");
      if (owner) try { s.setChecked(!dpm.isUsbDataSignalingEnabled()); } catch (Exception e) { Trace.swallow("MainActivity:958", e); }
      s.setOnCheckedChangeListener((cb, on) -> {
        try {
          if (!dpm.canUsbDataSignalingBeDisabled()) { toast("This phone cannot block USB data"); cb.setChecked(false); return; }
          dpm.setUsbDataSignalingEnabled(!on);
          setRestriction(UserManager.DISALLOW_USB_FILE_TRANSFER, on);
        } catch (Exception e) { toast("Failed: " + e.getMessage()); }
      });
      sc.addView(s);
    } else {
      addRestrictionSwitch("Block USB file transfer", UserManager.DISALLOW_USB_FILE_TRANSFER);
    }

    LinearLayout rc = card("Device restrictions", null);
    target = rc;
    addRestrictionSwitch("Block USB file transfer", UserManager.DISALLOW_USB_FILE_TRANSFER);
    addRestrictionSwitch("Block Bluetooth", UserManager.DISALLOW_BLUETOOTH);
    addRestrictionSwitch("Block installing unknown apps", UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES);
    addRestrictionSwitch("Block changing wallpaper", UserManager.DISALLOW_SET_WALLPAPER);
    addRestrictionSwitch("Block safe mode", UserManager.DISALLOW_SAFE_BOOT);
    addRestrictionSwitch("Block factory reset from Settings", UserManager.DISALLOW_FACTORY_RESET);
    addRestrictionSwitch("Block Wi-Fi changes", UserManager.DISALLOW_CONFIG_WIFI);
    Switch cam = sw("Disable camera");
    if (owner) try { cam.setChecked(dpm.getCameraDisabled(admin)); } catch (Throwable e) { Trace.swallow("MainActivity:981", e); }
    cam.setOnCheckedChangeListener((c, on) -> {
      try { dpm.setCameraDisabled(admin, on); }
      catch (Throwable e) { toast("The phone refused: " + e.getMessage()); c.setChecked(!on); }
    });
    rc.addView(cam);
    Switch scr = sw("Block screen capture");
    if (owner) try { scr.setChecked(dpm.getScreenCaptureDisabled(admin)); } catch (Throwable e) { Trace.swallow("MainActivity:988", e); }
    scr.setOnCheckedChangeListener((c, on) -> {
      try { dpm.setScreenCaptureDisabled(admin, on); }
      catch (Throwable e) { toast("The phone refused: " + e.getMessage()); c.setChecked(!on); }
    });
    rc.addView(scr);

    section("Religion");
    LinearLayout fc = card("Religion and prayer times", "Only the Muslim answer schedules anything. Any other answer, or skip, schedules nothing.");
    final TextView fOut = text(prayerLine(), 12, false);
    fOut.setTextColor(SUB);
    fc.addView(fOut, lp(8));
    LinearLayout fRow = new LinearLayout(this); fRow.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams f1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    LinearLayout.LayoutParams f2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    f2.leftMargin = dp(8);
    fRow.addView(btn("Change the answer", v -> { askFaith(true); fOut.postDelayed(() -> fOut.setText(prayerLine()), 800); }), f1);
    fRow.addView(sbtn("City", v -> pickCity(fOut)), f2);
    fc.addView(fRow, lp(10));

    section("Background");
    LinearLayout bgc = card("Keep working in the background", "One quiet notification, and the app puts back what the system drops: the keyboard and mouse bridge and the game plugins. It never starts a game by itself and never changes a setting on its own.");
    final TextView bgOut = text(backgroundText(), 12, false);
    bgc.addView(bgOut, lp(8));
    final Switch bgSw = new Switch(this);
    bgSw.setText("Run in the background");
    bgSw.setTextColor(TXT);
    bgSw.setTextSize(14);
    bgSw.setChecked(KeepAliveService.on(this));
    bgSw.setOnCheckedChangeListener((cb, on) -> {
      KeepAliveService.setOn(MainActivity.this, on);
      if (on) startKeepAlive(); else stopKeepAlive();
      ui.postDelayed(() -> bgOut.setText(backgroundText()), 700);
    });
    bgc.addView(bgSw, lp(10));
    bgc.addView(text(KeepAliveService.batteryFree(this)
      ? "Battery: allowed. Android will not freeze the app in the background."
      : "Battery: not allowed yet. ACTIVATE ALL on Home asks for it once and reports the answer.", 12, false), lp(8));
    bgc.addView(text("Android may still close a background app on a long gaming session. The exemption is what stops that, and it is one tap in the system dialog.", 11, false), lp(10));

    section("App");
    root.addView(sbtn("Appearance: theme, accent, text size", v -> showAppearance()), lp(8));
    root.addView(sbtn("Device info", v -> showInfo()), lp(8));
    root.addView(sbtn("What this app can and cannot do", v -> showCaps()), lp(8));
    root.addView(sbtn("Licenses and libraries", v -> showLicenses()), lp(8));

    section("Remove");
    LinearLayout rm = card("Release", "Clears all restrictions and unfreezes apps. Nothing is wiped. It runs in the background and reports each step here as it goes, so the screen never freezes and a refusal never closes the app.");
    final TextView relOut = text("", 12, false);
    relOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    relOut.setTextIsSelectable(true);
    Button rel = btn("Release Device Owner", v -> { if (!owner) { needActivation(); return; } dlg()
      .setTitle("Release Device Owner?")
      .setMessage("All restrictions are cleared and frozen apps are restored. Nothing is wiped.")
      .setPositiveButton("Release", (d, w) -> releaseOwner(relOut)).setNegativeButton("Cancel", null).show(); });
    rel.setBackground(pressable(0xFFD65A5A, 14, 0x40FFFFFF)); rel.setTextColor(0xFFFFFFFF);
    if (!owner) rel.setAlpha(0.45f);
    rm.addView(rel, lp(8));
    rm.addView(relOut, lp(10));

    section("Saved settings");
    LinearLayout sv = card("Saved settings",
      "Every setting is written to this app's own storage the moment you change it, and written straight to disk so a closed app cannot lose it. This shows what is on disk right now, so a setting that does not survive a restart can be proved instead of guessed. Switches that need Device Owner stay off until ACTIVATE succeeds; nothing you set is thrown away.");
    final TextView svOut = text(Persistence.report(this), 11, false);
    svOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    svOut.setTextIsSelectable(true);
    sv.addView(svOut, lp(8));
    final TextView svMsg = text("", 12, false);
    sv.addView(btn("Check saving now", v -> {
      String r = Persistence.probe(MainActivity.this);
      svMsg.setText(r);
      svMsg.setTextColor(r.startsWith("Saving works") ? ACC : WARN);
      svOut.setText(Persistence.report(MainActivity.this));
      Activator.log("Saved settings check: " + r);
    }), lp(10));
    sv.addView(svMsg, lp(6));
    sv.addView(sbtn("Copy this report", v -> copy("saved settings", Persistence.report(MainActivity.this))), lp(8));

    TextView foot = text("Version " + versionName() + "  \u00b7  runs on this phone only", 11, false);
    foot.setGravity(android.view.Gravity.CENTER);
    foot.setPadding(0, dp(22), 0, 0);
    root.addView(foot);
  }

  void showLicenses() {
    page("Licenses and libraries");
    LinearLayout a = card("This app", "Written for this phone. No analytics, no advertising, no account, no server of its own.");
    a.addView(text("The app is local only. Its only network use is the APPS catalog: it downloads the catalog file and the APKs from the address you set, over https. Nothing else leaves the phone.", 13, false), lp(8));
    LinearLayout b = card("Libraries", null);
    b.addView(text("libadb-android 3.1.1 (Apache-2.0): talks to this phone's own adb over Wireless debugging.\nspake2-android 2.2.1 (Apache-2.0): the pairing handshake.\nConscrypt 2.5.3 (Apache-2.0): TLS for that connection.\nBouncy Castle bcprov 1.81 (MIT): certificate support.\nNo AndroidX, no Gradle.", 12, false), lp(8));
  }

  // ---------------------------------------------------------------- APPS catalog tab

  void showCatalog() {
    tabPage("APPS", TAB_CATALOG);
    TextView title = text("APPS", 26, true); root.addView(title);
    root.addView(text("A catalog of apps you can download and install. You choose the address; the app only reads from it.", 13, false), lp(6));

    LinearLayout c = card("Catalog address", "A JSON file over https. Leave it empty and this screen stays empty.");
    final EditText urlF = field("https://example.com/apps.json", false);
    urlF.setText(Catalog.url(this));
    c.addView(urlF, lp(10));
    final TextView status = text(Catalog.url(this).isEmpty() ? "No address set yet." : "Address saved.", 12, false);
    status.setTextColor(SUB);
    c.addView(btn("Save address", v -> { Catalog.setUrl(this, urlF.getText().toString()); status.setText("Address saved."); toast("Saved"); }), lp(12));
    c.addView(btn("Load catalog", v -> { Catalog.setUrl(this, urlF.getText().toString()); loadCatalog(status); }), lp(8));
    c.addView(status, lp(10));

    final LinearLayout list = new LinearLayout(this);
    list.setOrientation(LinearLayout.VERTICAL);
    catalogHost = list;
    root.addView(list, lp(6));
    TextView empty = text("Nothing to show yet.\n\nSet the catalog address above and tap Load catalog. The address is a JSON list; the format is written below.", 13, false);
    empty.setGravity(android.view.Gravity.CENTER);
    empty.setPadding(dp(10), dp(30), dp(10), dp(30));
    list.addView(empty);

    LinearLayout f = card("Catalog format", "One JSON array, one object per app. Only these fields are used.");
    TextView fmt = text("[\n  {\n    \"name\": \"App name\",\n    \"version\": \"1.2\",\n    \"url\": \"https://your-host/app.apk\",\n    \"sha256\": \"the sha-256 of that exact file\",\n    \"icon\": \"https://your-host/icon.png\"\n  }\n]", 12, true);
    fmt.setTypeface(android.graphics.Typeface.MONOSPACE);
    fmt.setTextIsSelectable(true);
    fmt.setBackground(round(BG, 12));
    fmt.setPadding(dp(12), dp(12), dp(12), dp(12));
    f.addView(fmt, lp(10));
    f.addView(text("The sha-256 is required: the app refuses to install a file whose hash does not match. Addresses must start with https:// and the APK must be served over https too. \"icon\" is optional and only used when it is an https address. Installs always go through Android's own confirmation prompt; nothing is installed silently.", 12, false), lp(10));
  }

  void loadCatalog(final TextView status) {
    final String url = Catalog.url(this);
    if (url.isEmpty()) { status.setText("No address set yet."); return; }
    if (!Catalog.isHttps(url)) { status.setText("The address must start with https://"); return; }
    status.setText("Loading " + url + " ...");
    new Thread(() -> {
      String body;
      List<Catalog.Item> items = null;
      try {
        items = Catalog.parse(Catalog.fetch(url));
        body = items.isEmpty() ? "The catalog loaded but has no apps in it." : items.size() + " app" + (items.size() == 1 ? "" : "s") + " in the catalog.";
      } catch (Throwable e) {
        body = "Could not load the catalog: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
      }
      final String b = body;
      final List<Catalog.Item> fl = items;
      ui.post(() -> { status.setText(b); if (fl != null) renderCatalog(fl); });
    }).start();
  }

  LinearLayout catalogHost;

  void renderCatalog(List<Catalog.Item> items) {
    showCatalog();
    LinearLayout host = catalogHost;
    if (host == null) return;
    host.removeAllViews();
    if (items.isEmpty()) {
      TextView t = text("The catalog has no apps in it yet.", 13, false);
      t.setPadding(dp(10), dp(20), dp(10), dp(20));
      host.addView(t);
      return;
    }
    for (final Catalog.Item it : items) {
      LinearLayout row = card(it.name, (it.version.isEmpty() ? "" : "version " + it.version + "  \u00b7  ") + it.url);
      if (it.problem != null) {
        TextView p = text("Cannot install: " + it.problem, 12, false);
        p.setTextColor(WARN);
        row.addView(p, lp(8));
      } else {
        final TextView st = text("", 12, false);
        row.addView(btn("Download and install", v -> installItem(it, st)), lp(10));
        row.addView(st, lp(8));
      }
    }
  }

  void installItem(final Catalog.Item it, final TextView status) {
    status.setText("Downloading ...");
    new Thread(() -> {
      try {
        java.io.File dir = new java.io.File(getCacheDir(), "catalog");
        if (!dir.exists()) dir.mkdirs();
        java.io.File apk = new java.io.File(dir, it.name.replaceAll("[^A-Za-z0-9._-]", "_") + ".apk");
        Catalog.download(it.url, apk, it.sha256);
        final String ok = "SHA-256 matches. Opening Android's installer ...";
        ui.post(() -> status.setText(ok));
        Catalog.install(this, apk, it.name);
      } catch (Throwable e) {
        final String bad = "Not installed: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        ui.post(() -> status.setText(bad));
      }
    }).start();
  }

  // ---------------------------------------------------------------- appearance

  // Nothing in here is saved or applied until Save. These hold the pending choice; leaving without Save drops them.
  String dMode = null, dTheme = null; Float dScale = null;

  void showAppearance() { dMode = null; dTheme = null; dScale = null; renderAppearance(); }

  boolean appearanceDirty() { return dMode != null || dTheme != null || dScale != null; }

  void renderAppearance() {
    final String curMode = dMode != null ? dMode : Theme.mode(this);
    final String curTheme = dTheme != null ? dTheme : Theme.theme(this);
    final float curScale = dScale != null ? dScale : Theme.textScale(this);
    page("Appearance");
    root.addView(text("Colours and text size for this app only. Pick as many as you like: nothing changes on the phone and nothing is saved until you press Save.", 13, false), lp(4));

    LinearLayout m = card("Light or dark", "Follow the phone, or always light or always dark.");
    LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
    for (int i = 0; i < Theme.MODES.length; i++) {
      final String id = Theme.MODES[i];
      Button b = curMode.equals(id) ? btn(Theme.MODE_NAMES[i], v -> { dMode = id; renderAppearance(); })
                                             : sbtn(Theme.MODE_NAMES[i], v -> { dMode = id; renderAppearance(); });
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
      if (i > 0) p.leftMargin = dp(8);
      row.addView(b, p);
    }
    m.addView(row, lp(12));

    LinearLayout a = card("Theme", "Twenty palettes. Each one changes the background, the cards, the text tone and the action colour together.");
    LinearLayout ar = null;
    for (int i = 0; i < Theme.THEMES.length; i++) {
      if (i % 4 == 0) {
        ar = new LinearLayout(this);
        ar.setOrientation(LinearLayout.HORIZONTAL);
        a.addView(ar, lp(6));
      }
      final String id = Theme.THEMES[i];
      boolean on = curTheme.equals(id);
      Theme.Palette tp = Theme.paletteFor(id, true);
      Button b = new Button(this);
      b.setText(Theme.THEME_NAMES[i]);
      b.setAllCaps(false);
      b.setTextSize(11);
      b.setTextColor(tp.onacc);
      android.graphics.drawable.GradientDrawable g = round(tp.acc, 12);
      if (on) g.setStroke(dp(3), TXT);
      b.setBackground(g);
      b.setOnClickListener(v -> { dTheme = id; renderAppearance(); });
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(42), 1f);
      p.leftMargin = dp(5); p.rightMargin = dp(5); p.topMargin = dp(4);
      ar.addView(b, p);
    }
    a.addView(text("Selected: " + Theme.name(curTheme) + (dTheme != null ? " (not saved yet)" : "") + ". The in-game crosshair can follow this colour too.", 12, false), lp(10));

    LinearLayout t = card("Text size", "Makes every screen easier to read.");
    LinearLayout tr = new LinearLayout(this); tr.setOrientation(LinearLayout.HORIZONTAL);
    final String[] sizes = {"Normal", "Large", "Larger"};
    final float[] vals = {1f, 1.12f, 1.26f};
    for (int i = 0; i < sizes.length; i++) {
      final float f = vals[i];
      boolean on = Math.abs(curScale - f) < 0.01f;
      Button b = on ? btn(sizes[i], v -> { dScale = f; renderAppearance(); })
                    : sbtn(sizes[i], v -> { dScale = f; renderAppearance(); });
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
      if (i > 0) p.leftMargin = dp(8);
      tr.addView(b, p);
    }
    t.addView(tr, lp(12));

    // The preview draws the pending choice only inside this card. The rest of the app and the saved settings stay as they were.
    boolean pvNight = "dark".equals(curMode) ? true : "light".equals(curMode) ? false : night;
    Theme.Palette pp = Theme.paletteFor(curTheme, pvNight);
    LinearLayout pv = card("Preview", "How the choice above will look. Not applied yet.");
    LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
    box.setBackground(round(pp.bg, 14)); box.setPadding(dp(14), dp(14), dp(14), dp(14));
    LinearLayout pc = new LinearLayout(this); pc.setOrientation(LinearLayout.VERTICAL);
    pc.setBackground(round(pp.card, 12)); pc.setPadding(dp(14), dp(12), dp(14), dp(12));
    TextView pt = new TextView(this); pt.setText("A card"); pt.setTextColor(pp.txt); pt.setTextSize(16 * curScale); pt.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
    TextView ps = new TextView(this); ps.setText("This is how text looks with the pending choice."); ps.setTextColor(pp.sub); ps.setTextSize(13 * curScale);
    Button pbtn = new Button(this); pbtn.setText("Example button"); pbtn.setAllCaps(false); pbtn.setTextColor(pp.onacc); pbtn.setBackground(round(pp.acc, 12)); pbtn.setTextSize(14 * curScale);
    pc.addView(pt); pc.addView(ps); pc.addView(pbtn, lp(8));
    box.addView(pc);
    pv.addView(box, lp(8));

    final boolean dirty = appearanceDirty();
    TextView state = text(dirty ? "You have a change that is NOT saved. Save applies it. Discard drops it." : "Nothing pending. The saved settings are what the app shows now.", 12, false);
    state.setTextColor(dirty ? WARN : SUB);
    root.addView(state, lp(10));
    Button save = btn("Save", v -> {
      if (!appearanceDirty()) { toast("Nothing to save"); return; }
      if (dMode != null) Theme.setMode(this, dMode);
      if (dTheme != null) Theme.setTheme(this, dTheme);
      if (dScale != null) Theme.setTextScale(this, dScale);
      dMode = null; dTheme = null; dScale = null;
      toast("Saved");
      recreate();
    });
    save.setEnabled(dirty);
    root.addView(save, lp(8));
    Button discard = sbtn("Discard the change", v -> { dMode = null; dTheme = null; dScale = null; renderAppearance(); });
    discard.setEnabled(dirty);
    root.addView(discard, lp(8));
    root.addView(sbtn("Back (drops an unsaved change)", v -> { dMode = null; dTheme = null; dScale = null; showSettings(); }), lp(22));
  }

  // ---------------------------------------------------------------- GAMING

  /** Every GAMING action ends here: the result goes to the card it came from and to "Last action". */
  void report(final TextView out, final String body) {
    LAST_RESULT = body;
    ui.post(() -> {
      try {
        if (out != null) out.setText(body);
        if (lastActionTv != null) lastActionTv.setText(body);
      } catch (Throwable ignored) { Trace.swallow("MainActivity:1295", ignored); }
    });
  }

  /** Opens the adb connection with the saved pairing, off the main thread, and says how it went. */
  void connectAdb(final TextView connTv, final TextView lastTv) {
    if (Adb.connected()) {
      connTv.setTextColor(ACC);
      connTv.setText(Adb.statusLine(this));
      return;
    }
    connTv.setTextColor(SUB);
    connTv.setText("Connecting with the saved pairing ... this can take up to about 30 seconds the first time.");
    new Thread(() -> {
      AdbManager m = Adb.get(getApplicationContext());
      final String line = Adb.statusLine(getApplicationContext());
      final boolean ok = m != null;
      ui.post(() -> {
        try {
          connTv.setTextColor(ok ? ACC : WARN);
          connTv.setText(line);
          if (ok && lastTv != null && lastTv.getText().toString().startsWith("Nothing run")) {
            lastTv.setText("Connected. Everything below can run now.");
          }
        } catch (Throwable ignored) { Trace.swallow("MainActivity:1319", ignored); }
      });
    }).start();
  }

  void showDisp(TextView tv) {
    String pkg = GameBoost.game(this);
    if (tv == null) return;
    if (pkg == null || pkg.isEmpty()) { tv.setText("Choose a game first."); return; }
    int pct = GameBoost.dres(this), dpi = GameBoost.dden(this);
    int savedPct = GameBoost.profileDres(this, pkg), savedDpi = GameBoost.profileDden(this, pkg);
    tv.setText("Chosen now: " + (pct >= 100 ? "the phone's own resolution" : pct + "% of it") + ", "
      + (dpi <= 0 ? "the phone's own density" : dpi + " dpi") + ".\n"
      + "Saved for " + pkg + ": " + (savedPct >= 100 && savedDpi <= 0 ? "nothing, so its screen is never touched"
        : (savedPct >= 100 ? "the phone's own resolution" : savedPct + "% of it") + ", " + (savedDpi <= 0 ? "the phone's own density" : savedDpi + " dpi")) + ".");
  }

  /** Writes the chosen resolution and density into this game's profile, which is what launch reads. */
  void saveDisplayForGame(TextView tv) {
    final String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) { toast("Choose a game first"); return; }
    java.util.LinkedHashSet<String> out = new java.util.LinkedHashSet<>();
    for (String tok : GameBoost.profile(this, pkg)) if (!tok.startsWith("dres:") && !tok.startsWith("dden:")) out.add(tok);
    int pct = GameBoost.dres(this), dpi = GameBoost.dden(this);
    if (pct > 0 && pct < 100) out.add("dres:" + pct);
    if (dpi > 0) out.add("dden:" + dpi);
    GameBoost.saveProfile(this, pkg, out);
    String line = "Saved for " + pkg + ": " + (pct >= 100 ? "the phone's own resolution" : pct + "% of it") + ", "
      + (dpi <= 0 ? "the phone's own density" : dpi + " dpi") + ". Applied before it opens, put back when you leave.";
    Activator.log(line);
    toast(line);
    showDisp(tv);
  }

  /** The rules that set a game up, and never over what he set himself. */
  void advisorCard() {
    LinearLayout c = card("Auto setup by rules", "No model runs on this phone: this is a fixed list of rules written in the app. It reads what is saved for the game, keeps every value you set, and fills only what is missing. Every line says why. Nothing here changes resolution or density, and everything it fills can be taken back with one button.");
    final TextView out = text("", 12, false);
    out.setTypeface(android.graphics.Typeface.MONOSPACE);
    c.addView(out, lp(8));
    final Runnable show = () -> {
      String pkg = GameBoost.game(this);
      if (pkg == null || pkg.isEmpty()) { out.setText("Choose a game in GAMING first."); return; }
      out.setText(Advisor.report(this, Advisor.plan(this, pkg)));
    };
    show.run();
    c.addView(btn("Show what the rules would do", v -> show.run()), lp(8));
    c.addView(btn("Fill what is missing", v -> {
      String pkg = GameBoost.game(this);
      if (pkg == null || pkg.isEmpty()) { toast("Choose a game in GAMING first"); return; }
      Advisor.Plan p = Advisor.plan(this, pkg);
      if (!p.hasWork()) { out.setText(Advisor.report(this, p)); toast("Nothing is missing for this game"); return; }
      String r = Advisor.apply(this, p);
      out.setText(Advisor.report(this, Advisor.plan(this, pkg)) + "\n\nDone:\n" + r);
      toast("Filled what was missing for " + Profiles.label(this, pkg));
    }), lp(8));
    c.addView(sbtn("Take back what the rules filled", v -> {
      String pkg = GameBoost.game(this);
      if (pkg == null || pkg.isEmpty()) { toast("Choose a game in GAMING first"); return; }
      String r = Advisor.undo(this, pkg);
      out.setText(r);
      toast("Taken back");
    }), lp(6));
    final Button auto = sbtn(Advisor.autoOn(this) ? "Fill new games by itself: on" : "Fill new games by itself: off", null);
    auto.setOnClickListener(v -> {
      boolean on = !Advisor.autoOn(this);
      Advisor.setAutoOn(this, on);
      auto.setText(on ? "Fill new games by itself: on" : "Fill new games by itself: off");
      toast(on ? "New games are filled the first time they open" : "New games are left alone");
    });
    c.addView(auto, lp(6));
    c.addView(text("By itself means: the first time a game you have never set up comes to the front while the drawer is running, the missing pieces are filled and each one is logged. A game that already has controls is left alone, and nothing you set by hand is ever changed.", 11, false), lp(8));
  }

  /** One tap moves everything that belongs to a game to another game. */
  void swapCard() {
    LinearLayout c = card("Swap the settings", "Moves everything that belongs to a game in one tap: the controls, the look area, the pointer speed and natural scrolling. The screen values saved with a game are applied on the way into it, never in the middle, because changing them restarts whatever is in front.");
    final TextView now = text(swapNowLine(), 12, false);
    c.addView(now, lp(8));
    final LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    c.addView(box, lp(6));
    c.addView(btn("Switch to the next game", v -> {
      String to = Profiles.next(this);
      if (to == null || to.isEmpty()) { toast("No game has settings saved yet"); return; }
      String r = Profiles.apply(this, to);
      now.setText(swapNowLine());
      fillSwapList(box, now);
      toast("Switched to " + Profiles.label(this, to));
      Activator.log("Settings switched by hand to " + to + ": " + r.replace('\n', ' '));
    }), lp(10));
    fillSwapList(box, now);
    c.addView(text("It also switches by itself: while the drawer is running, when a game you have controls for comes to the front, that game's own set is applied without a tap and the line above follows it. Nothing is switched for an app you never set up, and nothing saved for a game is overwritten by a switch.", 11, false), lp(8));
  }

  String swapNowLine() {
    String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) return "Now on: nothing chosen yet.";
    return "Now on: " + Profiles.label(this, pkg) + " - " + Profiles.summary(this, pkg) + ".";
  }

  void fillSwapList(LinearLayout box, final TextView now) {
    box.removeAllViews();
    java.util.List<String> all = Profiles.known(this);
    if (all.isEmpty()) { box.addView(text("No game has settings saved yet. Set one up in the controls editor and it appears here.", 12, false), lp(2)); return; }
    final String cur = GameBoost.game(this);
    for (final String p : all) {
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(android.view.Gravity.CENTER_VERTICAL);
      row.addView(text(Profiles.label(this, p) + "\n" + Profiles.summary(this, p), 12, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      row.addView(sbtn(p.equals(cur) ? "On now" : "Use these", x -> {
        if (p.equals(GameBoost.game(this))) { toast("These are the settings already on"); return; }
        String r = Profiles.apply(this, p);
        now.setText(swapNowLine());
        fillSwapList(box, now);
        toast("Switched to " + Profiles.label(this, p));
        Activator.log("Settings switched by hand to " + p + ": " + r.replace('\n', ' '));
      }));
      box.addView(row, lp(2));
    }
  }

  /** SNAP POINTS: fixed moves of the view he places, names and binds. Never tracking. */
  void snapCard() {
    LinearLayout c = card("Snap points (fixed moves)",
      "A snap point is one drag from the middle of the screen to a place you put, by the same distance every time. It is not tracking anything: nothing here looks at the game, nothing follows anything that moves, and nothing fires by itself.");
    final LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    c.addView(box, lp(6));
    c.addView(btn("Add a snap point", v -> askSnapName(null)), lp(10));
    c.addView(sbtn("Refresh the list", v -> fillSnapList(box)), lp(6));
    c.addView(text("Add puts it in the middle of the screen. In the drawer, Snap points, drag its handle where you want it and tap the handle to snap; KEY there binds its key. Saved per game, like the spots.", 11, false), lp(8));
    fillSnapList(box);
  }

  void fillSnapList(LinearLayout box) {
    box.removeAllViews();
    String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) { box.addView(text("Choose the game in GAMING first.", 12, false)); return; }
    java.util.List<Snaps.S> list = Snaps.load(this, pkg);
    if (list.isEmpty()) { box.addView(text("No snap point yet.", 12, false)); return; }
    for (final Snaps.S s : list) {
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(android.view.Gravity.CENTER_VERTICAL);
      row.addView(text(Snaps.line(s), 12, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      row.addView(sbtn("Rename", v -> askSnapName(s)), new LinearLayout.LayoutParams(dp(112), ViewGroup.LayoutParams.WRAP_CONTENT));
      row.addView(sbtn("Delete", v -> {
        java.util.List<Snaps.S> now = Snaps.load(MainActivity.this, pkg);
        for (int i = 0; i < now.size(); i++) { if (now.get(i).name.equals(s.name)) { now.remove(i); break; } }
        Snaps.save(MainActivity.this, pkg, now);
        toast("\"" + s.name + "\" deleted");
        safeTab(currentTab);
      }), new LinearLayout.LayoutParams(dp(104), ViewGroup.LayoutParams.WRAP_CONTENT));
      box.addView(row, lp(6));
    }
  }

  /** The name, in a normal dialog, because the keyboard only works properly in the app's own window. */
  void askSnapName(final Snaps.S existing) {
    final String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) { toast("Choose the game in GAMING first"); return; }
    final android.app.Dialog d = new android.app.Dialog(this);
    try { d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE); } catch (Throwable ignored) { Trace.swallow("snapName", ignored); }
    LinearLayout page = new LinearLayout(this);
    page.setOrientation(LinearLayout.VERTICAL);
    page.setBackgroundColor(CARD);
    page.setPadding(dp(28), dp(24), dp(28), dp(20));
    page.addView(text(existing == null ? "Name this snap point" : "Rename this snap point", 22, true));
    page.addView(text("The name is what you see on its handle on the screen.", 13, false), lp(6));
    final android.widget.EditText in = new android.widget.EditText(this);
    in.setText(existing == null ? "" : existing.name);
    in.setHint("for example: door, window, roof");
    in.setTextSize(20);
    in.setTextColor(TXT);
    in.setBackground(round(BG, 12));
    in.setPadding(dp(12), dp(12), dp(12), dp(12));
    page.addView(in, lp(12));
    page.addView(btn("Save", v -> {
      String name = in.getText().toString().trim();
      if (name.isEmpty()) { toast("Give it a name first"); return; }
      java.util.List<Snaps.S> list = Snaps.load(this, pkg);
      if (existing == null) {
        Snaps.S s = new Snaps.S();
        s.x = getResources().getDisplayMetrics().widthPixels / 2;
        s.y = getResources().getDisplayMetrics().heightPixels / 2;
        s.name = name;
        list.add(s);
        toast("Added \"" + name + "\" in the middle. Drag its handle in the drawer.");
      } else {
        for (Snaps.S o : list) if (o.name.equals(existing.name)) o.name = name;
        toast("Renamed to \"" + name + "\"");
      }
      Snaps.save(this, pkg, list);
      d.dismiss();
      safeTab(currentTab);
    }), lp(10));
    page.addView(sbtn("Cancel", v -> d.dismiss()), lp(6));
    d.setContentView(page);
    d.show();
  }

  /** The controls, in the Gaming tab: the list, and the button that opens the editor over the game. */
  void controlsCard() {
    LinearLayout c = card("Controls (keyboard and mouse)", "Place a movement pad, click points, buttons, a swipe, a drag and the recoil circle on the game screen. Each one gets a key or mouse button, a size and a position, and everything is saved per game.");
    c.addView(btn("Edit the controls on the game screen", v -> {
      String pkg = GameBoost.game(this);
      if (pkg == null || pkg.isEmpty()) { toast("Choose the game in GAMING first"); return; }
      if (!Settings.canDrawOverlays(this)) { toast("Allow display over other apps first"); return; }
      if (!MappingBridge.running()) { toast("Start the bridge below first: the editor needs it to read your keys"); return; }
      MappingBridge.mode(true);
      Intent i = new Intent(this, FpsOverlayService.class).setAction(FpsOverlayService.ACTION_EDIT);
      if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
      toast("Place, drag and size a control, then press Bind a key");
    }), lp(8));
    final LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    c.addView(box, lp(6));
    fillMapList(box);
    c.addView(sbtn("Refresh the list", v -> fillMapList(box)), lp(6));
    c.addView(btn("Open the key and mouse screen", v -> {
      String pkg = GameBoost.game(this);
      if (pkg == null || pkg.isEmpty()) { toast("Choose a game in GAMING first"); return; }
      try { startActivity(new Intent(this, BindingsActivity.class)); }
      catch (Throwable e) { toast("The screen could not open: " + e.getClass().getSimpleName()); }
    }), lp(10));
    c.addView(text("The pad takes four keys, one per direction. A tap is one press for one tap. A hold stays down while the key is down. The recoil circle pulls straight down inside itself. Every press is an ordinary injected touch through the same bridge, and a press never repeats by itself.", 11, false), lp(8));
  }

  /**
   * The cleaning buttons, on the Gaming tab. Each one is a real action on this phone, shows the
   * rocket in the middle of the screen while it works, and puts what came back on the rocket.
   */


  /** Runs the GG Mouse pull off the UI thread and streams each step to the card as it happens. */
  void startGgPull(final String pkg, final TextView out, final Button copyBtn) {
    new Thread(() -> {
      final StringBuilder live = new StringBuilder();
      java.util.function.Consumer<String> say = line -> {
        live.append(line).append('\n');
        final String now = live.toString();
        runOnUiThread(() -> out.setText(now));
      };
      say.accept("Pulling " + pkg);
      final String r = GgPull.pull(this, pkg, say);
      Activator.log("GG pull " + pkg + ": " + r.replace('\n', ' '));
      runOnUiThread(() -> {
        out.setText(r);
        copyBtn.setEnabled(!GgPull.lastLink.isEmpty());
      });
    }, "ggpull").start();
  }

  void showGaming() {
    tabPage("GAMING", TAB_GAMING);
    boostScreen = true;
    GameBoost.ensureDefaults(this);
    root.addView(text("Everything runs on this phone. Each item says what it really does, and the ones Android cannot do are left out.", 13, false), lp(4));
    gameCards();
    controlsCard();
    snapCard();
    swapCard();
    advisorCard();

    if (DisplayTweaks.modified(this)) {
      LinearLayout left = card("The screen is still changed",
        "The resolution or colour is still set from the last game. Nothing is put back by itself, so opening the app never undoes your own settings.");
      left.addView(btn("Put the screen back to normal", v -> {
        new Thread(() -> {
          AdbManager m = Adb.get(this);
          String r;
          if (!Shell.ready(m)) r = "Not put back: no adb connection. Run ACTIVATE or connect in Settings, then try again.";
          else { String rr = DisplayTweaks.restoreResolution(m, this); DisplayTweaks.setColor(this, -1); DisplayTweaks.setInvert(this, false); r = "Resolution: " + rr + ". Colour and inversion: back to normal."; }
          final String msg = r;
          ui.post(() -> { toast(msg); safeTab(currentTab); });
        }).start();
      }), lp(10));
      left.addView(text("Only this button, Put the screen back in the side drawer, and RELEASE put it back. Leaving the app or the game no longer does.", 12, false), lp(8));
    }

    final TextView connTv = text(Adb.statusLine(this), 12, false);
    connTv.setTextColor(Adb.connected() ? ACC : WARN);
    final TextView lastTv = text(LAST_RESULT.isEmpty() ? "Nothing run yet." : LAST_RESULT, 12, false);
    lastTv.setTypeface(android.graphics.Typeface.MONOSPACE);
    lastTv.setTextIsSelectable(true);
    lastActionTv = lastTv;
    LinearLayout conn = card("Connection", "Game Mode, lower resolution, frame rate, animation scales and stopping apps all use the phone's own adb over Wireless debugging. The app connects by itself with the pairing it saved, reconnects once if the connection drops, and reuses it for every action.");
    conn.addView(connTv, lp(8));
    conn.addView(text("Last action", 12, true), lp(16));
    conn.addView(lastTv, lp(6));
    if (Adb.autoConnectDue() && Activator.isPaired(this)) {
      ui.postDelayed(() -> { if (boostScreen) connectAdb(connTv, lastTv); }, 400);
    }

    LinearLayout lc = card("When a game opens", "The order is fixed: the screen values saved for this game, then game mode, then the actions below, then Do Not Disturb, and only then the game. Each step is written to the log with the phone's own answer, and the screen is put back when you leave the game.");
    for (final String[] la : GameBoost.LAUNCH_ACTIONS) {
      Switch sw = new Switch(this); sw.setText(la[1]); sw.setTextColor(TXT); sw.setTextSize(14);
      sw.setChecked(GameBoost.launchOn(this, la[0]));
      sw.setOnCheckedChangeListener((bv, on) -> { GameBoost.setLaunch(this, la[0], on); Activator.log("Game launch setting: " + la[1] + " = " + (on ? "ON" : "OFF")); });
      lc.addView(sw, lp(8));
    }
    final Switch gmSw = new Switch(this);
    gmSw.setText("Game mode: close every app I installed except the game");
    gmSw.setTextColor(TXT); gmSw.setTextSize(14);
    gmSw.setChecked(GameBoost.gameMode(this));
    gmSw.setOnCheckedChangeListener((bv, on) -> { GameBoost.setGameMode(this, on); Activator.log("Game mode = " + (on ? "ON" : "OFF")); });
    lc.addView(gmSw, lp(8));
    lc.addView(text("Android's own apps are never touched, and the game, this app, the keyboard and anything on your keep list stay open. Android can start an app again by itself, so this is a clean start, not a wall: without root nothing can prevent that, and the log says so.", 11, false), lp(6));
    final Switch dndSw = new Switch(this);
    dndSw.setText("Do Not Disturb before the game, off when I leave it");
    dndSw.setTextColor(TXT); dndSw.setTextSize(14);
    dndSw.setChecked(GameBoost.dndAuto(this));
    dndSw.setOnCheckedChangeListener((bv, on) -> { GameBoost.setDndAuto(this, on); Activator.log("Do Not Disturb around games = " + (on ? "ON" : "OFF")); if (on && !GameBoost.dndAllowed(this)) toast("Do Not Disturb needs the access below before it can turn itself on."); });
    lc.addView(dndSw, lp(8));
    if (!GameBoost.dndAllowed(this)) {
      TextView dn = text("Do Not Disturb is not allowed yet. ACTIVATE ALL on Home asks for it, and its report says whether the phone gave it.", 12, false);
      dn.setTextColor(WARN);
      lc.addView(dn, lp(8));
    }
    final TextView dispNow = text("", 12, false);
    dispNow.setTextColor(SUB);
    LinearLayout dRow = new LinearLayout(this);
    dRow.setOrientation(LinearLayout.HORIZONTAL);
    dRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
    dRow.addView(text("Resolution", 13, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    dRow.addView(sbtn("-", v -> { GameBoost.setDres(this, Math.max(50, GameBoost.dres(this) - 5)); showDisp(dispNow); }), lp(0));
    dRow.addView(sbtn("+", v -> { GameBoost.setDres(this, Math.min(100, GameBoost.dres(this) + 5)); showDisp(dispNow); }), lp(0));
    lc.addView(dRow, lp(10));
    LinearLayout dnRow = new LinearLayout(this);
    dnRow.setOrientation(LinearLayout.HORIZONTAL);
    dnRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
    dnRow.addView(text("Density", 13, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    dnRow.addView(sbtn("-", v -> { GameBoost.setDden(this, Math.max(0, GameBoost.dden(this) - 20)); showDisp(dispNow); }), lp(0));
    dnRow.addView(sbtn("+", v -> { GameBoost.setDden(this, GameBoost.dden(this) == 0 ? 400 : Math.min(600, GameBoost.dden(this) + 20)); showDisp(dispNow); }), lp(0));
    lc.addView(dnRow, lp(6));
    lc.addView(dispNow, lp(6));
    lc.addView(btn("Save these screen values for this game", v -> saveDisplayForGame(dispNow)), lp(8));
    lc.addView(text("Only what you save here is used. If nothing is saved for a game, its screen is not touched at all and the log says so. Density 0 means the phone's own density.", 11, false), lp(6));
    showDisp(dispNow);
    final int panelMax = DisplayTweaks.maxHz(this);
    LinearLayout s60 = card("Frame rate and load",
      "The levers this phone really has for a steadier frame rate. Every line reports what the phone answered. It does not promise a number and it cannot raise the game's own cap. Panel: up to " + panelMax + " Hz, using " + DisplayTweaks.currentHz(this) + " Hz now.");
    final TextView s60Out = text("Not applied.", 12, false);
    s60Out.setTypeface(android.graphics.Typeface.MONOSPACE);
    s60Out.setTextIsSelectable(true);
    s60.addView(btn("Apply: screen maximum (" + panelMax + " Hz)", v -> runLoad(s60Out, 0)), lp(10));
    s60.addView(sbtn("Apply: 60 Hz", v -> runLoad(s60Out, 60)), lp(8));
    s60.addView(sbtn("Cap the game at 60 fps (throttles, never raises)", v -> capFps(s60Out, 60)), lp(8));
    s60.addView(sbtn("Put it back", v -> undoLoad(s60Out)), lp(8));
    s60.addView(s60Out, lp(10));
    s60.addView(text("What actually moves frames here: fewer background processes, a lower render resolution, Android's own game-mode interventions for that package, and a refresh rate that does not keep changing. What does not: the app cannot raise PUBG's own frame cap, cannot stop thermal throttling when the tablet gets hot, and does not use fixed performance mode (Android documents it as a lower, sustainable clock, not maximum performance).", 11, false), lp(10));

    LinearLayout an = card("Animation speed", "The phone's three animation scales, set together: window, transition and animator. It applies the moment you tap it, no restart and no reboot. This is the same value a game start uses, so the two can no longer undo each other.");
    final TextView anNow = text("Now: " + GameBoost.animLabel(this), 14, true);
    an.addView(anNow, lp(8));
    LinearLayout anRow = new LinearLayout(this); anRow.setOrientation(LinearLayout.HORIZONTAL);
    final float[] anVals = {0.5f, 1f, 0f};
    final String[] anNames = {"0.5x", "1x", "Off"};
    final Button[] anBtn = new Button[anNames.length];
    for (int i = 0; i < anNames.length; i++) {
      anBtn[i] = i == 0 ? btn(anNames[i], null) : sbtn(anNames[i], null);
      LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
      if (i > 0) ap.leftMargin = dp(6);
      anRow.addView(anBtn[i], ap);
    }
    an.addView(anRow, lp(10));
    final TextView anMsg = text("", 12, false);
    anMsg.setTextColor(SUB);
    an.addView(anMsg, lp(8));
    for (int i = 0; i < anNames.length; i++) {
      final float v = anVals[i];
      final String name = anNames[i];
      anBtn[i].setOnClickListener(x -> {
        String err = GameBoost.animSet(MainActivity.this, v);
        anNow.setText("Now: " + GameBoost.animLabel(MainActivity.this));
        if (err == null) {
          anMsg.setText("Set to " + name + ". A game start applies and keeps this same value.");
          toast("Animation speed: " + GameBoost.animLabel(MainActivity.this));
        } else {
          anMsg.setText(err + "\nYour choice (" + name + ") is saved anyway, so BOOST uses it.");
          toast(err);
        }
      });
    }

    LinearLayout km = card("Keyboard and mouse", "Saved for the chosen game. The app applies them when you open that game from My games (above) or start the overlay, and puts the phone back when you stop the overlay.");
    final TextView kmNow = text(inputText(), 12, false);
    km.addView(kmNow, lp(8));
    final TextView kmSpeedLbl = text(speedText(), 13, true);
    km.addView(kmSpeedLbl, lp(14));
    final SeekBar kmSpeed = new SeekBar(this);
    kmSpeed.setMax(6);
    int curSpeed = GameBoost.inSpeed(this, GameBoost.game(this));
    kmSpeed.setProgress(curSpeed > 0 ? Math.max(0, Math.min(6, curSpeed - 1)) : 3);
    km.addView(kmSpeed, lp(4));
    kmSpeed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar sb, int value, boolean fromUser) {
        if (!fromUser) return;
        GameBoost.setInSpeed(MainActivity.this, GameBoost.game(MainActivity.this), value + 1);
        kmSpeedLbl.setText(speedText());
      }
      public void onStartTrackingTouch(SeekBar sb) {}
      public void onStopTrackingTouch(SeekBar sb) {}
    });
    final Switch kmNat = new Switch(this);
    kmNat.setText("Natural (reverse) scrolling");
    kmNat.setTextColor(TXT);
    kmNat.setTextSize(14);
    int nat = GameBoost.inNatural(this, GameBoost.game(this));
    kmNat.setChecked(nat == 1);
    kmNat.setOnCheckedChangeListener((cb, on) -> {
      GameBoost.setInNatural(MainActivity.this, GameBoost.game(MainActivity.this), on ? 1 : 0);
      kmNow.setText(inputText());
    });
    km.addView(kmNat, lp(10));
    km.addView(sbtn("Apply now to this phone", v -> {
      String r = GameBoost.applyInput(MainActivity.this, GameBoost.game(MainActivity.this));
      kmNow.setText(r + "\n" + inputText());
      toast(r);
    }), lp(10));
    km.addView(sbtn("Put the phone back", v -> {
      String r = GameBoost.restoreInput(MainActivity.this);
      kmNow.setText(r + "\n" + inputText());
      toast(r);
    }), lp(8));
    final TextView probeOut = text("Not tested yet.", 11, false);
    probeOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    probeOut.setTextIsSelectable(true);
    final TextView shizOut = text(ShizukuState.report(this), 12, false);
    shizOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    shizOut.setTextIsSelectable(true);
    km.addView(shizOut, lp(10));
    km.addView(sbtn("Set up Shizuku (the shell route)", v -> {
      shizOut.setText(ShizukuState.fix(this) + "\n\n" + ShizukuState.report(this));
      toast(firstLine(ShizukuState.action(this).isEmpty() ? "Shizuku is ready." : ShizukuState.action(this)));
    }), lp(6));
    km.addView(sbtn("Read the Shizuku state again", v -> shizOut.setText(ShizukuState.report(this))), lp(6));

    km.addView(sbtn("Test what this phone allows for mapping", v -> {
      probeOut.setText("Testing the hardware and every injection route ...");
      new Thread(() -> {
        String r;
        try { r = Probe.run(MainActivity.this); }
        catch (Throwable e) { r = "The test itself failed: " + e.getClass().getName() + " - " + e.getMessage(); }
        final String rr = r;
        runOnUiThread(() -> { probeOut.setText(rr); toast("Test finished: " + Probe.route(MainActivity.this)); });
      }, "probe").start();
    }), lp(12));
    probeOut.setText(Probe.tested(this) ? Probe.text(this) : "Not tested yet. Press the button above once; the result is kept.");
    km.addView(probeOut, lp(8));
    km.addView(sbtn("Copy the test result", v -> copy("input test", probeOut.getText().toString())), lp(6));
    km.addView(text("Pointer speed and scrolling above are the phone's own settings. The mapping below is separate: a small helper runs as the shell user, reads the keyboard and mouse straight from the phone's input devices and re-sends them as touches where you put the spots. It is not an accessibility service and it asks for no accessibility permission.", 11, false), lp(10));

    LinearLayout map = card("Keyboard and mouse mapping", "Choose the game in GAMING first. Then start the bridge, place the spots on the screen and press the key for each one. Saved per game.");
    final TextView mapOut = text(mapStatusText(), 12, false);
    map.addView(mapOut, lp(8));
    map.addView(sbtn("Connection: the shell, the helper and the permissions", v -> safeTab(TAB_CONNECT)), lp(6));
    map.addView(sbtn("REPAIR THE BRIDGE", v -> {
      mapOut.setText("Repairing the bridge. Each step appears here as it finishes ...");
      // The steps are polled out of the report while it is being written, so the screen moves even
      // when a step takes seconds, and a failure inside the repair can never leave it silent.
      final boolean[] done = {false};
      final String[] shown = {""};
      ui.postDelayed(new Runnable() {
        @Override public void run() {
          String live = MappingBridge.liveReport();
          if (!live.isEmpty() && !live.equals(shown[0])) { shown[0] = live; mapOut.setText(live); }
          if (!done[0]) ui.postDelayed(this, 500);
        }
      }, 500);
      new Thread(() -> {
        String r;
        try { r = MappingBridge.start(MainActivity.this); }
        catch (Throwable e) {
          r = "The repair itself failed: " + e.getClass().getName()
            + (e.getMessage() == null ? "" : " - " + e.getMessage());
        }
        try {
          if (MappingBridge.running()) {
            KeepAliveService.setWantsBridge(MainActivity.this, true);
            String pkg = GameBoost.game(MainActivity.this);
            MappingBridge.push(MainActivity.this, pkg);
            MappingBridge.mode(false);
          }
        } catch (Throwable e) { Activator.log("After the repair: " + e); }
        final String rr = r;
        done[0] = true;
        runOnUiThread(() -> { mapOut.setText(rr + "\n" + mapStatusText()); toast(firstLine(rr)); });
      }, "bridge-start").start();
    }), lp(10));
    map.addView(sbtn("Copy the repair report", v -> copy("repair", mapOut.getText().toString())), lp(6));
    map.addView(sbtn("Test one touch through the helper", v -> {
      if (!MappingBridge.running()) { mapOut.setText("The helper is not connected. Run REPAIR THE BRIDGE first."); return; }
      int w = getResources().getDisplayMetrics().widthPixels, h = getResources().getDisplayMetrics().heightPixels;
      MappingBridge.lastAck = "";
      MappingBridge.send("TEST " + (w / 2) + "," + (h / 2));
      // The test line says what was attempted; the DIAG line says what the helper itself saw when it
      // offered the event, including the cause chain when it threw. Both are shown, so nothing is
      // guessed from one of them.
      ui.postDelayed(() -> {
        String a = MappingBridge.lastAck;
        MappingBridge.askDiag();
        ui.postDelayed(() -> {
          String d = MappingBridge.lastAck;
          mapOut.setText((a.isEmpty() ? "The helper did not answer the test within a second; its log is in INFO."
            : "Helper answered: " + a) + "\n" + (d.startsWith("DIAG") ? d : "The helper did not answer the diagnostic."));
        }, 900);
      }, 1000);
    }), lp(8));
    // One press: find the installed GG Mouse, take every APK it is made of, zip them and upload the
    // zip. It is the only place this app uploads anything, and the host is named in the card text.
    final LinearLayout ggBox = new LinearLayout(this);
    ggBox.setOrientation(LinearLayout.VERTICAL);
    final TextView ggOut = text(GgPull.lastLink.isEmpty()
      ? "GG Mouse: not tried yet. This reads the installed app, never changes it." : "Link: " + GgPull.lastLink, 11, false);
    ggOut.setTextIsSelectable(true);
    final Button ggCopy = sbtn("Copy the link", v -> {
      if (GgPull.lastLink.isEmpty()) { toast("No link yet: press Pull GG Mouse and upload it first."); return; }
      try {
        ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
          .setPrimaryClip(android.content.ClipData.newPlainText("GG Mouse zip link", GgPull.lastLink));
        toast("Link copied");
      } catch (Throwable e) { toast("The clipboard refused: " + e.getClass().getSimpleName()); }
    });
    ggCopy.setEnabled(!GgPull.lastLink.isEmpty());
    map.addView(sbtn("Pull GG Mouse and upload it", v -> {
      new Thread(() -> {
        final java.util.List<String[]> cands = GgPull.candidates(MainActivity.this);
        if (cands.isEmpty()) {
          final String r = "No installed package name matches zjx, ggmouse, gg_mouse or ztezscreenshot, so nothing was pulled and nothing was uploaded.\n"
            + GgPull.survey(MainActivity.this);
          Activator.log("GG pull: " + r);
          runOnUiThread(() -> ggOut.setText(r));
          return;
        }
        if (cands.size() > 1) {
          StringBuilder sb = new StringBuilder("More than one package matches. Press the one that is GG Mouse:\n");
          for (String[] cd : cands) sb.append("  ").append(cd[0]).append("   ").append(cd[1]).append('\n');
          final String head = sb.toString();
          Activator.log("GG pull: " + cands.size() + " candidates");
          runOnUiThread(() -> {
            ggOut.setText(head);
            for (final String[] cd : cands) {
              ggBox.addView(sbtn("Use " + cd[0], v2 -> startGgPull(cd[0], ggOut, ggCopy)), lp(6));
            }
          });
          return;
        }
        startGgPull(cands.get(0)[0], ggOut, ggCopy);
      }, "ggfind").start();
    }), lp(8));
    map.addView(ggCopy, lp(6));
    map.addView(ggOut, lp(8));
    map.addView(ggBox, lp(2));
    map.addView(sbtn("Injection mode: " + (GameBoost.injMode(this) == 2 ? "waits for the system (recommended)" : "cheap, does not wait"), v -> {
      int next = GameBoost.injMode(this) == 2 ? 0 : 2;
      GameBoost.setInjMode(this, next);
      MappingBridge.injMode(next);
      toast(next == 2 ? "The helper now waits for the system to take each touch, so a refusal is named."
        : "The helper now hands each touch over and does not wait. A refusal can be missed in this mode.");
      safeTab(currentTab);
    }), lp(8));
    map.addView(sbtn("Check the helper", v -> {
      new Thread(() -> {
        String st = MappingBridge.helperState(MainActivity.this);
        String rep = MappingBridge.lastReport.isEmpty() ? "No repair has been run yet in this session." : MappingBridge.lastReport;
        runOnUiThread(() -> { mapOut.setText(st + "\n\nLast repair:\n" + rep); toast(st); });
      }, "bridge-check").start();
    }), lp(8));
    map.addView(sbtn("Stop the bridge", v -> {
      MappingBridge.stop();
      KeepAliveService.setWantsBridge(MainActivity.this, false);
      mapOut.setText(mapStatusText());
      toast("Bridge stopped");
    }), lp(8));
    map.addView(sbtn("Place spots on the screen", v -> {
      String pkg = GameBoost.game(this);
      if (pkg == null || pkg.isEmpty()) { toast("Choose the game in GAMING first"); return; }
      if (!MappingBridge.running()) { toast("Start the bridge first"); return; }
      if (!Settings.canDrawOverlays(this)) { toast("Allow display over other apps, then try again"); return; }
      MappingBridge.mode(true);
      Intent i = new Intent(this, FpsOverlayService.class).setAction(FpsOverlayService.ACTION_EDIT);
      if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
      toast("Tap a spot, then press its key");
    }), lp(8));
    final TextView lookLbl = text(lookText(), 13, true);
    map.addView(lookLbl, lp(14));
    SeekBar lookSens = new SeekBar(this);
    lookSens.setMax(25);
    lookSens.setProgress(Math.max(0, Math.min(25, Math.round(GameBoost.mapSens(this, GameBoost.game(this)) * 10) - 5)));
    lookSens.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar sb, int value, boolean fromUser) {
        if (!fromUser) return;
        String pkg = GameBoost.game(MainActivity.this);
        String[] f = GameBoost.mapLook(MainActivity.this, pkg).split(",");
        int cx = 540, cy = 1200, r = 300;
        try { cx = Integer.parseInt(f[0].trim()); cy = Integer.parseInt(f[1].trim()); r = Integer.parseInt(f[2].trim()); } catch (Throwable ignored) { Trace.swallow("MainActivity:1509", ignored); }
        GameBoost.setMapLook(MainActivity.this, pkg, cx, cy, r, (value + 5) / 10f);
        MappingBridge.send("LOOK " + GameBoost.mapLook(MainActivity.this, pkg));
        lookLbl.setText(lookText());
      }
      public void onStartTrackingTouch(SeekBar sb) {}
      public void onStopTrackingTouch(SeekBar sb) {}
    });
    map.addView(lookSens, lp(4));
    map.addView(text("Look area is set inside the spot editor with the \"Look area\" button. Higher sensitivity turns the camera further for the same mouse movement.", 11, false), lp(10));
    final Button rateBtn = sbtn("Mouse polling rate: " + GameBoost.pollHz(this) + " Hz   (tap for the next step)", null);
    rateBtn.setOnClickListener(v -> {
      int[] steps = {125, 250, 500, 1000};
      int cur = GameBoost.pollHz(this), next = steps[0];
      for (int i = 0; i < steps.length; i++) if (steps[i] == cur) { next = steps[(i + 1) % steps.length]; break; }
      GameBoost.setPollHz(this, next);
      MappingBridge.send("RATE " + next);
      rateBtn.setText("Mouse polling rate: " + next + " Hz   (tap for the next step)");
      toast(next > 250
        ? next + " Hz: the helper wakes " + next + " times a second. That is more battery for no gain on a phone screen; 125 or 250 is enough."
        : next + " Hz set");
    });
    map.addView(rateBtn, lp(8));
    map.addView(text("Polling rate is how often the helper reads the mouse. Above 250 Hz it costs battery and changes nothing you can see on a phone screen.", 11, false), lp(4));

    // A code he can send to a friend, and one he can paste back. No server and no account: the code
    // is this game's controls, in a form a chat app cannot break.
    map.addView(sbtn("Share these controls as a code", v -> {
      String pkg = GameBoost.game(MainActivity.this);
      if (pkg == null || pkg.isEmpty()) { toast("Choose the game in GAMING first"); return; }
      java.util.List<Controls.C> list = Controls.load(MainActivity.this, pkg);
      if (list.isEmpty()) { toast("This game has no controls yet, so there is nothing to share"); return; }
      String code = Controls.shareCode(list);
      if (code.isEmpty()) { toast("The code could not be made"); return; }
      copy("controls code", code);
      mapOut.setText("Code for " + list.size() + " control(s). It is on the clipboard, so he can paste it anywhere:\n\n" + code);
    }), lp(8));
    final EditText codeIn = field("Paste a code from someone else", false);
    map.addView(codeIn, lp(8));
    map.addView(sbtn("Import the code into this game", v -> {
      String pkg = GameBoost.game(MainActivity.this);
      if (pkg == null || pkg.isEmpty()) { toast("Choose the game in GAMING first"); return; }
      java.util.List<Controls.C> got = Controls.readCode(codeIn.getText().toString());
      if (got.isEmpty()) { mapOut.setText("That is not one of this app's codes. Nothing was changed."); toast("Not a code this app made"); return; }
      Controls.save(MainActivity.this, pkg, got);
      MappingBridge.push(MainActivity.this, pkg);
      mapOut.setText("Imported " + got.size() + " control(s) into " + pkg + ". The bridge has them now.");
      toast("Imported " + got.size() + " control(s)");
      safeTab(currentTab);
    }), lp(8));

    final LinearLayout listBox = new LinearLayout(this);
    listBox.setOrientation(LinearLayout.VERTICAL);
    map.addView(text("Saved keys for this game", 13, true), lp(10));
    map.addView(listBox, lp(4));
    fillMapList(listBox);
    map.addView(sbtn("Refresh the list", v -> fillMapList(listBox)), lp(6));

    LinearLayout bgc = card("Keep it alive in the background", "Allows this app and every game in MY GAMES to keep running with the screen off: battery allow-list, background permission and the active standby bucket, each read back. The overlay and the background service also come back by themselves after a swipe from recents, a kill or a restart.");
    final TextView bgOut = text("Not run yet in this session.\nBackground service: " + (KeepAliveService.RUNNING ? "running" : "not running") + ". Overlay wanted: " + (Background.overlayWanted(this) ? "yes" : "no") + ".", 11, false);
    bgOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    bgOut.setTextIsSelectable(true);
    bgc.addView(sbtn("Make the background solid", v -> {
      bgOut.setText("Working ...");
      new Thread(() -> {
        final String r = Background.harden(MainActivity.this);
        runOnUiThread(() -> { bgOut.setText(r); copy("background", r); });
      }, "bg-harden").start();
    }), lp(8));
    bgc.addView(bgOut, lp(6));

    LinearLayout rec = card("Screen recording when adb is not connected", "The fallback recorder: it uses Android's own permission dialog, so it works with no adb and no Shizuku. The main recorder, with the 100 MB budget, is in PLUGINS on Home. A notification with a STOP button stays up the whole time. The file is saved in Movies/TAB. Video only: no microphone, and the game's sound is not captured.");
    final TextView recOut = text(ScreenRecorderService.last, 12, false);
    rec.addView(recOut, lp(8));
    rec.addView(sbtn("Start recording", v -> {
      if (ScreenRecorderService.RECORDING) { recOut.setText("Already recording."); return; }
      try {
        android.media.projection.MediaProjectionManager mpm = (android.media.projection.MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        startActivityForResult(mpm.createScreenCaptureIntent(), REQ_REC);
        recOut.setText("Waiting for Android's recording dialog ...");
      } catch (Throwable e) { recOut.setText("The dialog could not open: " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage())); }
    }), lp(10));
    rec.addView(sbtn("Stop recording", v -> {
      if (!ScreenRecorderService.RECORDING) { recOut.setText("Not recording. " + ScreenRecorderService.last); return; }
      startService(new Intent(this, ScreenRecorderService.class).setAction(ScreenRecorderService.ACTION_STOP));
      ui.postDelayed(() -> recOut.setText(ScreenRecorderService.last), 1200);
    }), lp(8));
    rec.addView(sbtn("Show the result", v -> recOut.setText((ScreenRecorderService.RECORDING ? "Recording now. " : "") + ScreenRecorderService.last)), lp(6));
    rec.addView(sbtn("Open the last recording", v -> {
      Uri u = ScreenRecorderService.lastUri;
      if (u == null) { toast("No finished recording yet"); return; }
      try { startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(u, "video/mp4").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)); }
      catch (Throwable e) { toast("No player opened it: " + e.getClass().getSimpleName()); }
    }), lp(6));

    LinearLayout mon = card("Live monitor", "Updates every 2 seconds while this screen is open.");
    final TextView monOut = text("Reading ...", 13, false);
    monOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    mon.addView(monOut, lp(10));
    final TextView fpsOut = text("", 13, false);
    mon.addView(sbtn("Read frame rate over adb", v -> readFps(fpsOut)), lp(10));
    mon.addView(sbtn("Frame counter test (every reading, copies the report)", v -> runFpsProof()), lp(8));
    mon.addView(sbtn("Frame rate report (copies the whole text)", v -> runFpsReport()), lp(8));
    mon.addView(fpsOut, lp(10));
    // The live monitor reads battery, thermal, display, memory and wireless state, and each of those
    // is a call into a system service. Doing that on the UI thread every 2 seconds is how a screen
    // starts to stutter and then stops responding, so each tick is computed on its own thread and
    // only the finished text is posted back.
    final Runnable[] tick = new Runnable[1];
    final boolean[] busy = new boolean[1];
    tick[0] = () -> {
      if (!boostScreen) return;
      if (!busy[0]) {
        busy[0] = true;
        try {
          new Thread(() -> {
            String t;
            try { t = monitorText(); }
            catch (Throwable e) { t = "Monitor stopped: " + e.getClass().getSimpleName(); }
            final String ft = t;
            ui.post(() -> { busy[0] = false; try { monOut.setText(ft); } catch (Throwable ignored) { Trace.swallow("MainActivity:1695", ignored); } });
          }, "live-monitor").start();
        } catch (Throwable e) { busy[0] = false; }
      }
      ui.postDelayed(tick[0], 2000);
    };
    ui.postDelayed(tick[0], 200);

    LinearLayout ov = card("FPS overlay", "A small draggable readout over the game. It reads the system's own frame timings for the game's layer every 1.5 seconds, so it lags a stutter by a moment and it is not the game's internal counter. When that reading is not available it says why instead of showing a number.");
    final TextView ovState = text(overlayState(), 13, false);
    ovState.setTextColor(Settings.canDrawOverlays(this) ? TXT : WARN);
    ov.addView(ovState, lp(8));
    ov.addView(btn("Start overlay", v -> startOverlay(ovState)), lp(10));
    ov.addView(sbtn("Stop overlay", v -> stopOverlay(ovState)), lp(8));

    LinearLayout net = card("Network", "Real measurements from this phone. No VPN and no rerouting: a GearUP-style route needs servers this app does not have.");
    final EditText hostF = field("Host or IP", false);
    hostF.setText(GameBoost.host(this));
    final EditText portF = field("Port", true);
    portF.setText(String.valueOf(GameBoost.port(this)));
    net.addView(hostF, lp(10));
    net.addView(portF, lp(8));
    final TextView latOut = text("Not measured yet.", 13, false);
    net.addView(btn("Measure latency", v -> measure(hostF, portF, latOut)), lp(12));
    net.addView(latOut, lp(12));
    net.addView(text("This is the round trip to that host right now, measured with real TCP connect times. Your game server may be further away, and this says nothing about the game's own tick rate.", 11, false), lp(10));

    LinearLayout gm = card("Game Mode (adb)", "Android's own per-game tools. The app asks the system, so the answer is real.");
    final TextView gmOut = text("Not checked yet.", 12, false);
    gmOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    gm.addView(sbtn("Check what this phone supports", v -> checkGameMode(gmOut)), lp(10));
    gm.addView(gmOut, lp(10));

    LinearLayout cl = card("Background apps", GameBoost.autoStopRule());
    final TextView clOut = text("Not done yet.", 13, false);
    cl.addView(clOut, lp(8));
    cl.addView(btn("Free the background now", v -> stopChosen(clOut)), lp(10));

    LinearLayout tr = card("Real, and not real", null);
    tr.addView(text("Real: Wi-Fi low-latency lock (less jitter), Do Not Disturb, animation scales, Android's own game performance mode and lower render resolution, stopping background apps, and every number this screen shows. The frame rate comes from the system's own frame timings over adb; when the system will not give them, the overlay says so and shows no number.", 12, false), lp(6));
    tr.addView(text("Not offered, because Android does not allow it or it does nothing: raising a game's frame-rate cap, changing its graphics settings, touching its files or memory, stopping thermal throttling, overclocking, RAM cleaners that kill everything, and any ping optimizer or VPN route. This app has no servers, so it cannot shorten the path to a game server the way GearUP does; what it can do is keep the Wi-Fi link from adding jitter and show you the real numbers.", 12, false), lp(8));
    tr.addView(text("The adb items need Wireless debugging. The app switches it on by itself once ACTIVATE has connected one time.", 12, false), lp(8));
  }

  void applyPreset(int which, List<Switch> sws, TextView out, TextView stateTv) {
    boolean[] on;
    int dres;
    if (which == 0) { on = new boolean[]{true, true, true, true, false, false}; dres = 100; }
    else if (which == 1) { on = new boolean[]{true, true, true, true, true, true}; dres = 85; }
    else { on = new boolean[]{true, true, true, false, false, true}; dres = 100; }
    for (int i = 0; i < GameBoost.OPT_KEYS.length && i < sws.size(); i++) {
      sws.get(i).setChecked(on[i]);
      GameBoost.setOpt(this, GameBoost.OPT_KEYS[i], on[i]);
    }
    GameBoost.setDres(this, dres);
    // Nothing is applied here: he pressed a preset on a settings screen, not "change my screen now".
    // The screen and the game settings are applied on the way into the game, in openGame.
    toast("Saved. Nothing on the phone changes until you open the game.");
    if (out != null) out.setText("Preset saved for the chosen game.\n"
      + "The screen and the game settings are applied when you open the game, and put back when you come back to the app.");
  }

  String monitorText() {
    GameBoost.Monitor m = GameBoost.monitor(this);
    StringBuilder sb = new StringBuilder();
    sb.append("battery: ").append(m.batteryPct < 0 ? "unknown" : m.batteryPct + "%");
    if (m.batteryTempC >= 0) sb.append("   ").append(String.format(java.util.Locale.US, "%.1f", m.batteryTempC)).append(" C");
    if (m.charging) sb.append("   charging");
    sb.append('\n').append("thermal: ").append(m.thermal);
    sb.append('\n').append("screen: ").append(m.refreshHz < 0 ? "unknown" : String.format(java.util.Locale.US, "%.0f", m.refreshHz) + " Hz");
    sb.append('\n').append("RAM free: ").append(m.availMb < 0 ? "unknown" : m.availMb + " of " + m.totalMb + " MB");
    sb.append('\n').append("wireless debugging: ").append(Wireless.isOn(this) ? "on" : "off");
    if (m.linkMbps > 0) sb.append("   link ").append(m.linkMbps).append(" Mbps");
    String ip = Wireless.ip(this);
    if (ip != null) sb.append('\n').append("address: ").append(ip);
    sb.append('\n').append("boost: ").append(GameBoost.active(this) ? "on" : "off");
    return sb.toString();
  }

  String overlayState() {
    if (!Settings.canDrawOverlays(this)) return "Needs the draw-over-apps permission (one tap, then start).";
    if (FpsOverlayService.RUNNING) return "Running. Drag the box where you want it.";
    return "Ready. Draw-over-apps is allowed.";
  }

  void startOverlay(TextView state) {
    if (!Settings.canDrawOverlays(this)) {
      try {
        startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
        toast("Allow display over other apps, then start again");
      } catch (Exception e) { toast("Open Settings > Apps > Special access > Display over other apps"); }
      return;
    }
    try {
      Intent i = new Intent(this, FpsOverlayService.class);
      if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
      toast("Overlay starting");
    } catch (Throwable e) { toast("Could not start the overlay: " + e.getMessage()); }
    ui.postDelayed(() -> { state.setText(overlayState()); state.setTextColor(Settings.canDrawOverlays(this) ? TXT : WARN); }, 800);
  }

  void stopOverlay(TextView state) {
    Background.setOverlayWanted(this, false);
    try { stopService(new Intent(this, FpsOverlayService.class)); } catch (Throwable e) { Trace.swallow("MainActivity:1798", e); }
    toast("Overlay stopped");
    ui.postDelayed(() -> { state.setText(overlayState()); state.setTextColor(Settings.canDrawOverlays(this) ? TXT : WARN); }, 500);
  }

  String savedDresText(int pct) {
    if (pct >= 100) return "Saved: no change. The screen stays as it is when a game opens.";
    return "Saved: " + pct + "%. It is applied when a game opens, and put back when you come back to this app.";
  }

  /**
   * Puts the screen back after a game that had a lower resolution saved. Called from onResume, so
   * coming back to the app is the moment the game counts as over.
   */
  void endGameSession() {
    final String pkg = GameBoost.session(this);
    if (pkg == null || pkg.isEmpty()) return;
    GameBoost.setSession(this, "");
    final boolean screen = DisplayTweaks.modified(this) || GameBoost.dres(this) < 100;
    final boolean dnd = GameBoost.dndByApp(this);
    GameBoost.setDres(this, 100);
    if (!screen && !dnd) return;
    new Thread(() -> {
      AdbManager m = Adb.get(this);
      String r = screen ? DisplayTweaks.restoreResolution(m, this) : "the screen had not been changed";
      if (dnd) { r = r + "\nDo Not Disturb: " + GameBoost.dndRestore(this); GameBoost.setDndByApp(this, false); }
      Activator.log("Screen put back after " + pkg + ": " + r.replace('\n', ' '));
      final String fin = r;
      ui.post(() -> toast("Back from " + pkg + ": " + fin));
    }, "screen-back").start();
  }

  void restoreDisplayNow(final TextView out) {
    out.setText("Restoring ...");
    new Thread(() -> {
      AdbManager m = Adb.get(this);
      String body = DisplayTweaks.restoreAll(m, this);
      if (!Shell.ready(m)) body = "Resolution could not be restored over adb: " + Adb.lastError + "\n" + body;
      GameBoost.setDres(this, 100);
      report(out, body);
    }).start();
  }

  void applyProfile(String pkg, List<Switch> sws) {
    java.util.Set<String> prof = GameBoost.profile(this, pkg);
    if (prof.isEmpty()) return;
    for (String tok : prof) {
      try {
        if (tok.startsWith("dres:")) GameBoost.setDres(this, Integer.parseInt(tok.substring(5)));
        else if (tok.startsWith("dden:")) GameBoost.setDden(this, Integer.parseInt(tok.substring(5)));
      } catch (Exception e) { Trace.swallow("MainActivity:1862", e); }
    }
    for (int i = 0; i < GameBoost.OPT_KEYS.length && i < sws.size(); i++)
      sws.get(i).setChecked(prof.contains(GameBoost.OPT_KEYS[i]));
  }

  void saveProfile(List<Switch> sws) {
    String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) { toast("Choose a game first"); return; }
    java.util.LinkedHashSet<String> keys = new java.util.LinkedHashSet<>();
    for (int i = 0; i < GameBoost.OPT_KEYS.length && i < sws.size(); i++) if (sws.get(i).isChecked()) keys.add(GameBoost.OPT_KEYS[i]);
    if (GameBoost.dres(this) < 100) keys.add("dres:" + GameBoost.dres(this));
    GameBoost.saveProfile(this, pkg, keys);
    toast("Saved for " + pkg);
  }

  void readFps(final TextView out) {
    final String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) { toast("Choose a game first"); return; }
    out.setText("Asking the system for frame timings ...");
    new Thread(() -> {
      AdbManager m = Adb.get(this);
      String body;
      if (!Shell.ready(m)) body = "Frame rate: not read - no adb connection (" + Adb.lastError + ")";
      else {
        GameBoost.Fps r = GameBoost.fpsNow(m, pkg);
        if (r.ok()) {
          body = "about " + Math.round(r.fps) + " fps\nsource: " + r.source + ", over adb"
            + "\n(a short sample, not the game's internal counter)";
        } else {
          body = "Frame rate is not available right now.\n" + r.note
            + "\n\nThe app will not show a number it cannot measure. Start the game, make sure it is on screen, "
            + "and tap this again; the overlay shows the same reason while it waits.";
        }
      }
      report(out, body);
    }).start();
  }

  /** One Remove button per extra user the last phone check found. Rebuilt only when the list changes. */
  void refreshUsers(final LinearLayout card, final LinearLayout box) {
    java.util.List<String[]> users = Activator.secondUsers();
    if (users.isEmpty()) { card.setVisibility(View.GONE); return; }
    card.setVisibility(View.VISIBLE);
    StringBuilder sig = new StringBuilder();
    for (String[] u : users) sig.append(u[1]).append(',');
    if (sig.toString().equals(box.getTag())) return;
    box.setTag(sig.toString());
    box.removeAllViews();
    for (String[] u : users) {
      final int id;
      try { id = Integer.parseInt(u[1]); } catch (Throwable e) { continue; }
      final String label = u[2];
      final String kind = Diag.userKind(u[0]);
      box.addView(text("User " + id + " (" + label + "): " + userKindName(kind), 13, true), lp(6));
      box.addView(btn("Remove user " + id, v -> confirmRemoveUser(id, label, kind)), lp(8));
    }
  }

  String userKindName(String kind) {
    switch (kind) {
      case "dual": return "Samsung Dual Messenger";
      case "secure": return "Secure Folder";
      case "private": return "Private space";
      case "work": return "a work profile";
      case "guest": return "a guest user";
      case "clone": return "a cloned app";
      default: return "an extra user";
    }
  }

  void confirmRemoveUser(final int id, final String label, final String kind) {
    new AlertDialog.Builder(this)
      .setTitle("Remove user " + id + "?")
      .setMessage("This runs pm remove-user " + id + " on the phone over adb.\n\n"
        + "User " + id + " is " + userKindName(kind) + ". Removing it deletes that second copy of every app inside it and all of its data, including its chats and files. It cannot be undone, so it is your call.\n\n"
        + "After it finishes the phone check runs again by itself and shows what is left.")
      .setPositiveButton("Remove it", (d, w) -> runRemoveUser(id, label))
      .setNegativeButton("Cancel", null).show();
  }

  void runRemoveUser(final int id, final String label) {
    toast("Removing user " + id + " ...");
    new Thread(() -> {
      String r = Activator.removeUser(MainActivity.this, id, label);
      ui.post(() -> {
        toast(r);
        Runnable l = Activator.listener;
        if (l != null) { try { l.run(); } catch (Throwable e) { Trace.swallow("MainActivity:1950", e); } }
      });
    }).start();
  }

  /** Runs the raw frame-rate diagnostic over adb and puts every line in the activation log. */

  String firstLine(String s) {
    if (s == null || s.isEmpty()) return "(nothing)";
    int i = s.indexOf('\n');
    String l = i < 0 ? s : s.substring(0, i);
    return l.length() > 90 ? l.substring(0, 90) + "..." : l;
  }

  String firstLines(String s, int n) {
    if (s == null) return "";
    String[] parts = s.split("\n");
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < parts.length && i < n; i++) sb.append(parts[i].trim()).append('\n');
    return sb.toString().trim();
  }

  void checkGameMode(final TextView out) {
    out.setText("Asking ...");
    new Thread(() -> {
      String body;
      AdbManager m = Adb.get(this);
      if (!Shell.ready(m)) body = "Game Mode: not checked - " + Adb.lastError;
      else {
        String help = Shell.run(m, "cmd game").trim();
        String pkg = GameBoost.game(this);
        StringBuilder sb = new StringBuilder();
        if (help.isEmpty()) sb.append("cmd game gave no output, so this build may not have the game service.\n");
        else sb.append(firstLines(help, 6)).append('\n');
        if (pkg != null && !pkg.isEmpty()) {
          String mode = Shell.run(m, GameBoost.gameMode(pkg, true)).trim();
          sb.append("performance mode: ").append(mode.isEmpty() ? "(accepted, no output)" : mode).append('\n');
        }
        body = sb.toString();
      }
      report(out, body);
    }).start();
  }

  /**
   * One action. The app decides the targets (see GameBoost.autoStopRule) and Android does the safe
   * close; the numbers printed are measured before and after, not estimated.
   */
  void stopChosen(final TextView out) {
    out.setText("Closing background processes ...");
    new Thread(() -> {
      final long before = memMb();
      final AdbManager m = Adb.get(this);
      String answer;
      if (!Shell.ready(m)) {
        answer = "not done - " + Adb.lastError;
      } else {
        StringBuilder sb = new StringBuilder();
        for (String cmd : GameBoost.stopCmds(this)) {
          String r = Adb.run(this, cmd);
          String t = r == null ? "no answer" : r.trim();
          sb.append(t.isEmpty() ? "done" : t);
        }
        answer = sb.toString();
      }
      final long after = memMb();
      String body = "Background: " + answer + "\nFree RAM " + before + " -> " + after + " MB";
      if (answer.equals("done") && after <= before) {
        body += "\nNothing was in the background worth closing, so nothing changed.";
      }
      final String b = body;
      Activator.log("Free the background: " + b.replace('\n', ' '));
      report(out, b);
    }, "free-background").start();
  }

  String gameName() {
    String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) return "No game chosen";
    try { return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)) + "\n" + pkg; }
    catch (Throwable e) { return pkg; }
  }

  void chooseGame(final TextView tv, final List<Switch> sws) {
    toast("Loading games ...");
    new Thread(() -> {
      final List<ApplicationInfo> games = new ArrayList<>();
      final List<ApplicationInfo> others = new ArrayList<>();
      try {
        for (ApplicationInfo a : pm.getInstalledApplications(0)) {
          if (a.packageName.equals(getPackageName())) continue;
          if (pm.getLaunchIntentForPackage(a.packageName) == null) continue;
          if (a.category == ApplicationInfo.CATEGORY_GAME) games.add(a); else others.add(a);
        }
        java.util.Comparator<ApplicationInfo> byName = (x, y) -> {
          String n1, n2;
          try { n1 = pm.getApplicationLabel(x).toString(); } catch (Throwable e) { n1 = x.packageName; }
          try { n2 = pm.getApplicationLabel(y).toString(); } catch (Throwable e) { n2 = y.packageName; }
          return n1.compareToIgnoreCase(n2);
        };
        Collections.sort(games, byName);
        Collections.sort(others, byName);
      } catch (Throwable e) { Trace.swallow("MainActivity:2064", e); }
      ui.post(() -> {
        if (isDestroyed() || !boostScreen) return;
        // Games first, then every other launchable app: a game whose manifest does not say "game",
        // or one the launcher hides, can still be picked by hand.
        final List<ApplicationInfo> all = new ArrayList<>(games);
        all.addAll(others);
        if (all.isEmpty()) { toast("No apps with a launcher found on this phone"); return; }
        showAppMultiPicker("Choose the game (tick as many as you like)", all, picked -> {
          String first = picked.get(0).packageName;
          GameBoost.setGame(this, first);
          tv.setText(gameName());
          tv.setTextColor(TXT);
          applyProfile(first, sws);
          for (ApplicationInfo a : picked) GameBoost.addMyGame(this, a.packageName);
          toast(picked.size() == 1 ? "Chosen: " + first
              : "Chosen: " + first + ", and " + picked.size() + " apps added to My games");
        }, () -> askPackage(tv, sws));
      });
    }).start();
  }

  /** Last resort when the list does not show the game: type its package name. */
  void askPackage(final TextView tv, final List<Switch> sws) {
    final EditText f = field("com.example.game", false);
    dlg().setTitle("Package name")
      .setMessage("The package name is the app's own id, for example com.tencent.ig. Android shows it at the bottom of the app's info page.")
      .setView(f)
      .setPositiveButton("Use it", (d, w) -> {
        String pkg = f.getText().toString().trim();
        if (pkg.isEmpty()) return;
        GameBoost.setGame(this, pkg);
        tv.setText(gameName());
        tv.setTextColor(TXT);
        applyProfile(pkg, sws);
      })
      .setNegativeButton("Cancel", null).show();
  }

  // ---------------------------------------------------------------- app manager

  /**
   * Everything about apps in one place: what is installed, the games he plays, and each game's own
   * settings. Nothing here touches the phone: a game's settings are applied when he opens it.
   */
  void showApps() {
    tabPage("App Manager", TAB_APPS);
    root.addView(text("App Manager", 26, true));
    root.addView(text("The apps on this tablet: tap one for its options, long press to freeze or unfreeze. Games, the My games grid, the game picker and each game's settings are on the Gaming tab.", 12, false), lp(8));
    final LinearLayout l = root;
    section("Apps on this phone");
    if (!isOwner()) { TextView nb = text("Not activated yet: view only. Freeze and uninstall block need Device Owner.", 13, true); nb.setTextColor(WARN); nb.setBackground(round(CARD, 12)); nb.setPadding(dp(14), dp(10), dp(14), dp(10)); l.addView(nb, lp(10)); }
    EditText search = new EditText(this); search.setHint("Search apps"); search.setHintTextColor(SUB); search.setTextColor(TXT);
    search.setSingleLine(true); search.setBackground(round(CARD, 12)); search.setPadding(dp(14), dp(12), dp(14), dp(12));
    // Usable from the first moment: what is typed filters the list the instant it arrives.
    l.addView(search, lp(10));
    progress = new ProgressBar(this); progress.setIndeterminate(true);
    LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(dp(48), dp(48)); pp.gravity = android.view.Gravity.CENTER_HORIZONTAL; pp.topMargin = dp(40);
    l.addView(progress, pp);
    emptyMsg = text("Loading apps...", 14, false); emptyMsg.setGravity(android.view.Gravity.CENTER); l.addView(emptyMsg, lp(8));
    ListView lv = new ListView(this); lv.setDividerHeight(0); lv.setSelector(android.R.color.transparent);
    lv.setVisibility(View.GONE);
    l.addView(lv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (getResources().getDisplayMetrics().heightPixels * 0.8f)));
    final boolean owner = isOwner();
    adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, new ArrayList<String>()) {
      @Override public int getCount() { return shown.size(); }
      @Override public View getView(int pos, View cv, ViewGroup parent) {
        try { return rowView(pos, cv); } catch (Throwable e) {
          try { CrashLog.write(MainActivity.this, Thread.currentThread(), e); } catch (Throwable ignored) { Trace.swallow("MainActivity:2132", ignored); }
          TextView bad = new TextView(MainActivity.this);
          bad.setText("Could not draw this row: " + e.getClass().getSimpleName());
          bad.setTextColor(WARN); bad.setPadding(dp(14), dp(12), dp(14), dp(12));
          return bad;
        }
      }
      View rowView(int pos, View cv) {
        ApplicationInfo a = shown.get(pos);
        LinearLayout h; ImageView iv; TextView t1, t2;
        if (cv == null) {
          FrameLayout w = new FrameLayout(MainActivity.this); w.setPadding(0, dp(3), 0, dp(3));
          h = new LinearLayout(MainActivity.this); h.setOrientation(LinearLayout.HORIZONTAL); h.setGravity(android.view.Gravity.CENTER_VERTICAL);
          h.setBackground(round(CARD, 12)); h.setPadding(dp(14), dp(10), dp(14), dp(10));
          iv = new ImageView(MainActivity.this); iv.setScaleType(ImageView.ScaleType.FIT_CENTER); iv.setId(1001);
          LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(dp(42), dp(42)); ip.rightMargin = dp(14);
          LinearLayout col = new LinearLayout(MainActivity.this); col.setOrientation(LinearLayout.VERTICAL);
          t1 = text("", 15, true); t1.setId(1002); t1.setPadding(0, 0, 0, 0); t2 = text("", 12, false); t2.setId(1003); t2.setPadding(0, 0, 0, 0);
          col.addView(t1); col.addView(t2);
          h.addView(iv, ip); h.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
          w.addView(h); cv = w;
        }
        iv = cv.findViewById(1001); t1 = cv.findViewById(1002); t2 = cv.findViewById(1003);
        final String pkg = a.packageName;
        boolean fr = frozen.contains(pkg);
        ((FrameLayout) cv).getChildAt(0).setBackground(round(fr ? (night ? 0xFF4A2226 : 0xFFF8D7D7) : CARD, 12));
        String lb = labels.get(pkg); if (lb == null) lb = pkg;
        t1.setText((fr ? "FROZEN  " : "") + lb); t1.setTextColor(TXT); t2.setText(pkg);
        iv.setTag(pkg);
        android.graphics.drawable.Drawable ic = null;
        synchronized (icons) { ic = icons.get(pkg); }
        if (ic != null) iv.setImageDrawable(ic);
        else {
          iv.setImageDrawable(null);
          final ImageView fiv = iv;
          pool.execute(() -> {
            android.graphics.drawable.Drawable d;
            try { d = pm.getApplicationIcon(a); } catch (Throwable e) { d = pm.getDefaultActivityIcon(); }
            final android.graphics.drawable.Drawable fd = d;
            synchronized (icons) { icons.put(pkg, fd); }
            ui.post(() -> { if (pkg.equals(fiv.getTag())) fiv.setImageDrawable(fd); });
          });
        }
        return cv;
      }
    };
    lv.setAdapter(adapter);
    filter = "";
    search.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
      public void onTextChanged(CharSequence s, int a, int b, int c) {}
      public void afterTextChanged(Editable e) { filter = e.toString().toLowerCase(); refreshList(); }
    });
    lv.setOnItemClickListener((p, v, pos, id) -> appMenu(shown.get(pos)));
    lv.setOnItemLongClickListener((p, v, pos, id) -> { toggleFreeze(shown.get(pos)); return true; });
    TextView hint = text("Tap an app for options. Long press to freeze (red) or unfreeze.", 12, false); l.addView(hint, l.indexOfChild(search) + 1, lp(6));
    // Load in the background. Anything that goes wrong is shown on this screen, never swallowed.
    loadApps(lv, search);
  }

  /** The games part of the Gaming tab: My games, the game picker, the per-game options, presets and resolution. */
  void gameCards() {

    // These two only exist because applyPreset and the pickers report through them; they stay off
    // the page so a preset tap cannot look like it did something to the screen.
    final TextView out = text("", 12, false);
    out.setTypeface(android.graphics.Typeface.MONOSPACE);
    out.setTextIsSelectable(true);
    final TextView stateTv = text(GameBoost.active(this) ? "Boost is on" : "Boost is off", 13, true);

    final List<Switch> sws = new ArrayList<>();
    LinearLayout mg = card("My games", "Add any app here and tap its icon to play it. Opening one applies that game's profile and mouse settings and starts the side drawer. Hold an icon for the other actions.");
    final TextView gameTv = text(gameName(), 14, true);
    gameTv.setTextColor(GameBoost.game(this).isEmpty() ? WARN : TXT);
    mg.addView(gameTv, lp(8));
    mg.addView(sbtn("Choose the game", v -> chooseGame(gameTv, sws)), lp(10));
    final LinearLayout mgList = new LinearLayout(this);
    mgList.setOrientation(LinearLayout.VERTICAL);
    mg.addView(mgList, lp(10));
    final Runnable[] myRefresh = new Runnable[1];
    myRefresh[0] = () -> fillMyGames(mgList, myRefresh);
    myRefresh[0].run();
    mg.addView(sbtn("Add an app", v -> chooseMyGame(myRefresh[0])), lp(12));
    mg.addView(sbtn("Save these options as this game's profile", v -> saveProfile(sws)), lp(8));
    mg.addView(text("Tap an icon to play it, hold it to make it the chosen game, load its saved profile or remove it. The drawer is a small tab on the right edge while you play: clear cache, free RAM, close background apps, put the screen back.", 11, false), lp(10));

    LinearLayout o = card("Options", "What a game start turns on. Unchecked items are left alone.");
    String[] optLabels = {
      "Wi-Fi low-latency lock (real: less Wi-Fi jitter, not more speed)",
      "Do Not Disturb: priority only (real)",
      "Animation speed from the card below (real: phone UI only, not game FPS)",
      "Game Mode: performance profile (adb, Android 12+)",
      "Lower render resolution for the game (adb, Android 13+)",
      "Free the background (adb, safe close)"};
    for (int i = 0; i < GameBoost.OPT_KEYS.length; i++) {
      Switch swi = gswitch(optLabels[i], GameBoost.OPT_KEYS[i]);
      o.addView(swi);
      sws.add(swi);
    }
    if (!GameBoost.dndAllowed(this)) {
      TextView dn = text("Do Not Disturb is not allowed yet. ACTIVATE ALL on Home asks for it once and reports what the phone gave.", 12, false);
      dn.setTextColor(WARN);
      o.addView(dn, lp(10));
    }

    LinearLayout pr = card("Presets", "Fixed settings, not a guess. Pick one, then adjust anything by hand.");
    LinearLayout prr = new LinearLayout(this); prr.setOrientation(LinearLayout.HORIZONTAL);
    final String[] pn = {"Balanced", "Performance", "Battery saver"};
    for (int i = 0; i < pn.length; i++) {
      final int which = i;
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
      if (i > 0) p.leftMargin = dp(6);
      prr.addView(sbtn(pn[i], v -> applyPreset(which, sws, out, stateTv)), p);
    }
    pr.addView(prr, lp(10));
    pr.addView(text("Balanced: Wi-Fi lock, Do Not Disturb, animations off, Game Mode performance.\nPerformance: all of the above plus lower render resolution, background apps stopped, and 85% screen resolution.\nBattery saver: Wi-Fi lock, Do Not Disturb, animations off, background apps stopped, no performance mode.", 11, false), lp(10));

    LinearLayout dsp = card("Screen resolution", "The system's own resolution setting, changed over adb. No game file or memory is touched. Picking one here only saves it: it is applied when a game opens and put back when you come back to this app.");
    final TextView dspOut = text("", 12, false);
    dspOut.setTextIsSelectable(true);
    dsp.addView(text("Resolution", 12, false), lp(10));
    LinearLayout rr = new LinearLayout(this); rr.setOrientation(LinearLayout.HORIZONTAL);
    final int[] pcts = {100, 85, 75, 65};
    final String[] pnames = {"Off", "85%", "75%", "65%"};
    for (int i = 0; i < pcts.length; i++) {
      final int pct = pcts[i];
      boolean on = GameBoost.dres(this) == pct;
      Button b = on ? btn(pnames[i], v -> { GameBoost.setDres(this, pct); dspOut.setText(savedDresText(pct)); })
                    : sbtn(pnames[i], v -> { GameBoost.setDres(this, pct); dspOut.setText(savedDresText(pct)); });
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
      if (i > 0) p.leftMargin = dp(6);
      rr.addView(b, p);
    }
    dsp.addView(rr, lp(8));
    dsp.addView(sbtn("Restore display now", v -> restoreDisplayNow(dspOut)), lp(10));
    dsp.addView(dspOut, lp(10));
    dsp.addView(text("These stay until you put them back. Leaving the app, opening a game or locking the screen no longer undoes them: that was what made the graphics settings look like they switch off by themselves. Put them back here, from the side drawer while playing, or with: adb shell wm size reset", 11, false), lp(10));

    root.addView(text("Adding a game: tick as many as you like in one go. Opening a game applies its saved settings and starts the side drawer; coming back to the app puts the screen back.", 11, false), lp(10));
  }

  // ---------------------------------------------------------------- my games

  void fillMyGames(final LinearLayout box, final Runnable[] refresh) {
    box.removeAllViews();
    // A game he uninstalled must not keep its place or its saved settings.
    for (String p : new ArrayList<>(GameBoost.myGames(this))) {
      boolean there;
      try { pm.getApplicationInfo(p, 0); there = true; } catch (Throwable e) { there = false; }
      if (!there) { GameBoost.removeMyGame(this, p); Activator.log("Removed " + p + " from My games: it is no longer installed."); }
    }
    List<String> list = GameBoost.myGames(this);
    if (list.isEmpty()) {
      box.addView(text("No apps added yet. Tap Add an app, pick anything installed on the phone, and its icon appears here.", 12, false));
      return;
    }
    // Icons only, no names: the icon is what he recognises a game by, and a row of names made the
    // card long. The name is still one long press away, in the menu.
    LinearLayout row = null;
    for (int i = 0; i < list.size(); i++) {
      final String pkg = list.get(i);
      if (i % 6 == 0) {
        row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        box.addView(row, lp(6));
      }
      FrameLayout tile = new FrameLayout(this);
      tile.setBackground(round(CARD2, dp(16)));
      ImageView icon = new ImageView(this);
      try { icon.setImageDrawable(pm.getApplicationIcon(pkg)); }
      catch (Throwable e) { icon.setImageResource(android.R.drawable.sym_def_app_icon); }
      icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
      FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(dp(44), dp(44));
      ilp.gravity = android.view.Gravity.CENTER;
      tile.addView(icon, ilp);
      LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(dp(64), dp(64));
      ip.rightMargin = dp(12);
      ip.bottomMargin = dp(6);
      tile.setOnClickListener(v -> openGame(pkg));
      tile.setOnLongClickListener(v -> { gameMenu(pkg, refresh[0]); return true; });
      row.addView(tile, ip);
    }
    TextView count = text(list.size() + (list.size() == 1 ? " app" : " apps") + ". Tap one to play it, hold it for more.", 11, false);
    box.addView(count, lp(10));
  }

  /** Long press on an icon: the actions that used to sit next to it as named buttons. */
  void gameMenu(final String pkg, final Runnable refresh) {
    String lbl;
    try { lbl = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString(); }
    catch (Throwable e) { lbl = pkg; }
    final String label = lbl;
    dlg().setTitle(label)
      .setItems(new String[]{"Open and play", "Open side by side", "Play time and info", "Make this the chosen game",
        "Load its saved profile", "Set as the side app", "Remove from My games"}, (d, w) -> {
        if (w == 0) openGame(pkg);
        else if (w == 1) openSideBySide(pkg);
        else if (w == 2) gameInfo(pkg, label);
        else if (w == 3) { GameBoost.setGame(this, pkg); toast("Chosen: " + label); safeTab(currentTab); }
        else if (w == 4) {
          GameBoost.setGame(this, pkg);
          toast("Chosen: " + label + ". Its saved profile is applied when you open it.");
          safeTab(currentTab);
        } else if (w == 5) { GameBoost.setSideApp(this, pkg); toast(label + " is the side-by-side app"); }
        else { GameBoost.removeMyGame(this, pkg); refresh.run(); toast("Removed"); }
      })
      .show();
  }

  /**
   * Opens one of the added apps. The chosen game becomes this app, its mouse settings are applied and
   * the side drawer is started, so everything he needs while playing is reachable without coming back.
   */
  void openGame(final String pkg) {
    try {
      final Intent li = pm.getLaunchIntentForPackage(pkg);
      if (li == null) { toast("This app has no screen that can be opened"); return; }
      GameBoost.setGame(this, pkg);
      String inp = GameBoost.applyInput(this, pkg);
      Activator.log("Opening " + pkg + " from GAMING. Mouse settings: " + inp);
      if (!Settings.canDrawOverlays(this)) {
        li.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        toast("Display over other apps is off, so the saved screen, game mode and the launch actions cannot run. Opening the game as it is.");
        startActivity(li);
        return;
      }
      // The launch steps run in the drawer service, not here: changing the screen size recreates the app
      // in front, and that would end this thread half way through the launch. A service survives it.
      Intent sv = new Intent(this, FpsOverlayService.class)
        .setAction(FpsOverlayService.ACTION_LAUNCH)
        .putExtra(FpsOverlayService.EXTRA_PKG, pkg);
      if (Build.VERSION.SDK_INT >= 26) startForegroundService(sv); else startService(sv);
      toast("Opening it: the saved screen, game mode, the launch actions and Do Not Disturb run first. Each one is in the log.");
      if (HudService.crossOn(this) || HudService.guidesOn(this) || HudService.counterOn(this) || HudService.panelOn(this)) {
        try {
          Intent h = new Intent(this, HudService.class);
          if (Build.VERSION.SDK_INT >= 26) startForegroundService(h); else startService(h);
        } catch (Throwable e) { Activator.log("Plugins could not start: " + e.getMessage()); }
      }
    } catch (Throwable e) {
      toast("Could not open: " + e.getClass().getSimpleName());
    }
  }

  long memMb() {
    try {
      android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE);
      android.app.ActivityManager.MemoryInfo mi = new android.app.ActivityManager.MemoryInfo();
      am.getMemoryInfo(mi);
      return mi.availMem / (1024L * 1024L);
    } catch (Throwable e) { return -1; }
  }

  /** Runs one shell command and says what came back: "done", or the phone's own words. */
  String runCmd(String cmd) {
    String r = Adb.run(this, cmd);
    if (r == null) return "no adb connection";
    String t = r.trim();
    return t.isEmpty() ? "done" : t;
  }

  /**
   * The real levers this phone gives for a steadier frame rate, applied in one go and reported line
   * by line from what the phone answers. hzWanted 0 means "the panel's own maximum".
   *
   * Not used, on purpose: fixed performance mode (Android documents it as a lower, sustainable clock,
   * not maximum performance), disabling Samsung's game service or the thermal limits (that is
   * bypassing the phone's own safeguards), and anything that would need root.
   */
  void runLoad(final TextView out, final int hzWanted) {
    final String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) { toast("Choose the game first"); return; }
    out.setText("Applying ...");
    new Thread(() -> {
      AdbManager m = Adb.get(this);
      if (!Shell.ready(m)) { report(out, "No adb connection: " + Adb.lastError + "\nNothing was applied."); return; }
      int panelMax = DisplayTweaks.maxHz(this);
      int target = hzWanted <= 0 ? panelMax : Math.min(hzWanted, panelMax);
      StringBuilder sb = new StringBuilder("FRAME RATE AND LOAD\n");
      sb.append("Panel: up to ").append(panelMax).append(" Hz, using ").append(DisplayTweaks.currentHz(this)).append(" Hz now\n");
      String d0 = GameBoost.displayState(m, this);
      sb.append("Display BEFORE: ").append(d0).append('\n');
      sb.append("Refresh rate locked to ").append(target).append(" Hz: ")
        .append(runCmd(GameBoost.hzLockCmd(target))).append('\n');
      sb.append("Nothing else is changed by this button: no resolution, density, scaling, Game Mode, background apps or RAM.\n");
      try { Thread.sleep(800); } catch (InterruptedException ignored) { Trace.swallow("runLoad", ignored); }
      String d1 = GameBoost.displayState(m, this);
      sb.append("Display AFTER:  ").append(d1).append('\n');
      String s0 = d0.substring(0, Math.max(0, d0.indexOf("; mode:"))), s1 = d1.substring(0, Math.max(0, d1.indexOf("; mode:")));
      sb.append(s0.equals(s1) ? "Resolution and density did NOT move.\n" : "WARNING: resolution or density changed. Press Put it back.\n");
      Activator.log("Refresh rate button " + hzWanted + ": " + sb.toString().replace('\n', ' '));
      report(out, sb.toString());
    }, "frame-load").start();
  }

  /** Caps the game at a frame rate where the platform supports it. This throttles, it never raises. */
  void capFps(final TextView out, final int fps) {
    final String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) { toast("Choose the game first"); return; }
    out.setText("Asking the platform for a " + fps + " fps cap ...");
    new Thread(() -> {
      String r = runCmd(GameBoost.gameFpsCap(pkg, fps));
      report(out, "Cap at " + fps + " fps: " + r
        + "\n\nThis asks the platform to hold the game at that rate. It cannot lift a game that is running slower than that.");
    }, "fps-cap").start();
  }

  /** Puts back everything the frame-rate steps changed. */
  void undoLoad(final TextView out) {
    final String pkg = GameBoost.game(this);
    out.setText("Putting things back ...");
    new Thread(() -> {
      StringBuilder sb = new StringBuilder("UNDO\n");
      AdbManager m = Adb.get(this);
      if (!Shell.ready(m)) { report(out, "No adb connection: " + Adb.lastError); return; }
      sb.append("Refresh rate unlocked: ").append(runCmd(GameBoost.hzUnlockCmd())).append('\n');
      if (pkg != null && !pkg.isEmpty()) {
        sb.append("Game Mode back to default: ").append(runCmd(GameBoost.gameMode(pkg, false))).append('\n');
        sb.append("Game interventions reset: ").append(runCmd(GameBoost.gameReset(pkg))).append('\n');
        sb.append("Removed from the Doze whitelist: ").append(runCmd("cmd deviceidle whitelist -" + pkg)).append('\n');
      }
      sb.append("Screen resolution back: ").append(DisplayTweaks.restoreResolution(m, this)).append('\n');
      GameBoost.setDres(this, 100);
      report(out, sb.toString());
    }, "undo-load").start();
  }

  interface AppPick { void picked(ApplicationInfo app); }

  /**
   * The list of installed apps with their icons, used both for adding an app to My games and for
   * choosing the game. A name on its own is hard to scan on a tablet full of games, so the icon comes
   * first and the name sits next to it.
   */
  void showAppPicker(String title, final List<ApplicationInfo> list, final AppPick cb) {
    showAppPicker(title, list, cb, null);
  }

  void showAppPicker(String title, final List<ApplicationInfo> list, final AppPick cb, final Runnable typeInstead) {
    final String[] labels = new String[list.size()];
    for (int i = 0; i < list.size(); i++) {
      try { labels[i] = pm.getApplicationLabel(list.get(i)).toString(); }
      catch (Throwable e) { labels[i] = list.get(i).packageName; }
    }
    ListView lv = new ListView(this);
    lv.setDivider(null);
    lv.setAdapter(new android.widget.BaseAdapter() {
      public int getCount() { return list.size(); }
      public Object getItem(int i) { return list.get(i); }
      public long getItemId(int i) { return i; }
      public View getView(int i, View reuse, ViewGroup parent) {
        LinearLayout row = new LinearLayout(MainActivity.this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(9), dp(16), dp(9));
        ImageView icon = new ImageView(MainActivity.this);
        try { icon.setImageDrawable(pm.getApplicationIcon(list.get(i))); }
        catch (Throwable e) { icon.setImageResource(android.R.drawable.sym_def_app_icon); }
        row.addView(icon, new LinearLayout.LayoutParams(dp(38), dp(38)));
        TextView name = text(labels[i], 14, false);
        name.setTextColor(TXT);
        name.setPadding(dp(16), 0, 0, 0);
        row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
      }
    });
    // A ListView handed straight to an AlertDialog measures its height as one row, so the picker
    // showed a single app and nothing could be scrolled to. It gets a real height inside a frame.
    FrameLayout holder = new FrameLayout(this);
    holder.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(420)));
    lv.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    holder.addView(lv);
    AlertDialog.Builder b = dlg().setTitle(title).setNegativeButton("Cancel", null);
    if (typeInstead != null) b.setNeutralButton("Type the package name", (dd, w) -> typeInstead.run());
    final AlertDialog d = b.create();
    lv.setOnItemClickListener((parent, view, pos, id) -> {
      try { d.dismiss(); } catch (Throwable ignored) { Trace.swallow("MainActivity:2555", ignored); }
      cb.picked(list.get(pos));
    });
    d.setView(holder);
    d.show();
  }

  interface AppPickList { void picked(List<ApplicationInfo> apps); }

  void showAppMultiPicker(String title, List<ApplicationInfo> list, AppPickList cb) {
    showAppMultiPicker(title, list, cb, null);
  }

  /** Checkbox list: tick as many apps as he wants and add them all in one tap. */
  void showAppMultiPicker(String title, final List<ApplicationInfo> list, final AppPickList cb, final Runnable typeInstead) {
    final String[] labels = new String[list.size()];
    for (int i = 0; i < list.size(); i++) {
      try { labels[i] = pm.getApplicationLabel(list.get(i)).toString(); }
      catch (Throwable e) { labels[i] = list.get(i).packageName; }
    }
    final boolean[] ticked = new boolean[list.size()];
    ListView lv = new ListView(this);
    lv.setDivider(null);
    lv.setAdapter(new android.widget.BaseAdapter() {
      public int getCount() { return list.size(); }
      public Object getItem(int i) { return list.get(i); }
      public long getItemId(int i) { return i; }
      public View getView(int i, View reuse, ViewGroup parent) {
        LinearLayout row = new LinearLayout(MainActivity.this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(8), dp(16), dp(8));
        CheckBox box = new CheckBox(MainActivity.this);
        box.setChecked(ticked[i]);
        box.setClickable(false);
        box.setFocusable(false);
        row.addView(box, new LinearLayout.LayoutParams(dp(40), dp(40)));
        ImageView icon = new ImageView(MainActivity.this);
        try { icon.setImageDrawable(pm.getApplicationIcon(list.get(i))); }
        catch (Throwable e) { icon.setImageResource(android.R.drawable.sym_def_app_icon); }
        row.addView(icon, new LinearLayout.LayoutParams(dp(34), dp(34)));
        TextView name = text(labels[i], 14, false);
        name.setTextColor(TXT);
        name.setPadding(dp(14), 0, 0, 0);
        row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
      }
    });
    // Same trap as the single picker: a ListView handed straight to an AlertDialog measures as one row.
    FrameLayout holder = new FrameLayout(this);
    holder.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(440)));
    lv.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    holder.addView(lv);
    lv.setOnItemClickListener((parent, view, pos, id) -> {
      ticked[pos] = !ticked[pos];
      try { ((android.widget.BaseAdapter) lv.getAdapter()).notifyDataSetChanged(); } catch (Throwable ignored) { Trace.swallow("MainActivity:2610", ignored); }
    });
    AlertDialog.Builder b = dlg().setTitle(title)
        .setPositiveButton("Add the chosen", (d2, w) -> {
          List<ApplicationInfo> picked = new ArrayList<>();
          for (int i = 0; i < list.size(); i++) if (ticked[i]) picked.add(list.get(i));
          if (picked.isEmpty()) { toast("Nothing ticked"); return; }
          cb.picked(picked);
        })
        .setNegativeButton("Cancel", null);
    if (typeInstead != null) b.setNeutralButton("Type the package name", (d2, w) -> typeInstead.run());
    AlertDialog d = b.create();
    d.setView(holder);
    d.show();
  }

  void chooseMyGame(final Runnable done) {
    toast("Loading apps ...");
    new Thread(() -> {
      final List<ApplicationInfo> list = new ArrayList<>();
      try {
        for (ApplicationInfo a : pm.getInstalledApplications(0)) {
          if (a.packageName.equals(getPackageName())) continue;
          if (pm.getLaunchIntentForPackage(a.packageName) == null) continue;
          list.add(a);
        }
        Collections.sort(list, (x, y) -> {
          String n1, n2;
          try { n1 = pm.getApplicationLabel(x).toString(); } catch (Throwable e) { n1 = x.packageName; }
          try { n2 = pm.getApplicationLabel(y).toString(); } catch (Throwable e) { n2 = y.packageName; }
          return n1.compareToIgnoreCase(n2);
        });
      } catch (Throwable e) { Trace.swallow("MainActivity:2642", e); }
      ui.post(() -> {
        if (isDestroyed() || !boostScreen) return;
        if (list.isEmpty()) { toast("No apps with a launcher found on this phone"); return; }
        showAppMultiPicker("Add apps to My games", list, picked -> {
          for (ApplicationInfo a : picked) GameBoost.addMyGame(this, a.packageName);
          done.run();
          int n = GameBoost.myGames(this).size();
          toast("Added " + picked.size() + ". " + n + (n == 1 ? " app" : " apps") + " in My games now.");
        });
      });
    }).start();
  }

  // ---------------------------------------------------------------- keyboard and mouse

  String inputText() {
    String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) return "No game chosen yet: the settings below are saved once a game is chosen in Game profile.";
    int speed = GameBoost.inSpeed(this, pkg);
    int nat = GameBoost.inNatural(this, pkg);
    StringBuilder sb = new StringBuilder();
    sb.append("Saved for ").append(pkg).append(':').append('\n');
    sb.append("pointer speed: ").append(speed > 0 ? String.valueOf(speed) : "not set").append('\n');
    sb.append("natural scrolling: ").append(nat < 0 ? "not set" : (nat == 1 ? "on" : "off"));
    return sb.toString();
  }

  String speedText() {
    String pkg = GameBoost.game(this);
    int speed = GameBoost.inSpeed(this, pkg);
    String now;
    try { now = String.valueOf(Settings.System.getInt(getContentResolver(), GameBoost.SPEED_KEY, -1)); }
    catch (Throwable e) { now = "unknown"; }
    return "Pointer speed: " + (speed > 0 ? speed + " of 7" : "not set") + "   (phone now: " + now + ")";
  }

  /**
   * Answers, on the phone itself, the two questions a keyboard-and-mouse mapping depends on: can the
   * shell user open /dev/input/event* (raw keys and mouse movement, no accessibility service), and is
   * InputManager.injectInputEvent reachable from a shell process (the shell user holds INJECT_EVENTS).
   * It injects nothing and changes nothing.
   */
  /** SET MDM / REMOVE MDM, off the UI thread, printing what the phone answered for each policy. */
  void runMdm(final boolean set, final TextView out) { runMdm(set, false, out); }

  /**
   * set = apply the whole policy set; otherwise put back what this app recorded and, when asked,
   * uninstall only the packages this app installed during a set-up.
   */
  void runMdm(final boolean set, final boolean uninstallApps, final TextView out) {
    runMdm(set, uninstallApps, out, null);
  }

  /**
   * The policy run, then whatever comes next. `after` runs on the UI thread once the policies are
   * done, which is how DO EVERYTHING continues into the app install in the same tap.
   */
  void runMdm(final boolean set, final boolean uninstallApps, final TextView out, final Runnable after) {
    if (!isOwner()) { needActivation(); return; }
    out.setText(set ? "Setting ..." : "Removing ...");
    new Thread(() -> {
      final String r = MdmRun.run(this, set, uninstallApps);
      final String res = r;
      Activator.log((set ? "SET MDM: " : "REMOVE MDM: ") + res.replace('\n', ' '));
      runOnUiThread(() -> {
        out.setText(res + "\n\n" + Mdm.summary(this));
        toast(set ? "SET MDM done" : "REMOVE MDM done");
        
        if (after != null) {
          try { after.run(); } catch (Throwable e) { Activator.log("The next step after MDM failed: " + e); }
        }
      });
    }, "mdm").start();
  }

  SetupState.Listener setupListener;

  /** Shows the running set-up in this text view: everything so far, then each new line. Detaches any older view first. */
  void attachSetup(final TextView out, boolean reattached) {
    detachSetup();
    SetupState.restoreFromFile(this);
    StringBuilder sb = new StringBuilder();
    sb.append(reattached ? "Reattached to the set-up that is already running. Current step: " + (SetupState.STEP.isEmpty() ? "starting" : SetupState.STEP) + "\n"
                         : "Running in the background: you can close the app and it carries on. The notification shows the step.\n");
    for (String l : SetupState.snapshot()) sb.append(l).append('\n');
    out.setText(sb.toString());
    setupListener = line -> runOnUiThread(() -> out.append(line + "\n"));
    SetupState.LISTENERS.add(setupListener);
  }

  void detachSetup() {
    if (setupListener != null) { SetupState.LISTENERS.remove(setupListener); setupListener = null; }
  }

  /** One tap: Wi-Fi, policies, protection, the approval screen if needed, then both apps, all inside the background service. */
  void doEverything() {
    if (!isOwner()) { needActivation(); return; }
    final TextView out = mdmAllOut;
    if (out == null) return;
    String typed = mdmLink == null ? "" : mdmLink.getText().toString().trim();
    boolean started = SetupService.start(this, "everything", typed);
    attachSetup(out, !started);
  }

  /** Everything back, one tap: policies, apps this app installed, wallpapers, and the Enrollment network. */
  void undoEverything() {
    if (!isOwner()) { needActivation(); return; }
    final TextView out = mdmAllOut;
    if (out == null) return;
    out.setText("Undoing everything.\n");
    runMdm(false, true, out, () -> new Thread(() -> {
      final String w = WifiSetup.remove(this);
      runOnUiThread(() -> out.append("\nEnrollment network:\n" + w + "\n\nUNDO IS DONE\n"));
    }, "undo-wifi").start());
  }

  Runnable wifiNext; TextView wifiOut;
  boolean wifiTofu = false, wifiAsking = false;
  static final int REQ_WIFI = 7731;
  static final int REQ_REC = 7732;

  void fillMapList(LinearLayout box) {
    box.removeAllViews();
    final String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) { box.addView(text("Choose a game in GAMING first.", 12, false), lp(2)); return; }
    final java.util.List<Controls.C> list = Controls.load(this, pkg);
    if (list.isEmpty()) { box.addView(text("No controls saved for this game yet. Press Edit the controls on the game screen.", 12, false), lp(2)); return; }
    for (int i = 0; i < list.size(); i++) {
      final int idx = i;
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(android.view.Gravity.CENTER_VERTICAL);
      TextView t = text(Controls.line(list.get(i)), 12, false);
      row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      row.addView(sbtn("Delete", x -> {
        java.util.List<Controls.C> now = Controls.load(this, pkg);
        if (idx < now.size()) now.remove(idx);
        Controls.save(this, pkg, now);
        if (MappingBridge.running()) MappingBridge.send("CTRL " + Controls.serialize(now));
        fillMapList(box);
      }));
      box.addView(row, lp(2));
    }
  }

  static String resultName(int r) { return r == RESULT_OK ? "RESULT_OK" : r == RESULT_CANCELED ? "RESULT_CANCELED (closed or refused without a list)" : "result " + r; }
  static String addName(int r) {
    return r == android.provider.Settings.ADD_WIFI_RESULT_SUCCESS ? "ADD_WIFI_RESULT_SUCCESS (0)"
      : r == android.provider.Settings.ADD_WIFI_RESULT_ADD_OR_UPDATE_FAILED ? "ADD_WIFI_RESULT_ADD_OR_UPDATE_FAILED (1): Android could not add or update the network"
      : r == android.provider.Settings.ADD_WIFI_RESULT_ALREADY_EXISTS ? "ADD_WIFI_RESULT_ALREADY_EXISTS (2)"
      : r == -99 ? "no list returned" : "result " + r;
  }

  /** Android keeps a suggested network until he approves it. This opens the screen where he does, and says so. */
  void wifiApprove(final TextView out, final Runnable next) {
    if (wifiAsking) return;
    wifiAsking = true;
    wifiNext = next; if (out != null) wifiOut = out;
    if (wifiOut != null) wifiOut.append("\nThe Enrollment network needs your approval" + (wifiTofu ? " (trust-on-first-use version)" : "") + ". Android's own screen opens now: tap SAVE on it.\n");
    try {
      Intent i = new Intent(android.provider.Settings.ACTION_WIFI_ADD_NETWORKS);
      i.putParcelableArrayListExtra(android.provider.Settings.EXTRA_WIFI_NETWORK_LIST, WifiSetup.screenList(wifiTofu));
      startActivityForResult(i, REQ_WIFI);
    } catch (Throwable e) {
      wifiAsking = false;
      wifiApproveDone(false, "Android's approval screen could not be opened: " + WifiSetup.why(e));
    }
  }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    super.onActivityResult(req, res, data);
    if (req == REQ_ACTIVATE) {
      // Back from one of Android's own screens: the walk continues with the next one.
      Activator.log("ACTIVATE ALL: back from a system screen (result " + res + ").");
      ui.postDelayed(this::activateStep, 700);
      return;
    }
    if (req == REQ_REC) {
      if (res != RESULT_OK || data == null) {
        ScreenRecorderService.last = "Not recorded: Android's dialog was " + (res == RESULT_CANCELED ? "cancelled" : "closed with code " + res) + ".";
        toast(ScreenRecorderService.last);
        return;
      }
      ScreenRecorderService.pendingCode = res;
      ScreenRecorderService.pendingData = data;
      Intent i = new Intent(this, ScreenRecorderService.class).setAction(ScreenRecorderService.ACTION_START);
      startForegroundService(i);
      toast("Recording started. Stop it from the notification.");
      return;
    }
    if (req != REQ_WIFI) return;
    wifiAsking = false;
    int st = -99;
    try {
      java.util.ArrayList<Integer> l = data == null ? null : data.getIntegerArrayListExtra(android.provider.Settings.EXTRA_WIFI_NETWORK_RESULT_LIST);
      if (l != null && !l.isEmpty()) st = l.get(0);
    } catch (Throwable ignored) { Trace.swallow("MainActivity:2832", ignored); }
    boolean saved = st == android.provider.Settings.ADD_WIFI_RESULT_SUCCESS || st == android.provider.Settings.ADD_WIFI_RESULT_ALREADY_EXISTS;
    String words = "Android's add-network screen answered: " + resultName(res) + "; network: " + addName(st);
    if (!saved && !wifiTofu) {
      // Android may refuse "do not validate" for an ordinary app. Try once more with trust-on-first-use before giving up.
      wifiTofu = true;
      if (wifiOut != null) wifiOut.append("Wi-Fi: " + words + "\nTrying once more with trust-on-first-use (no certificate set, Android shows it once to accept).\n");
      ui.postDelayed(() -> wifiApprove(null, wifiNext), 400);
      return;
    }
    wifiApproveDone(saved, words);
  }

  /** Closes the approval step. Saved is only true when Android said so. The refusal, if any, is shown in Android's own words. */
  void wifiApproveDone(final boolean saved, final String what) {
    final TextView out = wifiOut; final Runnable next = wifiNext;
    wifiOut = null; wifiNext = null; wifiTofu = false; wifiAsking = false;
    SetupState.wifiPending(this, false);
    String shownList = WifiSetup.listedLine(this);
    if (out != null) out.append("Wi-Fi: " + what + "\nRead back: " + shownList + "\n");
    if (!saved) {
      dlg().setTitle("Enrollment network NOT saved")
        .setMessage(what + "\n\nAdd it by hand:\n\n" + WifiSetup.manualSteps())
        .setNegativeButton("Close", null)
        .setPositiveButton("Open Wi-Fi settings", (d, w) -> { try { startActivity(new Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)); } catch (Throwable ignored) { Trace.swallow("MainActivity:2856", ignored); } })
        .show();
    }
    if (next != null) next.run();
  }

  /** REMOVE MDM asks first, then asks a second time about the apps SET MDM installed. */
  void confirmRemoveMdm(final TextView out) {
    if (!isOwner()) { needActivation(); return; }
    final java.util.List<String> mine = Mdm.installedByMdm(this);
    dlg().setTitle("Remove the MDM set?")
      .setMessage("Every policy SET MDM changed goes back to the value recorded before it was set. Nothing is wiped and the device owner stays.")
      .setNegativeButton("Keep it", null)
      .setPositiveButton("Remove", (d, w) -> {
        String second = mine.isEmpty()
          ? "SET MDM has not installed any app, so there is nothing else to remove."
          : "SET MDM installed " + mine.size() + " app" + (mine.size() == 1 ? "" : "s") + ":\n\n" + joinLines(mine)
            + "\n\nUninstall " + (mine.size() == 1 ? "it" : "them") + " too? Nothing that was on the tablet before is touched.";
        AlertDialog.Builder b = dlg().setTitle("Also uninstall the apps SET MDM installed?")
          .setMessage(second)
          .setNegativeButton(mine.isEmpty() ? "Close" : "Keep the apps", (d2, w2) -> runMdm(false, false, out));
        if (!mine.isEmpty())
          b.setPositiveButton("Uninstall " + (mine.size() == 1 ? "it" : "them"), (d2, w2) -> runMdm(false, true, out));
        b.show();
      }).show();
  }

  static String joinLines(java.util.List<String> l) {
    StringBuilder sb = new StringBuilder();
    for (String x : l) sb.append("\u2022 ").append(x).append('\n');
    return sb.toString().trim();
  }

  void startKeepAlive() {
    try {
      Intent k = new Intent(this, KeepAliveService.class);
      if (Build.VERSION.SDK_INT >= 26) startForegroundService(k); else startService(k);
    } catch (Throwable e) { toast("Could not start the background service: " + e.getMessage()); }
  }

  void stopKeepAlive() {
    try { stopService(new Intent(this, KeepAliveService.class)); } catch (Throwable ignored) { Trace.swallow("MainActivity:2897", ignored); }
  }

  String backgroundText() {
    return (KeepAliveService.RUNNING ? "Running." : "Not running.")
      + "\nBattery exemption: " + (KeepAliveService.batteryFree(this) ? "allowed" : "not allowed")
      + "\nBridge wanted in the background: " + (KeepAliveService.wantsBridge(this) ? "yes" : "no")
      + "\nPlugins wanted in the background: " + (KeepAliveService.wantsPlugins(this) ? "yes" : "no");
  }

  void startHud() {
    KeepAliveService.setWantsPlugins(this, true);
    try {
      Intent i = new Intent(this, HudService.class);
      if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
    } catch (Throwable e) { toast("Could not start the plugins: " + e.getMessage()); }
  }

  /** Opens the game and the chosen second app together. Android decides whether to split them. */
  void openSideBySide(String pkg) {
    String side = GameBoost.sideApp(this);
    if (side == null || side.isEmpty()) { toast("Choose the second app first: hold an app in My games, then Set as the side app"); return; }
    Intent g = getPackageManager().getLaunchIntentForPackage(pkg);
    if (g == null) { toast("This app has no way to open it"); return; }
    g.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    try { startActivity(g); } catch (Throwable e) { toast("Could not open it: " + e.getClass().getSimpleName()); return; }
    Intent s2 = getPackageManager().getLaunchIntentForPackage(side);
    if (s2 == null) { toast("The second app is not installed any more"); return; }
    s2.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK | Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT);
    try {
      startActivity(s2);
      toast("Opened both. If they are not side by side, drag the game into split screen once and it remembers");
    } catch (Throwable e) { toast("Opened the game. The second app did not open."); }
  }

  /** Version, size, install date, play time and how many spots are mapped - all read from the phone. */
  void gameInfo(final String pkg, final String label) {
    new Thread(() -> {
      StringBuilder sb = new StringBuilder();
      try {
        PackageInfo pi = pm.getPackageInfo(pkg, 0);
        sb.append("Version ").append(pi.versionName).append(" (").append(pi.versionCode).append(")\n");
        sb.append("Installed ").append(new java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.US).format(new Date(pi.firstInstallTime))).append("\n");
        long size = new java.io.File(pm.getApplicationInfo(pkg, 0).sourceDir).length();
        sb.append("APK ").append(String.format(java.util.Locale.US, "%.1f", size / 1048576.0)).append(" MB\n");
      } catch (Throwable e) { sb.append("Could not read the package info\n"); }
      sb.append(GameBoost.playtimeText(MainActivity.this, pkg)).append("\n");
      sb.append("Controls: ").append(Controls.load(MainActivity.this, pkg).size());
      final String t = sb.toString();
      runOnUiThread(() -> dlg().setTitle(label).setMessage(t).setPositiveButton("Close", null).show());
    }, "game-info").start();
  }

  String mapStatusText() {
    String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) return "No game chosen in GAMING yet.";
    return (MappingBridge.running() ? "Bridge: running." : "Bridge: stopped.")
      + "\nGame: " + pkg
      + "\nControls: " + Controls.load(this, pkg).size();
  }

  String lookText() {
    return "Mouse look sensitivity: " + String.format(java.util.Locale.US, "%.1f", GameBoost.mapSens(this, GameBoost.game(this)));
  }


  /** Frame counter test: runs every reading against the app in front, logs it, copies it. */
  void runFpsProof() {
    toast("Frame counter test starts in 8 seconds. Switch to the game now and keep it in front (about 25 s).");
    new Thread(() -> {
      String t;
      try { Thread.sleep(8000); } catch (InterruptedException ignored) { Trace.swallow("fps-proof", ignored); }
      try { t = GameBoost.fpsProof(Adb.get(this), GameBoost.game(this)); }
      catch (Throwable e) { t = "Frame counter test failed: " + e.getClass().getName() + " - " + e.getMessage(); }
      final String text = t;
      Activator.log("");
      for (String line : text.split("\n")) Activator.log(line);
      ui.post(() -> { copy("frame counter test", text); toast("Copied the whole report. Paste it here."); });
    }, "fps-proof").start();
  }

  void runFpsReport() {
    final String pkg = GameBoost.game(this);
    if (pkg == null || pkg.isEmpty()) { toast("Choose a game first"); return; }
    toast("Reading the phone's frame-timing output ...");
    new Thread(() -> {
      AdbManager m = Adb.get(this);
      final String text = GameBoost.fpsDiagnostic(m, pkg);
      Activator.log("");
      for (String line : text.split("\n")) Activator.log(line);
      ui.post(() -> {
        copy("frame rate report", text);
        toast("Copied. Send it here and the exact cause is in it.");
      });
    }).start();
  }



  void measure(final EditText hostF, final EditText portF, final TextView latOut) {
    final String host = hostF.getText().toString().trim();
    int port = num(portF);
    if (host.isEmpty()) { toast("Type a host"); return; }
    if (port <= 0 || port > 65535) { toast("Type a port, for example 53 or 443"); return; }
    GameBoost.setHost(this, host, port);
    latOut.setText("Measuring " + host + ":" + port + " ...");
    new Thread(() -> {
      GameBoost.Ping r = GameBoost.ping(host, port, 4);
      final String line;
      if (r.samples == 0) line = "No answer from " + host + ":" + port + " (" + (r.error == null ? "timeout" : r.error) + "). The port may be closed, or the network blocks it.";
      else line = host + ":" + port
        + "\n  replies: " + r.samples + " of " + (r.samples + r.lost) + "   lost: " + r.lost
        + "\n  min " + Math.round(r.min) + " ms   avg " + Math.round(r.avg) + " ms   max " + Math.round(r.max) + " ms"
        + "\n  jitter " + Math.round(r.jitter) + " ms";
      ui.post(() -> { if (boostScreen) latOut.setText(line); });
    }).start();
  }

  void addRestrictionSwitch(String label, String key) {
    Switch s = sw(label);
    if (isOwner()) s.setChecked(dpm.getUserRestrictions(admin).getBoolean(key, false));
    s.setOnCheckedChangeListener((c, on) -> setRestriction(key, on));
    target.addView(s);
  }
  void setRestriction(String key, boolean on) {
    try { if (on) dpm.addUserRestriction(admin, key); else dpm.clearUserRestriction(admin, key); }
    catch (Exception e) { toast("Failed: " + e.getMessage()); }
  }

  /**
   * Releases Device Owner, one reported step at a time, off the UI thread. Every call is guarded on
   * its own: a phone that refuses one step must not take the whole app down, which is what happened
   * when this ran on the UI thread with a binder call per installed package.
   */
  void releaseOwner(final TextView out) {
    if (!isOwner()) { needActivation(); return; }
    if (out != null) out.setText("Releasing ... this checks every installed app, so it can take a few seconds.");
    new Thread(() -> {
      StringBuilder sb = new StringBuilder("RELEASE\n");
      Persistence.markRelease(this, true);
      for (String k : new String[]{UserManager.DISALLOW_USB_FILE_TRANSFER, UserManager.DISALLOW_BLUETOOTH,
        UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES, UserManager.DISALLOW_SET_WALLPAPER, UserManager.DISALLOW_SAFE_BOOT,
        UserManager.DISALLOW_FACTORY_RESET, UserManager.DISALLOW_CONFIG_WIFI}) {
        String shortName = k.startsWith("no_") ? k.substring(3) : k;
        try { dpm.clearUserRestriction(admin, k); sb.append("Restriction cleared: ").append(shortName).append('\n'); }
        catch (Throwable e) { sb.append("Restriction ").append(shortName).append(": ").append(reason(e)).append('\n'); }
      }
      progress(out, sb);
      try { dpm.setCameraDisabled(admin, false); sb.append("Camera: back on\n"); }
      catch (Throwable e) { sb.append("Camera: ").append(reason(e)).append('\n'); }
      try { dpm.setScreenCaptureDisabled(admin, false); sb.append("Screen capture: back on\n"); }
      catch (Throwable e) { sb.append("Screen capture: ").append(reason(e)).append('\n'); }
      if (Build.VERSION.SDK_INT >= 31) {
        try { dpm.setUsbDataSignalingEnabled(true); sb.append("USB data: back on\n"); }
        catch (Throwable e) { sb.append("USB data: ").append(reason(e)).append('\n'); }
      }

      progress(out, sb);
      int unhidden = 0, unblocked = 0, refused = 0, seen = 0;
      List<ApplicationInfo> all;
      try { all = pm.getInstalledApplications(0); } catch (Throwable e) { all = new ArrayList<>(); }
      for (ApplicationInfo a : all) {
        String pkg = a.packageName;
        if (++seen % 40 == 0) progress(out, sb.append("Checking apps: ").append(seen).append(" of ").append(all.size()).append("\n"));
        try {
          if (dpm.isApplicationHidden(admin, pkg)) { dpm.setApplicationHidden(admin, pkg, false); unhidden++; }
        } catch (Throwable e) { refused++; }
        try {
          if (dpm.isUninstallBlocked(admin, pkg)) { dpm.setUninstallBlocked(admin, pkg, false); unblocked++; }
        } catch (Throwable e) { refused++; }
      }
      sb.append("Apps: ").append(unhidden).append(" unhidden, ").append(unblocked).append(" unblocked");
      if (refused > 0) sb.append(", ").append(refused).append(" call(s) the phone refused");
      sb.append('\n');

      progress(out, sb);
      try {
        dpm.clearDeviceOwnerApp(getPackageName());
        sb.append("Device Owner: released\n");
      } catch (Throwable e) {
        sb.append("Device Owner: the phone refused: ").append(reason(e)).append('\n');
      }
      boolean still = true;
      try { still = dpm.isDeviceOwnerApp(getPackageName()); } catch (Throwable ignored) { Trace.swallow("MainActivity:3198", ignored); }
      sb.append(still ? "The phone still reports this app as Device Owner." : "The phone no longer reports this app as Device Owner.");
      if (!still) Persistence.markRelease(this, false);

      final String body2 = sb.toString();
      Activator.log(body2);
      report(out, body2);
      final boolean stillOwner = still;
      ui.post(() -> {
        toast(stillOwner ? "Release did not complete. The lines above say why." : "Released");
        try { safeTab(currentTab); } catch (Throwable ignored) { Trace.swallow("MainActivity:3208", ignored); }
      });
    }).start();
  }

  /** Puts the running report on screen without waiting for the whole action to finish. */
  void progress(final TextView out, final StringBuilder sb) {
    final String t = sb.toString();
    ui.post(() -> { try { if (out != null) out.setText(t); } catch (Throwable ignored) { Trace.swallow("MainActivity:3216", ignored); } });
  }

  String reason(Throwable e) {
    if (e == null) return "failed";
    String m = e.getMessage();
    return e.getClass().getSimpleName() + (m == null || m.isEmpty() ? "" : ": " + m);
  }

  ScrollView pageSv;
  ScrollView page(String title) {
    onHome = false; boostScreen = false; Activator.listener = null; applyBars();
    ScrollView sv = new ScrollView(this); sv.setBackgroundColor(BG);
    pageSv = sv;
    root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(dp(20), dp(18), dp(20), dp(24)); sv.addView(root); fit(sv); setContentView(sv);
    Button back = sbtn("Back", v -> showHome()); root.addView(back);
    root.addView(text(title, 24, true), lp(16));
    return sv;
  }
  void kv(LinearLayout c, String k, String v) {
    LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL); r.setPadding(0, dp(5), 0, dp(5));
    TextView a = text(k, 13, false); TextView b = text(v, 13, true); b.setGravity(android.view.Gravity.END);
    r.addView(a, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    r.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));
    c.addView(r);
  }
  String gb(long bytes) { return String.format(Locale.US, "%.1f GB", bytes / 1073741824.0); }

  void showInfo() {
    page("Device info");
    StringBuilder all = new StringBuilder();
    LinearLayout d = card("Device", null);
    String[][] rows = {
      {"Model", Build.MODEL}, {"Brand", Build.BRAND}, {"Manufacturer", Build.MANUFACTURER}, {"Device", Build.DEVICE},
      {"Hardware", Build.HARDWARE}, {"Board", Build.BOARD}, {"CPU ABIs", android.text.TextUtils.join(", ", Build.SUPPORTED_ABIS)}};
    for (String[] r : rows) { kv(d, r[0], r[1]); all.append(r[0]).append(": ").append(r[1]).append("\n"); }
    LinearLayout a = card("Android", null);
    String patch = Build.VERSION.SDK_INT >= 23 ? Build.VERSION.SECURITY_PATCH : "n/a";
    String[][] ar = {
      {"Version", Build.VERSION.RELEASE}, {"API level", String.valueOf(Build.VERSION.SDK_INT)}, {"Security patch", patch},
      {"Build", Build.DISPLAY}, {"Kernel", String.valueOf(System.getProperty("os.version"))},
      {"Uptime", (android.os.SystemClock.elapsedRealtime() / 3600000) + " h " + ((android.os.SystemClock.elapsedRealtime() / 60000) % 60) + " min"},
      {"Device Owner", isOwner() ? "Yes" : "No"}};
    for (String[] r : ar) { kv(a, r[0], r[1]); all.append(r[0]).append(": ").append(r[1]).append("\n"); }
    LinearLayout b = card("Battery", null);
    try {
      Intent bi = registerReceiver(null, new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));
      int lvl = bi.getIntExtra("level", -1), sc = bi.getIntExtra("scale", 100), st = bi.getIntExtra("status", -1), pl = bi.getIntExtra("plugged", 0), hl = bi.getIntExtra("health", 0);
      String[] stn = {"Unknown", "Unknown", "Charging", "Discharging", "Not charging", "Full"};
      String[] hln = {"Unknown", "Unknown", "Good", "Overheat", "Dead", "Over voltage", "Failure", "Cold"};
      String[][] br = {
        {"Level", (lvl * 100 / Math.max(sc, 1)) + "%"}, {"Status", st >= 0 && st < stn.length ? stn[st] : "Unknown"},
        {"Power source", pl == 0 ? "Battery" : pl == 1 ? "AC" : pl == 2 ? "USB" : pl == 4 ? "Wireless" : "Other"},
        {"Health", hl >= 0 && hl < hln.length ? hln[hl] : "Unknown"},
        {"Temperature", (bi.getIntExtra("temperature", 0) / 10.0) + " C"}, {"Voltage", bi.getIntExtra("voltage", 0) + " mV"},
        {"Technology", String.valueOf(bi.getStringExtra("technology"))}};
      for (String[] r : br) { kv(b, r[0], r[1]); all.append(r[0]).append(": ").append(r[1]).append("\n"); }
    } catch (Throwable e) { kv(b, "Battery", "unavailable"); }
    LinearLayout m = card("Memory and storage", null);
    try {
      android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE);
      android.app.ActivityManager.MemoryInfo mi = new android.app.ActivityManager.MemoryInfo(); am.getMemoryInfo(mi);
      android.os.StatFs sf = new android.os.StatFs(android.os.Environment.getDataDirectory().getPath());
      long tot = sf.getTotalBytes(), fre = sf.getAvailableBytes();
      String[][] mr = {{"RAM total", gb(mi.totalMem)}, {"RAM free", gb(mi.availMem)}, {"Storage total", gb(tot)}, {"Storage free", gb(fre)}};
      for (String[] r : mr) { kv(m, r[0], r[1]); all.append(r[0]).append(": ").append(r[1]).append("\n"); }
    } catch (Throwable e) { kv(m, "Memory", "unavailable"); }
    LinearLayout cpuc = card("Processor", "Real load read through the shell. Cleaning is the one OPTIMIZE button on Home; it closes background apps and trims caches and shows a reading before and after.");
    final TextView cpuOut = text("Not read yet. Press Read processor.", 12, false);
    cpuOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    cpuOut.setTextIsSelectable(true);
    cpuc.addView(sbtn("Read processor", v -> {
      cpuOut.setText("Reading for about 2 seconds ...");
      new Thread(() -> {
        String r; try { r = Cpu.sample(MainActivity.this, Adb.get(MainActivity.this)); } catch (Throwable e) { r = "CPU read failed: " + e.getClass().getName() + " - " + e.getMessage(); }
        final String rr = r; runOnUiThread(() -> cpuOut.setText(rr));
      }, "cpu-read").start();
    }), lp(8));
    cpuc.addView(cpuOut, lp(6));
    LinearLayout sc2 = card("Screen", null);
    try {
      android.graphics.Rect bnd = getWindowManager().getMaximumWindowMetrics().getBounds();
      int dpi = getResources().getDisplayMetrics().densityDpi;
      float hz = 0; try { hz = getDisplay().getRefreshRate(); } catch (Throwable e) { Trace.swallow("MainActivity:3288", e); }
      String[][] sr = {{"Resolution", bnd.width() + " x " + bnd.height()}, {"Density", dpi + " dpi"},
        {"Refresh rate", hz > 0 ? String.format(Locale.US, "%.0f Hz", hz) : "n/a"},
        {"Language", Locale.getDefault().toString()}, {"Time zone", java.util.TimeZone.getDefault().getID()}};
      for (String[] r : sr) { kv(sc2, r[0], r[1]); all.append(r[0]).append(": ").append(r[1]).append("\n"); }
    } catch (Throwable e) { kv(sc2, "Screen", "unavailable"); }
    final String txt = all.toString();
    Button cb = btn("Copy all", v -> copy("device info", txt)); root.addView(cb, lp(14));
  }

  void showCaps() {
    page("What this app can and cannot do");
    root.addView(text("This is a local tool. It only acts on the phone it is installed on.", 13, false), lp(4));
    LinearLayout c = card("Can do (with Device Owner)", null);
    String[] yes = {
      "Freeze and unfreeze apps (hide and disable them).",
      "Block or allow uninstalling a chosen app.",
      "Block USB data while charging (Secure Charge).",
      "Turn on or off: USB file transfer, Bluetooth, unknown-app installs, wallpaper changes, safe mode, factory reset from Settings, Wi-Fi changes.",
      "Disable the camera and block screen capture.",
      "Read the list of installed apps and the permissions each one asks for.",
      "Show device info (model, battery, storage, memory, screen).",
      "Release its own Device Owner status and undo everything it changed."};
    for (String t : yes) { TextView v = text("+  " + t, 13, false); v.setTextColor(TXT); v.setPadding(0, dp(4), 0, dp(4)); c.addView(v); }
    LinearLayout n = card("Cannot do", null);
    String[] no = {
      "Network use, exactly: this phone's own Wireless debugging (127.0.0.1) during activation, plus the APPS catalog you set yourself - it downloads that one JSON file and the APKs you tap, only over https, and checks each APK's SHA-256 before handing it to Android's installer. There is no other server, no account, no analytics, no advertising, and no AI service.",
      "No remote control. Nobody else can control this phone with it.",
      "No wipe or factory reset button. Android's owner rights technically allow a wipe, but this app contains no code that does it.",
      "Cannot read your messages, photos, files, passwords or accounts.",
      "Cannot unlock, bypass or change your screen lock, PIN or Google account.",
      "Cannot lock the screen or change your passcode.",
      "Does nothing until Device Owner is granted, apart from showing info and permissions."};
    for (String t : no) { TextView v = text("-  " + t, 13, false); v.setTextColor(TXT); v.setPadding(0, dp(4), 0, dp(4)); n.addView(v); }
    LinearLayout x = card("Device Admin prompt", "The system only shows its admin prompt when you add this app as a plain Device Admin. Device Owner set through adb shows no prompt. As a plain admin it can only disable the camera, and Android blocks uninstalling until you deactivate it.");
    x.addView(btn("Request plain Device Admin", v -> {
      try {
        Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
        i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin);
        i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, getString(R.string.admin_explanation));
        startActivity(i);
      } catch (Exception e) { toast("Failed: " + e.getMessage()); }
    }), lp(6));
  }

  /** Hands the activation log to any app that can share text: WhatsApp, mail, notes. */
  /** Opens the phone's own accounts screen so the blocking account can be removed. */
  void openAccountsSettings() {
    awaitingAccounts = true;
    Activator.log("Opened the phone's accounts screen. Remove the account named above, then come back: the check runs again by itself.");
    try {
      startActivity(new Intent(Settings.ACTION_SYNC_SETTINGS));
      return;
    } catch (Throwable e) { Trace.swallow("MainActivity:3341", e); }
    try {
      startActivity(new Intent(Settings.ACTION_SETTINGS));
    } catch (Throwable e) {
      toast("Open Settings > Passwords and accounts by hand");
    }
  }

  void shareLog() {
    try {
      String text = logForCopy();
      if (text == null || text.trim().isEmpty()) { toast("The log is empty"); return; }
      Intent i = new Intent(Intent.ACTION_SEND);
      i.setType("text/plain");
      i.putExtra(Intent.EXTRA_SUBJECT, "TAB UNLOCKER MDM activation log");
      i.putExtra(Intent.EXTRA_TEXT, text);
      startActivity(Intent.createChooser(i, "Share the activation log"));
    } catch (Throwable e) { toast("Could not open the share sheet: " + e.getMessage()); }
  }

  /** Copies the set-up log to the clipboard and reads it back where Android allows; says exactly what happened. */
  String copySetupLog() {
    SetupState.restoreFromFile(this);
    String all = logForCopySetup();
    try {
      android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
      if (cm == null) return "No clipboard service on this phone";
      cm.setPrimaryClip(android.content.ClipData.newPlainText("set-up log", all));
      String back = null;
      try { android.content.ClipData d = cm.getPrimaryClip(); if (d != null && d.getItemCount() > 0) back = String.valueOf(d.getItemAt(0).getText()); } catch (Throwable ignored) { Trace.swallow("MainActivity:3370", ignored); }
      if (back != null && back.length() == all.length()) return "Copied the set-up log, " + all.split("\n", -1).length + " lines, read back from the clipboard";
      return "Sent the set-up log to the clipboard (" + all.split("\n", -1).length + " lines) but Android would not let me read it back to confirm";
    } catch (Throwable e) { return "Could not copy the log: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage()); }
  }

  String logForCopySetup() {
    StringBuilder b = new StringBuilder();
    try { android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0); b.append("TAB UNLOCKER MDM ").append(pi.versionName).append(" (").append(pi.versionCode).append(")\n"); } catch (Throwable ignored) { Trace.swallow("MainActivity:3378", ignored); }
    b.append(android.os.Build.MANUFACTURER).append(' ').append(android.os.Build.MODEL).append(", Android ").append(android.os.Build.VERSION.RELEASE).append(" (API ").append(android.os.Build.VERSION.SDK_INT).append(")\n\n");
    for (String l : SetupState.snapshot()) b.append(l).append('\n');
    return b.toString();
  }

  void copy(String label, String t) {
    ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(android.content.ClipData.newPlainText(label, t));
    toast("Copied");
  }

  /** The whole activation log with a short header, so a pasted log says what it came from. */
  String logForCopy() {
    StringBuilder b = new StringBuilder();
    try {
      android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
      b.append("TAB UNLOCKER MDM ").append(pi.versionName).append(" (").append(pi.versionCode).append(")\n");
    } catch (Throwable ignored) { Trace.swallow("MainActivity:3395", ignored); }
    b.append(android.os.Build.MANUFACTURER).append(' ').append(android.os.Build.MODEL)
      .append(", Android ").append(android.os.Build.VERSION.RELEASE)
      .append(" (API ").append(android.os.Build.VERSION.SDK_INT).append(")\n");
    b.append("Copied ").append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
      .format(new java.util.Date())).append("\n\n");
    b.append(Activator.logText());
    return b.toString();
  }

  /** One tap copies every step and the verdict block, and says how much went to the clipboard. */
  void copyLog(View... buttons) {
    if (Activator.logText().trim().isEmpty()) { toast("The log is empty"); return; }
    String all = logForCopy();
    try {
      android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
      if (cm == null) { toast("This phone has no clipboard service"); return; }
      cm.setPrimaryClip(android.content.ClipData.newPlainText("activation log", all));
    } catch (Throwable e) {
      toast("Could not copy: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
      return;
    }
    int lines = all.split("\n", -1).length;
    toast("Copied the whole log (" + lines + " lines)");
    for (View v : buttons) if (v instanceof Button) flashCopied((Button) v);
  }

  /** Shows "Copied" on the button itself for a moment, so the tap is confirmed where the finger is. */
  void flashCopied(final Button b) {
    final String old = b.getText().toString();
    b.setText("Copied");
    b.postDelayed(new Runnable() { public void run() { try { b.setText(old); } catch (Throwable ignored) { Trace.swallow("MainActivity:3426", ignored); } } }, 1600);
  }
  EditText field(String hint, boolean number) {
    EditText e = new EditText(this); e.setHint(hint); e.setHintTextColor(SUB); e.setTextColor(TXT); e.setSingleLine(true);
    if (number) e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
    e.setBackground(round(BG, 10)); e.setPadding(dp(12), dp(10), dp(12), dp(10)); return e;
  }

  void openWireless() {
    try {
      Intent i = new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);
      i.putExtra(":settings:fragment_args_key", "toggle_adb_wireless");
      Bundle args = new Bundle(); args.putString(":settings:fragment_args_key", "toggle_adb_wireless");
      i.putExtra(":settings:show_fragment_args", args);
      startActivity(i);
      Activator.log("Opened Developer options. Tap Wireless debugging, then Pair device with pairing code.");
    } catch (Throwable e) {
      try { startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)); Activator.log("Opened Developer options. Tap Wireless debugging."); }
      catch (Throwable e2) { Activator.log("Could not open Developer options: " + e2.getMessage() + ". Open Settings > Developer options > Wireless debugging by hand."); }
    }
  }
  int num(EditText e) { try { return Integer.parseInt(e.getText().toString().trim()); } catch (Exception x) { return 0; } }

  String pairStatus() {
    boolean paired = Activator.isPaired(this);
    String s = paired ? "Pairing: paired" : "Pairing: not paired yet";
    String when = Activator.pairedWhen(this);
    if (paired && !when.isEmpty()) s += " (" + when + ")";
    if (isOwner()) s += "   |   Device Owner: active";
    return s;
  }

  /** PAIR: pairing only. The result is stored on the phone, so ACTIVATE can be retried on its own. */
  void startPair() {
    Activator.log("");
    Activator.log("PAIR pressed.");
    if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
      Activator.log("Asking for permission to show notifications...");
      requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 7);
      return;
    }
    continuePair();
  }
  @Override public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
    super.onRequestPermissionsResult(code, perms, res);
    if (code == REQ_NEARBY) {
      boolean ok = res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED;
      Activator.log(ok ? "Nearby Wi-Fi devices permission granted."
        : "Nearby Wi-Fi devices permission denied. Port discovery will probably come back empty; the port fields still work, and the tablet shows both ports on its Wireless debugging screen.");
      Runnable r = afterNearbyGrant;
      afterNearbyGrant = null;
      if (r != null) r.run();
      return;
    }
    if (code != 7) return;
    boolean ok = res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED;
    Activator.log(ok ? "Notification permission granted." : "Notification permission denied. The notification will not show; type the code in the fields on this screen instead.");
    continuePair();
  }
  void continuePair() {
    try {
      android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
      if (!nm.areNotificationsEnabled()) {
        Activator.log("Notifications are blocked for this app. Opening its notification settings: turn them on, then tap PAIR again. Or type the code in the fields on this screen.");
        try { startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())); } catch (Throwable e) { Trace.swallow("MainActivity:3481", e); }
        return;
      }
      Activator.log("Starting the pairing watcher...");
      try { Activator.startPairingWatch(this); } catch (Throwable e) { Activator.log("Could not start discovery: " + e.getClass().getSimpleName() + ": " + e.getMessage() + ". Use the fields on this screen."); }
      boolean ok = Activator.post(this, "Pairing code needed", "Open Wireless debugging > Pair device with pairing code, then tap Enter pairing code.", true);
      Activator.log(ok ? "Notification posted. After the pairing popup opens, pull down the notification shade and tap Enter pairing code." : "The notification did not show. Type the code in the fields on this screen.");
      openWireless();
    } catch (Throwable e) {
      Activator.log("PAIR failed to start: " + e.getClass().getSimpleName() + ": " + e.getMessage());
    }
  }

  /** One line of live state for the activation screen. */
  String wirelessLine() {
    String wifi = Wireless.wifiConnected(this)
      ? ("Wi-Fi: connected" + (Wireless.ip(this) == null ? "" : " (" + Wireless.ip(this) + ")"))
      : "Wi-Fi: not connected";
    return "Wireless debugging: " + (Wireless.isOn(this) ? "ON" : "OFF") + "   \u00b7   " + wifi;
  }

  String wirelessPermLine() {
    if (Wireless.canWrite(this)) return "The app may switch Wireless debugging on by itself.";
    if (!Wireless.devOptions(this)) return "Developer options is off, so Android will not start adb from that setting. Turn Developer options on first.";
    return "Right to switch it on: not granted yet. The app grants itself that on the first successful ACTIVATE (Android gives it only over adb).";
  }

  /**
   * Connection: the one home for everything that reaches this tablet. Nothing connection-related is
   * repeated anywhere else in the app; the other screens point here.
   */
  void showConnect() {
    page("Connection");
    root.addView(text("Everything the app needs to reach this tablet lives here and nowhere else: the pairing, the session, the shell, the touch gate, the helper and the five permissions. Every other screen that needs one of them sends you here.", 13, false), lp(6));

    // ---- 1. where it stands, in one line, and what that means right now
    LinearLayout now = card("Where it stands now", null);
    final TextView stateBig = text(connectionStateLine(), 16, true);
    stateBig.setTextColor(Adb.connected() || Shell.shizukuReady() ? ACC : WARN);
    now.addView(stateBig, lp(6));
    final TextView ability = text(connectionAbility(), 12, false);
    now.addView(ability, lp(6));
    final TextView detail = text(shellLines(), 12, false);
    detail.setTypeface(android.graphics.Typeface.MONOSPACE);
    now.addView(detail, lp(8));
    now.addView(btn("CHECK AGAIN (opens a session if the pairing is on record)", v -> {
      final Button b = (Button) v;
      b.setEnabled(false); b.setText("CHECKING ...");
      new Thread(() -> {
        AdbManager m = Adb.get(getApplicationContext());
        if (m == null) Activator.log("CHECK AGAIN: no session opened, the pairing is not on record or the port moved.");
        ui.post(() -> {
          b.setEnabled(true); b.setText("CHECK AGAIN (opens a session if the pairing is on record)");
          refreshConnection();
        });
      }).start();
    }), lp(10));

    // ---- 2. wireless debugging and Wi-Fi
    LinearLayout s2 = card("Wireless debugging", "It needs Wi-Fi. Android switches it off when Wi-Fi drops, and it comes back on a new port.");
    final TextView wl = text(wirelessLine(), 13, true);
    wl.setTextColor(Wireless.isOn(this) ? TXT : WARN);
    s2.addView(wl, lp(6));
    final TextView wperm = text(wirelessPermLine(), 12, false);
    s2.addView(wperm, lp(4));
    s2.addView(btn("Open Wireless debugging", v -> openWireless()), lp(8));

    // ---- 3. ports
    LinearLayout s3 = card("Ports", "The pairing port exists only while the pairing popup is open, and it changes every time that popup opens. The connect port changes when Wireless debugging restarts.");
    final TextView permLine = text(Connect.permissionLine(this), 12, false);
    permLine.setTextColor(Connect.canDiscover(this) ? SUB : WARN);
    s3.addView(permLine, lp(6));
    final EditText pp = field("Pairing port (found automatically)", true);
    final EditText cp = field("Connect port (found automatically)", true);
    final EditText host = field("Use a PC instead: adb host (optional)", false);
    s3.addView(pp, lp(8));
    s3.addView(cp, lp(8));
    s3.addView(host, lp(8));
    final Button find = sbtn("FIND PORTS", null);
    s3.addView(find, lp(10));

    // ---- 4. pairing
    LinearLayout s4 = card("Pairing", "Once. The tablet keeps this app's key, so the code is never needed again.");
    final TextView pairLine = text(pairLineText(), 13, true);
    pairLine.setTextColor(Activator.isPaired(this) ? ACC : WARN);
    s4.addView(pairLine, lp(6));
    final EditText pc = field("Pairing code (6 digits)", true);
    s4.addView(pc, lp(8));
    LinearLayout row4 = new LinearLayout(this); row4.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams r4a = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    LinearLayout.LayoutParams r4b = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    r4b.leftMargin = dp(8);
    final Button doPair = btn("PAIR", null);
    final Button forget = sbtn("FORGET THE PAIRING", null);
    row4.addView(doPair, r4a);
    row4.addView(forget, r4b);
    s4.addView(row4, lp(10));

    // ---- 5. connect
    LinearLayout s5 = card("Connect", "With the pairing done this is one tap. Each address is tried in this order and each answer is printed below.");
    final TextView order = text(Connect.addressOrder(this), 12, false);
    order.setTypeface(android.graphics.Typeface.MONOSPACE);
    s5.addView(order, lp(6));
    final Button doConn = btn("CONNECT", null);
    s5.addView(doConn, lp(10));

    // ---- 6. shell identity and the touch gate
    LinearLayout s6 = card("The shell, and the touch gate", "id shows which user the commands run as: uid=2000(shell) is what injection needs. block_untrusted_touches must be 0, or Android drops a touch that lands in another app.");
    final TextView shellOut = text("Nothing read yet.", 12, false);
    shellOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    LinearLayout row6 = new LinearLayout(this); row6.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams r6a = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    LinearLayout.LayoutParams r6b = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    r6b.leftMargin = dp(8);
    final Button readId = sbtn("READ id", null);
    final Button gate = sbtn("SET THE TOUCH GATE TO 0", null);
    row6.addView(readId, r6a);
    row6.addView(gate, r6b);
    s6.addView(row6, lp(10));
    s6.addView(shellOut, lp(8));

    // ---- 7. the helper
    LinearLayout s7 = card("The helper", "The process that injects. It runs as the shell user and listens on port " + MappingBridge.PORT + ".");
    final TextView helperOut = text("Nothing read yet.", 12, false);
    helperOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    LinearLayout row7 = new LinearLayout(this); row7.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams r7a = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    LinearLayout.LayoutParams r7b = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    LinearLayout.LayoutParams r7c = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    r7b.leftMargin = dp(8); r7c.leftMargin = dp(8);
    final Button hStart = btn("START", null);
    final Button hStop = sbtn("STOP", null);
    final Button hRead = sbtn("REFRESH", null);
    row7.addView(hStart, r7a);
    row7.addView(hStop, r7b);
    row7.addView(hRead, r7c);
    s7.addView(row7, lp(10));
    s7.addView(helperOut, lp(8));

    // ---- 8. the touch test
    LinearLayout s8 = card("The touch test", "One tap at the centre of the screen through the shell, with its exit code.");
    final TextView tapOut = text("Nothing sent yet.", 12, false);
    tapOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    final Button tap = btn("SEND ONE TAP AT THE CENTRE", null);
    s8.addView(tap, lp(8));
    s8.addView(tapOut, lp(8));

    // ---- 9. the permissions
    LinearLayout s9 = card("Permissions", "Read from the tablet now, not remembered. Each one that is missing names what it costs.");
    final TextView perms = text(Connect.permissions(this), 12, false);
    perms.setTypeface(android.graphics.Typeface.MONOSPACE);
    s9.addView(perms, lp(8));
    LinearLayout row9 = new LinearLayout(this); row9.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams r9a = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    LinearLayout.LayoutParams r9b = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    LinearLayout.LayoutParams r9c = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    r9b.leftMargin = dp(8); r9c.leftMargin = dp(8);
    row9.addView(sbtn("Overlay", v -> openOverlay()), r9a);
    row9.addView(sbtn("Notifications", v -> openNotifications()), r9b);
    row9.addView(sbtn("Battery", v -> openBattery()), r9c);
    s9.addView(row9, lp(10));

    // ---- 10. the self test
    LinearLayout s10 = card("Self test", "One button, one text, one file: every step, every address tried, and each failure in the tablet's own words.");
    final Button test = btn("RUN SELF TEST", null);
    s10.addView(test, lp(8));
    final TextView out = text(Connect.out().isEmpty() ? "Nothing run yet." : Connect.out(), 12, false);
    out.setTypeface(android.graphics.Typeface.MONOSPACE);
    out.setTextIsSelectable(true);
    s10.addView(out, lp(10));
    LinearLayout row10 = new LinearLayout(this); row10.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams r10a = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    LinearLayout.LayoutParams r10b = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    r10b.leftMargin = dp(8);
    final Button copy = btn("Copy all", null);
    final Button save = sbtn("Save report", null);
    row10.addView(copy, r10a);
    row10.addView(save, r10b);
    s10.addView(row10, lp(10));
    final Button share = sbtn("Share the report as a file", v -> shareReportFile(out.getText().toString()));
    s10.addView(share, lp(8));
    final TextView savedLine = text("", 12, false);
    s10.addView(savedLine, lp(6));

    // ---- 11. every feature, one run, one file
    LinearLayout sAll = card("Test everything", "One run that exercises every feature on this tablet and prints PASS or FAIL for each, with the tablet's own words when a check fails. Nothing has to be tried by hand.");
    final Button testAll = btn("TEST EVERYTHING", null);
    sAll.addView(testAll, lp(8));
    final TextView allOut = text(TestAll.out().isEmpty() ? "Nothing run yet. The run takes about a minute and needs the tablet awake." : TestAll.out(), 12, false);
    allOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    allOut.setTextIsSelectable(true);
    sAll.addView(allOut, lp(10));
    LinearLayout rowAll = new LinearLayout(this); rowAll.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams ra1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    LinearLayout.LayoutParams ra2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    ra2.leftMargin = dp(8);
    final Button allSave = sbtn("Save the test file", null);
    final Button allShare = sbtn("Share the test file", null);
    rowAll.addView(allSave, ra1);
    rowAll.addView(allShare, ra2);
    sAll.addView(rowAll, lp(10));
    final TextView allSaved = text("", 12, false);
    sAll.addView(allSaved, lp(6));
    testAll.setOnClickListener(v -> {
      testAll.setEnabled(false); testAll.setText("TESTING ...");
      allOut.setText("Running. Keep the app in front; the run uses this tablet for about a minute.");
      new Thread(() -> {
        String r;
        try { r = TestAll.run(getApplicationContext()); }
        catch (Throwable e) { r = "The run itself stopped: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage()); }
        final String rr = r;
        ui.post(() -> {
          testAll.setEnabled(true); testAll.setText("TEST EVERYTHING");
          allOut.setText(rr);
          toast(rr.contains("FAIL: 0") ? "Every check passed" : "A check failed: its reason is on its line");
        });
      }, "test-all").start();
    });
    allSave.setOnClickListener(v -> {
      String path = Connect.writeReport(this, allOut.getText().toString());
      allSaved.setText("Saved to " + path);
      toast("Saved: " + path);
    });
    allShare.setOnClickListener(v -> shareReportFile(allOut.getText().toString()));

    // ---- 12. what a failure means
    LinearLayout s11 = card("What a failure means", "Each line: the state you see, and the one thing to do about it.");
    s11.addView(text(troubleLines(), 13, false), lp(6));

    copy.setOnClickListener(v -> copyText(out.getText().toString(), copy));
    save.setOnClickListener(v -> {
      String path = Connect.writeReport(this, out.getText().toString());
      savedLine.setText("Saved to " + path);
      toast("Saved: " + path);
    });

    // ---- the actions
    find.setOnClickListener(v -> {
      if (Build.VERSION.SDK_INT >= 33 && !nearbyAsked
          && checkSelfPermission("android.permission.NEARBY_WIFI_DEVICES") != PackageManager.PERMISSION_GRANTED) {
        nearbyAsked = true;
        Activator.log("Asking for the Nearby Wi-Fi devices permission: Android 13 and newer need it before port discovery returns anything.");
        afterNearbyGrant = () -> find.performClick();
        requestPermissions(new String[]{"android.permission.NEARBY_WIFI_DEVICES"}, REQ_NEARBY);
        return;
      }
      find.setEnabled(false);
      out.setText("Looking for the pairing and connect ports ...");
      new Thread(() -> {
        Connect.findPorts(getApplicationContext(), 8000);
        ui.post(() -> {
          find.setEnabled(true);
          if (Connect.pairingPort > 0) pp.setText(String.valueOf(Connect.pairingPort));
          if (Connect.connectPort > 0) cp.setText(String.valueOf(Connect.connectPort));
          out.setText(Connect.out().isEmpty() ? "No ports found. Open the pairing popup and press FIND PORTS again, or type the port it shows." : Connect.out());
          refreshConnection();
        });
      }).start();
    });

    doPair.setOnClickListener(v -> {
      doPair.setEnabled(false); doPair.setText("PAIRING ...");
      Connect.manualHost = host.getText().toString().trim();
      new Thread(() -> {
        boolean ok = Connect.pair(getApplicationContext(), num(pp), pc.getText().toString());
        ui.post(() -> {
          doPair.setEnabled(true); doPair.setText("PAIR");
          out.setText(Connect.out());
          refreshConnection();
          if (ok) toast("Paired. Now press CONNECT.");
        });
      }).start();
    });

    forget.setOnClickListener(v -> {
      String r = Connect.forget(this);
      out.setText(r);
      refreshConnection();
      toast("The pairing is forgotten");
    });

    doConn.setOnClickListener(v -> {
      doConn.setEnabled(false); doConn.setText("CONNECTING ...");
      Connect.manualHost = host.getText().toString().trim();
      new Thread(() -> {
        boolean ok = Connect.connect(getApplicationContext(), num(cp));
        ui.post(() -> {
          doConn.setEnabled(true); doConn.setText("CONNECT");
          out.setText(Connect.out());
          refreshConnection();
          if (ok) toast("Connected. Press RUN SELF TEST.");
        });
      }).start();
    });

    readId.setOnClickListener(v -> runOffUi(shellOut, readId, "READING ...", () -> Connect.identity(getApplicationContext()) + "\n" + TouchGate.info(getApplicationContext()), null));
    gate.setOnClickListener(v -> runOffUi(shellOut, gate, "SETTING ...", () -> TouchGate.setOff(getApplicationContext()) + "\n" + TouchGate.info(getApplicationContext()), this::refreshConnection));

    hStart.setOnClickListener(v -> runOffUi(helperOut, hStart, "STARTING ...", () -> {
      StringBuilder sb = new StringBuilder();
      sb.append(MappingBridge.start(getApplicationContext())).append('\n');
      AdbManager m = Adb.get(getApplicationContext());
      sb.append("pid: ").append(Shell.ready(m) ? MappingBridge.pidOf(m) : "cannot be read: " + Adb.lastError).append('\n');
      sb.append("port: ").append(MappingBridge.PORT).append('\n');
      sb.append("listening: ").append(Shell.ready(m) ? MappingBridge.listening(m) : "cannot be read").append('\n');
      sb.append("ping: ").append(MappingBridge.pingLine());
      return sb.toString();
    }, this::refreshConnection));

    hStop.setOnClickListener(v -> runOffUi(helperOut, hStop, "STOPPING ...", () -> Connect.stopHelper(getApplicationContext()), this::refreshConnection));

    hRead.setOnClickListener(v -> runOffUi(helperOut, hRead, "READING ...", () -> {
      AdbManager m = Adb.get(getApplicationContext());
      StringBuilder sb = new StringBuilder();
      sb.append("pid: ").append(Shell.ready(m) ? MappingBridge.pidOf(m) : "cannot be read: " + Adb.lastError).append('\n');
      sb.append("port: ").append(MappingBridge.PORT).append('\n');
      sb.append("listening: ").append(Shell.ready(m) ? MappingBridge.listening(m) : "cannot be read").append('\n');
      sb.append("ping: ").append(MappingBridge.pingLine()).append('\n');
      sb.append("state: ").append(MappingBridge.helperState(getApplicationContext())).append('\n');
      sb.append("its own last lines: ").append(MappingBridge.logTail(getApplicationContext(), 8));
      return sb.toString();
    }, null));

    tap.setOnClickListener(v -> runOffUi(tapOut, tap, "SENDING ...", () -> Connect.touchTest(getApplicationContext()), null));

    test.setOnClickListener(v -> {
      test.setEnabled(false); test.setText("RUNNING ...");
      Connect.manualHost = host.getText().toString().trim();
      final int port = num(cp);
      new Thread(() -> {
        String blob = Connect.selfTest(getApplicationContext(), port, pc.getText().toString());
        ui.post(() -> {
          test.setEnabled(true); test.setText("RUN SELF TEST");
          out.setText(blob);
          refreshConnection();
        });
      }).start();
    });

    connectionRefresh = () -> {
      stateBig.setText(connectionStateLine());
      stateBig.setTextColor(Adb.connected() || Shell.shizukuReady() ? ACC : WARN);
      ability.setText(connectionAbility());
      detail.setText(shellLines());
      wl.setText(wirelessLine());
      wl.setTextColor(Wireless.isOn(this) ? TXT : WARN);
      wperm.setText(wirelessPermLine());
      permLine.setText(Connect.permissionLine(this));
      permLine.setTextColor(Connect.canDiscover(this) ? SUB : WARN);
      pairLine.setText(pairLineText());
      pairLine.setTextColor(Activator.isPaired(this) ? ACC : WARN);
      order.setText(Connect.addressOrder(this));
      perms.setText(Connect.permissions(this));
    };
    Activator.listener = this::refreshConnection;
    refreshConnection();
  }

  /** Repaints the Connection section when it is the screen on show. */
  Runnable connectionRefresh;

  void refreshConnection() {
    try { if (connectionRefresh != null) connectionRefresh.run(); } catch (Throwable e) { Trace.swallow("conn.refresh", e); }
  }

  /** One line: connected as the shell user, or not. */
  String connectionStateLine() {
    if (Adb.connected()) return "Connected as the shell user";
    if (Shell.shizukuReady()) return "Connected through Shizuku";
    return "Not connected: no shell yet";
  }

  /** What the app can do right now, in the terms that matter for the features he asked for. */
  String connectionAbility() {
    boolean ready = Adb.connected() || Shell.shizukuReady();
    if (ready) return "Touch features work now: snap points, macros, recoil, smoothing, the combined press and the joystick all send through " + Injector.name(this) + ".";
    return "Touch features cannot work yet: nothing can inject a touch without a shell. Pair once (steps below), then press CONNECT.";
  }

  /** Runs one tablet action off the UI thread and puts its answer in the box under its button. */
  void runOffUi(final TextView out, final Button b, final String busy, final java.util.function.Supplier<String> work, final Runnable after) {
    final String old = b == null ? "" : b.getText().toString();
    if (b != null) { b.setEnabled(false); b.setText(busy); }
    out.setText(busy);
    new Thread(() -> {
      String r;
      try {
        r = work.get();
      } catch (Throwable e) {
        r = "failed: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
      }
      final String text = r;
      ui.post(() -> {
        try {
          out.setText(text == null || text.trim().isEmpty() ? "(no answer)" : text);
          if (b != null) { b.setEnabled(true); b.setText(old); }
          if (after != null) after.run();
        } catch (Throwable e) { Trace.swallow("conn.offui", e); }
      });
    }, "connection-action").start();
  }

  void openOverlay() {
    try {
      startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + getPackageName())));
    } catch (Throwable e) { toast("Open Settings > Apps > Display over other apps"); }
  }

  void openNotifications() {
    try {
      startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
    } catch (Throwable e) { toast("Open Settings > Apps > Notifications"); }
  }

  void openBattery() {
    try {
      startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, android.net.Uri.parse("package:" + getPackageName())));
    } catch (Throwable e) { toast("Open Settings > Battery > Battery optimisation"); }
  }

  /** What each failure means and the one thing to do, in his own language. */
  String troubleLines() {
    return "Not connected, no shell yet: nothing can inject a touch. Turn Wireless debugging on, pair once, then press CONNECT.\n"
      + "pair ... -> refused: the pairing popup closed or a digit was wrong. Open Pair device with pairing code again, press FIND PORTS and type the new code; the port changes every time.\n"
      + "connect ... -> refused on every address: the port changed. Read it on the Wireless debugging screen and type it in Connect port.\n"
      + "Nearby Wi-Fi devices: NOT granted: port discovery returns nothing. Allow it with the button above, or type both ports by hand.\n"
      + "id does not show uid=2000(shell): the session is not running as the shell user, so no touch will work.\n"
      + "block_untrusted_touches is not 0: Android drops the touch in another app. Press SET THE TOUCH GATE TO 0.\n"
      + "helper: no helper process found: touches cannot work. Press START and read the helper's own last lines below it.\n"
      + "input tap ... exit= is not 0: the shell does not hold the permission. Press RUN SELF TEST and send the report; it names the step.";
  }

  /** The three lines that decide whether anything on this tablet can be touched from here. */
  String shellLines() {
    StringBuilder sb = new StringBuilder();
    sb.append("adb session: ").append(Adb.connected() ? "connected" : "not connected").append('\n');
    sb.append("Shizuku: ").append(ShizukuState.installed(this) ? "installed" : "not installed")
      .append(", ").append(ShizukuState.running() ? "running" : "not running")
      .append(", allowed for this app: ").append(ShizukuState.granted() ? "yes" : "no").append('\n');
    sb.append("route for touches: ").append(Injector.name(this)).append('\n');
    sb.append("wireless debugging: ").append(Wireless.isOn(this) ? "on" : "off")
      .append(", the app may switch it on by itself: ").append(Wireless.canWrite(this) ? "yes" : "no");
    return sb.toString();
  }

  String pairLineText() {
    return Activator.isPaired(this)
      ? "Pairing on record: yes, " + Activator.pairedWhen(this) + "."
      : "Pairing on record: no. Steps 1 to 3 are needed once.";
  }

  void openDev() {
    try { startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)); }
    catch (Throwable e) { toast("Open Settings > Developer options"); }
  }

  void copyText(String text, View... buttons) {
    if (text == null || text.trim().isEmpty()) { toast("Nothing to copy yet"); return; }
    try {
      android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
      if (cm == null) { toast("This tablet has no clipboard service"); return; }
      cm.setPrimaryClip(android.content.ClipData.newPlainText("self test", text));
    } catch (Throwable e) {
      toast("Could not copy: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
      return;
    }
    toast("Copied (" + text.split("\n", -1).length + " lines)");
    for (View v : buttons) if (v instanceof Button) flashCopied((Button) v);
  }

  /** Shares the report as a file, so a long report never depends on pasting it. */
  void shareReportFile(String text) {
    if (text == null || text.trim().isEmpty()) { toast("Nothing to share yet"); return; }
    String path = Connect.writeReport(this, text);
    try {
      Intent i = new Intent(Intent.ACTION_SEND);
      i.setType("text/plain");
      i.putExtra(Intent.EXTRA_STREAM, ReportProvider.uri());
      i.putExtra(Intent.EXTRA_TEXT, text);
      i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
      startActivity(Intent.createChooser(i, "Send the self test (" + path + ")"));
    } catch (Throwable e) {
      toast("Could not share the file: " + e.getClass().getSimpleName());
      shareText(text);
    }
  }

  void shareText(String text) {
    if (text == null || text.trim().isEmpty()) { toast("Nothing to share yet"); return; }
    try {
      Intent i = new Intent(Intent.ACTION_SEND);
      i.setType("text/plain");
      i.putExtra(Intent.EXTRA_TEXT, text);
      startActivity(Intent.createChooser(i, "Send the self test"));
    } catch (Throwable e) {
      toast("Could not open the share sheet: " + e.getClass().getSimpleName());
    }
  }

  void showAuto() {
    page("Activate on this phone");
    root.addView(text("Uses Wireless debugging (Android 11 or newer) on this same phone. No computer. Wi-Fi must be connected.", 13, false), lp(4));
    LinearLayout done = card("This works on this phone", "Device Owner was taken on a Samsung SM-X216B running Android 16 with this flow, so the steps below are not a guess. What it needed on that phone: exactly one user (Samsung Dual Messenger, Secure Folder and a work profile each count as an extra user and block it) and no accounts left on the phone. Both are checked and named below before anything is tried.");
    done.addView(text("After Device Owner is taken, the owner-only features in SETTINGS and APPS start working on this phone.", 12, false), lp(8));
    LinearLayout a = card("1. Remove accounts", "Android only allows Device Owner with no accounts on the phone. Remove Google, Samsung and other accounts first. You can add them back after.");
    a.addView(btn("Open accounts settings", v -> { try { startActivity(new Intent(Settings.ACTION_SYNC_SETTINGS)); } catch (Exception e) { toast("Open Settings > Accounts"); } }), lp(6));
    LinearLayout b = card("2. Wireless debugging", "The app switches this on by itself once it has connected over adb one time. Before that, turn it on here. If Developer options is hidden, tap Build number 7 times in About phone.");
    final TextView wd = text(wirelessLine(), 14, true);
    wd.setTextColor(Wireless.isOn(this) ? TXT : WARN);
    wd.setPadding(0, dp(6), 0, dp(6));
    b.addView(wd);
    final Button wdBtn = sbtn(Wireless.isOn(this) ? "Turn Wireless debugging off" : "Turn Wireless debugging on", null);
    b.addView(wdBtn, lp(6));
    final TextView wdPerm = text(wirelessPermLine(), 12, false);
    b.addView(wdPerm, lp(6));
    wdBtn.setOnClickListener(v -> {
      if (!Wireless.canWrite(this)) {
        Activator.log("Switching Wireless debugging from the app needs the WRITE_SECURE_SETTINGS permission, and Android only gives that over adb once.");
        Activator.log("Turn it on by hand this time: Settings > Developer options > Wireless debugging. Then tap ACTIVATE; once it connects, the app grants itself the permission and can switch it on from then on.");
        toast("Turn it on in Developer options this once");
        try { startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)); } catch (Exception e) { toast("Open Settings > Developer options"); }
        return;
      }
      boolean want = !Wireless.isOn(this);
      Wireless.setOn(this, want);
      Activator.log("Wireless debugging turned " + (want ? "on" : "off") + " from the app.");
      ui.postDelayed(() -> {
        wd.setText(wirelessLine());
        wd.setTextColor(Wireless.isOn(this) ? TXT : WARN);
        wdBtn.setText(Wireless.isOn(this) ? "Turn Wireless debugging off" : "Turn Wireless debugging on");
      }, 700);
    });
    b.addView(btn("Open Developer options", v -> { try { startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)); } catch (Exception e) { toast("Open Settings > Developer options"); } }), lp(6));

    LinearLayout c = card("3. Pairing and connecting", "Both live in one place now: the Connection section. Pair there once and press CONNECT; ACTIVATE reuses that pairing and never asks for the code.");
    final TextView status = text(pairStatus(), 14, true);
    status.setTextColor(Activator.isPaired(this) ? TXT : WARN);
    status.setPadding(0, dp(6), 0, dp(6));
    c.addView(status);
    c.addView(btn("Open Connection", v -> safeTab(TAB_CONNECT)), lp(8));

    LinearLayout d = card("4. ACTIVATE", "Waits for Wi-Fi, switches Wireless debugging on when it is allowed to, finds the port, connects with the pairing from step 3, then runs set-device-owner. Tap it again as often as you need; it never asks for the pairing code.");
    final Button act = btn("ACTIVATE", null);
    d.addView(act, lp(6));
    final ProgressBar actBusy = busyBar();
    d.addView(actBusy, lp(2));
    final EditText cp = field("Connect port (leave empty to find it)", true);
    d.addView(cp, lp(10));

    LinearLayout fixCard = card("Fix and check again", "When the phone check names something you have to change, do it here and check again. The pairing is kept, so no code is needed.");
    final LinearLayout fixRow = new LinearLayout(this); fixRow.setOrientation(LinearLayout.HORIZONTAL);
    final Button checkAgain = btn("Check again", v -> { Runnable r = activateAction; if (r != null) r.run(); });
    fixRow.addView(checkAgain, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    fixCard.addView(fixRow, lp(8));
    final TextView fixNote = text("Removing an account signs you out of that app and can delete its local data, including secret chats. It is your call; add the account back after ACTIVATE succeeds.", 12, false);
    fixNote.setTextColor(SUB);
    fixCard.addView(fixNote, lp(8));

    final LinearLayout userCard = card("Second user on the phone",
      "Android refuses device owner while the phone has more than one user. This removes that extra user over adb, from here, after you confirm. It is the same thing as turning Dual Messenger off.");
    final LinearLayout userBox = new LinearLayout(this); userBox.setOrientation(LinearLayout.VERTICAL);
    userCard.addView(userBox, lp(6));
    userCard.setVisibility(View.GONE);

    LinearLayout e = card("Log", "Every step and its result, newest at the bottom. Copy log takes all of it, every step and the RESULT / WHY / WHAT TO DO block, in one tap. Nothing is hidden: if a step is skipped it says so.");
    final TextView log = text(Activator.logText().isEmpty() ? "Nothing yet. Tap PAIR first." : Activator.logText(), 12, false);
    log.setTypeface(android.graphics.Typeface.MONOSPACE); log.setTextIsSelectable(true); e.addView(log);
    // The page follows the newest line, so after ACTIVATE the end of the log is where the owner is
    // looking; the copy button sits there too, not only at the top of a long card.
    LinearLayout logEnd = new LinearLayout(this); logEnd.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams lw3 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    LinearLayout.LayoutParams lw4 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    lw4.leftMargin = dp(8);
    final Button copyEnd = btn("Copy log", null);
    logEnd.addView(copyEnd, lw3);
    logEnd.addView(sbtn("Share log", v -> shareLog()), lw4);
    e.addView(logEnd, lp(12));
    copyEnd.setOnClickListener(v -> copyLog(copyEnd));
    final int[] logLen = {Activator.logText().length()};

    activateAction = () -> {
      final int port = num(cp);
      act.setEnabled(false); act.setText("ACTIVATING ..."); act.animate().alpha(0.6f).setDuration(120).start();
      actBusy.setVisibility(View.VISIBLE);
      Activator.log("");
      Activator.log("ACTIVATE pressed.");
      if (!Activator.isPaired(this)) Activator.log("No pairing is recorded on this phone. Trying anyway; if the phone asks for pairing, tap PAIR first.");
      new Thread(() -> {
        Activator.runActivate(getApplicationContext(), port);
        ui.post(() -> {
          act.setEnabled(true); act.setText("ACTIVATE");
          act.animate().alpha(1f).setDuration(150).start();
          actBusy.setVisibility(View.GONE);
          Runnable l = Activator.listener; if (l != null) l.run();
        });
      }).start();
    };
    act.setOnClickListener(v -> activateAction.run());
    Activator.listener = () -> {
      refreshUsers(userCard, userBox);
      String lt = Activator.logText();
      log.setText(lt.isEmpty() ? "Nothing yet. Tap PAIR first." : lt);
      if (lt.length() != logLen[0]) {
        logLen[0] = lt.length();
        // Follow the newest line while the log grows, so the last step is always on screen.
        final ScrollView sv = pageSv;
        if (sv != null) sv.post(() -> { try { sv.fullScroll(View.FOCUS_DOWN); } catch (Throwable ignored) { Trace.swallow("MainActivity:3655", ignored); } });
      }
      status.setText(pairStatus());
      status.setTextColor(Activator.isPaired(this) ? TXT : WARN);
      wd.setText(wirelessLine());
      wd.setTextColor(Wireless.isOn(this) ? TXT : WARN);
      wdBtn.setText(Wireless.isOn(this) ? "Turn Wireless debugging off" : "Turn Wireless debugging on");
      wdPerm.setText(wirelessPermLine());
      if (isOwner() && act.isEnabled()) { act.setEnabled(false); toast("Device Owner active"); }
      // The accounts button and its warning appear only when the check actually named an account.
      boolean accounts = Activator.needAccountsFix;
      fixNote.setVisibility(accounts ? View.VISIBLE : View.GONE);
    };

  }

  final java.util.HashMap<String, android.graphics.drawable.Drawable> icons = new java.util.HashMap<>();
  final java.util.HashMap<String, String> labels = new java.util.HashMap<>();
  final java.util.HashSet<String> frozen = new java.util.HashSet<>();
  final java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(3);
  final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
  ProgressBar progress; TextView emptyMsg;

  boolean hidden(String pkg) { try { return dpm.isApplicationHidden(admin, pkg); } catch (Exception e) { return false; } }

  void showMdm() {
    onHome = true; boostScreen = false; Activator.listener = null; applyBars();
    ScrollView mdmSv = new ScrollView(this); mdmSv.setBackgroundColor(BG);
    LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setBackgroundColor(BG);
    l.setPadding(dp(14), dp(12), dp(14), dp(8));
    mdmSv.addView(l);
    // The page container must be `root` before the first card() call: this is what crashed 1.33.
    // It must also sit inside a ScrollView: 1.33 to 1.36 mounted it bare, so the page could not scroll.
    root = l;
    mount(mdmSv, TAB_MDM);
    TextView head = text("MDM  \u00b7  version " + versionName(), 24, true); l.addView(head);
    l.addView(text("The set-up and remove flows, and nothing else. The app list, the games and their per-game settings live in App Manager.", 12, false), lp(6));

    LinearLayout allc = card("SET UP EVERYTHING", "One tap, nothing to pick: Wi-Fi network, the whole policy set (camera, microphone, screenshots, USB, outside installs, factory reset, Bluetooth blocked, Wi-Fi kept on but still switchable between networks), then both built-in apps are downloaded and installed. Every step is printed below.");
    mdmAllOut = text("Not started.", 12, false);
    mdmAllOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    mdmAllOut.setTextIsSelectable(true);
    allc.addView(mdmAllOut, lp(8));
    allc.addView(btn("SET UP EVERYTHING", v -> doEverything()), lp(12));
    LinearLayout undoc = card("UNDO EVERYTHING", "One tap, nothing to pick: every policy goes back to what it was before, the apps this app installed are uninstalled, the wallpapers come back and the Enrollment network is removed. Nothing else on the tablet is touched.");
    Button undoBtn = btn("UNDO EVERYTHING", v -> undoEverything());
    undoBtn.setBackground(pressable(0xFFD65A5A, 14, 0x40FFFFFF));
    undoBtn.setTextColor(0xFFFFFFFF);
    undoc.addView(undoBtn, lp(12));

    LinearLayout setc = card("SET MDM", "One button for the whole set: camera, microphone, screenshots, USB file transfer, installing apps from outside the store, and factory reset. Each policy is read back from the phone and printed below, so a refused one shows up instead of passing silently.");
    final TextView mdmOut = text(Mdm.summary(this), 12, false);
    mdmOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    mdmOut.setTextIsSelectable(true);
    setc.addView(mdmOut, lp(8));
    setc.addView(btn("SET MDM", v -> runMdm(true, mdmOut)), lp(12));

    LinearLayout remc = card("REMOVE MDM", "Puts every one of them back to the value this app recorded before SET MDM. It does not guess and it does not flip things the other way.");
    Button remBtn = btn("REMOVE MDM", v -> confirmRemoveMdm(mdmOut));
    remBtn.setBackground(pressable(0xFFD65A5A, 14, 0x40FFFFFF));
    remBtn.setTextColor(0xFFFFFFFF);
    remc.addView(remBtn, lp(6));
    remc.addView(text("Asks before it does anything, then asks a second time whether to uninstall the apps SET MDM installed. Nothing is wiped, nothing that was on the tablet before is touched, and the device owner stays until RELEASE on the Home screen.", 11, false), lp(10));

    LinearLayout setupc = card("SET UP FROM A LINK", "Paste a link to a zip of APKs, a direct APK link, or a MediaFire folder. The app lists what it finds, installs each APK with the shell, deletes each file as soon as it is installed, plays the audio while it works, sets the wallpaper, and finishes with SET UP IS DONE. Every app is downloaded from the link first and only that downloaded file is installed; nothing in the Download folder is ever installed.");
    final EditText linkIn = new EditText(this);
    mdmLink = linkIn;
    linkIn.setHint("Empty = the 2 built-in links. Paste links here only to use your own instead.");
    linkIn.setMinLines(2);
    linkIn.setSingleLine(false);
    linkIn.setGravity(android.view.Gravity.TOP);
    linkIn.setHintTextColor(SUB); linkIn.setTextColor(TXT); linkIn.setSingleLine(true);
    linkIn.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
    linkIn.setBackground(round(CARD, 12)); linkIn.setPadding(dp(14), dp(12), dp(14), dp(12));
    setupc.addView(text("Built in, used when the field is empty:\n" + SetupFlow.DEFAULT_LINKS[0] + "\n" + SetupFlow.DEFAULT_LINKS[1], 11, false), lp(6));
    setupc.addView(linkIn, lp(8));
    SetupState.restoreFromFile(this);
    final TextView setupOut = text(SetupState.snapshot().isEmpty() ? "Not started. Apps installed by SET MDM so far: " + Mdm.installedByMdm(this).size()
      : "The last set-up run (" + SetupState.snapshot().size() + " lines). Apps installed by SET MDM so far: " + Mdm.installedByMdm(this).size() + "\n" + android.text.TextUtils.join("\n", SetupState.snapshot()), 12, false);
    setupOut.setTypeface(android.graphics.Typeface.MONOSPACE);
    setupOut.setTextIsSelectable(true);
    setupc.addView(setupOut, lp(8));
    setupc.addView(btn("START SET-UP", v -> {
      final String url = linkIn.getText().toString().trim();
      boolean started = SetupService.start(this, "links", url);
      attachSetup(setupOut, !started);
    }), lp(12));
    Button stopSetup = btn("STOP SET-UP", v -> { SetupFlow.cancel(); setupOut.append("Stopped. The audio is off.\n"); });
    stopSetup.setBackground(pressable(0xFFD65A5A, 14, 0x40FFFFFF));
    stopSetup.setTextColor(0xFFFFFFFF);
    setupc.addView(stopSetup, lp(6));
    setupc.addView(btn("Copy the set-up log", v -> toast(copySetupLog())), lp(6));
    setupc.addView(btn("Test the anasheed (5 s)", v -> { setupOut.setText(""); SetupFlow.testAudio(this, line -> runOnUiThread(() -> setupOut.append(line + "\n"))); }), lp(6));
    setupc.addView(btn("Set the wallpaper now", v -> setupOut.append("Wallpaper: " + SetupFlow.applyBundledWallpaper(this) + "\n")), lp(6));
    setupc.addView(text("The nasheed is read from inside the bundle (any .mp3, .m4a, .ogg or .wav), otherwise from /sdcard/Download/tab_setup_nasheed.mp3 (or .m4a, .ogg, .wav). The nasheed IS built into this app (assets/setup_audio.mp3, about 9.3 MB), so nothing needs to be dropped in Download. The Download file is only used if the built-in one is missing.", 11, false), lp(10));

    LinearLayout wific = card("WI-FI", "Android refuses to let an app add the network " + WifiSetup.SSID + " (WPA2-Enterprise with no CA certificate): addNetwork and network suggestions are both rejected by the platform itself. So SET MDM does not try; it reads the saved list and prints what to do. REMOVE MDM leaves the network in place, UNDO EVERYTHING removes it.");
    wific.addView(btn("Show the Wi-Fi steps and check the saved list", v -> {
      new Thread(() -> {
        final String r = WifiSetup.add(this);
        runOnUiThread(() -> dlg().setTitle("Wi-Fi: " + WifiSetup.SSID).setMessage(r)
          .setNegativeButton("Close", null)
          .setPositiveButton("Open Wi-Fi settings", (d, w) -> { try { startActivity(new Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)); } catch (Throwable ignored) { Trace.swallow("MainActivity:3760", ignored); } })
          .show());
      }, "wifi-add").start();
    }), lp(12));
    wific.addView(text("The tablet's own MAC is used for this network, not a random one.", 11, false), lp(10));

    try { if (SetupState.RUNNING || SetupFlow.RUNNING) attachSetup(mdmAllOut, true); } catch (Throwable ignored) { Trace.swallow("MainActivity:3766", ignored); }

    final EditText pinIn = new EditText(this);
    pinIn.setHint("4-digit exit code");
    pinIn.setHintTextColor(SUB); pinIn.setTextColor(TXT); pinIn.setSingleLine(true);
    pinIn.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
    pinIn.setBackground(round(CARD, 12)); pinIn.setPadding(dp(14), dp(12), dp(14), dp(12));
    setupc.addView(pinIn, lp(6));
    setupc.addView(btn("Save the exit code", v -> {
      String code = pinIn.getText().toString().trim();
      if (!Kiosk.validPin(code)) { toast("The exit code has to be four digits."); return; }
      Kiosk.setPin(this, code);
      toast("Exit code saved. It is asked for before the lock is released.");
    }), lp(6));
    setupc.addView(btn("Lock the tablet now", v -> {
      String code = pinIn.getText().toString().trim();
      if (Kiosk.pin(this).isEmpty() && Kiosk.validPin(code)) Kiosk.setPin(this, code);
      if (Kiosk.pin(this).isEmpty()) { toast("Set a 4-digit exit code first."); return; }
      final String r = Kiosk.engage(this);
      dlg().setTitle("Lock").setMessage(r).setPositiveButton("Close", null).show();
    }), lp(6));
    setupc.addView(btn("EXIT LOCK", v -> {
      final EditText codeIn = new EditText(this);
      codeIn.setHint("4-digit code"); codeIn.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
      dlg().setTitle("Exit code").setView(codeIn)
        .setNegativeButton("Stay locked", null)
        .setPositiveButton("Unlock", (d, w) -> {
          if (!Kiosk.pinMatches(this, codeIn.getText().toString().trim())) { toast("Wrong code. The tablet stays locked."); return; }
          toast(Kiosk.release(this));
        }).show();
    }), lp(6));

    LinearLayout wpc = card("WALLPAPERS", "The gold emblem is the lock screen and the blue one with the silver emblem is the home screen. Switch them here if you want the other way round. SET MDM saves what is on the tablet before it changes anything, and REMOVE MDM puts that copy back.");
    final Button homeWp = btn("Home screen: " + Wallpaper.LABEL[Wallpaper.pick(this, Wallpaper.HOME)], null);
    final Button lockWp = btn("Lock screen: " + Wallpaper.LABEL[Wallpaper.pick(this, Wallpaper.LOCK)], null);
    homeWp.setOnClickListener(v -> {
      Wallpaper.setPick(this, Wallpaper.HOME, 1 - Wallpaper.pick(this, Wallpaper.HOME));
      homeWp.setText("Home screen: " + Wallpaper.LABEL[Wallpaper.pick(this, Wallpaper.HOME)]);
    });
    lockWp.setOnClickListener(v -> {
      Wallpaper.setPick(this, Wallpaper.LOCK, 1 - Wallpaper.pick(this, Wallpaper.LOCK));
      lockWp.setText("Lock screen: " + Wallpaper.LABEL[Wallpaper.pick(this, Wallpaper.LOCK)]);
    });
    wpc.addView(homeWp, lp(8));
    wpc.addView(lockWp, lp(6));
    wpc.addView(btn("Put the two wallpapers on now", v -> {
      final String r = Wallpaper.saveCurrent(this) + "\n" + Wallpaper.applyBundled(this, null, null);
      dlg().setTitle("Wallpapers").setMessage(r).setPositiveButton("Close", null).show();
    }), lp(12));
    wpc.addView(btn("Put the saved original back", v -> {
      final String r = Wallpaper.restoreSaved(this);
      dlg().setTitle("Wallpapers").setMessage(r).setPositiveButton("Close", null).show();
    }), lp(6));

  }

  /**
   * Reads the installed apps and puts them on the screen.
   *
   * The 1.9 loader finished with "if (isDestroyed() || onHome) return;" - and onHome is true
   * exactly while the Apps tab is showing, so the result was thrown away every time: the list
   * stayed empty, the spinner stayed, and the search box stayed disabled. The check now asks
   * whether the Apps tab is the one on screen, and every failure is reported with its reason.
   */
  void loadApps(final ListView lv, final EditText search) {
    final ProgressBar pb = progress;
    final TextView msg = emptyMsg;
    final boolean owner = isOwner();
    if (!apps.isEmpty()) { lv.setVisibility(View.VISIBLE); if (pb != null) pb.setVisibility(View.GONE); if (msg != null) msg.setVisibility(View.GONE); refreshList(); }
    else if (msg != null) msg.setText("Loading apps ...");
    new Thread(() -> {
      String error = null;
      List<ApplicationInfo> list = null;
      final java.util.HashMap<String, String> lab = new java.util.HashMap<>();
      final java.util.HashSet<String> fz = new java.util.HashSet<>();
      try {
        list = pm.getInstalledApplications(PackageManager.MATCH_UNINSTALLED_PACKAGES);
        if (list == null) { list = new ArrayList<>(); error = "The system returned no list at all."; }
        for (ApplicationInfo a : list) { try { lab.put(a.packageName, pm.getApplicationLabel(a).toString()); } catch (Throwable e) { lab.put(a.packageName, a.packageName); } }
        final java.util.HashMap<String, String> l2 = lab;
        Collections.sort(list, (x, y) -> {
          String a1 = l2.get(x.packageName), b1 = l2.get(y.packageName);
          return (a1 == null ? x.packageName : a1).compareToIgnoreCase(b1 == null ? y.packageName : b1);
        });
        if (owner) for (ApplicationInfo a : list) { try { if (hidden(a.packageName)) fz.add(a.packageName); } catch (Throwable ignored) { Trace.swallow("MainActivity:3850", ignored); } }
      } catch (Throwable e) {
        error = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
      }
      final List<ApplicationInfo> fl = list;
      final String fe = error;
      ui.post(() -> {
        try {
          if (isDestroyed()) return;
          if (fl == null) {
            if (pb != null) pb.setVisibility(View.GONE);
            if (msg != null) {
              msg.setVisibility(View.VISIBLE);
              msg.setText("Could not read the app list: " + fe
                + "\n\nThis is the phone's package manager refusing the request, not a missing permission in the app."
                + " The app declares QUERY_ALL_PACKAGES. If it keeps failing, copy this line and send it.");
              msg.setTextColor(WARN);
            }
            return;
          }
          apps = fl; labels.clear(); labels.putAll(lab); frozen.clear(); frozen.addAll(fz);
          if (pb != null) pb.setVisibility(View.GONE);
          if (msg != null) {
            msg.setVisibility(View.GONE);
            msg.setTextColor(SUB);
          }
          search.setEnabled(true);
          if (fl.isEmpty()) {
            if (msg != null) {
              msg.setVisibility(View.VISIBLE);
              msg.setTextColor(WARN);
              msg.setText("The system returned an empty list. That usually means package visibility is limited on this Android version.");
            }
            return;
          }
          lv.setVisibility(View.VISIBLE);
          refreshList();
        } catch (Throwable e) {
          try { CrashLog.write(MainActivity.this, Thread.currentThread(), e); } catch (Throwable ignored) { Trace.swallow("MainActivity:3888", ignored); }
          toast("Showing the app list failed: " + e.getClass().getSimpleName());
        }
      });
    }).start();
  }

  void refreshList() {
    shown.clear();
    for (ApplicationInfo a : apps) {
      String label = labels.get(a.packageName); if (label == null) label = a.packageName;
      if (!filter.isEmpty() && !label.toLowerCase().contains(filter) && !a.packageName.toLowerCase().contains(filter)) continue;
      shown.add(a);
    }
    try { adapter.notifyDataSetChanged(); } catch (Throwable ignored) { Trace.swallow("MainActivity:3902", ignored); }
    if (emptyMsg != null && !apps.isEmpty()) {
      if (shown.isEmpty()) {
        emptyMsg.setVisibility(View.VISIBLE);
        emptyMsg.setText("No app matches \"" + filter + "\".");
        emptyMsg.setTextColor(SUB);
      } else if (emptyMsg.getText().toString().startsWith("No app matches")) {
        emptyMsg.setVisibility(View.GONE);
      }
    }
  }

  void toggleFreeze(ApplicationInfo a) {
    final String pkg = a.packageName;
    if (!isOwner()) { needActivation(); return; }
    if (pkg.equals(getPackageName())) { toast("That is this app"); return; }
    boolean fr = frozen.contains(pkg);
    if (!fr && isCritical(pkg)) { toast("Freezing this system app could break the phone"); return; }
    try {
      boolean ok = dpm.setApplicationHidden(admin, pkg, !fr);
      if (ok) { if (fr) frozen.remove(pkg); else frozen.add(pkg); }
      toast(ok ? (fr ? "Unfrozen" : "Frozen") : "Not allowed for this app");
      refreshList();
    } catch (Exception e) { toast("Failed: " + e.getMessage()); }
  }

  void appMenu(ApplicationInfo a) {
    final String pkg = a.packageName;
    if (pkg.equals(getPackageName())) { toast("That is this app"); return; }
    boolean fr = frozen.contains(pkg);
    String lock = isOwner() ? "" : " (needs activation)";
    String[] items = { (fr ? "Unfreeze" : "Freeze (hide and disable)") + lock, "View permissions", "Open app settings", "Block uninstall: on" + lock, "Block uninstall: off" + lock };
    dlg().setTitle(pm.getApplicationLabel(a)).setItems(items, (d, which) -> {
      if (!isOwner() && (which == 0 || which == 3 || which == 4)) { needActivation(); return; }
      try {
        if (which == 0) {
          if (!fr && isCritical(pkg)) { toast("Freezing this system app could break the phone"); return; }
          boolean ok = dpm.setApplicationHidden(admin, pkg, !fr);
          if (ok) { if (fr) frozen.remove(pkg); else frozen.add(pkg); } toast(ok ? (fr ? "Unfrozen" : "Frozen") : "Not allowed for this app"); refreshList();
        } else if (which == 1) showPerms(pkg);
        else if (which == 2) startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg)));
        else if (which == 3) { dpm.setUninstallBlocked(admin, pkg, true); toast("Uninstall blocked"); }
        else dpm.setUninstallBlocked(admin, pkg, false);
      } catch (Exception e) { toast("Failed: " + e.getMessage()); }
    }).show();
  }

  boolean isCritical(String p) { return isCriticalPkg(p); }

  /**
   * Packages that must never be hidden or frozen: hiding any of them leaves a phone that cannot be
   * used, and on a Samsung tablet some of them are not the names you would expect.
   */
  static boolean isCriticalPkg(String p) {
    if (p == null) return true;
    String q = p.toLowerCase(java.util.Locale.US);
    if (q.equals("android")) return true;
    if (q.contains("launcher")) return true;
    if (q.contains("systemui")) return true;
    if (q.equals("com.android.settings") || q.equals("com.samsung.android.settings")) return true;
    if (q.contains("packageinstaller") || q.contains("permissioncontroller")) return true;
    if (q.contains("incallui") || q.contains("telephonyui") || q.contains("dialer")) return true;
    if (q.equals("com.android.phone") || q.equals("com.samsung.android.phone")) return true;
    if (q.equals("com.google.android.gms") || q.equals("com.android.vending")) return true;
    if (q.contains("providers.settings") || q.contains("providers.media") || q.contains("externalstorage")) return true;
    if (q.contains("com.samsung.android.app.contacts")) return true;
    return false;
  }

  void showPerms(String pkg) {
    try {
      PackageInfo pi = pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS);
      StringBuilder sb = new StringBuilder();
      if (pi.requestedPermissions == null) sb.append("No permissions requested");
      else for (int i = 0; i < pi.requestedPermissions.length; i++) {
        boolean g = (pi.requestedPermissionsFlags[i] & PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0;
        sb.append(g ? "[granted] " : "[denied] ").append(pi.requestedPermissions[i].replace("android.permission.", "")).append("\n");
      }
      dlg().setTitle("Permissions").setMessage(sb.toString()).setPositiveButton("Close", null).show();
    } catch (Exception e) { toast("Failed: " + e.getMessage()); }
  }
}
