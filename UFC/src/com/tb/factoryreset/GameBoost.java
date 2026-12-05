package com.tb.factoryreset;

import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.provider.Settings;
import java.net.InetSocketAddress;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

/**
 * Game Boost: the things this phone can actually do for a running game, and nothing it cannot.
 *
 * Real effects:
 *   - Wi-Fi low-latency lock: keeps the Wi-Fi chip out of power save while the screen is on, which
 *     cuts jitter. It does not make the connection faster.
 *   - Do Not Disturb: stops notification pop-ups and sounds stealing frames and attention.
 *   - Animation scales 0: the phone's own UI feels faster. It does not touch a game's frame rate.
 *   - "cmd game mode performance" and "cmd game downscale" over the app's own adb session: Android's
 *     game service then uses its performance profile for that package, and can render the game at a
 *     lower resolution. Both are the platform's own tools, not a hack.
 *   - Stopping chosen background apps over adb frees memory and CPU for the game.
 *   - Latency to a host, measured by this app with real TCP connect times.
 *
 * Not offered, because Android does not allow it or it does nothing:
 *   - raising a game's frame-rate cap, changing its graphics settings, or editing its files;
 *   - stopping thermal throttling, or "boosting" the CPU beyond the platform's own profiles;
 *   - RAM cleaners that kill every app, "ping optimizers", or any claim of a steadier ping than the
 *     Wi-Fi link and the game server allow.
 */
final class GameBoost {
  private static final String PREFS = "gameboost";

  static SharedPreferences p(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
  /**
   * A fresh install has every harmless option switched on, so BOOST NOW does something the first
   * time it is tapped. Lowering the resolution stays off (it changes the screen) and so does
   * stopping apps (nothing is chosen yet).
   */
  static void ensureDefaults(Context c) {
    try {
      SharedPreferences sp = p(c);
      if (sp.getBoolean("optinit3", false)) return;
      sp.edit().putBoolean("wifi", true).putBoolean("dnd", true).putBoolean("anim", true)
        .putBoolean("perf", true).putBoolean("downscale", false).putBoolean("stop", false)
        .putBoolean("optinit3", true).commit();
    } catch (Throwable ignored) { Trace.swallow("GameBoost:56", ignored); }
  }

  static String game(Context c) { return p(c).getString("game", ""); }
  /** The last app that was really in front, remembered so screens work with no game chosen. */
  static String lastFront(Context c) { return p(c).getString("lastfront", ""); }
  static void setLastFront(Context c, String v) {
    if (v == null || v.isEmpty() || v.equals(lastFront(c))) return;
    p(c).edit().putString("lastfront", v).commit();
  }
  static void setGame(Context c, String v) { p(c).edit().putString("game", v).commit(); }
  static String host(Context c) { return p(c).getString("host", "8.8.8.8"); }
  static int port(Context c) { return p(c).getInt("port", 53); }
  static void setHost(Context c, String h, int pt) { p(c).edit().putString("host", h).putInt("port", pt).commit(); }
  static boolean opt(Context c, String k) { return p(c).getBoolean(k, false); }
  static void setOpt(Context c, String k, boolean v) { p(c).edit().putBoolean(k, v).commit(); }
  static boolean active(Context c) { return p(c).getBoolean("active", false); }
  static void setActive(Context c, boolean v) { p(c).edit().putBoolean("active", v).commit(); }

  // ---------------------------------------------------------------- Wi-Fi low latency

  private static WifiManager.WifiLock lock;

  static String wifiLock(Context c, boolean on) {
    try {
      WifiManager wm = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
      if (wm == null) return "no Wi-Fi service";
      if (on) {
        if (lock == null) lock = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_LOW_LATENCY, "tb:game");
        if (!lock.isHeld()) lock.acquire();
        return lock.isHeld() ? "on" : "failed";
      }
      if (lock != null && lock.isHeld()) lock.release();
      return "off";
    } catch (Throwable e) {
      return "failed: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
    }
  }

  // ---------------------------------------------------------------- Do Not Disturb

  static boolean dndAllowed(Context c) {
    try {
      NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
      return nm != null && nm.isNotificationPolicyAccessGranted();
    } catch (Throwable e) { return false; }
  }

  static String dnd(Context c, boolean on) {
    try {
      NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
      if (nm == null) return "no notification service";
      if (!nm.isNotificationPolicyAccessGranted()) return "needs access";
      int want = on ? NotificationManager.INTERRUPTION_FILTER_PRIORITY : NotificationManager.INTERRUPTION_FILTER_ALL;
      nm.setInterruptionFilter(want);
      int now = nm.getCurrentInterruptionFilter();
      if (now != want) return "the phone kept " + dndName(now);
      return on ? "priority only" : "back to normal";
    } catch (Throwable e) {
      return "failed: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
    }
  }

  /** The phone's own interruption filter right now: 1 all, 2 priority only, 3 total silence, 4 alarms only, 0 unknown. */
  static int dndFilter(Context c) {
    try {
      NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
      return nm == null ? 0 : nm.getCurrentInterruptionFilter();
    } catch (Throwable e) { return 0; }
  }

  static String dndName(int f) {
    if (f == NotificationManager.INTERRUPTION_FILTER_ALL) return "everything comes through";
    if (f == NotificationManager.INTERRUPTION_FILTER_PRIORITY) return "priority only";
    if (f == NotificationManager.INTERRUPTION_FILTER_NONE) return "total silence";
    if (f == NotificationManager.INTERRUPTION_FILTER_ALARMS) return "alarms only";
    return "unknown (" + f + ")";
  }

  /** Sets exactly this filter and reads it back. Used to put the phone back the way it was found. */
  static String dndSet(Context c, int filter) {
    try {
      NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
      if (nm == null) return "no notification service";
      if (!nm.isNotificationPolicyAccessGranted()) return "needs access";
      nm.setInterruptionFilter(filter);
      int now = nm.getCurrentInterruptionFilter();
      return dndName(now) + (now == filter ? " (put back as it was)" : " (the phone kept " + dndName(now) + ")");
    } catch (Throwable e) {
      return "failed: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
    }
  }

  /** What the phone was on before this app touched Do Not Disturb: -1 when it never did. */
  static int dndPrior(Context c) { return p(c).getInt("dnd_prior", -1); }
  static void setDndPrior(Context c, int v) { p(c).edit().putInt("dnd_prior", v).commit(); }

  /** Puts Do Not Disturb back exactly as it was found, not simply off. */
  static String dndRestore(Context c) {
    int prior = dndPrior(c);
    setDndPrior(c, -1);
    if (prior <= 0) return dnd(c, false);
    return dndSet(c, prior);
  }

  // ---------------------------------------------------------------- animation scales

  /** The same three settings as anim(), but as an adb command for when the app has no permission. */
  static String animCmd(boolean off) {
    String v = off ? "0" : "1";
    return "settings put global window_animation_scale " + v
      + "; settings put global transition_animation_scale " + v
      + "; settings put global animator_duration_scale " + v;
  }

  static final String[] ANIM_KEYS = {"window_animation_scale", "transition_animation_scale", "animator_duration_scale"};

  /** The animation speed the phone uses now, or -1 when the three settings disagree. */
  static float animValue(Context c) {
    try {
      float first = Settings.Global.getFloat(c.getContentResolver(), ANIM_KEYS[0], 1f);
      for (String k : ANIM_KEYS) {
        float v = Settings.Global.getFloat(c.getContentResolver(), k, 1f);
        if (Math.abs(v - first) > 0.001f) return -1f;
      }
      return first;
    } catch (Throwable e) { return -1f; }
  }

  static String animLabel(Context c) {
    float v = animValue(c);
    if (v < 0) return "the three settings disagree";
    if (Math.abs(v) < 0.001f) return "off (0)";
    if (Math.abs(v - 0.5f) < 0.001f) return "0.5x";
    if (Math.abs(v - 1f) < 0.001f) return "1x (normal)";
    return (v == Math.round(v) ? String.valueOf((int) v) : String.valueOf(v)) + "x";
  }

  /** Sets all three scales at once. Returns null when it worked, otherwise the reason in plain words. */
  static String animSet(Context c, float v) {
    // The choice is kept first, so a phone that refuses the write cannot leave BOOST applying an
    // older value later. This is what made "0.5x" turn into 0 the next time BOOST ran.
    setAnimTarget(c, v);
    if (!Wireless.canWrite(c)) return "needs the adb permission: run ACTIVATE once and the app can change this by itself";
    try {
      for (String k : ANIM_KEYS) Settings.Global.putFloat(c.getContentResolver(), k, v);
      float now = animValue(c);
      if (now >= 0 && Math.abs(now - v) < 0.001f) { setAnimTarget(c, v); return null; }
      return "the phone kept its own value; change it in Developer options > Animator duration scale";
    } catch (Throwable e) {
      return "failed: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
    }
  }

  static void setAnimTarget(Context c, float v) { p(c).edit().putFloat("animtarget", v).commit(); }

  /**
   * The animation speed the owner chose, used by BOOST NOW and by Stop and undo. When nothing has
   * been chosen yet it adopts whatever the phone is using right now instead of assuming 1x, so a
   * value set in Developer options is never silently replaced.
   */
  /**
   * How the helper hands an injected touch to the system: 2 waits for the system to take it, 0 does
   * not wait. 2 is the default because a refusal can be seen and named; 0 is kept as the fallback.
   */
  static int injMode(Context c) {
    try { return p(c).getInt("injmode", 2) == 0 ? 0 : 2; } catch (Throwable e) { return 2; }
  }

  static void setInjMode(Context c, int m) { p(c).edit().putInt("injmode", m == 0 ? 0 : 2).commit(); }

  /** The polling rate of the helper's mouse loop, in Hz. 125 is the default and the cheapest. */
  static int pollHz(Context c) {
    try { return Math.max(50, Math.min(1000, p(c).getInt("pollhz", 125))); } catch (Throwable e) { return 125; }
  }

  static void setPollHz(Context c, int hz) { p(c).edit().putInt("pollhz", Math.max(50, Math.min(1000, hz))).commit(); }

  static float animChosen(Context c) {
    try {
      SharedPreferences sp = p(c);
      if (sp.contains("animtarget")) return sp.getFloat("animtarget", 1f);
      float now = animValue(c);
      float v = now >= 0 ? now : 1f;
      setAnimTarget(c, v);
      return v;
    } catch (Throwable e) { return 1f; }
  }

  /** "0.5x", "1x", "0" as a plain string for a shell command. */
  static String animNumber(float v) {
    if (Math.abs(v - Math.round(v)) < 0.001f) return String.valueOf(Math.round(v));
    return String.valueOf(v);
  }

  static String animLabelFor(float v) {
    if (Math.abs(v) < 0.001f) return "0 (off)";
    if (Math.abs(v - 0.5f) < 0.001f) return "0.5x";
    if (Math.abs(v - 1f) < 0.001f) return "1 (normal)";
    return animNumber(v) + "x";
  }

  /** Applies one animation speed to all three scales. Returns what the phone shows afterwards. */
  static String anim(Context c, float v) {
    if (!Wireless.canWrite(c)) return "needs the adb permission (ACTIVATE once)";
    try {
      for (String k : ANIM_KEYS) Settings.Global.putFloat(c.getContentResolver(), k, v);
      float now = animValue(c);
      if (now >= 0 && Math.abs(now - v) < 0.001f) { setAnimTarget(c, v); return animLabelFor(v); }
      return "the phone kept its own value (" + animLabel(c) + ")";
    } catch (Throwable e) {
      return "failed: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
    }
  }

  static String animCmd(float v) {
    String s = animNumber(v);
    return "settings put global window_animation_scale " + s
      + "; settings put global transition_animation_scale " + s
      + "; settings put global animator_duration_scale " + s;
  }

  static String anim(Context c, boolean off) { return anim(c, off ? 0f : 1f); }

  // ---------------------------------------------------------------- adb commands

  static String gameMode(String pkg, boolean on) {
    return "cmd game mode " + (on ? "performance" : "default") + " " + pkg;
  }

  /**
   * The per-game render downscale. "cmd game downscale" is deprecated in Android 13 and later, so
   * this uses the supported "cmd game set --downscale" form. 0.75 means the game renders at 75% and
   * the screen scales it back up, which is a real cut in what the GPU has to fill.
   */
  static String downscale(String pkg, boolean on) {
    return "cmd game set --downscale " + (on ? "0.75" : "disable") + " " + pkg;
  }

  /**
   * What "free the background" does, decided here instead of by a list he picks.
   *
   * The rule: Android's own safe close. `am kill-all` closes every process that is in the background
   * and safe to kill, and the platform itself spares the app on screen (the game), persistent
   * processes and system processes. Nothing is force-stopped, so no app loses its state, its
   * notifications or its alarms, and this app and the launcher are never in the background at the
   * moment the button is pressed, so they cannot be caught either.
   */
  static List<String> stopCmds(Context c) {
    List<String> out = new ArrayList<>();
    out.add("am kill-all");
    return out;
  }

  /** The rule in one sentence, for the screen and the report. */
  static String autoStopRule() {
    return "One action, no list to pick. The app asks Android for its own safe close: only processes "
      + "that are in the background and safe to kill are closed. The game on screen, system and "
      + "persistent processes, this app and the launcher are never touched, and nothing is "
      + "force-stopped, so no app loses its data or its notifications.";
  }

  // ---------------------------------------------------------------- latency

  static final class Ping {
    int samples, lost;
    double min = -1, max = -1, avg = -1, jitter = -1;
    String error;
  }

  /**
   * Real measurement: the time a TCP connection takes to the host, repeated. That is the round trip
   * the phone's network gives this app right now; a game server may differ, and it says nothing
   * about the game's own tick rate.
   */
  static Ping ping(String host, int port, int n) {
    Ping r = new Ping();
    List<Double> ok = new ArrayList<>();
    double last = -1;
    for (int i = 0; i < n; i++) {
      Socket s = new Socket();
      long t0 = System.nanoTime();
      try {
        s.connect(new InetSocketAddress(host, port), 1800);
        double ms = (System.nanoTime() - t0) / 1_000_000.0;
        ok.add(ms);
        if (last >= 0) r.jitter = Math.max(r.jitter, Math.abs(ms - last));
        last = ms;
      } catch (Throwable e) {
        r.lost++;
        r.error = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
      } finally {
        try { s.close(); } catch (Throwable e) { Trace.swallow("GameBoost:289", e); }
      }
      if (i < n - 1) { try { Thread.sleep(120); } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; } }
    }
    r.samples = ok.size();
    if (ok.isEmpty()) return r;
    double sum = 0;
    for (double v : ok) { sum += v; if (r.min < 0 || v < r.min) r.min = v; if (v > r.max) r.max = v; }
    r.avg = sum / ok.size();
    if (r.jitter < 0) r.jitter = 0;
    return r;
  }

  // ---------------------------------------------------------------- per-game profiles

  static final String[] OPT_KEYS = {"wifi", "dnd", "anim", "perf", "downscale", "stop"};
  static final String[] OPT_LABELS = {
    "Wi-Fi low-latency lock", "Do Not Disturb", "Animation scales off",
    "Performance mode (adb)", "Lower render resolution (adb)", "Free the background (adb)"};

  static java.util.Set<String> profile(Context c, String pkg) {
    java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
    if (pkg == null || pkg.isEmpty()) return set;
    String v = p(c).getString("profile:" + pkg, "");
    if (v == null) return set;
    for (String k : v.split(",")) if (!k.trim().isEmpty()) set.add(k.trim());
    return set;
  }

  static void saveProfile(Context c, String pkg, java.util.Set<String> keys) {
    if (pkg == null || pkg.isEmpty()) return;
    StringBuilder sb = new StringBuilder();
    for (String k : keys) { if (sb.length() > 0) sb.append(','); sb.append(k); }
    p(c).edit().putString("profile:" + pkg, sb.toString()).commit();
  }

  // ---------------------------------------------------------------- live monitor

  static final class Monitor {
    int batteryPct = -1;
    double batteryTempC = -1;
    boolean charging;
    int thermalCode = -1;
    String thermal = "unknown";
    double refreshHz = -1;
    long availMb = -1, totalMb = -1;
    int linkMbps = -1;
  }

  /** Battery, temperature, thermal status, screen refresh rate, free RAM and Wi-Fi link speed. */
  static Monitor monitor(Context c) {
    Monitor m = new Monitor();
    try {
      android.content.Intent i = c.registerReceiver(null, new android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED));
      if (i != null) {
        int lvl = i.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1);
        int scale = i.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1);
        if (lvl >= 0 && scale > 0) m.batteryPct = Math.round(lvl * 100f / scale);
        int t = i.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE);
        if (t != Integer.MIN_VALUE) m.batteryTempC = t / 10.0;
        int st = i.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1);
        m.charging = st == android.os.BatteryManager.BATTERY_STATUS_CHARGING || st == android.os.BatteryManager.BATTERY_STATUS_FULL;
      }
    } catch (Throwable e) { Trace.swallow("GameBoost:359", e); }
    try {
      android.os.PowerManager pm = (android.os.PowerManager) c.getSystemService(Context.POWER_SERVICE);
      if (pm != null) { m.thermalCode = pm.getCurrentThermalStatus(); m.thermal = thermalName(m.thermalCode); }
    } catch (Throwable e) { Trace.swallow("GameBoost:363", e); }
    try {
      android.view.WindowManager wm = (android.view.WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
      if (wm != null) m.refreshHz = wm.getDefaultDisplay().getRefreshRate();
    } catch (Throwable e) { Trace.swallow("GameBoost:367", e); }
    try {
      android.app.ActivityManager am = (android.app.ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
      android.app.ActivityManager.MemoryInfo mi = new android.app.ActivityManager.MemoryInfo();
      am.getMemoryInfo(mi);
      m.availMb = mi.availMem / (1024L * 1024L);
      m.totalMb = mi.totalMem / (1024L * 1024L);
    } catch (Throwable e) { Trace.swallow("GameBoost:374", e); }
    try {
      ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
      if (cm != null) for (Network n : cm.getAllNetworks()) {
        NetworkCapabilities nc = cm.getNetworkCapabilities(n);
        if (nc == null || !nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue;
        if (nc.getLinkDownstreamBandwidthKbps() > 0) { m.linkMbps = nc.getLinkDownstreamBandwidthKbps() / 1000; break; }
      }
    } catch (Throwable e) { Trace.swallow("GameBoost:382", e); }
    return m;
  }

  static String thermalName(int code) {
    switch (code) {
      case 0: return "none";
      case 1: return "light";
      case 2: return "moderate";
      case 3: return "severe";
      case 4: return "critical";
      case 5: return "emergency";
      case 6: return "shutdown";
      default: return "unknown";
    }
  }

  // ---------------------------------------------------------------- frame timing over adb

  static String layerListCmd() { return "dumpsys SurfaceFlinger --list"; }
  /** Quotes a layer name for the shell: names carry [ ] / # and sometimes spaces. */
  static String q(String name) { return "'" + name.replace("'", "") + "'"; }
  static String latencyCmd(String layer) { return "dumpsys SurfaceFlinger --latency " + q(layer); }
  static String latencyClearCmd(String layer) { return "dumpsys SurfaceFlinger --latency-clear " + q(layer); }

  /**
   * The real layer name behind a line of "dumpsys SurfaceFlinger --list". Android 12 and later print
   * the name wrapped, as RequestedLayerState{SurfaceView[pkg/Activity]#0}, and --latency only finds a
   * layer by the plain name inside the braces. Passing the wrapped line straight back was wrong.
   */
  static String plainLayerName(String line) {
    String t = line == null ? "" : line.trim();
    while (t.startsWith("+ ") || t.startsWith("- ") || t.startsWith("* ")) t = t.substring(2).trim();
    int b = t.indexOf('{');
    if (b > 0 && t.endsWith("}") && t.substring(0, b).contains("RequestedLayerState"))
      t = t.substring(b + 1, t.length() - 1).trim();
    return t;
  }

  static String cut(String s, int max) {
    if (s == null) return "";
    String t = s.replace('\n', ' ');
    return t.length() > max ? t.substring(0, max - 3) + "..." : t;
  }

  private static String topActivityName(String layer, String pkg) {
    int i = layer.indexOf(pkg + "/");
    if (i < 0) return "";
    String rest = layer.substring(i + pkg.length() + 1);
    int j = rest.indexOf('#');
    if (j >= 0) rest = rest.substring(0, j);
    return rest;
  }

  /**
   * Frames per second from "dumpsys SurfaceFlinger --latency" output: the lines carry three
   * nanosecond timestamps (desired present, actual present, frame ready); the header line is the
   * refresh period. Returns -1 when the dump does not look like that.
   */
  static double parseFps(String dump) {
    if (dump == null) return -1;
    long first = Long.MAX_VALUE, last = Long.MIN_VALUE;
    int n = 0;
    for (String line : dump.split("\n")) {
      String t = line.trim();
      if (t.isEmpty()) continue;
      String[] p = t.split("\\s+");
      if (p.length != 3) continue;
      long a, b, c2;
      try { a = Long.parseLong(p[0]); b = Long.parseLong(p[1]); c2 = Long.parseLong(p[2]); } catch (Exception e) { continue; }
      long present = (b > 0 && b != Long.MAX_VALUE) ? b : ((c2 > 0 && c2 != Long.MAX_VALUE) ? c2 : 0);
      if (present <= 0) continue;
      n++;
      if (present < first) first = present;
      if (present > last) last = present;
    }
    if (n < 2 || last <= first) return -1;
    double secs = (last - first) / 1e9;
    if (secs <= 0) return -1;
    return (n - 1) / secs;
  }

  /** Package of the activity in front, from "dumpsys activity activities", or null. */
  /** Result of one frame-rate reading, with the source that produced it and the reason when it could not. */
  static final class Fps {
    double fps = -1;
    String source = "";
    String note = "";
    String detail = "";
    boolean ok() { return fps > 0; }
  }

  /**
   * Reads the game's frame rate from the only source that measures the game itself: SurfaceFlinger's
   * own frame timings for the layer the game draws into, read over this app's adb shell.
   *
   * What is deliberately NOT used any more: "dumpsys gfxinfo". It reports the app's UI-thread frames,
   * and a game like PUBG renders into a SurfaceView, so gfxinfo shows the menu's few frames (3) or
   * nothing at all (0). Reporting that as the game's frame rate was wrong, so it is gone.
   *
   * When SurfaceFlinger has nothing usable the caller gets a note saying exactly why, and no number.
   */
  static Fps fpsNow(AdbManager m, String pkg) { return fpsRead(m, pkg, false); }

  /**
   * The game's frame rate from the only source that measures the game itself: SurfaceFlinger's own
   * frame timings for the layer the game draws into, read over this app's adb shell.
   *
   * What is deliberately NOT used: "dumpsys gfxinfo". It reports the app's UI-thread frames, and a
   * game like PUBG renders into a SurfaceView, so gfxinfo shows the menu's few frames or nothing.
   *
   * A quick read (the overlay) tries a few layers once each. A deep read clears each layer's buffer
   * first, reads twice, then tries SurfaceFlinger's per-layer statistics, and collects the evidence.
   */
  static Fps fpsLayers(AdbManager m, String pkg, boolean deep) {
    Fps r = new Fps();
    if (!Shell.ready(m)) { r.note = "no adb connection"; r.detail = "The app is not connected to the phone's debugging port."; return r; }
    if (pkg == null || pkg.isEmpty()) { r.note = "no game chosen"; r.detail = "No game package is selected in GAMING."; return r; }
    String list;
    try { list = Shell.run(m, layerListCmd()).trim(); }
    catch (Throwable e) {
      r.note = "the system would not list its layers";
      r.detail = "dumpsys SurfaceFlinger --list failed: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
      return r;
    }
    if (list.isEmpty()) { r.note = "the system listed no layers"; r.detail = "dumpsys SurfaceFlinger --list returned nothing at all."; return r; }
    java.util.List<String[]> cands = layerCandidates(list, pkg);
    StringBuilder d = new StringBuilder();
    if (deep) d.append("dumpsys SurfaceFlinger --list: ").append(list.split("\n").length)
        .append(" lines, ").append(cands.size()).append(" of them name ").append(pkg).append('\n');
    if (cands.isEmpty()) {
      r.note = "the system lists no layer for this game";
      r.detail = d.append("No line of the list contains ").append(pkg).append('.').toString();
      return r;
    }
    String lastNote = "";
    int tried = 0;
    for (String[] c : cands) {
      if (tried++ >= (deep ? 8 : 4)) break;
      for (String name : new String[]{c[1], c[0]}) {
        if (name == null || name.isEmpty()) continue;
        if (deep) { try { Shell.run(m, latencyClearCmd(name)); } catch (Throwable ignored) { Trace.swallow("GameBoost:541", ignored); } }
        String dump = "";
        double v = -1;
        int reads = deep ? 2 : 1;
        for (int i = 0; i < reads; i++) {
          if (deep) Activator.sleep(i == 0 ? 900 : 800);
          try { dump = Shell.run(m, latencyCmd(name)).trim(); }
          catch (Throwable e) {
            if (deep) d.append("  ").append(cut(name, 100)).append(": read failed (").append(e.getClass().getSimpleName()).append(")\n");
            continue;
          }
          v = parseFps(dump);
          if (v >= 5 && v <= 240) { r.fps = v; r.source = "SurfaceFlinger frame timings"; r.detail = d.toString(); return r; }
        }
        if (v > 0) lastNote = "the system reports a rate that cannot be right";
        else lastNote = "no frame timings for this game";
        if (deep) d.append("  ").append(cut(name, 100)).append(": ").append(describeLatency(dump)).append('\n');
      }
    }
    if (deep) {
      Fps t = timestatsFps(m, pkg);
      if (t.ok()) { r.fps = t.fps; r.source = t.source; r.detail = d.append("  --timestats: average ").append(Math.round(t.fps)).append(" fps\n").toString(); return r; }
      d.append("  --timestats: ").append(t.detail == null || t.detail.isEmpty() ? "nothing usable" : t.detail).append('\n');
    }
    r.note = lastNote;
    r.detail = d.toString();
    return r;
  }

  /** Every source in turn; the first that returns a real number wins. If none does, the note names each source and what it said. */
  static Fps fpsRead(AdbManager m, String pkg, boolean deep) {
    Fps a = fpsLayers(m, pkg, deep);
    if (a.ok() || !Shell.ready(m) || pkg == null || pkg.isEmpty()) return a;
    StringBuilder why = new StringBuilder("layer timings: ").append(a.note == null || a.note.isEmpty() ? "nothing" : a.note);
    Fps t = deep ? new Fps() : timestatsFps(m, pkg);
    if (t.ok()) { t.detail = (a.detail == null ? "" : a.detail); return t; }
    if (!deep) why.append("; layer statistics: ").append(t.detail == null || t.detail.isEmpty() ? "nothing" : t.detail);
    Fps g = gfxinfoFps(m, pkg);
    if (g.ok()) { g.detail = (a.detail == null ? "" : a.detail); return g; }
    why.append("; gfxinfo: ").append(g.detail == null || g.detail.isEmpty() ? "nothing" : g.detail);
    a.note = why.toString();
    return a;
  }

  /** "Total frames rendered" from gfxinfo, read twice about a second apart. Only apps that draw through the UI toolkit move it. */
  static Fps gfxinfoFps(AdbManager m, String pkg) {
    Fps r = new Fps();
    try {
      long f1 = gfxFrames(Shell.run(m, "dumpsys gfxinfo " + pkg));
      if (f1 < 0) { r.detail = "no frame counter in its output"; return r; }
      long t0 = System.currentTimeMillis();
      Activator.sleep(1000);
      long f2 = gfxFrames(Shell.run(m, "dumpsys gfxinfo " + pkg));
      long dt = System.currentTimeMillis() - t0;
      if (f2 < 0 || dt < 500) { r.detail = "second read failed"; return r; }
      if (f2 <= f1) { r.detail = "the counter did not move (" + f1 + " frames), so this app draws outside the UI toolkit"; return r; }
      double v = (f2 - f1) * 1000.0 / dt;
      if (v >= 1 && v <= 240) { r.fps = v; r.source = "gfxinfo frames over " + (dt / 1000.0) + " s"; return r; }
      r.detail = "rate out of range: " + Math.round(v);
    } catch (Throwable e) { r.detail = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage()); }
    return r;
  }

  private static long gfxFrames(String out) {
    if (out == null) return -1;
    java.util.regex.Matcher mm = java.util.regex.Pattern.compile("Total frames rendered:\\s*(\\d+)").matcher(out);
    return mm.find() ? Long.parseLong(mm.group(1)) : -1;
  }


  private static String proofStep(StringBuilder b, AdbManager m, String cmd, long ms) {
    String out;
    try { out = Shell.run(m, cmd + "; echo \"[exit=$?]\"", ms); } catch (Throwable e) { out = "[threw " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage()) + "]"; }
    if (out == null) out = "";
    String t = out.trim();
    b.append("  command: ").append(cmd).append('\n');
    int ex = t.lastIndexOf("[exit=");
    b.append("  exit status: ").append(ex >= 0 ? t.substring(ex) : (t.startsWith("[threw") ? t : "(not reported)")).append('\n');
    String body = ex >= 0 ? t.substring(0, ex).trim() : t;
    String[] ls = body.isEmpty() ? new String[0] : body.split("\n");
    b.append("  raw output: ").append(ls.length).append(" lines");
    if (ls.length == 0) b.append(" (empty)");
    b.append('\n');
    for (int i = 0; i < Math.min(6, ls.length); i++) b.append("    | ").append(cut(ls[i], 140)).append('\n');
    return body;
  }

  /** Frame counter test: every candidate reading, one after the other, against the app in front. */
  static String fpsProof(AdbManager m, String gamePkg) {
    StringBuilder b = new StringBuilder("=== FRAME COUNTER TEST ===\n");
    b.append("Android ").append(android.os.Build.VERSION.RELEASE).append(" (API ").append(android.os.Build.VERSION.SDK_INT).append("), ").append(android.os.Build.MODEL).append('\n');
    if (!Shell.ready(m)) { b.append("No shell connection: ").append(Adb.lastError == null ? "no adb and no Shizuku" : Adb.lastError).append("\nNothing could be tested.\n"); return b.toString(); }
    String front = null;
    try { front = resumedPackage(Shell.run(m, "dumpsys activity activities")); } catch (Throwable e) { b.append("front app: unreadable (").append(e.getClass().getSimpleName()).append(")\n"); }
    String pkg = front;
    boolean usable = pkg != null && !pkg.isEmpty() && !pkg.startsWith("com.tb.factoryreset") && !pkg.startsWith("com.android.systemui") && !pkg.toLowerCase(java.util.Locale.US).contains("launcher");
    if (!usable) { b.append("App in front: ").append(pkg == null ? "(not found)" : pkg).append(" is this app, the launcher or System UI, so the GAMING game is used instead: ").append(gamePkg).append('\n'); pkg = gamePkg; }
    else b.append("App in front: ").append(pkg).append('\n');
    if (pkg == null || pkg.isEmpty()) { b.append("No app to test. Open the game first, then press the test again.\n"); return b.toString(); }
    java.util.LinkedHashMap<String, Double> got = new java.util.LinkedHashMap<>();

    b.append("\n[1] layer list\n");
    String list = proofStep(b, m, "dumpsys SurfaceFlinger --list", 20000);
    java.util.List<String[]> cands = layerCandidates(list, pkg);
    b.append("  layers naming ").append(pkg).append(": ").append(cands.size()).append('\n');
    int n = 0;
    for (String[] c : cands) {
      if (n++ >= 3) break;
      String name = c[1] != null && !c[1].isEmpty() ? c[1] : c[0];
      b.append("\n[2.").append(n).append("] SurfaceFlinger --latency for layer ").append(name).append('\n');
      proofStep(b, m, latencyClearCmd(name), 10000);
      Activator.sleep(1000);
      String d = proofStep(b, m, latencyCmd(name), 10000);
      double v = parseFps(d);
      b.append("  number: ").append(v >= 5 && v <= 240 ? String.format(java.util.Locale.US, "%.1f fps", v) : "none (" + describeLatency(d) + ")").append('\n');
      if (v >= 5 && v <= 240 && !got.containsKey("SurfaceFlinger --latency")) got.put("SurfaceFlinger --latency", v);
    }
    b.append("\n[3] SurfaceFlinger --timestats\n");
    proofStep(b, m, "dumpsys SurfaceFlinger --timestats -enable", 10000);
    proofStep(b, m, "dumpsys SurfaceFlinger --timestats -clear", 10000);
    long t0 = System.currentTimeMillis();
    Activator.sleep(1500);
    proofStep(b, m, "dumpsys SurfaceFlinger --timestats -dump", 15000);
    Fps ts = timestatsFps(m, pkg);
    b.append("  number: ").append(ts.ok() ? String.format(java.util.Locale.US, "%.1f fps (%s)", ts.fps, ts.source) : "none (" + ts.detail + ")").append('\n');
    if (ts.ok()) got.put("SurfaceFlinger layer statistics", ts.fps);

    b.append("\n[4] gfxinfo of the package\n");
    String g1 = proofStep(b, m, "dumpsys gfxinfo " + pkg, 15000);
    Fps gf = gfxinfoFps(m, pkg);
    b.append("  number: ").append(gf.ok() ? String.format(java.util.Locale.US, "%.1f fps (%s)", gf.fps, gf.source) : "none (" + gf.detail + ")").append('\n');
    if (gf.ok()) got.put("gfxinfo frame counter", gf.fps);

    b.append("\n[5] gfxinfo framestats rows\n");
    String fs = proofStep(b, m, "dumpsys gfxinfo " + pkg + " framestats", 15000);
    int rows = 0; for (String l : fs.split("\n")) if (l.matches("^\\d+,\\d+,.*")) rows++;
    b.append("  frame rows found: ").append(rows).append(rows > 0 ? " (rows exist; they hold timestamps, not a live rate, so no number is taken from them)" : "").append('\n');

    b.append("\n=== RESULT ===\n");
    if (got.isEmpty()) b.append("No source returned a real number for ").append(pkg).append(". The panel will say so with each reason. Paste this report.\n");
    else {
      java.util.Map.Entry<String, Double> first = got.entrySet().iterator().next();
      b.append("Sources that returned a number: ").append(got.keySet()).append('\n');
      b.append("The counter uses: ").append(first.getKey()).append(" (").append(String.format(java.util.Locale.US, "%.1f", first.getValue())).append(" fps) and the panel names it.\n");
    }
    return b.toString();
  }

  /** One short line describing what a --latency dump held, for the diagnostic. */
  static String describeLatency(String dump) {
    if (dump == null || dump.trim().isEmpty()) return "returned nothing at all";
    String[] lines = dump.trim().split("\n");
    int rows = 0, real = 0;
    for (String line : lines) {
      String t = line.trim();
      if (t.isEmpty()) continue;
      if (t.split("\\s+").length != 3) continue;
      rows++;
      if (!t.startsWith("0 0 0") && !t.contains("9223372036854775807")) real++;
    }
    String head = lines.length > 0 ? cut(lines[0].trim(), 40) : "";
    if (rows == 0) return "no timing rows (first line: " + (head.isEmpty() ? "(empty)" : head) + ")";
    if (real == 0) return rows + " rows, none holding a real frame time";
    return rows + " rows, " + real + " holding a real frame time";
  }

  /**
   * SurfaceFlinger's own per-layer statistics, as a second real source. Text output only: if the
   * phone prints something else, nothing is read and nothing is shown.
   */
  static Fps timestatsFps(AdbManager m, String pkg) {
    Fps r = new Fps();
    String dump;
    long elapsedMs = 0;
    try {
      Shell.run(m, "dumpsys SurfaceFlinger --timestats -enable");
      Shell.run(m, "dumpsys SurfaceFlinger --timestats -clear");
      long t0 = System.currentTimeMillis();
      Activator.sleep(1500);
      dump = Shell.run(m, "dumpsys SurfaceFlinger --timestats -dump");
      elapsedMs = System.currentTimeMillis() - t0;
      Shell.run(m, "dumpsys SurfaceFlinger --timestats -disable");
    } catch (Throwable e) {
      r.detail = "not available (" + e.getClass().getSimpleName() + ")";
      return r;
    }
    if (dump == null || dump.trim().isEmpty()) { r.detail = "the phone returned nothing"; return r; }
    String layer = null;
    double best = -1;
    long frames = -1;
    java.util.regex.Pattern num = java.util.regex.Pattern.compile("([0-9]+(?:\\.[0-9]+)?)");
    for (String line : dump.split("\n")) {
      String t = line.trim();
      String lower = t.toLowerCase(java.util.Locale.US);
      int li = lower.indexOf("layername");
      if (li < 0) li = lower.indexOf("layer_name");
      if (li >= 0) {
        String v = t.substring(li);
        int q1 = v.indexOf('"');
        if (q1 >= 0) { int q2 = v.indexOf('"', q1 + 1); layer = q2 > q1 ? v.substring(q1 + 1, q2) : null; }
        else { int sp = v.indexOf(' '); layer = sp >= 0 ? v.substring(sp + 1).trim() : null; }
        continue;
      }
      int tf = lower.indexOf("totalframes");
      if (tf < 0) tf = lower.indexOf("total_frames");
      if (tf >= 0 && layer != null && layer.contains(pkg)) {
        java.util.regex.Matcher mf = num.matcher(t.substring(tf));
        if (mf.find()) { try { frames = (long) Double.parseDouble(mf.group(1)); } catch (Throwable ignored) { Trace.swallow("GameBoost:629", ignored); } }
        continue;
      }
      int fi = lower.indexOf("averagefps");
      if (fi < 0) fi = lower.indexOf("average_fps");
      if (fi < 0 || layer == null || !layer.contains(pkg)) continue;
      java.util.regex.Matcher mm = num.matcher(t.substring(fi));
      if (!mm.find()) continue;
      try {
        double v = Double.parseDouble(mm.group(1));
        if (v >= 5 && v <= 240) best = v;
      } catch (Throwable ignored) { Trace.swallow("GameBoost:640", ignored); }
    }
    if (best > 0) { r.fps = best; r.source = "SurfaceFlinger layer statistics"; return r; }
    // No average in the output, but a frame count over a known sample is the same measurement.
    if (frames > 0 && elapsedMs > 500) {
      double v = frames * 1000.0 / elapsedMs;
      if (v >= 5 && v <= 240) {
        r.fps = v;
        r.source = "SurfaceFlinger frames over " + (elapsedMs / 1000.0) + " s";
        return r;
      }
    }
    r.detail = "no average frame rate for " + pkg + " in its output"
      + (frames > 0 ? " (frames counted: " + frames + ")" : "");
    return r;
  }

  /**
   * Everything the phone says about frame timing for the game, verbatim, so it can be copied out and
   * read: the layer list, the exact layer string used, and the raw latency output with the verdict.
   */
  static String fpsDiagnostic(AdbManager m, String pkg) {
    StringBuilder b = new StringBuilder();
    b.append("--- Frame rate diagnostic ---\n");
    if (!Shell.ready(m)) { b.append("No adb connection, so nothing could be read. ").append(Adb.lastError == null ? "" : Adb.lastError).append('\n'); return b.toString(); }
    if (pkg == null || pkg.isEmpty()) { b.append("No game package is selected in GAMING.\n"); return b.toString(); }
    b.append("Game package: ").append(pkg).append('\n');
    String list;
    try { list = Shell.run(m, layerListCmd()).trim(); }
    catch (Throwable e) {
      b.append("dumpsys SurfaceFlinger --list failed: ").append(e.getClass().getSimpleName())
        .append(e.getMessage() == null ? "" : ": " + e.getMessage()).append('\n');
      return b.toString();
    }
    String[] lines = list.split("\n");
    int matched = 0;
    StringBuilder verbatim = new StringBuilder();
    for (String line : lines) {
      if (!line.contains(pkg)) continue;
      matched++;
      if (matched <= 20) verbatim.append("    ").append(line.trim()).append('\n');
    }
    b.append("[1] dumpsys SurfaceFlinger --list: ").append(lines.length).append(" lines, ")
      .append(matched).append(" mention the package");
    if (matched > 20) b.append(" (first 20 shown)");
    b.append('\n');
    b.append(verbatim.length() == 0 ? "    (no line mentions the package)\n" : verbatim.toString());
    java.util.List<String[]> cands = layerCandidates(list, pkg);
    if (cands.isEmpty()) { b.append("[2] No layer string to use.\n"); return b.toString(); }
    String[] chosen = cands.get(0);
    b.append("[2] Layer string used: ").append(chosen[1]).append('\n');
    b.append("[3] dumpsys SurfaceFlinger --latency ").append(q(chosen[1])).append('\n');
    try { Shell.run(m, latencyClearCmd(chosen[1])); } catch (Throwable ignored) { Trace.swallow("GameBoost:692", ignored); }
    Activator.sleep(900);
    String dump = "";
    try { dump = Shell.run(m, latencyCmd(chosen[1])); }
    catch (Throwable e) { b.append("    read failed: ").append(e.getClass().getSimpleName()).append('\n'); }
    String trimmed = dump == null ? "" : dump.trim();
    if (trimmed.isEmpty()) b.append("    (no output at all)\n");
    else {
      String[] dl = trimmed.split("\n");
      int show = 24;
      for (int i = 0; i < dl.length && i < show; i++) b.append("    ").append(dl[i]).append('\n');
      if (dl.length > show) b.append("    ... ").append(dl.length - show).append(" more lines (")
        .append(dl.length).append(" in total)\n");
    }
    double v = parseFps(trimmed);
    b.append("[4] What the app made of it: ").append(describeLatency(trimmed)).append('\n');
    b.append("    computed rate: ").append(v > 0 ? Math.round(v) + " fps" : "none");
    if (v >= 5 && v <= 240) b.append(" -> accepted\n");
    else if (v > 0) b.append(" -> rejected, outside 5-240 fps\n");
    else b.append(" -> rejected, not enough real frame times\n");
    if (!chosen[1].equals(chosen[0])) {
      b.append("[5] The same read with the name exactly as the list printed it:\n");
      b.append("    ").append(cut(chosen[0], 140)).append('\n');
      try {
        String d2 = Shell.run(m, latencyCmd(chosen[0])).trim();
        b.append("    ").append(describeLatency(d2)).append('\n');
      } catch (Throwable e) { b.append("    read failed: ").append(e.getClass().getSimpleName()).append('\n'); }
    }
    b.append("--- end of diagnostic ---\n");
    return b.toString();
  }

  /** Every layer the phone lists for the package, best first, as {line as printed, plain name}. */
  static java.util.List<String[]> layerCandidates(String list, String pkg) {
    java.util.List<String[]> out = new java.util.ArrayList<>();
    if (list == null || pkg == null) return out;
    java.util.LinkedHashSet<String> seen = new java.util.LinkedHashSet<>();
    for (String line : list.split("\n")) {
      String t = line.trim();
      if (t.isEmpty() || !t.contains(pkg)) continue;
      String plain = plainLayerName(t);
      if (plain.isEmpty() || !seen.add(plain)) continue;
      out.add(new String[]{t, plain});
    }
    out.sort((a, b) -> layerScore(b[1]) - layerScore(a[1]));
    return out;
  }

  private static int layerScore(String layer) {
    String l = layer.toLowerCase();
    int s = 0;
    if (l.contains("surfaceview")) s += 3;
    if (l.contains("blastbufferqueue")) s += 1;
    if (l.contains("background for")) s -= 6;
    if (l.contains("statusbar") || l.contains("navigationbar") || l.contains("notification")) s -= 6;
    if (l.contains("splash")) s -= 4;
    return s;
  }

  static String resumedPackage(String dump) {
    if (dump == null) return null;
    for (String line : dump.split("\n")) {
      String t = line.trim();
      if (!t.contains("mResumedActivity") && !t.contains("topResumedActivity")) continue;
      int slash = t.indexOf('/');
      if (slash < 0) continue;
      int start = slash;
      while (start > 0) {
        char ch = t.charAt(start - 1);
        if (ch == ' ' || ch == '{') break;
        start--;
      }
      String pkg = t.substring(start, slash);
      if (pkg.contains(".") && !pkg.contains(" ")) return pkg;
    }
    return null;
  }

  // ---------------------------------------------------------------- play time and the side app

  private static String day() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }

  /** Adds seconds to a game's total and to today. The overlay calls this while the game is in front. */
  static void addPlaytime(Context c, String pkg, int secs) {
    if (pkg == null || pkg.isEmpty() || secs <= 0) return;
    SharedPreferences sp = p(c);
    String d = day();
    sp.edit()
      .putInt("pt:" + pkg, sp.getInt("pt:" + pkg, 0) + secs)
      .putInt("ptd:" + pkg + ":" + d, sp.getInt("ptd:" + pkg + ":" + d, 0) + secs)
      .commit();
  }

  static int playtime(Context c, String pkg) { return p(c).getInt("pt:" + pkg, 0); }

  static int playtimeToday(Context c, String pkg) { return p(c).getInt("ptd:" + pkg + ":" + day(), 0); }

  static String dur(int secs) {
    if (secs <= 0) return "0m";
    int h = secs / 3600, m = (secs % 3600) / 60;
    return h > 0 ? h + "h " + m + "m" : m + "m";
  }

  /** "Today 1h 20m, total 6h 05m" - measured by this app, not estimated. */
  static String playtimeText(Context c, String pkg) {
    return "Played today " + dur(playtimeToday(c, pkg)) + ", total " + dur(playtime(c, pkg));
  }

  /** The second app for side-by-side. */
  static String sideApp(Context c) { return p(c).getString("side_app", ""); }

  static void setSideApp(Context c, String pkg) { p(c).edit().putString("side_app", pkg == null ? "" : pkg).commit(); }


  // ---------------------------------------------------------------- what happens when a game opens (all off until he turns each on)
  static final String[][] LAUNCH_ACTIONS = {
    {"close", "Close background apps (am kill-all)"},
    {"cache", "Trim app caches (pm trim-caches)"},
    {"perf", "Game Mode: performance for the game"},
    {"standby", "Keep the game out of App Standby and Doze"},
  };
  /** Every action is his switch. Closing background apps starts switched on, because he asked for that before a game plainly; the rest start off. */
  static boolean launchOn(Context c, String k) { return p(c).getBoolean("launch:" + k, "close".equals(k)); }
  static void setLaunch(Context c, String k, boolean v) { p(c).edit().putBoolean("launch:" + k, v).commit(); }

  /** Runs only the actions he switched on, once per game launch. Never touches resolution, density, scaling or refresh rate. Each action is logged with the phone's answer. */
  static String runLaunch(Context c, AdbManager m, String pkg) {
    StringBuilder sb = new StringBuilder();
    boolean any = false;
    for (String[] a : LAUNCH_ACTIONS) {
      if (!launchOn(c, a[0])) continue;
      any = true;
      String cmd;
      switch (a[0]) {
        case "close": cmd = closeBackgroundCmd(); break;
        case "cache": cmd = clearCacheCmd(); break;
        case "perf": cmd = gameMode(pkg, true); break;
        default: cmd = standbyCmd(pkg) + "; " + whitelistCmd(pkg); break;
      }
      String r;
      try { r = Shell.run(m, cmd); r = r == null || r.trim().isEmpty() ? "done" : r.trim().replace('\n', ' '); } catch (Throwable e) { r = "FAILED " + e.getClass().getName() + " - " + e.getMessage(); }
      sb.append("Game launch: ").append(a[1]).append(" -> ").append(r).append('\n');
    }
    if (!any) return "";
    return sb.toString().trim();
  }

  /** Resolution, density and display mode as the phone reports them right now. Read before and after anything that must not change them. */
  static String displayState(AdbManager m, Context c) {
    StringBuilder b = new StringBuilder();
    try { b.append("size: ").append(Shell.run(m, "wm size").trim().replace("\n", " | ")); } catch (Throwable e) { b.append("size: unreadable ").append(e.getClass().getSimpleName()); }
    try { b.append("; density: ").append(Shell.run(m, "wm density").trim().replace("\n", " | ")); } catch (Throwable e) { b.append("; density: unreadable"); }
    try {
      android.view.Display.Mode md = ((android.hardware.display.DisplayManager) c.getSystemService(Context.DISPLAY_SERVICE)).getDisplay(0).getMode();
      b.append("; mode: ").append(md.getPhysicalWidth()).append("x").append(md.getPhysicalHeight()).append(" @ ").append(String.format(java.util.Locale.US, "%.1f", md.getRefreshRate())).append(" Hz (id ").append(md.getModeId()).append(")");
    } catch (Throwable e) { b.append("; mode: unreadable ").append(e.getClass().getSimpleName()); }
    try { b.append("; min/peak refresh: ").append(Shell.run(m, "settings get system min_refresh_rate; settings get system peak_refresh_rate").trim().replace("\n", " / ")); } catch (Throwable e) { b.append("; refresh settings unreadable"); }
    return b.toString();
  }

  // ---------------------------------------------------------------- keyboard and mouse mapping

  /** Bindings for one game as "code,x,y,hold;..." - what the helper reads. */
  static String mapBindings(Context c, String pkg) {
    if (pkg == null || pkg.isEmpty()) return "";
    String v = p(c).getString("map:" + pkg, "");
    return v == null ? "" : v;
  }

  static void setMapBindings(Context c, String pkg, String v) {
    if (pkg == null || pkg.isEmpty()) return;
    p(c).edit().putString("map:" + pkg, v == null ? "" : v).commit();
  }

  static void addMapBinding(Context c, String pkg, int code, int x, int y) { addMapBinding(c, pkg, code, x, y, 0, x, y, 250); }

  /** type 0 hold the touch while the key is down, 1 quick tap, 2 swipe (x,y to x2,y2 in ms), 3 drag to x2,y2 and hold until release. */
  static void addMapBinding(Context c, String pkg, int code, int x, int y, int type, int x2, int y2, int ms) {
    String cur = mapBindings(c, pkg);
    StringBuilder sb = new StringBuilder();
    for (String part : cur.split(";")) {
      if (part.trim().isEmpty()) continue;
      String[] f = part.split(",");
      if (f.length >= 4 && f[0].trim().equals(String.valueOf(code))) continue;   // replace this key
      sb.append(part.trim()).append(';');
    }
    sb.append(code).append(',').append(x).append(',').append(y).append(",1,").append(type).append(',').append(x2).append(',').append(y2).append(',').append(ms);
    if (type == 4) sb.append(',').append(recoilDist(c)).append(',').append(recoilStrength(c)).append(',').append(recoilRepeat(c) ? 1 : 0);
    setMapBindings(c, pkg, sb.toString());
  }

  static final String[] MAP_TYPE = {"hold a touch", "quick tap", "swipe", "drag and hold", "recoil pull"};

  static int mapCount(Context c, String pkg) {
    String v = mapBindings(c, pkg);
    int n = 0;
    for (String part : v.split(";")) if (!part.trim().isEmpty()) n++;
    return n;
  }

  /** "cx,cy,radius,sensitivity" for the look area. Defaults to the middle of the screen. */
  static String mapLook(Context c, String pkg) {
    String v = pkg == null || pkg.isEmpty() ? null : p(c).getString("look:" + pkg, null);
    if (v != null) return v;
    return "540,1200,300,1.2";
  }

  static void setMapLook(Context c, String pkg, int cx, int cy, int radius, float sens) {
    if (pkg == null || pkg.isEmpty()) return;
    p(c).edit().putString("look:" + pkg, cx + "," + cy + "," + radius + "," + sens).commit();
  }

  static float mapSens(Context c, String pkg) {
    try {
      String[] f = mapLook(c, pkg).split(",");
      return f.length >= 4 ? Float.parseFloat(f[3].trim()) : 1.2f;
    } catch (Throwable e) { return 1.2f; }
  }


  // ---------------------------------------------------------------- recoil pull (single-player)

  /**
   * How far one press pulls the aim down, in screen pixels, and how fast it travels, in pixels per
   * second. Both are his numbers, saved once and used by every recoil key he adds. This is a plain
   * touch drag through the same bridge as every other key: nothing here reads, writes or hides
   * anything inside a game, and nothing here looks at or works against anything a game does to
   * protect itself.
   */
  static int recoilDist(Context c) {
    if (c == null) return 300;
    return Math.max(20, p(c).getInt("recoil_dist", 300));
  }

  static void setRecoilDist(Context c, int v) { p(c).edit().putInt("recoil_dist", Math.max(20, Math.min(2000, v))).commit(); }

  static int recoilStrength(Context c) {
    if (c == null) return 200;
    return Math.max(20, p(c).getInt("recoil_str", 200));
  }

  static void setRecoilStrength(Context c, int v) { p(c).edit().putInt("recoil_str", Math.max(20, Math.min(2000, v))).commit(); }

  /** False: one pull per press, held where it stops. True: the pull starts again while the key stays down. */
  /** How the recoil circle starts: 1 touch (a finger on the circle, the default), 0 a bound key. */
  static int recoilMode(Context c) { return p(c).getInt("recoil_mode", 1); }
  static void setRecoilMode(Context c, int v) { p(c).edit().putInt("recoil_mode", v == 0 ? 0 : 1).commit(); }

  /** The recoil pull direction: 0 down, 1 up, 2 both. Down unless he picks another. */
  static int recoilDir(Context c) { return p(c).getInt("recoil_dir", 0); }
  static void setRecoilDir(Context c, int v) { p(c).edit().putInt("recoil_dir", Math.max(0, Math.min(2, v))).commit(); }

  static boolean recoilRepeat(Context c) {
    if (c == null) return false;
    return p(c).getBoolean("recoil_repeat", false);
  }

  static void setRecoilRepeat(Context c, boolean v) { p(c).edit().putBoolean("recoil_repeat", v).commit(); }

  /** Hand-tremor damping for the pointer deltas the helper reads. 0 is raw, 90 is the heaviest. */
  static int smooth(Context c) { return c == null ? 0 : Math.max(0, Math.min(90, p(c).getInt("smooth", 0))); }

  static void setSmooth(Context c, int v) { p(c).edit().putInt("smooth", Math.max(0, Math.min(90, v))).commit(); }

  /** Aim sensitivity key: true drops the look while it is held, false switches on each press. */
  static boolean aimHold(Context c) { return c == null || p(c).getBoolean("aim_hold", true); }

  static void setAimHold(Context c, boolean v) { p(c).edit().putBoolean("aim_hold", v).commit(); }

  /** One-handed layout: every control kept inside one thumb's reach. */
  static boolean oneHand(Context c) { return c != null && p(c).getBoolean("one_hand", false); }

  static void setOneHand(Context c, boolean v) { p(c).edit().putBoolean("one_hand", v).commit(); }

  /** Marks that the launch actions already ran for this game, so the drawer does not run them a second time. */
  static void setLaunchDone(Context c, String pkg) {
    if (pkg == null || pkg.isEmpty()) return;
    p(c).edit().putLong("launchdone:" + pkg, System.currentTimeMillis()).commit();
  }

  static boolean launchDoneRecently(Context c, String pkg) {
    if (pkg == null || pkg.isEmpty()) return false;
    return System.currentTimeMillis() - p(c).getLong("launchdone:" + pkg, 0L) < 120000L;
  }

  // ---------------------------------------------------------------- my games

  /** The apps the owner added to GAMING, in the order they were added. */
  static java.util.List<String> myGames(Context c) {
    java.util.ArrayList<String> out = new java.util.ArrayList<>();
    String v = p(c).getString("mygames", "");
    if (v == null) return out;
    for (String k : v.split(",")) { String t = k.trim(); if (!t.isEmpty() && !out.contains(t)) out.add(t); }
    return out;
  }

  static void setMyGames(Context c, java.util.List<String> list) {
    StringBuilder sb = new StringBuilder();
    for (String k : list) { if (sb.length() > 0) sb.append(','); sb.append(k); }
    p(c).edit().putString("mygames", sb.toString()).commit();
  }

  static void addMyGame(Context c, String pkg) {
    if (pkg == null || pkg.trim().isEmpty()) return;
    java.util.List<String> l = myGames(c);
    if (!l.contains(pkg)) l.add(pkg);
    setMyGames(c, l);
  }

  static void removeMyGame(Context c, String pkg) {
    java.util.List<String> l = myGames(c);
    l.remove(pkg);
    setMyGames(c, l);
  }

  // ---------------------------------------------------------------- keyboard and mouse, per game

  /** Pointer speed saved for this game, 0 when nothing was chosen. */
  static int inSpeed(Context c, String pkg) {
    if (pkg == null || pkg.isEmpty()) return 0;
    return p(c).getInt("in_speed:" + pkg, 0);
  }
  static void setInSpeed(Context c, String pkg, int v) {
    if (pkg == null || pkg.isEmpty()) return;
    p(c).edit().putInt("in_speed:" + pkg, v).commit();
  }

  /** Natural scrolling for this game: 1 on, 0 off, -1 not chosen. */
  static int inNatural(Context c, String pkg) {
    if (pkg == null || pkg.isEmpty()) return -1;
    return p(c).getInt("in_nat:" + pkg, -1);
  }
  static void setInNatural(Context c, String pkg, int v) {
    if (pkg == null || pkg.isEmpty()) return;
    p(c).edit().putInt("in_nat:" + pkg, v).commit();
  }

  static final String NAT_KEY = "touchpad_natural_scrolling";
  /** SPEED_KEY is not public in this SDK, so the real key name is used. */
  static final String SPEED_KEY = "pointer_speed";

  /**
   * Applies this game's mouse settings to the phone. Real: both are the phone's own settings, and
   * both are changed for as long as the game runs, then put back. Key remapping is not here because
   * Android only allows it through an accessibility service that reads every keystroke on the phone,
   * and games routinely ignore keys injected that way.
   */
  static String applyInput(Context c, String pkg) {
    if (pkg == null || pkg.isEmpty()) return "no game chosen";
    int speed = inSpeed(c, pkg);
    int nat = inNatural(c, pkg);
    if (speed <= 0 && nat < 0) return "no mouse settings saved for this game";
    if (!Wireless.canWrite(c)) return "needs the adb permission: run ACTIVATE once";
    StringBuilder sb = new StringBuilder();
    android.content.ContentResolver cr = c.getContentResolver();
    try {
      if (!p(c).contains("in_orig_speed")) {
        int orig = Settings.System.getInt(cr, SPEED_KEY, -1);
        p(c).edit().putInt("in_orig_speed", orig).commit();
      }
      if (speed > 0) {
        Settings.System.putInt(cr, SPEED_KEY, speed);
        int now = Settings.System.getInt(cr, SPEED_KEY, -2);
        sb.append("pointer speed ").append(speed).append(now == speed ? " (applied)" : " (the phone kept " + now + ")");
      }
      if (nat >= 0) {
        if (!p(c).contains("in_orig_nat")) {
          int orig = Settings.Secure.getInt(cr, NAT_KEY, -1);
          p(c).edit().putInt("in_orig_nat", orig).commit();
        }
        Settings.Secure.putInt(cr, NAT_KEY, nat);
        int now = Settings.Secure.getInt(cr, NAT_KEY, -2);
        if (sb.length() > 0) sb.append(", ");
        sb.append("natural scrolling ").append(nat == 1 ? "on" : "off").append(now == nat ? " (applied)" : " (the phone kept " + now + ")");
      }
    } catch (Throwable e) {
      return "failed: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
    }
    return sb.toString();
  }

  /** Puts the pointer speed and natural scrolling back to what they were before the game. */
  static String restoreInput(Context c) {
    android.content.ContentResolver cr = c.getContentResolver();
    StringBuilder sb = new StringBuilder();
    try {
      int orig = p(c).getInt("in_orig_speed", Integer.MIN_VALUE);
      if (orig != Integer.MIN_VALUE) {
        if (orig < 0) Settings.System.putString(cr, SPEED_KEY, null);
        else Settings.System.putInt(cr, SPEED_KEY, orig);
        p(c).edit().remove("in_orig_speed").commit();
        sb.append("pointer speed back to ").append(orig < 0 ? "the phone's default" : String.valueOf(orig));
      }
      int origN = p(c).getInt("in_orig_nat", Integer.MIN_VALUE);
      if (origN != Integer.MIN_VALUE) {
        if (origN < 0) Settings.Secure.putString(cr, NAT_KEY, null);
        else Settings.Secure.putInt(cr, NAT_KEY, origN);
        p(c).edit().remove("in_orig_nat").commit();
        if (sb.length() > 0) sb.append(", ");
        sb.append("natural scrolling back to ").append(origN < 0 ? "the phone's default" : (origN == 1 ? "on" : "off"));
      }
    } catch (Throwable e) { return "failed: " + e.getClass().getSimpleName(); }
    return sb.length() == 0 ? "nothing was changed" : sb.toString();
  }

  // ---------------------------------------------------------------- display saved for a game

  /** The density saved for this game, 0 when none is. Read from the game's profile, never guessed. */
  static int profileDden(Context c, String pkg) {
    for (String tok : profile(c, pkg)) {
      if (tok.startsWith("dden:")) {
        try { int v = Integer.parseInt(tok.substring(5)); if (v >= 120 && v <= 1200) return v; } catch (Exception e) { Trace.swallow("GameBoost.profileDden", e); }
      }
    }
    return 0;
  }

  static int dden(Context c) { return p(c).getInt("dden", 0); }
  static void setDden(Context c, int v) { p(c).edit().putInt("dden", Math.max(0, Math.min(1200, v))).commit(); }

  // ---------------------------------------------------------------- Do Not Disturb around a game

  /** True when he wants Do Not Disturb on before the game and off after it. */
  static boolean dndAuto(Context c) { return p(c).getBoolean("dnd_auto", false); }
  static void setDndAuto(Context c, boolean v) { p(c).edit().putBoolean("dnd_auto", v).commit(); }

  /** True while the Do Not Disturb that is on was turned on by this app, so it is the only one that turns it off. */
  static boolean dndByApp(Context c) { return p(c).getBoolean("dnd_by_app", false); }
  static void setDndByApp(Context c, boolean v) { p(c).edit().putBoolean("dnd_by_app", v).commit(); }

  // ---------------------------------------------------------------- game mode: only the game and the system

  /** True when he wants everything else closed before a game opens. Off until he turns it on. */
  static boolean gameMode(Context c) { return p(c).getBoolean("game_mode", false); }
  static void setGameMode(Context c, boolean v) { p(c).edit().putBoolean("game_mode", v).commit(); }

  /** Apps that are never closed by game mode, on top of this app, the game and the keyboard. */
  static java.util.List<String> gameModeKeep(Context c) {
    java.util.ArrayList<String> out = new java.util.ArrayList<>();
    String v = p(c).getString("game_mode_keep", "");
    for (String k : v.split(",")) { String t = k.trim(); if (!t.isEmpty() && !out.contains(t)) out.add(t); }
    return out;
  }

  /**
   * Game mode. Every app he installed himself is force-stopped except the game, this app, the keyboard
   * and anything on his keep list. Android's own packages are never touched, and every app gets its
   * answer printed. Without root nothing can stop an app from being started again later by the system
   * or by a notification, and that is said in the report rather than hidden.
   */
  static String closeEverythingElse(AdbManager m, Context c, String game) {
    if (!Shell.ready(m)) return "Game mode not run: " + Adb.lastError;
    String list;
    try { list = Shell.run(m, "pm list packages -3").trim(); }
    catch (Throwable e) { return "Game mode could not list the apps: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage()); }
    java.util.Set<String> keep = new java.util.HashSet<>();
    keep.add(c.getPackageName());
    if (game != null && !game.isEmpty()) keep.add(game);
    keep.addAll(gameModeKeep(c));
    try {
      String ime = android.provider.Settings.Secure.getString(c.getContentResolver(), android.provider.Settings.Secure.DEFAULT_INPUT_METHOD);
      if (ime != null && ime.contains("/")) keep.add(ime.substring(0, ime.indexOf('/')));
    } catch (Throwable e) { Trace.swallow("GameBoost.ime", e); }
    java.util.List<String> closed = new java.util.ArrayList<>(), failed = new java.util.ArrayList<>();
    int kept = 0;
    for (String line : list.split("\n")) {
      String t = line.trim();
      if (!t.startsWith("package:")) continue;
      String pkg = t.substring(8).trim();
      if (pkg.isEmpty()) continue;
      if (keep.contains(pkg)) { kept++; continue; }
      String r;
      try { r = Shell.run(m, "am force-stop " + pkg).trim(); }
      catch (Throwable e) { r = "FAILED " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage()); }
      if (r.isEmpty()) closed.add(pkg); else failed.add(pkg + ": " + r);
    }
    StringBuilder sb = new StringBuilder("Game mode: closed ").append(closed.size())
      .append(" app").append(closed.size() == 1 ? "" : "s").append(", left ").append(kept)
      .append(" (the game, this app, the keyboard and your keep list). Android's own apps are never touched.");
    int show = Math.min(12, closed.size());
    for (int i = 0; i < show; i++) sb.append(i == 0 ? "\nClosed: " : ", ").append(closed.get(i));
    if (closed.size() > show) sb.append(", and ").append(closed.size() - show).append(" more");
    for (String f : failed) sb.append("\nNot closed: ").append(f);
    sb.append("\nAndroid can start an app again by itself, so this is a clean start, not a wall.");
    return sb.toString();
  }

  // ---------------------------------------------------------------- load, not promises

  /** Locks the panel to one refresh rate, so the frame budget stops moving around. */
  static String hzLockCmd(int hz) {
    return "settings put system min_refresh_rate " + hz + "; settings put system peak_refresh_rate " + hz;
  }

  /** Removes the lock and hands the refresh rate back to the phone. */
  static String hzUnlockCmd() {
    return "settings delete system min_refresh_rate; settings delete system peak_refresh_rate";
  }

  /** Caps the game at a frame rate, where the platform supports it. This throttles; it never raises. */
  static String gameFpsCap(String pkg, int fps) {
    return "cmd game set --fps " + fps + " " + pkg;
  }

  /** Removes every Game Mode override this app set for the package. */
  static String gameReset(String pkg) { return "cmd game reset " + pkg; }

  /** Keeps the game out of App Standby while it is the app being played. */
  static String standbyCmd(String pkg) { return "am set-standby-bucket " + pkg + " active"; }

  /** Keeps the game out of Doze, so the system does not hold its work back. */
  static String whitelistCmd(String pkg) { return "cmd deviceidle whitelist +" + pkg; }

  // ---------------------------------------------------------------- the side drawer

  /** Frees the caches of every app. Non-destructive: no app loses its data, only cached files. */
  static String clearCacheCmd() { return "pm trim-caches 1G"; }

  /** Android's own safe close of background processes: apps with unsaved state are left alone. */
  static String closeBackgroundCmd() { return "am kill-all"; }


  /** The resolution saved inside one game's profile, or 100 when it has none. */
  static int profileDres(Context c, String pkg) {
    for (String tok : profile(c, pkg)) {
      if (tok.startsWith("dres:")) {
        try { int v = Integer.parseInt(tok.substring(5)); if (v > 0 && v <= 100) return v; } catch (Exception e) { Trace.swallow("GameBoost:1056", e); }
      }
    }
    return 100;
  }

  /** The game whose profile is on the screen right now, empty when none is. */
  static String session(Context c) { return p(c).getString("session", ""); }
  static void setSession(Context c, String pkg) { p(c).edit().putString("session", pkg == null ? "" : pkg).commit(); }

  static int dres(Context c) { return p(c).getInt("dres", 100); }
  static void setDres(Context c, int v) { p(c).edit().putInt("dres", v).commit(); }
}
