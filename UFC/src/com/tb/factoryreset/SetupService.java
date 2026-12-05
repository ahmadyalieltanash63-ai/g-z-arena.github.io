package com.tb.factoryreset;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

/**
 * The whole set-up sequence, run in a foreground service so closing the app, swiping it away or a restart
 * cannot stop it. START_STICKY plus a saved job: if Android kills the service, or the tablet restarts, the
 * job is read back and carried on. The screen only attaches to it; it never starts a second run.
 */
public class SetupService extends Service {
  static final String CHANNEL = "setup_run";
  static final String CHANNEL_ASK = "setup_ask";
  static final int NOTIF = 4107, NOTIF_ASK = 4108;
  static final String ACTION_START = "com.tb.factoryreset.SETUP_START";
  private volatile Thread worker;
  private PowerManager.WakeLock wake;
  private long lastNotify = 0;

  /** Starts the sequence unless one is already running. Returns false when it only reattached. */
  static boolean start(Context c, String kind, String typed) {
    if (SetupState.RUNNING || SetupFlow.RUNNING) return false;
    SetupState.begin(c, kind, typed);
    launch(c);
    return true;
  }

  static void launch(Context c) { launch(c, false); }

  static void launch(Context c, boolean resume) {
    Intent i = new Intent(c, SetupService.class).setAction(ACTION_START).putExtra("resume", resume);
    try {
      if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
    } catch (Throwable e) {
      SetupState.add(c, "The background service could not start: " + e.getClass().getSimpleName() + " - " + e.getMessage());
    }
  }

  @Override public void onCreate() {
    super.onCreate();
    SetupFlow.APPCTX = getApplicationContext();
    foreground("Set-up is starting");
    try {
      PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
      wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tbfr:setup");
      wake.setReferenceCounted(false);
      wake.acquire(3 * 60 * 60 * 1000L);
    } catch (Throwable ignored) { Trace.swallow("SetupService:57", ignored); }
  }

  @Override public int onStartCommand(Intent intent, int flags, int startId) {
    if (worker != null && worker.isAlive()) return START_NOT_STICKY;
    if (!SetupState.pending(this)) { stopSelf(); return START_NOT_STICKY; }
    SetupState.restoreFromFile(this);
    final boolean resumed = intent == null || intent.getBooleanExtra("resume", false);
    worker = new Thread(() -> runJob(resumed), "setup-service");
    worker.start();
    return START_NOT_STICKY;
  }

  @Override public void onDestroy() {
    try { if (wake != null && wake.isHeld()) wake.release(); } catch (Throwable ignored) { Trace.swallow("SetupService:71", ignored); }
    super.onDestroy();
  }

  @Override public IBinder onBind(Intent i) { return null; }

  private void say(String line) {
    SetupState.add(this, line);
    String t = line.trim();
    if (t.startsWith("SET UP")) VERDICT = t;
    if (t.startsWith("Step") || t.startsWith("Link ") || t.startsWith("Installing") || t.startsWith("SET UP") || t.startsWith("Audio:")) SetupState.STEP = t;
    long now = System.currentTimeMillis();
    if (now - lastNotify > 1500 || t.startsWith("SET UP")) { lastNotify = now; foreground(SetupState.STEP.isEmpty() ? t : SetupState.STEP); }
  }

  private void foreground(String text) {
    try {
      NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
      nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Set-up progress", NotificationManager.IMPORTANCE_LOW));
      PendingIntent open = PendingIntent.getActivity(this, 21, new Intent(this, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
      if (text.length() > 120) text = text.substring(0, 120);
      Notification n = new Notification.Builder(this, CHANNEL)
        .setSmallIcon(android.R.drawable.stat_sys_download)
        .setContentTitle("TAB UNLOCKER set-up")
        .setContentText(text)
        .setContentIntent(open)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .build();
      if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIF, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
      else startForeground(NOTIF, n);
    } catch (Throwable e) { SetupState.add(this, "Notification/foreground refused: " + e.getClass().getSimpleName() + " - " + e.getMessage()); }
  }

  private void ask(String title, String text) {
    try {
      NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
      nm.createNotificationChannel(new NotificationChannel(CHANNEL_ASK, "Needs you", NotificationManager.IMPORTANCE_HIGH));
      PendingIntent open = PendingIntent.getActivity(this, 22, new Intent(this, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
      nm.notify(NOTIF_ASK, new Notification.Builder(this, CHANNEL_ASK).setSmallIcon(android.R.drawable.stat_sys_warning)
        .setContentTitle(title).setContentText(text).setContentIntent(open).setAutoCancel(true).build());
    } catch (Throwable ignored) { Trace.swallow("SetupService:114", ignored); }
  }

  static volatile String VERDICT = "";
  private boolean audioEnded = false;
  private void endAudio() {
    if (audioEnded) return;
    audioEnded = true;
    try { SetupFlow.finishAudio(line -> say(line)); } catch (Throwable ignored) { Trace.swallow("SetupService:122", ignored); }
  }

  /** The log goes to the clipboard when the run ends. Android may allow the write from here; the app also copies it when it is opened next. */
  private void copyLogToClipboard() {
    try {
      StringBuilder b = new StringBuilder("TAB UNLOCKER MDM set-up log\n\n");
      for (String l : SetupState.snapshot()) b.append(l).append('\n');
      android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
      cm.setPrimaryClip(android.content.ClipData.newPlainText("set-up log", b.toString()));
      SetupState.add(this, "Log to clipboard: sent from the background service (" + SetupState.snapshot().size() + " lines); the app confirms it when opened.");
    } catch (Throwable e) { SetupState.add(this, "Log to clipboard: the service could not copy (" + e.getClass().getSimpleName() + "); open the app and it is copied then."); }
  }

  private void runJob(boolean resumed) {
    final Context c = this;
    SetupState.RUNNING = true;
    boolean audioOn = false;
    try {
      // First action of every run: the anasheed, from 0:00, owned by this service so closing the app cannot stop it.
      if (resumed) say("Audio: not played again on a resumed set-up (it plays once per run).");
      else try { SetupFlow.beginAudio(c, line -> say(line)); audioOn = true; } catch (Throwable e) { say("Audio: could not start (" + e.getClass().getSimpleName() + " - " + e.getMessage() + ")"); }
      String kind = SetupState.kind(c), typed = SetupState.typed(c), stage = SetupState.stage(c);
      if (resumed) say("Resuming the set-up after a restart. It was at the stage: " + stage);
      try {
        android.app.admin.DevicePolicyManager dpm = (android.app.admin.DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE);
        boolean owner = dpm != null && dpm.isDeviceOwnerApp(getPackageName());
        boolean was = SetupState.p(c).getBoolean("was_owner", false);
        say("Device owner: " + (owner ? "YES, this app is the device owner." : "NO, this app is NOT the device owner."));
        if (owner) SetupState.p(c).edit().putBoolean("was_owner", true).commit();
        if (!owner) {
          say(was ? "This app WAS the device owner earlier and is not any more. Android only clears that when the owner is removed (factory reset, the owner removing itself, or the app being uninstalled). It cannot be re-granted from inside the app."
                  : "Device owner was never granted to this build.");
          say("SET UP FAILED: the policies and the app installs need the device owner, so the set-up was not started. Re-activate the device owner (ACTIVATE), then run the set-up again.");
          SetupState.finish(c);
          return;
        }
      } catch (Throwable e) { say("Device owner check failed: " + e.getClass().getName() + " - " + e.getMessage()); }
      if (kind.equals("everything") && stage.equals("policies")) {
        say("Step 1: Wi-Fi network, policies, and protection from being stopped.");
        String r = MdmRun.run(c, true, false, false);
        for (String l : r.split("\n")) say(l);
        say(Mdm.summary(c));
        SetupState.wifiPending(c, WifiSetup.LAST_NEEDS_APPROVAL);
        SetupState.stage(c, "wifi");
        stage = "wifi";
      }
      if (kind.equals("everything") && stage.equals("wifi")) {
        say("Step 1b: Wi-Fi: " + WifiSetup.listedLine(c) + ". Android blocks adding it automatically, so it is not waited for; see the Wi-Fi lines above for the hand steps.");
        SetupState.stage(c, "apps");
        stage = "apps";
      }
      if (stage.equals("apps")) {
        say("Step 2: the apps (" + (SetupFlow.isOverride(typed) ? "your own links" : "the 2 built-in links") + ").");
        SetupFlow.start(c, typed, line -> say(line));
        try { Thread.sleep(800); } catch (InterruptedException ignored) { Trace.swallow("SetupService:162", ignored); }
        while (SetupFlow.RUNNING) { try { Thread.sleep(700); } catch (InterruptedException e) { return; } }
        SetupState.stage(c, "after_apps");
      }
      endAudio();
      if (kind.equals("everything")) {
        say("Last step: Bluetooth is blocked now, after the apps and after the nasheed.");
        try { for (String l : Mdm.lockBluetooth(c).split("\n")) say(l); } catch (Throwable e) { say("Bluetooth: refused - " + e.getClass().getSimpleName() + " " + e.getMessage()); }
        say(Mdm.summary(c));
      }
      SetupState.stage(c, "done");
      SetupState.finish(c);
      say("SET-UP SEQUENCE ENDED. The last result line above says whether it worked.");
      endAudio();
    } catch (Throwable e) {
      say("The set-up stopped: " + e.getClass().getSimpleName() + " - " + e.getMessage());
      SetupState.finish(c);
    } finally {
      endAudio();
      SetupState.RUNNING = false;
      try { SetupState.p(c).edit().putBoolean("copy_pending", true).commit(); } catch (Throwable ignored) { Trace.swallow("SetupService:181", ignored); }
      copyLogToClipboard();
      try {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        stopForeground(false);
        Notification n = new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_sys_download_done)
          .setContentTitle("TAB UNLOCKER set-up").setContentText(VERDICT.isEmpty() ? "Finished. Open the app for the full log." : VERDICT)
          .setStyle(new Notification.BigTextStyle().bigText(VERDICT.isEmpty() ? "Finished. Open the app for the full log." : VERDICT))
          .setContentIntent(PendingIntent.getActivity(this, 23, new Intent(this, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE))
          .setAutoCancel(true).build();
        nm.notify(NOTIF, n);
      } catch (Throwable ignored) { Trace.swallow("SetupService:192", ignored); }
      stopSelf();
    }
  }
}
