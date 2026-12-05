package com.tb.factoryreset;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.PowerManager;

/**
 * Keeps the overlay, the bridge and the games he maps alive in the background, and says what the
 * phone actually answered for each step. Every setting is read back after it is written.
 *
 * What it does: allows the app and the games in MY GAMES to run in the background (battery
 * allow-list, background appop, "active" standby bucket), turns off the system's phantom-process
 * killer for the helper the bridge runs, and brings the overlay and the background service back
 * after a swipe from recents, a kill or a restart.
 * What it cannot do: stop Android from closing an app when memory is truly full, and it cannot set
 * Samsung's own "sleeping apps" list: that list has no API. Those are said plainly in the report.
 */
final class Background {
  private Background() {}

  static SharedPreferences p(Context c) { return c.getSharedPreferences("background", 0); }

  /** The overlay is wanted until he stops it himself. */
  static boolean overlayWanted(Context c) { return p(c).getBoolean("overlay", false); }
  static void setOverlayWanted(Context c, boolean v) { p(c).edit().putBoolean("overlay", v).commit(); }

  /** One alarm that brings the services back. Used after a swipe from recents and from onDestroy while still wanted. */
  static void scheduleRevival(Context c, long delayMs, String why) {
    try {
      AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
      Intent i = new Intent(c, RevivalReceiver.class).setAction(RevivalReceiver.ACTION).putExtra("why", why);
      PendingIntent pi = PendingIntent.getBroadcast(c, 31, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
      am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + delayMs, pi);
      Activator.log("Background: revival alarm set in " + (delayMs / 1000) + " s (" + why + ")");
    } catch (Throwable e) { Activator.log("Background: revival alarm failed: " + e.getClass().getSimpleName()); }
  }

  /** Starts what should be running and is not. Safe to call any time. */
  static String revive(Context c) {
    StringBuilder sb = new StringBuilder();
    try {
      if (KeepAliveService.on(c) && !KeepAliveService.RUNNING) {
        Intent k = new Intent(c, KeepAliveService.class);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(k); else c.startService(k);
        sb.append("background service restarted; ");
      }
    } catch (Throwable e) { sb.append("restart refused: ").append(e.getClass().getName()).append(e.getMessage() == null ? "" : " - " + e.getMessage()); }
    return sb.toString();
  }

  private static String run(AdbManager m, String cmd) {
    try { String r = Shell.run(m, cmd); return r == null ? "" : r.trim(); }
    catch (Throwable e) { return "FAILED " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage()); }
  }

  private static String one(String s) {
    if (s == null || s.isEmpty()) return "(no output)";
    String t = s.replace('\n', ' ').trim();
    return t.length() > 160 ? t.substring(0, 157) + "..." : t;
  }

  /** Allow one package to keep running; returns a block of lines, each with its readback. */
  static String allow(AdbManager m, Context c, String pkg, boolean self) {
    StringBuilder sb = new StringBuilder();
    sb.append(pkg).append(":\n");
    String a = run(m, "dumpsys deviceidle whitelist +" + pkg);
    String wl = run(m, "dumpsys deviceidle whitelist");
    boolean inList = false;
    for (String line : wl.split("\n")) if (line.contains(pkg)) { inList = true; break; }
    sb.append("  battery allow-list: ").append(inList ? "ON, read back from the list" : "NOT in the list after the change").append(" (answer: ").append(one(a)).append(")\n");
    if (self) {
      boolean ign = KeepAliveService.batteryFree(c);
      sb.append("  Android's own check isIgnoringBatteryOptimizations: ").append(ign ? "true" : "false").append('\n');
    }
    String b1 = run(m, "cmd appops set " + pkg + " RUN_ANY_IN_BACKGROUND allow");
    run(m, "cmd appops set " + pkg + " RUN_IN_BACKGROUND allow");
    String b2 = run(m, "cmd appops get " + pkg + " RUN_ANY_IN_BACKGROUND");
    sb.append("  run in background: ").append(one(b2)).append(b1.isEmpty() ? "" : " (set said: " + one(b1) + ")").append('\n');
    String s1 = run(m, "am set-standby-bucket " + pkg + " active");
    String s2 = run(m, "am get-standby-bucket " + pkg);
    sb.append("  standby bucket: ").append(one(s2)).append(" (10 = active)").append(s1.isEmpty() ? "" : " (set said: " + one(s1) + ")").append('\n');
    return sb.toString();
  }

  /** The whole job. Runs on a worker thread; it talks to the shell. */
  static String harden(Context c) {
    AdbManager m = Adb.get(c);
    if (!Shell.ready(m)) return "No adb connection, so nothing could be changed: " + Adb.lastError;
    StringBuilder sb = new StringBuilder("--- Background: what the phone answered ---\n");
    sb.append(allow(m, c, c.getPackageName(), true));
    java.util.List<String> games = GameBoost.myGames(c);
    String chosen = GameBoost.game(c);
    if (chosen != null && !chosen.isEmpty() && !games.contains(chosen)) { games = new java.util.ArrayList<>(games); games.add(chosen); }
    int ok = 0;
    for (String g : games) {
      if (g == null || g.isEmpty() || g.equals(c.getPackageName())) continue;
      sb.append(allow(m, c, g, false));
      ok++;
    }
    if (ok == 0) sb.append("No games added in GAMING yet, so only this app was changed.\n");
    String d1 = run(m, "device_config put activity_manager max_phantom_processes 2147483647");
    String d2 = run(m, "device_config get activity_manager max_phantom_processes");
    String e1 = run(m, "settings put global settings_enable_monitor_phantom_procs false");
    String e2 = run(m, "settings get global settings_enable_monitor_phantom_procs");
    sb.append("phantom-process limit (keeps the bridge helper from being killed): ").append(one(d2)).append(d1.isEmpty() ? "" : " (set said: " + one(d1) + ")").append('\n');
    sb.append("phantom-process monitor: ").append(one(e2)).append(" (false = off)").append(e1.isEmpty() ? "" : " (set said: " + one(e1) + ")").append('\n');
    sb.append("Overlay wanted: ").append(overlayWanted(c) ? "yes" : "no").append("; background service: ").append(KeepAliveService.RUNNING ? "running" : "not running").append('\n');
    sb.append("Not possible from an app: Samsung's own \"sleeping apps\" list and Android's low-memory killer. If a game still closes with the screen off, add it to Never sleeping apps in Battery settings by hand.\n");
    sb.append("--- end ---");
    Activator.log(sb.toString());
    return sb.toString();
  }
}
