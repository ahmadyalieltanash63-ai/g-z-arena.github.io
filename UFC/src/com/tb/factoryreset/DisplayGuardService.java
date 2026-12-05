package com.tb.factoryreset;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * The safety net for a display change: after the resolution, density or colour is changed, this
 * shows a 30-second countdown with Keep and Revert. Without an answer it puts the originals back.
 *
 * 1.10 fixed a leak here: every start added another overlay card and started another countdown,
 * and onDestroy removed only the newest view, so the older cards stayed on the screen for good
 * (they were still attached to the window, which outlives the service while the app process
 * lives). Now there is exactly one card: every start clears whatever was added before, the
 * countdown is tied to a token so only the newest one runs, and the card is removed on Keep, on
 * Revert, at the deadline, when the service stops, and when the app's task is removed.
 *
 * It does not need the frame-rate overlay. It survives the app being killed twice over: the
 * deadline is saved on the phone, an alarm is set for it, and the next time the app opens it
 * reverts a change that was never confirmed.
 */
public class DisplayGuardService extends Service {
  static final String ACTION_START = "com.tb.factoryreset.GUARD_START";
  static final String ACTION_KEEP = "com.tb.factoryreset.GUARD_KEEP";
  static final String ACTION_REVERT = "com.tb.factoryreset.GUARD_REVERT";
  static final long WINDOW_MS = 30000L;
  static volatile boolean RUNNING = false;

  private static final String CHANNEL = "guard";
  private static final int NOTIF = 4713;
  private static final int ALARM_REQUEST = 7;

  /** Every overlay this process has added and not yet removed. */
  private static final List<View> ADDED = new ArrayList<>();
  private static WindowManager addedTo;

  private final Handler ui = new Handler(Looper.getMainLooper());
  private WindowManager wm;
  private LinearLayout overlay;
  private TextView countdown;
  private long deadline;
  private long token;

  int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

  /** Called after a display change. Starts the countdown. */
  static void start(Context c) {
    try {
      Intent i = new Intent(c, DisplayGuardService.class).setAction(ACTION_START);
      if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
    } catch (Throwable e) { Activator.log("Could not start the display guard: " + e.getMessage()); }
  }

  /** Keeps a change that is still waiting for an answer, without asking. Used when the app is left. */
  static void keep(Context c) {
    try {
      Intent i = new Intent(c, DisplayGuardService.class).setAction(ACTION_KEEP);
      c.startService(i);
    } catch (Throwable e) { Activator.log("Could not keep the display change: " + e.getMessage()); }
  }

  /** Removes any countdown card left behind by an earlier run. Safe to call at any time. */
  static void removeOverlays() {
    synchronized (ADDED) {
      for (View v : ADDED) {
        try { if (addedTo != null) addedTo.removeView(v); } catch (Throwable ignored) { Trace.swallow("DisplayGuardService:88", ignored); }
      }
      ADDED.clear();
    }
  }

  /** Called when the app starts: if no change is waiting for an answer, no card belongs on the screen. */
  static void clearStale(Context c) {
    try { if (!DisplayTweaks.guardPending(c)) removeOverlays(); } catch (Throwable ignored) { Trace.swallow("DisplayGuardService:96", ignored); }
  }

  @Override public IBinder onBind(Intent i) { return null; }

  @Override public int onStartCommand(Intent intent, int flags, int startId) {
    String action = intent == null ? ACTION_START : (intent.getAction() == null ? ACTION_START : intent.getAction());
    if (ACTION_KEEP.equals(action)) { keep(); return START_NOT_STICKY; }
    if (ACTION_REVERT.equals(action)) { revert("Reverted"); return START_NOT_STICKY; }

    RUNNING = true;
    deadline = DisplayTweaks.guardDeadline(this);
    if (deadline <= 0) deadline = System.currentTimeMillis() + WINDOW_MS;
    DisplayTweaks.setGuard(this, true, deadline);
    startInForeground();
    armAlarm();
    showOverlay();
    final long my = ++token;
    tick(my);
    return START_NOT_STICKY;
  }

  private void startInForeground() {
    NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
    nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Display change", NotificationManager.IMPORTANCE_HIGH));
    try {
      if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIF, notification("Keep this screen setting? Reverting in 30 seconds."), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
      else startForeground(NOTIF, notification("Keep this screen setting? Reverting in 30 seconds."));
    } catch (Throwable e) { Activator.log("Display guard could not go to the foreground: " + e.getMessage()); }
  }

  private Notification notification(String text) {
    int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_IMMUTABLE : 0);
    PendingIntent keep = PendingIntent.getService(this, 11, new Intent(this, DisplayGuardService.class).setAction(ACTION_KEEP), flags);
    PendingIntent back = PendingIntent.getService(this, 12, new Intent(this, DisplayGuardService.class).setAction(ACTION_REVERT), flags);
    return new Notification.Builder(this, CHANNEL)
      .setSmallIcon(android.R.drawable.ic_dialog_alert)
      .setContentTitle("Display changed")
      .setContentText(text)
      .setOngoing(true)
      .setPriority(Notification.PRIORITY_HIGH)
      .addAction(new Notification.Action.Builder(null, "Keep this", keep).build())
      .addAction(new Notification.Action.Builder(null, "Revert", back).build())
      .build();
  }

  private void armAlarm() {
    try {
      AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
      Intent i = new Intent(this, DisplayGuardReceiver.class).setAction(DisplayGuardReceiver.ACTION);
      int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_IMMUTABLE : 0);
      PendingIntent pi = PendingIntent.getBroadcast(this, ALARM_REQUEST, i, flags);
      long when = deadline + 2000L;
      if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
      else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
    } catch (Throwable e) { Activator.log("Could not set the display restore alarm: " + e.getMessage()); }
  }

  private void cancelAlarm() {
    try {
      AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
      Intent i = new Intent(this, DisplayGuardReceiver.class).setAction(DisplayGuardReceiver.ACTION);
      int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_IMMUTABLE : 0);
      am.cancel(PendingIntent.getBroadcast(this, ALARM_REQUEST, i, flags));
    } catch (Throwable e) { Trace.swallow("DisplayGuardService:160", e); }
  }

  private void showOverlay() {
    removeOverlays();
    if (!Settings.canDrawOverlays(this)) return;
    try {
      wm = (WindowManager) getSystemService(WINDOW_SERVICE);
      overlay = new LinearLayout(this);
      overlay.setOrientation(LinearLayout.VERTICAL);
      overlay.setBackgroundColor(0xF01A1D24);
      overlay.setPadding(dp(18), dp(14), dp(18), dp(14));

      TextView title = new TextView(this);
      title.setText("Display changed");
      title.setTextColor(0xFFFFFFFF);
      title.setTextSize(16);
      title.setTypeface(null, Typeface.BOLD);
      overlay.addView(title);

      countdown = new TextView(this);
      countdown.setText("Reverting in 30 seconds");
      countdown.setTextColor(0xFFB9C2D0);
      countdown.setTextSize(13);
      countdown.setPadding(0, dp(6), 0, dp(10));
      overlay.addView(countdown);

      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      Button keep = new Button(this);
      keep.setText("Keep this");
      keep.setAllCaps(false);
      keep.setOnClickListener(v -> keep());
      Button back = new Button(this);
      back.setText("Revert");
      back.setAllCaps(false);
      back.setOnClickListener(v -> revert("Reverted"));
      LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
      row.addView(keep, half);
      LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
      half2.leftMargin = dp(8);
      row.addView(back, half2);
      overlay.addView(row);

      WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT,
        Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE,
        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT);
      lp.gravity = Gravity.BOTTOM;
      lp.y = dp(90);
      wm.addView(overlay, lp);
      synchronized (ADDED) { ADDED.add(overlay); addedTo = wm; }
    } catch (Throwable e) {
      Activator.log("Could not show the countdown over the game: " + e.getMessage() + ". The notification still has Keep and Revert.");
    }
  }

  private void tick(final long my) {
    if (my != token) return;
    long left = deadline - System.currentTimeMillis();
    if (left <= 0) { revert("No answer, so the display was put back"); return; }
    int secs = (int) Math.ceil(left / 1000.0);
    if (countdown != null) countdown.setText("Reverting in " + secs + " second" + (secs == 1 ? "" : "s"));
    try {
      NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
      nm.notify(NOTIF, notification("Reverting in " + secs + " second" + (secs == 1 ? "" : "s") + ". Tap Keep this to stay."));
    } catch (Throwable e) { Trace.swallow("DisplayGuardService:226", e); }
    ui.postDelayed(() -> tick(my), 500);
  }

  private void keep() {
    cancelAlarm();
    DisplayTweaks.setGuard(this, false, 0);
    Activator.log("Display change kept.");
    removeOverlays();
    stopSelf();
  }

  private void revert(final String why) {
    cancelAlarm();
    DisplayTweaks.setGuard(this, false, 0);
    // The card goes first: whatever happens to the restore below, the countdown is gone.
    removeOverlays();
    new Thread(() -> {
      try {
        AdbManager m = Adb.get(this);
        if (!Shell.ready(m)) Activator.log("Could not reach adb to restore the resolution: " + Adb.lastError + ". The colour settings are restored anyway; open the app and use Restore display now to finish the resolution.");
        else DisplayTweaks.restoreResolution(m, this, true);
      } catch (Throwable e) {
        Activator.log("Could not restore the resolution: " + e.getMessage() + ". Open the app and use Restore display now.");
      }
      DisplayTweaks.setColor(this, -1);
      DisplayTweaks.setInvert(this, false);
      Activator.log("Display guard: " + why + ".");
      ui.post(this::stopSelf);
    }).start();
  }

  /** The app was swiped away: no card should stay on the screen. The alarm still protects the change. */
  @Override public void onTaskRemoved(Intent root) {
    removeOverlays();
    DisplayTweaks.setGuard(this, false, 0);
    cancelAlarm();
    new Thread(() -> {
      try {
        AdbManager m = Adb.get(this);
        if (m != null) DisplayTweaks.restoreResolution(m, this, true);
      } catch (Throwable ignored) { Trace.swallow("DisplayGuardService:267", ignored); }
    }).start();
    stopSelf();
    super.onTaskRemoved(root);
  }

  @Override public void onDestroy() {
    RUNNING = false;
    token++;
    ui.removeCallbacksAndMessages(null);
    removeOverlays();
    overlay = null;
    countdown = null;
    try { ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).cancel(NOTIF); } catch (Throwable e) { Trace.swallow("DisplayGuardService:280", e); }
    super.onDestroy();
  }
}
