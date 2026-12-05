package com.tb.factoryreset;

import android.content.Context;

/**
 * Shizuku, read live and said in three separate lines: installed, running, and whether this app is
 * allowed. The route the app will actually use for touches is named too, because a silently missing
 * grant is the way injection fails without a word.
 */
final class ShizukuState {

  private ShizukuState() {}

  static boolean installed(Context c) { return Shell.shizukuInstalled(); }
  static boolean running() { return Shell.shizukuRunning(); }
  static boolean granted() { return Shell.shizukuAllowed(); }
  static boolean ready() { return Shell.shizukuReady(); }
  static int uid() { return Shell.shizukuUid(); }
  static int version() { return Shell.shizukuVersion(); }

  /** The one short line he has to act on, or an empty string when there is nothing to do. */
  static String action(Context c) {
    if (!installed(c)) return "Shizuku is not installed. Install " + Shell.SHIZUKU_PKG
      + " and start it once; without it touches use the slower adb command.";
    if (!running()) return "Shizuku is installed but not running. Open Shizuku and start it (it needs wireless debugging), then come back.";
    if (!granted()) return "Shizuku is running. Allow this app in Shizuku's app list once; the grant stays.";
    return "";
  }

  /** Three lines plus the route in use, for PROBLEMS and INFO. */
  static String report(Context c) {
    StringBuilder sb = new StringBuilder();
    sb.append("Shizuku installed: ").append(installed(c) ? "yes (" + Shell.SHIZUKU_PKG + ")" : "no").append('\n');
    sb.append("Shizuku running: ").append(running() ? "yes" : "no").append('\n');
    sb.append("This app allowed in Shizuku: ").append(granted() ? "yes" : "no").append('\n');
    if (running()) sb.append("Shizuku uid: ").append(uid()).append(" (2000 is the shell user), version ").append(version()).append('\n');
    sb.append("Route for touches now: ").append(Injector.name(c)).append('\n');
    String a = action(c);
    if (!a.isEmpty()) sb.append("What to do: ").append(a).append('\n');
    return sb.toString();
  }

  /** The whole setup in one call: ask for the grant, or open Shizuku so it can be started. */
  static String fix(Context c) {
    if (!installed(c)) return "Shizuku is not installed. Its package is " + Shell.SHIZUKU_PKG + ".";
    if (!running()) return Shell.openManager(c) + " Start it there, then press this again.";
    if (!granted()) return Shell.askPermission();
    return "Shizuku is ready and this app is allowed.";
  }
}
