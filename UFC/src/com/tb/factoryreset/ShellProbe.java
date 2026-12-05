package com.tb.factoryreset;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Runs as the shell user inside app_process and answers the hardware questions the app cannot:
 * which /dev/input node is the real touchscreen, whether it can be written to, whether /dev/uinput can
 * be opened for writing, and what really happens when the helper tries InputManager.injectInputEvent.
 *
 * It writes nothing to any device: a device is opened and closed, never sent an event. It prints one
 * line per fact and exits.
 */
public class ShellProbe {

  static String read(String path) {
    try {
      RandomAccessFile f = new RandomAccessFile(path, "r");
      byte[] b = new byte[(int) Math.min(200, f.length())];
      int n = f.read(b);
      f.close();
      return new String(b, 0, Math.max(0, n)).trim();
    } catch (Throwable e) { return "unreadable(" + e.getClass().getSimpleName() + ")"; }
  }

  /** The kernel's name for a device, read from /sys/class/input/eventN/device/name. */
  static String devName(String node) {
    String n = read("/sys/class/input/" + node + "/device/name");
    return n.isEmpty() ? "?" : n;
  }

  /** Which ABS codes the device advertises, straight from the EVIOCGBIT bitmap in sysfs. */
  static String caps(String node) {
    StringBuilder sb = new StringBuilder();
    try {
      File f = new File("/sys/class/input/" + node + "/device/capabilities/abs");
      if (!f.exists()) return "no abs caps";
      java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader(f));
      String line = r.readLine();
      r.close();
      if (line == null) return "no abs caps";
      // The bitmap is printed as space separated 64-bit words, highest word first.
      String[] words = line.trim().split("\\s+");
      long[] bits = new long[words.length];
      for (int i = 0; i < words.length; i++) bits[i] = Long.parseUnsignedLong(words[i], 16);
      int total = bits.length * 64;
      for (int code = 0; code < total; code++) {
        int word = bits.length - 1 - (code / 64);
        if (word < 0) continue;
        if (((bits[word] >>> (code % 64)) & 1L) != 0) sb.append(code).append(' ');
      }
    } catch (Throwable e) { return "caps unreadable(" + e.getClass().getSimpleName() + ")"; }
    return sb.toString().trim();
  }

  static boolean hasAbs(String caps, int code) {
    if (caps == null || caps.isEmpty() || caps.startsWith("no abs") || caps.startsWith("caps unreadable")) return false;
    for (String s : caps.split(" ")) {
      try { if (Integer.parseInt(s) == code) return true; } catch (Throwable ignored) { Trace.swallow("ShellProbe.abs", ignored); }
    }
    return false;
  }

  public static void main(String[] args) {
    StringBuilder sb = new StringBuilder();
    sb.append("SHELL PROBE\n");
    try { sb.append("uid: ").append(android.os.Process.myUid()).append('\n'); } catch (Throwable e) { Trace.swallow("ShellProbe.uid", e); }
    sb.append("selinux: ").append(read("/proc/self/attr/current")).append('\n');

    // ---- 1. which node is the real touchscreen, by capability and not by number
    sb.append("TOUCHSCREEN SCAN\n");
    File dir = new File("/dev/input");
    File[] files = dir.listFiles();
    String touch = "";
    if (files == null) {
      sb.append("  /dev/input cannot be listed at all\n");
    } else {
      for (File f : files) {
        String nm = f.getName();
        if (!nm.startsWith("event")) continue;
        String caps = caps(nm);
        boolean multi = hasAbs(caps, 0x35) && hasAbs(caps, 0x36);   // ABS_MT_POSITION_X, ABS_MT_POSITION_Y
        boolean single = hasAbs(caps, 0x00) && hasAbs(caps, 0x01);   // ABS_X, ABS_Y
        String open;
        try { new FileInputStream(f).close(); open = "read-ok"; }
        catch (Throwable e) { open = "read-failed(" + e.getClass().getSimpleName() + ")"; }
        String write;
        try { new FileOutputStream(f).close(); write = "write-ok"; }
        catch (Throwable e) { write = "write-failed(" + e.getClass().getSimpleName() + ")"; }
        sb.append("  ").append(nm).append(" \"").append(devName(nm)).append("\": ").append(open)
          .append(", ").append(write)
          .append(", multitouch=").append(multi).append(", single-touch=").append(single).append('\n');
        if (multi && touch.isEmpty()) touch = nm;
      }
    }
    sb.append("touchscreen: ").append(touch.isEmpty() ? "none advertises ABS_MT_POSITION_X and _Y" : "/dev/input/" + touch).append('\n');

    // ---- 2. /dev/uinput: the route that needs no per-event process
    sb.append("UINPUT\n");
    File uin = new File("/dev/uinput");
    sb.append("  exists=").append(uin.exists());
    if (uin.exists()) {
      try { new FileOutputStream(uin).close(); sb.append(", write-ok (opened and closed, nothing created)"); }
      catch (Throwable e) { sb.append(", write-failed(").append(e.getClass().getSimpleName())
        .append(e.getMessage() == null ? "" : ": " + e.getMessage()).append(')'); }
    }
    sb.append('\n');

    // ---- 3. every injection route, built and tried in order, each with its own words
    sb.append("INJECTION\n");
    Routes.build();
    for (int i = 0; i < Routes.list.size(); i++) {
      Routes.R r = Routes.list.get(i);
      sb.append("  ").append(i + 1).append(". ").append(r.name).append(": ").append(r.state()).append('\n');
    }
    sb.append("  permission-denied=").append(Routes.permissionDenied)
      .append(Routes.permissionWhy.isEmpty() ? "" : " (" + Routes.permissionWhy + ")").append('\n');
    long now = android.os.SystemClock.uptimeMillis();
    android.view.MotionEvent ev = android.view.MotionEvent.obtain(now, now,
      android.view.MotionEvent.ACTION_DOWN, 5f, 5f, 0);
    for (int i = 0; i < Routes.list.size(); i++) {
      Routes.R r = Routes.list.get(i);
      if (!r.ok) continue;
      for (int mode : new int[]{2, 0}) {
        try {
          Object res = r.method.invoke(r.target, ev, mode);
          sb.append("  tried ").append(i + 1).append(" mode ").append(mode)
            .append(": returned ").append(String.valueOf(res)).append('\n');
        } catch (java.lang.reflect.InvocationTargetException ite) {
          Throwable cause = ite.getCause() == null ? ite : ite.getCause();
          sb.append("  tried ").append(i + 1).append(" mode ").append(mode).append(": threw ")
            .append(cause.getClass().getName()).append(" - ").append(cause.getMessage()).append('\n');
          Throwable deep = cause.getCause();
          if (deep != null) sb.append("    and under it: ").append(deep.getClass().getName())
            .append(" - ").append(deep.getMessage()).append('\n');
        } catch (Throwable t) {
          sb.append("  tried ").append(i + 1).append(" mode ").append(mode).append(": failed ")
            .append(t.getClass().getName()).append(" - ").append(t.getMessage()).append('\n');
        }
      }
    }
    ev.recycle();
    sb.append("END\n");
    System.out.println(sb);
    System.out.flush();
  }
}
