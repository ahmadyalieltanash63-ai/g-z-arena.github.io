package com.tb.factoryreset;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
public class SetupService extends Service {
    static final String ACTION_START = "com.tb.factoryreset.SETUP_START";
    static final String CHANNEL = "setup_run";
    static final String CHANNEL_ASK = "setup_ask";
    static final int NOTIF = 4107;
    static final int NOTIF_ASK = 4108;
    static volatile String VERDICT = BuildConfig.FLAVOR;
    private PowerManager.WakeLock wake;
    private volatile Thread worker;
    private long lastNotify = 0;
    private boolean audioEnded = false;

    static boolean start(Context context, String str, String str2) {
        if (SetupState.RUNNING || SetupFlow.RUNNING) {
            return false;
        }
        SetupState.begin(context, str, str2);
        launch(context);
        return true;
    }

    static void launch(Context context) {
        launch(context, false);
    }

    static void launch(Context context, boolean z) {
        try {
            context.startForegroundService(new Intent(context, (Class<?>) SetupService.class).setAction(ACTION_START).putExtra("resume", z));
        } catch (Throwable th) {
            SetupState.add(context, "The background service could not start: " + th.getClass().getSimpleName() + " - " + th.getMessage());
        }
    }

    @Override // android.app.Service
    public void onCreate() {
        try {
            onCreate0();
        } catch (Throwable th) {
            Guard.failed(this, "SetupService.onCreate", th);
            try {
                stopSelf();
            } catch (Throwable th2) {
                Trace.swallow("guard.stop", th2);
            }
        }
    }

    private void onCreate0() {
        super.onCreate();
        SetupFlow.APPCTX = getApplicationContext();
        foreground("Set-up is starting");
        try {
            this.wake = ((PowerManager) getSystemService("power")).newWakeLock(1, "tbfr:setup");
            this.wake.setReferenceCounted(false);
            this.wake.acquire(10800000L);
        } catch (Throwable th) {
            Trace.swallow("SetupService:57", th);
        }
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        try {
            return onStartCommand0(intent, i, i2);
        } catch (Throwable th) {
            boolean zFailed = Guard.failed(this, "SetupService.onStartCommand", th);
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

    /* JADX WARN: Code duplicated, block: B:14:0x0023  */
    private int onStartCommand0(Intent intent, int i, int i2) {
        final boolean z;
        if (this.worker != null && this.worker.isAlive()) {
            return 2;
        }
        if (!SetupState.pending(this)) {
            stopSelf();
            return 2;
        }
        if (intent != null) {
            z = intent.getBooleanExtra("resume", false);
        }
        this.worker = new Thread(new Runnable() { // from class: com.tb.factoryreset.SetupService$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                SetupService.this.lambda$onStartCommand0$0(z);
            }
        }, "setup-service");
        this.worker.start();
        return 2;
    }

    @Override // android.app.Service
    public void onDestroy() {
        try {
            if (this.wake != null && this.wake.isHeld()) {
                this.wake.release();
            }
        } catch (Throwable th) {
            Trace.swallow("SetupService:71", th);
        }
        super.onDestroy();
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: say, reason: merged with bridge method [inline-methods] and merged with bridge method [inline-methods] and merged with bridge method [inline-methods] */
    public void lambda$runJob$3(String str) {
        SetupState.add(this, str);
        String strTrim = str.trim();
        if (strTrim.startsWith("SET UP")) {
            VERDICT = strTrim;
        }
        if (strTrim.startsWith("Step") || strTrim.startsWith("Link ") || strTrim.startsWith("Installing") || strTrim.startsWith("SET UP") || strTrim.startsWith("Audio:")) {
            SetupState.STEP = strTrim;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (jCurrentTimeMillis - this.lastNotify > 1500 || strTrim.startsWith("SET UP")) {
            this.lastNotify = jCurrentTimeMillis;
            if (!SetupState.STEP.isEmpty()) {
                strTrim = SetupState.STEP;
            }
            foreground(strTrim);
        }
    }

    private void foreground(String str) {
        try {
            ((NotificationManager) getSystemService("notification")).createNotificationChannel(new NotificationChannel(CHANNEL, "Set-up progress", 2));
            PendingIntent activity = PendingIntent.getActivity(this, 21, new Intent(this, (Class<?>) MainActivity.class).setFlags(536870912), 201326592);
            if (str.length() > 120) {
                str = str.substring(0, 120);
            }
            Notification notificationBuild = new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle("TAB UNLOCKER set-up").setContentText(str).setContentIntent(activity).setOngoing(true).setOnlyAlertOnce(true).build();
            if (Build.VERSION.SDK_INT < 34) {
                startForeground(NOTIF, notificationBuild);
            } else {
                startForeground(NOTIF, notificationBuild, 1073741824);
            }
        } catch (Throwable th) {
            SetupState.add(this, "Notification/foreground refused: " + th.getClass().getSimpleName() + " - " + th.getMessage());
        }
    }

    private void ask(String str, String str2) {
        try {
            NotificationManager notificationManager = (NotificationManager) getSystemService("notification");
            notificationManager.createNotificationChannel(new NotificationChannel(CHANNEL_ASK, "Needs you", 4));
            notificationManager.notify(NOTIF_ASK, new Notification.Builder(this, CHANNEL_ASK).setSmallIcon(android.R.drawable.stat_sys_warning).setContentTitle(str).setContentText(str2).setContentIntent(PendingIntent.getActivity(this, 22, new Intent(this, (Class<?>) MainActivity.class).setFlags(805306368), 201326592)).setAutoCancel(true).build());
        } catch (Throwable th) {
            Trace.swallow("SetupService:114", th);
        }
    }

    private void endAudio() {
        if (this.audioEnded) {
            return;
        }
        this.audioEnded = true;
        try {
            SetupFlow.finishAudio(new SetupFlow.Sink() { // from class: com.tb.factoryreset.SetupService$$ExternalSyntheticLambda2
                @Override // com.tb.factoryreset.SetupFlow.Sink
                public final void say(String str) {
                    SetupService.this.lambda$endAudio$1(str);
                }
            });
        } catch (Throwable th) {
            Trace.swallow("SetupService:122", th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code duplicated, block: B:127:0x03de  */
    /* JADX WARN: Code duplicated, block: B:128:0x03e0 A[Catch: all -> 0x0420, TryCatch #0 {all -> 0x0420, blocks: (B:125:0x03bd, B:129:0x03e2, B:133:0x03f6, B:132:0x03f4, B:128:0x03e0), top: B:155:0x03bd }] */
    /* JADX WARN: Code duplicated, block: B:131:0x03f3  */
    /* JADX WARN: Code duplicated, block: B:132:0x03f4 A[Catch: all -> 0x0420, TryCatch #0 {all -> 0x0420, blocks: (B:125:0x03bd, B:129:0x03e2, B:133:0x03f6, B:132:0x03f4, B:128:0x03e0), top: B:155:0x03bd }] */
    /* JADX INFO: renamed from: runJob, reason: merged with bridge method [inline-methods] */
    public void lambda$onStartCommand0$0(boolean z) {
        Throwable th = null;
        Throwable th7 = null;
        String str;
        SetupState.RUNNING = true;
        String str2 = "Finished. Open the app for the full log.";
        try {
            try {
                try {
                    if (z) {
                        lambda$runJob$3("Audio: not played again on a resumed set-up (it plays once per run).");
                    } else {
                        try {
                            SetupFlow.beginAudio(this, new SetupFlow.Sink() { // from class: com.tb.factoryreset.SetupService$$ExternalSyntheticLambda0
                                @Override // com.tb.factoryreset.SetupFlow.Sink
                                public final void say(String str3) {
                                    SetupService.this.lambda$runJob$2(str3);
                                }
                            });
                        } catch (Throwable thc) {
                            lambda$runJob$3("Audio: could not start (" + thc.getClass().getSimpleName() + " - " + thc.getMessage() + ")");
                        }
                    }
                    String strKind = SetupState.kind(this);
                    String strTyped = SetupState.typed(this);
                    String strStage = SetupState.stage(this);
                    if (z) {
                        lambda$runJob$3("Resuming the set-up after a restart. It was at the stage: " + strStage);
                    }
                    try {
                        DevicePolicyManager devicePolicyManager = (DevicePolicyManager) getSystemService("device_policy");
                        boolean z2 = devicePolicyManager != null && devicePolicyManager.isDeviceOwnerApp(getPackageName());
                        boolean z3 = SetupState.p(this).getBoolean("was_owner", false);
                        boolean z4 = z2;
                        lambda$runJob$3("Device owner: " + (z2 ? "YES, this app is the device owner." : "NO, this app is NOT the device owner."));
                        if (z4) {
                            SetupState.p(this).edit().putBoolean("was_owner", true).commit();
                        }
                        if (!z4) {
                            lambda$runJob$3(z3 ? "This app WAS the device owner earlier and is not any more. Android only clears that when the owner is removed (factory reset, the owner removing itself, or the app being uninstalled). It cannot be re-granted from inside the app." : "Device owner was never granted to this build.");
                            lambda$runJob$3("SET UP FAILED: the policies and the app installs need the device owner, so the set-up was not started. Re-activate the device owner (ACTIVATE), then run the set-up again.");
                            SetupState.finish(this);
                            endAudio();
                            SetupState.RUNNING = false;
                            try {
                                NotificationManager notificationManager = (NotificationManager) getSystemService("notification");
                                stopForeground(false);
                                Notification.Builder contentText = new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle("TAB UNLOCKER set-up").setContentText(VERDICT.isEmpty() ? "Finished. Open the app for the full log." : VERDICT);
                                Notification.BigTextStyle bigTextStyle = new Notification.BigTextStyle();
                                if (!VERDICT.isEmpty()) {
                                    str2 = VERDICT;
                                }
                                notificationManager.notify(NOTIF, contentText.setStyle(bigTextStyle.bigText(str2)).setContentIntent(PendingIntent.getActivity(this, 23, new Intent(this, (Class<?>) MainActivity.class), 201326592)).setAutoCancel(true).build());
                            } catch (Throwable th2) {
                                Trace.swallow("SetupService:192", th2);
                            }
                            stopSelf();
                            return;
                        }
                        if (strKind.equals("everything") && strStage.equals("policies")) {
                            lambda$runJob$3("Step 1: Wi-Fi network, policies, and protection from being stopped.");
                            for (String str3 : MdmRun.run(this, true, false, false).split("\n")) {
                                lambda$runJob$3(str3);
                            }
                            lambda$runJob$3(Mdm.summary(this));
                            SetupState.wifiPending(this, WifiSetup.LAST_NEEDS_APPROVAL);
                            SetupState.stage(this, "wifi");
                            strStage = "wifi";
                        }
                        if (strKind.equals("everything") && strStage.equals("wifi")) {
                            lambda$runJob$3("Step 1b: Wi-Fi: " + WifiSetup.listedLine(this) + ". Android blocks adding it automatically, so it is not waited for; see the Wi-Fi lines above for the hand steps.");
                            SetupState.stage(this, "apps");
                            strStage = "apps";
                        }
                        if (strStage.equals("apps")) {
                            lambda$runJob$3("Step 2: the apps (" + (SetupFlow.isOverride(strTyped) ? "your own links" : "the 2 built-in links") + ").");
                            SetupFlow.start(this, strTyped, new SetupFlow.Sink() { // from class: com.tb.factoryreset.SetupService$$ExternalSyntheticLambda1
                                @Override // com.tb.factoryreset.SetupFlow.Sink
                                public final void say(String str4) {
                                    SetupService.this.lambda$runJob$3(str4);
                                }
                            });
                            try {
                                Thread.sleep(800L);
                            } catch (InterruptedException e) {
                                Trace.swallow("SetupService:162", e);
                            }
                            while (SetupFlow.RUNNING) {
                                try {
                                    Thread.sleep(700L);
                                } catch (InterruptedException e2) {
                                    endAudio();
                                    SetupState.RUNNING = false;
                                    try {
                                        NotificationManager notificationManager2 = (NotificationManager) getSystemService("notification");
                                        stopForeground(false);
                                        Notification.Builder contentText2 = new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle("TAB UNLOCKER set-up").setContentText(VERDICT.isEmpty() ? "Finished. Open the app for the full log." : VERDICT);
                                        Notification.BigTextStyle bigTextStyle2 = new Notification.BigTextStyle();
                                        if (!VERDICT.isEmpty()) {
                                            str2 = VERDICT;
                                        }
                                        notificationManager2.notify(NOTIF, contentText2.setStyle(bigTextStyle2.bigText(str2)).setContentIntent(PendingIntent.getActivity(this, 23, new Intent(this, (Class<?>) MainActivity.class), 201326592)).setAutoCancel(true).build());
                                    } catch (Throwable th3) {
                                        Trace.swallow("SetupService:192", th3);
                                    }
                                    stopSelf();
                                    return;
                                }
                            }
                            SetupState.stage(this, "after_apps");
                        }
                        endAudio();
                        if (strKind.equals("everything")) {
                            lambda$runJob$3("Last step: Bluetooth is blocked now, after the apps and after the nasheed.");
                            try {
                                for (String str4 : Mdm.lockBluetooth(this).split("\n")) {
                                    lambda$runJob$3(str4);
                                }
                            } catch (Throwable th4) {
                                lambda$runJob$3("Bluetooth: refused - " + th4.getClass().getSimpleName() + " " + th4.getMessage());
                            }
                            lambda$runJob$3(Mdm.summary(this));
                        }
                        SetupState.stage(this, "done");
                        SetupState.finish(this);
                        lambda$runJob$3("SET-UP SEQUENCE ENDED. The last result line above says whether it worked.");
                        endAudio();
                        endAudio();
                        SetupState.RUNNING = false;
                        try {
                            NotificationManager notificationManager3 = (NotificationManager) getSystemService("notification");
                            stopForeground(false);
                            Notification.Builder contentText3 = new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle("TAB UNLOCKER set-up").setContentText(VERDICT.isEmpty() ? "Finished. Open the app for the full log." : VERDICT);
                            Notification.BigTextStyle bigTextStyle3 = new Notification.BigTextStyle();
                            if (!VERDICT.isEmpty()) {
                                str2 = VERDICT;
                            }
                            notificationManager3.notify(NOTIF, contentText3.setStyle(bigTextStyle3.bigText(str2)).setContentIntent(PendingIntent.getActivity(this, 23, new Intent(this, (Class<?>) MainActivity.class), 201326592)).setAutoCancel(true).build());
                        } catch (Throwable th5) {
                            th = th5;
                            Trace.swallow("SetupService:192", th);
                        }
                        return;
                    } catch (Throwable th6) {
                        lambda$runJob$3("Device owner check failed: " + th6.getClass().getName() + " - " + th6.getMessage());
                    }
                } catch (Throwable th7c) {
                    lambda$runJob$3("The set-up stopped: " + th7c.getClass().getSimpleName() + " - " + th7c.getMessage());
                    SetupState.finish(this);
                    endAudio();
                    SetupState.RUNNING = false;
                    NotificationManager notificationManager4 = (NotificationManager) getSystemService("notification");
                    stopForeground(false);
                    Notification.Builder contentTitle = new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle("TAB UNLOCKER set-up");
                    if (VERDICT.isEmpty()) {
                        str = "Finished. Open the app for the full log.";
                    } else {
                        str = VERDICT;
                    }
                    Notification.Builder contentText4 = contentTitle.setContentText(str);
                    Notification.BigTextStyle bigTextStyle4 = new Notification.BigTextStyle();
                    if (VERDICT.isEmpty()) {
                        str2 = VERDICT;
                    }
                    notificationManager4.notify(NOTIF, contentText4.setStyle(bigTextStyle4.bigText(str2)).setContentIntent(PendingIntent.getActivity(this, 23, new Intent(this, (Class<?>) MainActivity.class), 201326592)).setAutoCancel(true).build());
                }
                NotificationManager notificationManager5 = (NotificationManager) getSystemService("notification");
                stopForeground(false);
                Notification.Builder contentTitle2 = new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle("TAB UNLOCKER set-up");
                if (VERDICT.isEmpty()) {
                    str = "Finished. Open the app for the full log.";
                } else {
                    str = VERDICT;
                }
                Notification.Builder contentText5 = contentTitle2.setContentText(str);
                Notification.BigTextStyle bigTextStyle5 = new Notification.BigTextStyle();
                if (VERDICT.isEmpty()) {
                    str2 = VERDICT;
                }
                notificationManager5.notify(NOTIF, contentText5.setStyle(bigTextStyle5.bigText(str2)).setContentIntent(PendingIntent.getActivity(this, 23, new Intent(this, (Class<?>) MainActivity.class), 201326592)).setAutoCancel(true).build());
            } catch (Throwable th8) {
                th = th8;
                Trace.swallow("SetupService:192", th);
            }
            lambda$runJob$3("The set-up stopped: " + th7.getClass().getSimpleName() + " - " + th7.getMessage());
            SetupState.finish(this);
            endAudio();
            SetupState.RUNNING = false;
            return;
        } finally {
            endAudio();
            SetupState.RUNNING = false;
            try {
                NotificationManager notificationManager6 = (NotificationManager) getSystemService("notification");
                stopForeground(false);
                Notification.Builder contentText6 = new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle("TAB UNLOCKER set-up").setContentText(VERDICT.isEmpty() ? "Finished. Open the app for the full log." : VERDICT);
                Notification.BigTextStyle bigTextStyle6 = new Notification.BigTextStyle();
                if (!VERDICT.isEmpty()) {
                    str2 = VERDICT;
                }
                notificationManager6.notify(NOTIF, contentText6.setStyle(bigTextStyle6.bigText(str2)).setContentIntent(PendingIntent.getActivity(this, 23, new Intent(this, (Class<?>) MainActivity.class), 201326592)).setAutoCancel(true).build());
            } catch (Throwable th9) {
                Trace.swallow("SetupService:192", th9);
            }
            stopSelf();
        }
    }
}
