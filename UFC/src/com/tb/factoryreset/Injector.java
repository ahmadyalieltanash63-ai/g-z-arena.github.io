package com.tb.factoryreset;

import android.content.Context;

/**
 * Which way a touch gets onto the screen right now, in one honest line, and the two ways to do it.
 *
 * 1. The bridge helper, when it is connected: it injects with InputManager and also reads the keyboard.
 * 2. The platform's own input command over the adb connection, which needs no helper process at all:
 *    one call per touch, and a swipe is one call that moves continuously for the time it is given.
 */
final class Injector {

  static final int NONE = 0, BRIDGE = 1, INPUT_CMD = 2, SHIZUKU = 3;

  private Injector() {}

  static int path(Context c) {
    if (MappingBridge.running()) return BRIDGE;
    if (ShizukuState.ready()) return SHIZUKU;
    if (Adb.connected()) return INPUT_CMD;   // a cheap flag: this path never opens a session
    return NONE;
  }

  static boolean any(Context c) { return path(c) != NONE; }

  static String name(Context c) {
    switch (path(c)) {
      case BRIDGE: return "the bridge helper";
      case SHIZUKU: return "Shizuku (shell user), input command";
      case INPUT_CMD: return "the phone's input command over adb";
      default: return "nothing yet";
    }
  }

  static String line(Context c) {
    switch (path(c)) {
      case BRIDGE:
        return "Touches go through the bridge helper (adb). It also reads the keyboard and the mouse.";
      case SHIZUKU:
        return "Touches go through Shizuku, which runs them as the shell user: no adb session and no helper needed. Each touch is one command, so it is slower than the helper.";
      case INPUT_CMD:
        return "Touches go through the phone's own input command over adb: no helper needed. Each touch is one command, so it is slower than the helper.";
      default:
        return "No way to touch the screen yet: no adb connection and no helper. Run REPAIR THE BRIDGE.";
    }
  }

  /** One touch at a point, through whichever way is live. */
  static boolean tap(Context c, int x, int y) {
    if (MappingBridge.running()) return false;   // the helper does its own; nothing to send from here
    AdbManager m = Adb.get(c);
    if (!Shell.ready(m)) return false;
    try {
      String r = Shell.run(m, "input tap " + x + " " + y + " 2>&1; echo rc=$?", 12000);
      return r.contains("rc=0");
    } catch (Throwable e) { Trace.swallow("Injector.tap", e); return false; }
  }

  /** One stroke: a swipe call moves continuously for the time given, which is what a pull needs. */
  static boolean stroke(Context c, int x1, int y1, int x2, int y2, int ms) {
    AdbManager m = Adb.get(c);
    if (!Shell.ready(m)) return false;
    try {
      String r = Shell.run(m, "input swipe " + x1 + " " + y1 + " " + x2 + " " + y2 + " " + Math.max(20, ms)
        + " 2>&1; echo rc=$?", 15000);
      return r.contains("rc=0");
    } catch (Throwable e) { Trace.swallow("Injector.stroke", e); return false; }
  }
}
