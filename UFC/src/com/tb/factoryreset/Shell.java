package com.tb.factoryreset;

import android.content.Context;
import android.content.Intent;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * One place where a shell command can come from.
 *
 * Two sources, in this order: the app's own adb session (wireless debugging), and Shizuku when that
 * session is not there. Shizuku-Next keeps Shizuku's package name and API, so it answers the same
 * calls. Both sources run as the same shell user, so a command that works over adb works over
 * Shizuku and nothing more: no extra power is gained, only a second road to the same place.
 *
 * Every command that used to need adb goes through here, so a screen that says "no adb connection"
 * only says it when neither road is open.
 */
final class Shell {
  /** The Shizuku manager package. Shizuku-Next uses the same one on purpose. */
  static final String SHIZUKU_PKG = "moe.shizuku.manager";

  private static Context APP;

  private Shell() {}

  static void init(Context c) {
    try { if (c != null && APP == null) APP = c.getApplicationContext(); } catch (Throwable ignored) { Trace.swallow("Shell:30", ignored); }
  }

  static Context app() { return APP; }

  /** True when a command has somewhere to go: adb, or Shizuku. */
  static boolean ready(AdbManager m) { return m != null || shizukuReady(); }

  static String run(AdbManager m, String cmd) { return run(m, cmd, 20000); }

  static String run(AdbManager m, String cmd, long timeoutMs) {
    if (m != null) return Activator.sh(m, cmd, timeoutMs);
    return shizuku(cmd, timeoutMs);
  }

  // ---- Shizuku ----

  static boolean shizukuInstalled() {
    Context c = APP;
    if (c == null) return false;
    try { c.getPackageManager().getPackageInfo(SHIZUKU_PKG, 0); return true; } catch (Throwable e) { return false; }
  }

  /** The service is up: the Shizuku app has been started and its server is answering. */
  static boolean shizukuRunning() {
    try { return rikka.shizuku.Shizuku.pingBinder(); } catch (Throwable e) { return false; }
  }

  /** This app has been allowed in Shizuku's own prompt. */
  static boolean shizukuAllowed() {
    try { return rikka.shizuku.Shizuku.checkSelfPermission() == 0; } catch (Throwable e) { return false; }
  }

  static boolean shizukuReady() { return shizukuRunning() && shizukuAllowed(); }

  /** The uid the Shizuku server runs as: 2000 is the shell user, 0 is root. */
  static int shizukuUid() {
    try { return rikka.shizuku.Shizuku.getUid(); } catch (Throwable e) { return -1; }
  }

  static int shizukuVersion() {
    try { return rikka.shizuku.Shizuku.getVersion(); } catch (Throwable e) { return -1; }
  }

  /** Runs one command through Shizuku and returns its output, stdout and stderr together. */
  static String shizuku(String cmd, long timeoutMs) {
    if (!shizukuReady()) return "";
    Process p = null;
    try {
      p = rikka.shizuku.Shizuku.newProcess(new String[]{"sh", "-c", cmd}, null, null);
      final Process proc = p;
      final ByteArrayOutputStream err = new ByteArrayOutputStream();
      Thread t = new Thread(() -> {
        try (InputStream in = proc.getErrorStream()) { copy(in, err); } catch (Throwable ignored) { Trace.swallow("Shell:83", ignored); }
      }, "shizuku-err");
      t.setDaemon(true);
      t.start();
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      try (InputStream in = p.getInputStream()) { copy(in, out); }
      boolean done = p.waitFor(timeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS);
      if (!done) { try { p.destroy(); } catch (Throwable ignored) { Trace.swallow("Shell:90", ignored); } }
      t.join(500);
      String text = out.toString("UTF-8");
      String e = err.toString("UTF-8");
      if (text.isEmpty()) text = e;
      else if (!e.isEmpty()) text = text + "\n" + e;
      return text;
    } catch (Throwable e) {
      Activator.log("Shizuku command gave nothing: " + cmd + " (" + e.getClass().getSimpleName() + ")");
      return "";
    } finally {
      try { if (p != null) p.destroy(); } catch (Throwable ignored) { Trace.swallow("Shell:101", ignored); }
    }
  }

  private static void copy(InputStream in, OutputStream out) throws Exception {
    byte[] buf = new byte[16384];
    int n;
    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
  }

  /** Asks Shizuku for this app's permission. Shizuku shows its own prompt; the answer comes later. */
  static String askPermission() {
    try {
      if (!shizukuRunning()) return "Shizuku is not running, so there is nothing to ask yet.";
      rikka.shizuku.Shizuku.requestPermission(0);
      return "Asked Shizuku. Answer its prompt on the screen.";
    } catch (Throwable e) {
      return "Shizuku could not be asked: " + e.getClass().getSimpleName()
        + (e.getMessage() == null ? "" : " - " + e.getMessage());
    }
  }

  /** Opens the Shizuku app so its server can be started. */
  static String openManager(Context c) {
    try {
      Intent i = c.getPackageManager().getLaunchIntentForPackage(SHIZUKU_PKG);
      if (i == null) return "Shizuku is not installed on this tablet.";
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      c.startActivity(i);
      return "Opened Shizuku.";
    } catch (Throwable e) {
      return "Shizuku could not be opened: " + e.getClass().getSimpleName();
    }
  }

  /** What the SHELL card shows, one line each, all of it read from the phone right now. */
  static String status() {
    StringBuilder sb = new StringBuilder();
    sb.append("adb session: ").append(Adb.connected() ? "connected" : "not connected");
    if (!Adb.connected() && Adb.lastError != null && !Adb.lastError.isEmpty()) sb.append(" (").append(Adb.lastError).append(')');
    sb.append('\n');
    sb.append("Shizuku installed: ").append(shizukuInstalled() ? "yes" : "no");
    sb.append('\n');
    sb.append("Shizuku running: ").append(shizukuRunning() ? "yes (API " + shizukuVersion() + ")" : "no");
    sb.append('\n');
    sb.append("Shizuku allowed for this app: ").append(shizukuAllowed() ? "yes" : "no");
    if (shizukuReady()) sb.append("\nShizuku runs as uid: ").append(shizukuUid())
      .append(shizukuUid() == 2000 ? " (the shell user, same as adb)" : shizukuUid() == 0 ? " (root)" : "");
    sb.append('\n');
    sb.append("Commands go through: ").append(Adb.connected() ? "the adb session" : shizukuReady() ? "Shizuku" : "nowhere yet");
    return sb.toString();
  }
}
