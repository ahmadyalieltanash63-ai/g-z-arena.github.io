package com.tb.factoryreset;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
public class KeepAliveService extends Service {
    static final String ACTION_START = "com.tb.factoryreset.KEEP_START";
    static final String ACTION_STOP = "com.tb.factoryreset.KEEP_STOP";
    static final String CHANNEL = "keep_alive";
    static final int NOTIF = 4103;
    static volatile boolean RUNNING = false;
    private Thread worker;

    static SharedPreferences p(Context context) {
        return context.getSharedPreferences("keep", 0);
    }

    static boolean on(Context context) {
        return p(context).getBoolean("on", true);
    }

    static void setOn(Context context, boolean z) {
        p(context).edit().putBoolean("on", z).commit();
    }

    static boolean wantsBridge(Context context) {
        return p(context).getBoolean("bridge", true);
    }

    static void setWantsBridge(Context context, boolean z) {
        p(context).edit().putBoolean("bridge", z).commit();
    }

    static boolean wantsPlugins(Context context) {
        return p(context).getBoolean("plugins", false);
    }

    static void setWantsPlugins(Context context, boolean z) {
        p(context).edit().putBoolean("plugins", z).commit();
    }

    static boolean batteryFree(Context context) {
        try {
            PowerManager powerManager = (PowerManager) context.getSystemService("power");
            return powerManager != null && powerManager.isIgnoringBatteryOptimizations(context.getPackageName());
        } catch (Throwable th) {
            return false;
        }
    }

    @Override // android.app.Service
    public void onCreate() {
        try {
            onCreate0();
        } catch (Throwable th) {
            Guard.failed(this, "KeepAliveService.onCreate", th);
            try {
                stopSelf();
            } catch (Throwable th2) {
                Trace.swallow("guard.stop", th2);
            }
        }
    }

    private void onCreate0() {
        super.onCreate();
        RUNNING = true;
        startInForeground();
        this.worker = new Thread(new Runnable() { // from class: com.tb.factoryreset.KeepAliveService$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                KeepAliveService.this.loop();
            }
        }, "keep-alive");
        this.worker.setDaemon(true);
        this.worker.start();
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        try {
            return onStartCommand0(intent, i, i2);
        } catch (Throwable th) {
            boolean zFailed = Guard.failed(this, "KeepAliveService.onStartCommand", th);
            if (!zFailed) {
                try {
                    stopSelf();
                } catch (Throwable th2) {
                    Trace.swallow("guard.stop", th2);
                }
            }
            return zFailed ? 1 : 2;
        }
    }

    private int onStartCommand0(Intent intent, int i, int i2) {
        if (intent == null || !ACTION_STOP.equals(intent.getAction())) {
            return 1;
        }
        setOn(this, false);
        stopSelf();
        return 2;
    }

    @Override // android.app.Service
    public void onDestroy() {
        RUNNING = false;
        if (on(this)) {
            Background.scheduleRevival(this, 5000L, "the background service was closed while still wanted");
        }
        try {
            if (this.worker != null) {
                this.worker.interrupt();
            }
        } catch (Throwable th) {
            Trace.swallow("KeepAliveService:65", th);
        }
        super.onDestroy();
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public void onTaskRemoved(Intent intent) {
        if (on(this)) {
            Background.scheduleRevival(this, 4000L, "swiped from recents");
        }
    }

    private void startInForeground() {
        try {
            ((NotificationManager) getSystemService("notification")).createNotificationChannel(new NotificationChannel(CHANNEL, "Background", 2));
        } catch (Throwable th) {
            Activator.log("The background channel could not be made: " + th.getClass().getSimpleName());
        }
        Notification notificationBuild = new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle("TAB UNLOCKER is running").setContentText("Keeps the mapping bridge and the game plugins alive in the background.").setContentIntent(PendingIntent.getActivity(this, 11, new Intent(this, (Class<?>) MainActivity.class), (Build.VERSION.SDK_INT >= 31 ? 67108864 : 0) | 134217728)).setOngoing(true).addAction(new Notification.Action.Builder((Icon) null, "Stop", PendingIntent.getService(this, 12, new Intent(this, (Class<?>) KeepAliveService.class).setAction(ACTION_STOP), (Build.VERSION.SDK_INT < 31 ? 0 : 67108864) | 134217728)).build()).build();
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF, notificationBuild, 1073741824);
            } else {
                startForeground(NOTIF, notificationBuild);
            }
        } catch (Throwable th2) {
            Activator.log("Background service could not go to the foreground: " + th2.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loop() {
        int i;
        Object th = null;
        String strFailingStep;
        int i2 = 0;
        String str = BuildConfig.FLAVOR;
        while (RUNNING) {
            try {
                if (wantsBridge(this) && !MappingBridge.running()) {
                    i2++;
                    String strStart = MappingBridge.start(this);
                    if (MappingBridge.running()) {
                        Activator.log("Background: the bridge is back after " + i2 + " try(ies).");
                        try {
                            String strPkg = Target.pkg(this);
                            if (strPkg != null && !strPkg.isEmpty()) {
                                MappingBridge.push(this, strPkg);
                                MappingBridge.mode(false);
                            }
                            i2 = 0;
                            str = BuildConfig.FLAVOR;
                        } catch (Throwable th2) {
                            i = 0;
                            strFailingStep = BuildConfig.FLAVOR;
                            Activator.log("Background check failed: " + String.valueOf(th));
                            i2 = i;
                            str = strFailingStep;
                        }
                    } else {
                        strFailingStep = failingStep(strStart);
                        if (!strFailingStep.equals(str)) {
                            try {
                                Activator.log("Background: the bridge is still down. " + strFailingStep);
                                str = strFailingStep;
                            } catch (Throwable th3) {
                                i = i2;
                                th = th3;
                                Activator.log("Background check failed: " + String.valueOf(th));
                                i2 = i;
                                str = strFailingStep;
                            }
                        }
                    }
                }
            } catch (Throwable th4) {
                String str2 = str;
                i = i2;
                th = th4;
                strFailingStep = str2;
            }
            try {
                Thread.sleep(i2 >= 3 ? 60000L : 30000L);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    private static String failingStep(String str) {
        if (str == null || str.trim().isEmpty()) {
            return "the repair report was empty.";
        }
        String[] strArrSplit = str.split("\n");
        for (String str2 : strArrSplit) {
            String strTrim = str2.trim();
            if (!strTrim.isEmpty() && (strTrim.contains("not running") || strTrim.contains("nothing is listening") || strTrim.contains("Connect:") || strTrim.contains("Could not") || strTrim.contains("not found") || strTrim.contains("failed"))) {
                return strTrim;
            }
        }
        return strArrSplit.length > 0 ? strArrSplit[strArrSplit.length - 1].trim() : "no step said why.";
    }
}
