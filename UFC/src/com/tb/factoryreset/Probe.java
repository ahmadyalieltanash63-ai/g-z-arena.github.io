package com.tb.factoryreset;

import android.content.Context;

/**
 * One test that answers the hardware questions and then keeps the answer: which node is the real
 * touchscreen, whether it can be written to, whether /dev/uinput can be opened, which injection route
 * actually works and how fast it is. The result is stored, so no screen ever says "not tested yet"
 * twice.
 *
 * The route test taps at (1,1), the corner of the screen, so nothing in the app is pressed.
 */
final class Probe {

  static final String P_TEXT = "probe_text", P_AT = "probe_at", P_ROUTE = "probe_route",
    P_TOUCH = "probe_touch", P_UINPUT = "probe_uinput", P_RATE = "probe_rate", P_RATE_CMD = "probe_rate_cmd";

  private Probe() {}

  static android.content.SharedPreferences p(Context c) { return GameBoost.p(c); }

  static String text(Context c) { return p(c).getString(P_TEXT, ""); }
  static String at(Context c) { return p(c).getString(P_AT, ""); }
  static String route(Context c) { return p(c).getString(P_ROUTE, ""); }
  static String touch(Context c) { return p(c).getString(P_TOUCH, ""); }
  static String uinput(Context c) { return p(c).getString(P_UINPUT, ""); }
  static String rate(Context c) { return p(c).getString(P_RATE, ""); }
  static boolean tested(Context c) { return !text(c).isEmpty(); }

  /** One line for PROBLEMS and INFO. */
  static String summary(Context c) {
    if (!tested(c)) return "not tested yet. Run the mapping test in GAMING.";
    return "touchscreen " + touch(c) + ", uinput " + uinput(c) + ", route " + route(c)
      + ", rate " + rate(c) + " (tested " + at(c) + ")";
  }

  /** Runs everything, prints it, and stores it. Safe to run more than once. */
  static String run(Context c) {
    AdbManager m = Adb.get(c);
    if (!Shell.ready(m)) return "No adb connection: " + Adb.lastError;
    StringBuilder sb = new StringBuilder();
    sb.append("who the shell is: ").append(Shell.run(m, "id").trim()).append('\n');
    sb.append("SELinux: ").append(Shell.run(m, "getenforce").trim()).append('\n');

    String apk = Shell.run(m, "pm path " + c.getPackageName()).trim();
    int i = apk.indexOf(':');
    String path = i >= 0 ? apk.substring(i + 1).trim() : "";
    String probe;
    try {
      probe = Shell.run(m, "CLASSPATH=" + path + " app_process /system/bin com.tb.factoryreset.ShellProbe 2>&1", 30000).trim();
    } catch (Throwable e) {
      probe = "app_process could not be started: " + e.getClass().getSimpleName();
    }
    sb.append(probe).append('\n');

    // What the probe found, pulled out of its own lines.
    String touch = "unknown";
    for (String ln : probe.split("\n")) {
      String t = ln.trim();
      if (t.startsWith("touchscreen: ")) touch = t.substring("touchscreen: ".length()).trim();
    }
    String uinput = "unknown";
    for (String ln : probe.split("\n")) {
      if (ln.contains("/dev/uinput") || ln.contains("exists=")) { uinput = ln.trim(); break; }
    }

    // The platform input command: one process per call, timed, at the corner so nothing is pressed.
    sb.append("INPUT COMMAND ROUTE\n");
    long total = 0;
    int ok = 0, runs = 3;
    for (int k = 0; k < runs; k++) {
      long t0 = System.nanoTime();
      String r = Shell.run(m, "input tap 1 1 2>&1; echo rc=$?", 12000).trim();
      long ms = (System.nanoTime() - t0) / 1000000L;
      total += ms;
      if (r.contains("rc=0")) ok++;
      sb.append("  input tap: ").append(ms).append(" ms").append(r.contains("rc=0") ? "" : " (" + r.replace('\n', ' ') + ")").append('\n');
    }
    long avg = runs == 0 ? 0 : total / runs;
    String rateCmd = ok == 0 ? "the input command failed" : avg + " ms per touch, about " + (avg <= 0 ? 0 : Math.round(1000.0 / avg)) + " touches a second";
    sb.append("  ").append(rateCmd).append('\n');

    // A swipe is one call that moves continuously inside it, which is what a pull needs.
    long t1 = System.nanoTime();
    String sw = Shell.run(m, "input swipe 1 1 1 3 200 2>&1; echo rc=$?", 15000).trim();
    long swMs = (System.nanoTime() - t1) / 1000000L;
    sb.append("  input swipe (200 ms of movement inside one call): ").append(swMs).append(" ms")
      .append(sw.contains("rc=0") ? "" : " (" + sw.replace('\n', ' ') + ")").append('\n');

    // Shizuku: the shell route that needs no adb session. Measured the same way, through Shizuku
    // itself, so the number is what actually went in and not an estimate.
    sb.append("SHIZUKU ROUTE\n");
    sb.append("  installed=").append(ShizukuState.installed(c))
      .append(", running=").append(ShizukuState.running())
      .append(", this app allowed=").append(ShizukuState.granted())
      .append(", uid=").append(ShizukuState.uid()).append('\n');
    long shAvg = 0;
    int shOk = 0;
    if (ShizukuState.ready()) {
      long t0 = System.nanoTime();
      for (int k = 0; k < 5; k++) {
        String r = Shell.shizuku("input tap 1 1 2>&1; echo rc=$?", 12000).trim();
        if (r.contains("rc=0")) shOk++;
      }
      shAvg = (System.nanoTime() - t0) / 1000000L / 5;
      sb.append("  input tap through Shizuku: ").append(shAvg).append(" ms per touch, ")
        .append(shOk).append(" of 5 accepted").append('\n');
      // A burst: how many taps actually go in, in one second of trying.
      long b0 = System.nanoTime();
      int burst = 0;
      while ((System.nanoTime() - b0) < 1_000_000_000L && burst < 40) {
        String r = Shell.shizuku("input tap 1 1 2>&1; echo rc=$?", 8000);
        if (r.contains("rc=0")) burst++;
      }
      sb.append("  burst: ").append(burst).append(" touches accepted in one second").append('\n');
    } else {
      sb.append("  not usable now: ").append(ShizukuState.action(c)).append('\n');
    }

    // Which route wins, in the order the app will try them.
    String route;
    String helperReturned = "";
    for (String ln : probe.split("\n")) if (ln.trim().startsWith("call returned:")) helperReturned = ln.trim();
    if (helperReturned.contains("true")) route = "helper InputManager.injectInputEvent";
    else if (shOk > 0) route = "Shizuku (shell user), input command, " + shAvg + " ms per touch";
    else if (ok > 0) route = "the platform input command over adb";
    else route = "none yet";

    sb.append("ROUTE\n  ").append(route).append('\n');
    sb.append("  rate: ").append(rateCmd).append('\n');
    sb.append("END\n");

    String all = sb.toString();
    String when = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(new java.util.Date());
    p(c).edit().putString(P_TEXT, all).putString(P_AT, when).putString(P_ROUTE, route)
      .putString(P_TOUCH, touch).putString(P_UINPUT, uinput).putString(P_RATE, rateCmd)
      .putString(P_RATE_CMD, String.valueOf(avg)).commit();
    return all;
  }
}
