package com.tb.factoryreset;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.util.Calendar;
import java.util.TimeZone;

/* JADX INFO: loaded from: classes.dex */
public final class Reminder {
    static final String ACTION_PRAYER = "com.tb.factoryreset.FAITH_PRAYER";
    static final String ACTION_TICK = "com.tb.factoryreset.FAITH_TICK";
    static final long THREE_HOURS = 10800000;

    private Reminder() {
    }

    public static boolean exactAllowed(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService("alarm");
        if (alarmManager == null) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                return alarmManager.canScheduleExactAlarms();
            } catch (Throwable th) {
                return false;
            }
        }
        return true;
    }

    static AlarmManager am(Context context) {
        return (AlarmManager) context.getSystemService("alarm");
    }

    static PendingIntent pi(Context context, String str, int i, int i2) {
        Intent action = new Intent(context, (Class<?>) FaithReceiver.class).setAction(str);
        if (i2 >= 0) {
            action.putExtra("prayer", i2);
        }
        return PendingIntent.getBroadcast(context, i, action, 201326592);
    }

    static void set(Context context, long j, PendingIntent pendingIntent) {
        AlarmManager alarmManagerAm = am(context);
        if (alarmManagerAm == null) {
            return;
        }
        try {
            if (exactAllowed(context)) {
                alarmManagerAm.setExactAndAllowWhileIdle(0, j, pendingIntent);
            } else {
                alarmManagerAm.setAndAllowWhileIdle(0, j, pendingIntent);
            }
        } catch (Throwable th) {
            try {
                alarmManagerAm.setAndAllowWhileIdle(0, j, pendingIntent);
            } catch (Throwable th2) {
                Trace.swallow("Reminder:48", th2);
            }
        }
    }

    public static void reschedule(Context context) {
        AlarmManager alarmManagerAm = am(context);
        if (alarmManagerAm == null) {
            return;
        }
        try {
            alarmManagerAm.cancel(pi(context, ACTION_TICK, 1, -1));
        } catch (Throwable th) {
            Trace.swallow("Reminder:56", th);
        }
        for (int i = 0; i < 5; i++) {
            try {
                alarmManagerAm.cancel(pi(context, ACTION_PRAYER, i + 10, i));
            } catch (Throwable th2) {
                Trace.swallow("Reminder:58", th2);
            }
        }
        if (Faith.isMuslim(context)) {
            long jCurrentTimeMillis = System.currentTimeMillis();
            set(context, THREE_HOURS + jCurrentTimeMillis, pi(context, ACTION_TICK, 1, -1));
            Calendar calendar = Calendar.getInstance();
            int[] iArr = Prayer.today(context);
            boolean z = false;
            for (int i2 = 0; i2 < 5; i2++) {
                long jAt = at(calendar, iArr[i2]);
                if (jAt > 30000 + jCurrentTimeMillis) {
                    set(context, jAt, pi(context, ACTION_PRAYER, i2 + 10, i2));
                    z = true;
                }
            }
            if (!z) {
                Calendar calendar2 = Calendar.getInstance();
                calendar2.add(5, 1);
                double[] dArrPlace = Prayer.place(context);
                int[] iArrMinutes = Prayer.minutes(dArrPlace[0], dArrPlace[1], TimeZone.getDefault(), calendar2);
                for (int i3 = 0; i3 < 5; i3++) {
                    set(context, at(calendar2, iArrMinutes[i3]), pi(context, ACTION_PRAYER, i3 + 10, i3));
                }
            }
        }
    }

    static long at(Calendar calendar, int i) {
        Calendar calendar2 = (Calendar) calendar.clone();
        calendar2.set(11, (i / 60) % 24);
        calendar2.set(12, i % 60);
        calendar2.set(13, 0);
        calendar2.set(14, 0);
        return calendar2.getTimeInMillis();
    }

    public static void cancelAll(Context context) {
        AlarmManager alarmManagerAm = am(context);
        if (alarmManagerAm == null) {
            return;
        }
        try {
            alarmManagerAm.cancel(pi(context, ACTION_TICK, 1, -1));
        } catch (Throwable th) {
            Trace.swallow("Reminder:96", th);
        }
        for (int i = 0; i < 5; i++) {
            try {
                alarmManagerAm.cancel(pi(context, ACTION_PRAYER, i + 10, i));
            } catch (Throwable th2) {
                Trace.swallow("Reminder:98", th2);
            }
        }
    }
}
