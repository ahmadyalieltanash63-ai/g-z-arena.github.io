package com.tb.factoryreset;

import android.content.Context;
import java.util.Locale;

/** Processor load read from the shell's own /proc/stat (an app cannot read it), plus this app's share. Nothing is invented: an unreadable number says why. */
final class Cpu {
  private Cpu() {}

  private static long[][] stat(AdbManager m) throws Exception {
    String s = Shell.run(m, "cat /proc/stat");
    if (s == null || s.trim().isEmpty()) throw new RuntimeException("/proc/stat returned nothing");
    java.util.ArrayList<long[]> rows = new java.util.ArrayList<>();
    for (String line : s.split("\n")) {
      if (!line.startsWith("cpu")) continue;
      String[] f = line.trim().split("\\s+");
      if (f.length < 8) continue;
      long[] v = new long[f.length - 1];
      for (int i = 1; i < f.length; i++) v[i - 1] = Long.parseLong(f[i]);
      rows.add(v);
    }
    if (rows.isEmpty()) throw new RuntimeException("no cpu lines in /proc/stat");
    return rows.toArray(new long[0][]);
  }

  private static long total(long[] v) { long t = 0; for (int i = 0; i < Math.min(8, v.length); i++) t += v[i]; return t; }
  private static long idle(long[] v) { return v[3] + v[4]; }

  /** A 1.2 s sample. Returns lines; the first is the overall load, or the reason there is none. */
  static String sample(Context c, AdbManager m) {
    StringBuilder b = new StringBuilder();
    if (!Shell.ready(m)) return "CPU load: not readable, no shell connection (" + (Adb.lastError == null ? "no adb and no Shizuku" : Adb.lastError) + ")";
    try {
      long[][] a = stat(m);
      long cpu0 = android.os.Process.getElapsedCpuTime(), t0 = android.os.SystemClock.elapsedRealtime();
      Thread.sleep(1200);
      long[][] z = stat(m);
      long cpu1 = android.os.Process.getElapsedCpuTime(), t1 = android.os.SystemClock.elapsedRealtime();
      int n = Math.min(a.length, z.length);
      long dt = total(z[0]) - total(a[0]), di = idle(z[0]) - idle(a[0]);
      if (dt <= 0) return "CPU load: not readable, /proc/stat did not move between two reads";
      double all = 100.0 * (dt - di) / dt;
      b.append(String.format(Locale.US, "CPU load now: %.0f%% over %d cores\n", all, n - 1));
      b.append("Per core: ");
      for (int i = 1; i < n; i++) {
        long d = total(z[i]) - total(a[i]), id = idle(z[i]) - idle(a[i]);
        b.append(i - 1).append("=").append(d <= 0 ? "?" : String.format(Locale.US, "%.0f%%", 100.0 * (d - id) / d));
        if (i < n - 1) b.append("  ");
      }
      b.append('\n');
      double own = 100.0 * (cpu1 - cpu0) / Math.max(1, (t1 - t0)) / Math.max(1, n - 1);
      b.append(String.format(Locale.US, "This app's own share: %.1f%% of the whole processor\n", own));
      try {
        String f = Shell.run(m, "cat /sys/devices/system/cpu/cpu*/cpufreq/scaling_cur_freq");
        if (f != null && !f.trim().isEmpty()) {
          b.append("Clock (MHz) per core: ");
          String[] fs = f.trim().split("\n");
          for (int i = 0; i < fs.length; i++) { try { b.append(Long.parseLong(fs[i].trim()) / 1000).append(i < fs.length - 1 ? " " : ""); } catch (Throwable e) { b.append("? "); } }
          b.append('\n');
        } else b.append("Clock: not readable (the kernel gave nothing)\n");
      } catch (Throwable e) { b.append("Clock: not readable (").append(e.getClass().getSimpleName()).append(")\n"); }
      try {
        String top = Shell.run(m, "top -b -n 1 -m 6 -o PID,%CPU,ARGS -s 2");
        if (top != null && !top.trim().isEmpty()) {
          b.append("Busiest right now:\n");
          int k = 0; boolean started = false;
          for (String line : top.split("\n")) {
            String t = line.trim();
            if (t.startsWith("PID")) { started = true; continue; }
            if (started && !t.isEmpty() && k++ < 5) b.append("  ").append(t.length() > 70 ? t.substring(0, 70) : t).append('\n');
          }
          if (k == 0) b.append("  (top printed no process rows)\n");
        } else b.append("Busiest processes: top printed nothing\n");
      } catch (Throwable e) { b.append("Busiest processes: not readable (").append(e.getClass().getSimpleName()).append(")\n"); }
    } catch (Throwable e) {
      return "CPU load: not readable: " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage());
    }
    return b.toString().trim();
  }

  private static long freeMb(Context c) {
    try {
      android.app.ActivityManager am = (android.app.ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
      android.app.ActivityManager.MemoryInfo mi = new android.app.ActivityManager.MemoryInfo();
      am.getMemoryInfo(mi);
      return mi.availMem / (1024L * 1024L);
    } catch (Throwable e) { return -1; }
  }

  /** Before, the real actions, after. What Android did not free stays unfreed and is said so. */
  static String optimize(Context c, AdbManager m) {
    StringBuilder b = new StringBuilder();
    if (!Shell.ready(m)) return "Optimize: no shell connection, nothing was done (" + (Adb.lastError == null ? "no adb and no Shizuku" : Adb.lastError) + ")";
    long r0 = freeMb(c);
    String before = sample(c, m);
    b.append("BEFORE\n").append(before).append("\nFree RAM: ").append(r0 < 0 ? "unreadable" : r0 + " MB").append("\n\n");
    String k, t;
    try { k = Shell.run(m, GameBoost.closeBackgroundCmd()); } catch (Throwable e) { k = "FAILED " + e.getClass().getName() + " - " + e.getMessage(); }
    try { t = Shell.run(m, GameBoost.clearCacheCmd()); } catch (Throwable e) { t = "FAILED " + e.getClass().getName() + " - " + e.getMessage(); }
    b.append("Closed background apps (am kill-all): ").append(k == null || k.trim().isEmpty() ? "done, no message" : k.trim()).append('\n');
    b.append("Trimmed caches (pm trim-caches): ").append(t == null || t.trim().isEmpty() ? "done, no message" : t.trim()).append('\n');
    try { Thread.sleep(1500); } catch (InterruptedException ignored) { Trace.swallow("Cpu.optimize", ignored); }
    long r1 = freeMb(c);
    String after = sample(c, m);
    b.append("\nAFTER\n").append(after).append("\nFree RAM: ").append(r1 < 0 ? "unreadable" : r1 + " MB").append('\n');
    if (r0 >= 0 && r1 >= 0) b.append("\nFreed: ").append(r1 - r0).append(" MB of RAM").append(r1 - r0 <= 0 ? " (Android had nothing more it could safely close)" : "").append('\n');
    b.append("CPU load is a moment-to-moment reading, so the two figures differ by what was running at each instant, not only by this action.");
    return b.toString();
  }
}
