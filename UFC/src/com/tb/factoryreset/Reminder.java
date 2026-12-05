package com.tb.factoryreset;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * The alarms the Muslim answer turns on: the spoken salawat every three hours, and one alarm per
 * prayer. Nothing else in the app schedules anything from the religion answer.
 */
public final class Reminder {
  static final String ACTION_TICK = "com.tb.factoryreset.FAITH_TICK";
  static final String ACTION_PRAYER = "com.tb.factoryreset.FAITH_PRAYER";
  static final long THREE_HOURS = 3L * 60L * 60L * 1000L;
  private Reminder() {}

  /**
   * Whether Android will let this app fire an alarm at an exact minute. A device owner cannot grant
   * this; the person grants it in Android's own Alarms and reminders screen. Without it the alarms
   * still fire, only later than the minute asked for.
   */
  public static boolean exactAllowed(Context c) {
    AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    if (am == null) return false;
    if (Build.VERSION.SDK_INT >= 31) {
      try { return am.canScheduleExactAlarms(); } catch (Throwable e) { return false; }
    }
    return true;
  }

  static AlarmManager am(Context c) { return (AlarmManager) c.getSystemService(Context.ALARM_SERVICE); }

  static PendingIntent pi(Context c, String action, int code, int prayer) {
    Intent i = new Intent(c, FaithReceiver.class).setAction(action);
    if (prayer >= 0) i.putExtra("prayer", prayer);
    return PendingIntent.getBroadcast(c, code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }

  static void set(Context c, long at, PendingIntent pi) {
    AlarmManager am = am(c);
    if (am == null) return;
    try {
      if (exactAllowed(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
      else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
    } catch (Throwable e) {
      try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi); } catch (Throwable ignored) { Trace.swallow("Reminder:48", ignored); }
    }
  }

  /** Cancels everything, then sets it again when the answer is Muslim. Safe to call at any time. */
  public static void reschedule(Context c) {
    AlarmManager am = am(c);
    if (am == null) return;
    try { am.cancel(pi(c, ACTION_TICK, 1, -1)); } catch (Throwable ignored) { Trace.swallow("Reminder:56", ignored); }
    for (int i = 0; i < 5; i++) {
      try { am.cancel(pi(c, ACTION_PRAYER, 10 + i, i)); } catch (Throwable ignored) { Trace.swallow("Reminder:58", ignored); }
    }
    if (!Faith.isMuslim(c)) return;

    long now = System.currentTimeMillis();
    set(c, now + THREE_HOURS, pi(c, ACTION_TICK, 1, -1));

    java.util.Calendar day = java.util.Calendar.getInstance();
    int[] today = Prayer.today(c);
    boolean anyLeft = false;
    for (int i = 0; i < 5; i++) {
      long at = at(day, today[i]);
      if (at > now + 30000L) { set(c, at, pi(c, ACTION_PRAYER, 10 + i, i)); anyLeft = true; }
    }
    if (!anyLeft) {
      // Every prayer today is behind us: set tomorrow so the chain never stops.
      java.util.Calendar tomorrow = java.util.Calendar.getInstance();
      tomorrow.add(java.util.Calendar.DAY_OF_MONTH, 1);
      double[] p = Prayer.place(c);
      int[] times = Prayer.minutes(p[0], p[1], java.util.TimeZone.getDefault(), tomorrow);
      for (int i = 0; i < 5; i++) set(c, at(tomorrow, times[i]), pi(c, ACTION_PRAYER, 10 + i, i));
    }
  }

  /** Milliseconds for a wall-clock minute on that calendar day. */
  static long at(java.util.Calendar day, int minutes) {
    java.util.Calendar t = (java.util.Calendar) day.clone();
    t.set(java.util.Calendar.HOUR_OF_DAY, (minutes / 60) % 24);
    t.set(java.util.Calendar.MINUTE, minutes % 60);
    t.set(java.util.Calendar.SECOND, 0);
    t.set(java.util.Calendar.MILLISECOND, 0);
    return t.getTimeInMillis();
  }

  /** Turns everything off, for REMOVE MDM and for a change away from the Muslim answer. */
  public static void cancelAll(Context c) {
    AlarmManager am = am(c);
    if (am == null) return;
    try { am.cancel(pi(c, ACTION_TICK, 1, -1)); } catch (Throwable ignored) { Trace.swallow("Reminder:96", ignored); }
    for (int i = 0; i < 5; i++) {
      try { am.cancel(pi(c, ACTION_PRAYER, 10 + i, i)); } catch (Throwable ignored) { Trace.swallow("Reminder:98", ignored); }
    }
  }
}
