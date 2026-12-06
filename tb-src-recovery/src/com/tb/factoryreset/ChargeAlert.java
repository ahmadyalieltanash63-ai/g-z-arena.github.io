package com.tb.factoryreset;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;

/* JADX INFO: loaded from: classes.dex */
final class ChargeAlert {
    private static final String CHANNEL = "charge_alert";
    private static boolean fired = false;
    private static boolean registered = false;

    private ChargeAlert() {
    }

    static boolean on(Context context) {
        return context.getSharedPreferences(CHANNEL, 0).getBoolean("on", false);
    }

    static int level(Context context) {
        return context.getSharedPreferences(CHANNEL, 0).getInt("level", 80);
    }

    static void setOn(Context context, boolean z) {
        context.getSharedPreferences(CHANNEL, 0).edit().putBoolean("on", z).commit();
        fired = false;
    }

    static void setLevel(Context context, int i) {
        context.getSharedPreferences(CHANNEL, 0).edit().putInt("level", Math.max(50, Math.min(100, i))).commit();
        fired = false;
    }

    static String status(Context context) {
        try {
            if (!on(context)) {
                return "Off.";
            }
            NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
            if (notificationManager != null && !notificationManager.areNotificationsEnabled()) {
                return "On, but notifications are OFF for this app. Turn them on in Android's app settings or the alert cannot show.";
            }
            return "On: you get a notification when charging reaches " + level(context) + "%. It reminds you to unplug; it cannot stop the charging itself.";
        } catch (Throwable th) {
            return "Status not readable (" + th.getClass().getSimpleName() + ").";
        }
    }

    static synchronized void register(Context context) {
        if (registered) {
            return;
        }
        try {
            context.registerReceiver(new BroadcastReceiver() { // from class: com.tb.factoryreset.ChargeAlert.1
                @Override // android.content.BroadcastReceiver
                public void onReceive(Context context2, Intent intent) {
                    try {
                        ChargeAlert.check(context2, intent);
                    } catch (Throwable th) {
                        Trace.swallow("chargealert", th);
                    }
                }
            }, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
            registered = true;
        } catch (Throwable th) {
            Trace.swallow("chargealert.register", th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void check(Context context, Intent intent) {
        if (intent == null || !on(context)) {
            return;
        }
        int intExtra = intent.getIntExtra("level", -1);
        int intExtra2 = intent.getIntExtra("scale", 100);
        if (intExtra < 0 || intExtra2 <= 0) {
            return;
        }
        int i = (intExtra * 100) / intExtra2;
        boolean z = intent.getIntExtra("plugged", 0) != 0;
        int iLevel = level(context);
        if (!z || i < iLevel - 2) {
            fired = false;
            return;
        }
        if (fired || i < iLevel) {
            return;
        }
        fired = true;
        NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
        if (notificationManager == null) {
            return;
        }
        if (!notificationManager.areNotificationsEnabled()) {
            Activator.log("Charge alert: the battery reached " + i + "% but notifications are off for this app.");
            return;
        }
        notificationManager.createNotificationChannel(new NotificationChannel(CHANNEL, "Charge alert", 3));
        notificationManager.notify(4312, new Notification.Builder(context, CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_charging).setContentTitle("Battery is at " + i + "%").setContentText("Unplug the charger to protect the battery.").setAutoCancel(true).build());
        Activator.log("Charge alert: notified at " + i + "% (target " + iLevel + "%).");
    }
}
