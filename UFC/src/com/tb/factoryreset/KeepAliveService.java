package com.tb.factoryreset;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

/**
 * Keeps the app working after he leaves it: one quiet notification, and a check every half minute
 * that puts back what he asked for and what the system dropped.
 *
 * What it keeps: the keyboard and mouse bridge (if he started it) and the game plugins (if he
 * switched any on). What it does not do: it never starts a game, never injects anything by itself,
 * and never changes a setting on its own.
 */
public class KeepAliveService extends Service {
  static final String CHANNEL = "keep_alive";
  static final int NOTIF = 4103;
  static final String ACTION_START = "com.tb.factoryreset.KEEP_START";
  static final String ACTION_STOP = "com.tb.factoryreset.KEEP_STOP";
  static volatile boolean RUNNING = false;
  private Thread worker;

  static SharedPreferences p(Context c) { return c.getSharedPreferences("keep", 0); }
  static boolean on(Context c) { return p(c).getBoolean("on", true); }
  static void setOn(Context c, boolean v) { p(c).edit().putBoolean("on", v).commit(); }
  static boolean wantsBridge(Context c) { return p(c).getBoolean("bridge", false); }
  static void setWantsBridge(Context c, boolean v) { p(c).edit().putBoolean("bridge", v).commit(); }
  static boolean wantsPlugins(Context c) { return p(c).getBoolean("plugins", false); }
  static void setWantsPlugins(Context c, boolean v) { p(c).edit().putBoolean("plugins", v).commit(); }

  /** True when the system is not allowed to freeze this app in the background. */
  static boolean batteryFree(Context c) {
    try {
      PowerManager pm = (PowerManager) c.getSystemService(POWER_SERVICE);
      return pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
    } catch (Throwable e) { return false; }
  }

  @Override public void onCreate() {
    super.onCreate();
    RUNNING = true;
    startInForeground();
    worker = new Thread(this::loop, "keep-alive");
    worker.setDaemon(true);
    worker.start();
  }

  @Override public int onStartCommand(Intent intent, int flags, int startId) {
    if (intent != null && ACTION_STOP.equals(intent.getAction())) { setOn(this, false); stopSelf(); return START_NOT_STICKY; }
    return START_STICKY;
  }

  @Override public void onDestroy() {
    RUNNING = false;
    if (on(this)) Background.scheduleRevival(this, 5000, "the background service was closed while still wanted");
    try { if (worker != null) worker.interrupt(); } catch (Throwable ignored) { Trace.swallow("KeepAliveService:65", ignored); }
    super.onDestroy();
  }

  @Override public IBinder onBind(Intent i) { return null; }

  @Override public void onTaskRemoved(Intent rootIntent) {
    if (on(this)) Background.scheduleRevival(this, 4000, "swiped from recents");
  }

  private void startInForeground() {
    NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
    nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Background", NotificationManager.IMPORTANCE_LOW));
    PendingIntent open = PendingIntent.getActivity(this, 11, new Intent(this, MainActivity.class),
      PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_IMMUTABLE : 0));
    PendingIntent stop = PendingIntent.getService(this, 12, new Intent(this, KeepAliveService.class).setAction(ACTION_STOP),
      PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_IMMUTABLE : 0));
    Notification n = new Notification.Builder(this, CHANNEL)
      .setSmallIcon(android.R.drawable.stat_sys_download_done)
      .setContentTitle("TAB UNLOCKER is running")
      .setContentText("Keeps the mapping bridge and the game plugins alive in the background.")
      .setContentIntent(open)
      .setOngoing(true)
      .addAction(new Notification.Action.Builder(null, "Stop", stop).build())
      .build();
    try {
      if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIF, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
      else startForeground(NOTIF, n);
    } catch (Throwable e) { Activator.log("Background service could not go to the foreground: " + e.getMessage()); }
  }

  private void loop() {
    int tries = 0;
    String lastWhy = "";
    while (RUNNING) {
      try {
        if (wantsBridge(this) && !MappingBridge.running()) {
          tries++;
          String r = MappingBridge.start(this);
          if (MappingBridge.running()) {
            Activator.log("Background: the bridge is back after " + tries + " try(ies).");
            tries = 0; lastWhy = "";
            // Whatever is in front gets its controls straight away, so nothing waits for a tap.
            String pkg = Target.pkg(this);
            if (pkg != null && !pkg.isEmpty()) {
              MappingBridge.push(this, pkg);
              MappingBridge.mode(false);
            }
          } else {
            // Only the failing step is kept, and it is logged when it changes, not every half minute.
            String why = failingStep(r);
            if (!why.equals(lastWhy)) {
              lastWhy = why;
              Activator.log("Background: the bridge is still down. " + why);
            }
          }
        }
      } catch (Throwable e) { Activator.log("Background check failed: " + e); }
      long wait = tries >= 3 ? 60000 : 30000;
      try { Thread.sleep(wait); } catch (InterruptedException e) { return; }
    }
  }

  /** The first step in the repair report that says it did not work, in one line. */
  private static String failingStep(String report) {
    if (report == null || report.trim().isEmpty()) return "the repair report was empty.";
    String[] lines = report.split("\n");
    for (String ln : lines) {
      String t = ln.trim();
      if (t.isEmpty()) continue;
      if (t.contains("not running") || t.contains("nothing is listening") || t.contains("Connect:")
        || t.contains("Could not") || t.contains("not found") || t.contains("failed")) return t;
    }
    return lines.length > 0 ? lines[lines.length - 1].trim() : "no step said why.";
  }
}
