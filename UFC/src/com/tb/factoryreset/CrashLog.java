package com.tb.factoryreset;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Saves the last uncaught exception on the phone so the owner can copy it and send it. */
final class CrashLog {
  private static final String FILE = "last_crash.txt";

  static File file(Context c) { return new File(c.getFilesDir(), FILE); }

  private static volatile boolean installed = false;

  /**
   * The one top-level handler, installed in Application.onCreate so every process start has it. It writes the trace
   * and the last steps to the crash file and the log, tries to put the report on the clipboard, and puts the
   * overlay and background services back through an alarm. A crash on the main thread then ends the process as
   * Android would; a crash on one of this app's own worker threads is reported and the app carries on.
   */
  static void install(final Context c) {
    if (installed) return;
    installed = true;
    final Context app = c.getApplicationContext() == null ? c : c.getApplicationContext();
    final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
    Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
      try { Trace.step("UNCAUGHT on " + (t == null ? "?" : t.getName()) + ": " + e); } catch (Throwable ignored) { /* the crash handler itself must never throw */ }
      try { write(app, t, e); } catch (Throwable ignored) { /* the crash handler itself must never throw */ }
      try { Activator.log("[CRASH] " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage()) + " on " + (t == null ? "?" : t.getName()) + ". Report saved; see Settings > last crash."); } catch (Throwable ignored) { /* the crash handler itself must never throw */ }
      try {
        String rep = read(app);
        if (rep != null) {
          android.content.ClipboardManager cm = (android.content.ClipboardManager) app.getSystemService(Context.CLIPBOARD_SERVICE);
          if (cm != null) cm.setPrimaryClip(android.content.ClipData.newPlainText("crash report", rep));
        }
      } catch (Throwable ignored) { /* the crash handler itself must never throw */ }
      boolean main = t != null && t == android.os.Looper.getMainLooper().getThread();
      if (main || t == null || !ours(t)) {
        try { Background.scheduleRevival(app, 3000, "after a crash"); } catch (Throwable ignored) { /* the crash handler itself must never throw */ }
        if (previous != null) previous.uncaughtException(t, e);
      }
    });
  }

  /** The app names its own worker threads; anything else (system or library threads) keeps Android's default. */
  private static boolean ours(Thread t) {
    String n = t.getName() == null ? "" : t.getName();
    return n.startsWith("keep-") || n.startsWith("fps-") || n.startsWith("bridge") || n.startsWith("bg-") || n.startsWith("drawer-")
      || n.startsWith("setup") || n.startsWith("mouse-") || n.startsWith("tap") || n.startsWith("swipe") || n.startsWith("drag") || n.startsWith("ev-");
  }

  static void write(Context c, Thread t, Throwable e) {
    StringBuilder sb = new StringBuilder();
    sb.append("When: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date())).append('\n');
    sb.append("Version: ").append(version(c)).append('\n');
    sb.append("Android: ").append(android.os.Build.VERSION.RELEASE).append(" (API ").append(android.os.Build.VERSION.SDK_INT).append(")\n");
    sb.append("Device: ").append(android.os.Build.MANUFACTURER).append(' ').append(android.os.Build.MODEL).append('\n');
    sb.append("Thread: ").append(t == null ? "?" : t.getName()).append('\n');
    sb.append("Section: ").append(MainActivity.LAST_SECTION).append('\n');
    sb.append("Device owner: ").append(ownerFlag(c)).append('\n');
    sb.append("Last steps:\n").append(Trace.dump()).append('\n');
    try { String l = Activator.logText(); int k = Math.max(0, l.length() - 3000); sb.append("End of the app log:\n").append(l.substring(k)).append('\n'); } catch (Throwable ignored) { /* the crash handler itself must never throw */ }
    sb.append('\n');
    StringWriter sw = new StringWriter();
    e.printStackTrace(new PrintWriter(sw));
    sb.append(sw.toString());
    FileOutputStream out = null;
    try {
      out = new FileOutputStream(file(c));
      out.write(sb.toString().getBytes("UTF-8"));
    } catch (Throwable ignored) { Trace.swallow("CrashLog:44", ignored); } finally {
      if (out != null) try { out.close(); } catch (Throwable ignored) { Trace.swallow("CrashLog:46", ignored); }
    }
  }

  static String read(Context c) {
    try {
      File f = file(c);
      if (!f.exists()) return null;
      java.io.FileInputStream in = new java.io.FileInputStream(f);
      java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
      in.close();
      String s = new String(bo.toByteArray(), "UTF-8").trim();
      return s.isEmpty() ? null : s;
    } catch (Throwable e) { return null; }
  }

  static void clear(Context c) { try { file(c).delete(); } catch (Throwable e) { Trace.swallow("CrashLog:65", e); } }

  private static String version(Context c) {
    try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; } catch (Throwable e) { return "?"; }
  }

  private static String ownerFlag(Context c) {
    try {
      android.app.admin.DevicePolicyManager d = (android.app.admin.DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
      return String.valueOf(d != null && d.isDeviceOwnerApp(c.getPackageName()));
    } catch (Throwable e) { return "?"; }
  }
}
