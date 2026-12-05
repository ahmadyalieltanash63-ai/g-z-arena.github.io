package com.tb.factoryreset;

import android.content.Context;

/**
 * One adb connection for the whole app.
 *
 * Before this, every GAMING action opened its own connection and closed it again. When Wireless
 * debugging was off, or the phone had not advertised its port yet, each tap waited, failed, and
 * reported only "no adb session" while the real reason sat in the ACTIVATE screen's log. Here the
 * connection is opened once, reused by every action, rebuilt once when it drops, and the reason it
 * could not be opened is kept so the screen can say what to do about it.
 */
final class Adb {
  private static AdbManager cached;
  static volatile String lastError = "";
  static volatile boolean connecting = false;
  static volatile long lastAttempt = 0;
  /** Set while ACTIVATE or PAIR owns adb; the rest of the app must not open a connection then. */
  static volatile boolean suspended = false;

  private Adb() {}

  static boolean connected() {
    try { return cached != null && cached.isConnected(); } catch (Throwable e) { return false; }
  }

  /** Opens the connection if needed. Null means it could not be opened; lastError says why. */
  static synchronized AdbManager get(Context c) {
    if (suspended) { lastError = "activation is running"; return null; }
    if (connected()) return cached;
    // Opening a session sleeps and blocks on a socket (up to six seconds when Wireless debugging has
    // to be switched on first). On the UI thread that is an "app is not responding" dialog, so the
    // screens only ever read the state they already have and the opening happens off the UI thread.
    if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
      lastError = "the adb session is opened off the UI thread; what is shown is the last known state";
      return null;
    }
    connecting = true;
    lastAttempt = System.currentTimeMillis();
    lastError = "";
    int mark = Activator.logText().length();
    AdbManager m = null;
    try {
      m = Activator.openSession(c);
    } catch (Throwable e) {
      lastError = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
    }
    connecting = false;
    if (!Shell.ready(m)) {
      if (lastError.isEmpty()) lastError = reasonSince(mark);
      cached = null;
      return null;
    }
    cached = m;
    grantWrite(c, m);
    return m;
  }

  /** Runs one shell command, rebuilding the connection once if it dropped meanwhile. */
  static String run(Context c, String cmd) {
    AdbManager m = get(c);
    if (!Shell.ready(m)) return null;
    String r = Shell.run(m, cmd).trim();
    if (!connected()) {
      try { cached = null; m.disconnect(); } catch (Throwable ignored) { Trace.swallow("Adb:59", ignored); }
      m = get(c);
      if (!Shell.ready(m)) return null;
      r = Shell.run(m, cmd).trim();
    }
    return r;
  }

  /** True when an automatic attempt is worth making: nothing recent failed and nothing is running. */
  static boolean autoConnectDue() {
    if (connected() || connecting) return false;
    return System.currentTimeMillis() - lastAttempt > 60000L;
  }

  /** Hands an already-open session to the rest of the app (the CONNECT screen opens it itself). */
  static void adopt(AdbManager m) {
    if (m == null) return;
    cached = m;
    lastError = "";
    connecting = false;
    lastAttempt = System.currentTimeMillis();
  }

  static void suspend() { suspended = true; drop(); }
  static void resume() { suspended = false; }

  static void drop() {
    try { if (cached != null) cached.disconnect(); } catch (Throwable ignored) { Trace.swallow("Adb:77", ignored); }
    cached = null;
  }

  /** One line for the screen: connected, or the reason plus the fix. */
  static String statusLine(Context c) {
    if (connected()) return "adb: connected. The adb items below work.";
    if (connecting) return "adb: connecting ...";
    if (!Activator.isPaired(c)) return "adb: not paired yet. Settings > Activate on this phone > PAIR once, then come back here.";
    if (!Wireless.wifiConnected(c)) return "adb: no Wi-Fi. Connect to a Wi-Fi network; Wireless debugging needs one.";
    if (!Wireless.isOn(c) && !Wireless.canWrite(c))
      return "adb: Wireless debugging is off and the app cannot switch it on yet. Turn it on in Developer options, or run ACTIVATE once.";
    if (!lastError.isEmpty()) return "adb: not connected - " + lastError;
    return "adb: not connected yet. Tap Connect now.";
  }

  /** The app grants itself WRITE_SECURE_SETTINGS over its own adb session, once per connection. */
  private static void grantWrite(Context c, AdbManager m) {
    try {
      if (Wireless.canWrite(c)) return;
      String r = Shell.run(m, "pm grant " + c.getPackageName() + " android.permission.WRITE_SECURE_SETTINGS").trim();
      if (Wireless.canWrite(c)) Activator.log("The app granted itself WRITE_SECURE_SETTINGS over adb: display and animation settings now change without asking.");
      else if (!r.isEmpty()) Activator.log("Granting WRITE_SECURE_SETTINGS said: " + r);
    } catch (Throwable e) {
      Activator.log("Granting WRITE_SECURE_SETTINGS failed: " + e.getClass().getSimpleName());
    }
  }

  /** The last line the activator wrote since the connection attempt started. */
  private static String reasonSince(int mark) {
    try {
      String all = Activator.logText();
      if (all.length() <= mark) return "no connection";
      String tail = all.substring(mark).trim();
      if (tail.isEmpty()) return "no connection";
      String[] lines = tail.split("\n");
      return lines[lines.length - 1].trim();
    } catch (Throwable e) { return "no connection"; }
  }
}
