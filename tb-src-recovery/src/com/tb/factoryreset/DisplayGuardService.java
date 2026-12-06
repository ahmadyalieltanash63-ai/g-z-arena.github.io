package com.tb.factoryreset;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
public class DisplayGuardService extends Service {
    static final String ACTION_KEEP = "com.tb.factoryreset.GUARD_KEEP";
    static final String ACTION_REVERT = "com.tb.factoryreset.GUARD_REVERT";
    static final String ACTION_START = "com.tb.factoryreset.GUARD_START";
    private static final int ALARM_REQUEST = 7;
    private static final String CHANNEL = "guard";
    private static final int NOTIF = 4713;
    static final long WINDOW_MS = 30000;
    private static WindowManager addedTo;
    private TextView countdown;
    private long deadline;
    private LinearLayout overlay;
    private long token;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    static volatile boolean RUNNING = false;
    private static final List<View> ADDED = new ArrayList();

    int dp(int i) {
        return (int) (i * getResources().getDisplayMetrics().density);
    }

    static void start(Context context) {
        try {
            context.startForegroundService(new Intent(context, (Class<?>) DisplayGuardService.class).setAction(ACTION_START));
        } catch (Throwable th) {
            Activator.log("Could not start the display guard: " + th.getMessage());
        }
    }

    static void keep(Context context) {
        try {
            context.startService(new Intent(context, (Class<?>) DisplayGuardService.class).setAction(ACTION_KEEP));
        } catch (Throwable th) {
            Activator.log("Could not keep the display change: " + th.getMessage());
        }
    }

    static void removeOverlays() {
        synchronized (ADDED) {
            for (View view : ADDED) {
                try {
                    if (addedTo != null) {
                        addedTo.removeView(view);
                    }
                } catch (Throwable th) {
                    Trace.swallow("DisplayGuardService:88", th);
                }
            }
            ADDED.clear();
        }
    }

    static void clearStale(Context context) {
        try {
            if (!DisplayTweaks.guardPending(context)) {
                removeOverlays();
            }
        } catch (Throwable th) {
            Trace.swallow("DisplayGuardService:96", th);
        }
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        try {
            return onStartCommand0(intent, i, i2);
        } catch (Throwable th) {
            boolean zFailed = Guard.failed(this, "DisplayGuardService.onStartCommand", th);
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
        String action = ACTION_START;
        if (intent != null && intent.getAction() != null) {
            action = intent.getAction();
        }
        if (ACTION_KEEP.equals(action)) {
            keep();
            return 2;
        }
        if (ACTION_REVERT.equals(action)) {
            revert("Reverted");
            return 2;
        }
        RUNNING = true;
        this.deadline = DisplayTweaks.guardDeadline(this);
        if (this.deadline <= 0) {
            this.deadline = System.currentTimeMillis() + WINDOW_MS;
        }
        DisplayTweaks.setGuard(this, true, this.deadline);
        startInForeground();
        armAlarm();
        showOverlay();
        long j = this.token + 1;
        this.token = j;
        lambda$tick$2(j);
        return 2;
    }

    private void startInForeground() {
        ((NotificationManager) getSystemService("notification")).createNotificationChannel(new NotificationChannel(CHANNEL, "Display change", 4));
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF, notification("Keep this screen setting? Reverting in 30 seconds."), 1073741824);
            } else {
                startForeground(NOTIF, notification("Keep this screen setting? Reverting in 30 seconds."));
            }
        } catch (Throwable th) {
            Activator.log("Display guard could not go to the foreground: " + th.getMessage());
        }
    }

    private Notification notification(String str) {
        int i = (Build.VERSION.SDK_INT >= 31 ? 67108864 : 0) | 134217728;
        return new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.ic_dialog_alert).setContentTitle("Display changed").setContentText(str).setOngoing(true).setPriority(1).addAction(new Notification.Action.Builder((Icon) null, "Keep this", PendingIntent.getService(this, 11, new Intent(this, (Class<?>) DisplayGuardService.class).setAction(ACTION_KEEP), i)).build()).addAction(new Notification.Action.Builder((Icon) null, "Revert", PendingIntent.getService(this, 12, new Intent(this, (Class<?>) DisplayGuardService.class).setAction(ACTION_REVERT), i)).build()).build();
    }

    private void armAlarm() {
        try {
            AlarmManager alarmManager = (AlarmManager) getSystemService("alarm");
            PendingIntent broadcast = PendingIntent.getBroadcast(this, 7, new Intent(this, (Class<?>) DisplayGuardReceiver.class).setAction("com.tb.factoryreset.GUARD_ALARM"), (Build.VERSION.SDK_INT >= 31 ? 67108864 : 0) | 134217728);
            long j = this.deadline + 2000;
            if (Build.VERSION.SDK_INT < 31 || alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(0, j, broadcast);
            } else {
                alarmManager.setAndAllowWhileIdle(0, j, broadcast);
            }
        } catch (Throwable th) {
            Activator.log("Could not set the display restore alarm: " + th.getMessage());
        }
    }

    private void cancelAlarm() {
        try {
            ((AlarmManager) getSystemService("alarm")).cancel(PendingIntent.getBroadcast(this, 7, new Intent(this, (Class<?>) DisplayGuardReceiver.class).setAction("com.tb.factoryreset.GUARD_ALARM"), (Build.VERSION.SDK_INT >= 31 ? 67108864 : 0) | 134217728));
        } catch (Throwable th) {
            Trace.swallow("DisplayGuardService:160", th);
        }
    }

    private void showOverlay() {
        removeOverlays();
        if (Settings.canDrawOverlays(this)) {
            try {
                this.wm = (WindowManager) getSystemService("window");
                this.overlay = new LinearLayout(this);
                this.overlay.setOrientation(1);
                this.overlay.setBackgroundColor(-266724060);
                this.overlay.setPadding(dp(18), dp(14), dp(18), dp(14));
                TextView textView = new TextView(this);
                textView.setText("Display changed");
                textView.setTextColor(-1);
                textView.setTextSize(16.0f);
                textView.setTypeface(null, 1);
                this.overlay.addView(textView);
                this.countdown = new TextView(this);
                this.countdown.setText("Reverting in 30 seconds");
                this.countdown.setTextColor(-4603184);
                this.countdown.setTextSize(13.0f);
                this.countdown.setPadding(0, dp(6), 0, dp(10));
                this.overlay.addView(this.countdown);
                LinearLayout linearLayout = new LinearLayout(this);
                linearLayout.setOrientation(0);
                Button button = new Button(this);
                button.setText("Keep this");
                button.setAllCaps(false);
                button.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.DisplayGuardService$$ExternalSyntheticLambda1
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        DisplayGuardService.this.lambda$showOverlay$0(view);
                    }
                });
                Button button2 = new Button(this);
                button2.setText("Revert");
                button2.setAllCaps(false);
                button2.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.DisplayGuardService$$ExternalSyntheticLambda2
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        DisplayGuardService.this.lambda$showOverlay$1(view);
                    }
                });
                linearLayout.addView(button, new LinearLayout.LayoutParams(0, -2, 1.0f));
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
                layoutParams.leftMargin = dp(8);
                linearLayout.addView(button2, layoutParams);
                this.overlay.addView(linearLayout);
                WindowManager.LayoutParams layoutParams2 = new WindowManager.LayoutParams(-1, -2, 2038, 32, -3);
                layoutParams2.gravity = 80;
                layoutParams2.y = dp(90);
                this.wm.addView(this.overlay, layoutParams2);
                synchronized (ADDED) {
                    try {
                        ADDED.add(this.overlay);
                        addedTo = this.wm;
                    } catch (Throwable th) {
                        throw th;
                    }
                }
            } catch (Throwable th2) {
                Activator.log("Could not show the countdown over the game: " + th2.getMessage() + ". The notification still has Keep and Revert.");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showOverlay$0(View view) {
        keep();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showOverlay$1(View view) {
        revert("Reverted");
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: tick, reason: merged with bridge method [inline-methods] */
    public void lambda$tick$2(final long j) {
        if (j != this.token) {
            return;
        }
        long jCurrentTimeMillis = this.deadline - System.currentTimeMillis();
        if (jCurrentTimeMillis <= 0) {
            revert("No answer, so the display was put back");
            return;
        }
        int iCeil = (int) Math.ceil(jCurrentTimeMillis / 1000.0d);
        TextView textView = this.countdown;
        String str = BuildConfig.FLAVOR;
        if (textView != null) {
            this.countdown.setText("Reverting in " + iCeil + " second" + (iCeil == 1 ? BuildConfig.FLAVOR : "s"));
        }
        try {
            NotificationManager notificationManager = (NotificationManager) getSystemService("notification");
            if (iCeil != 1) {
                str = "s";
            }
            notificationManager.notify(NOTIF, notification("Reverting in " + iCeil + " second" + str + ". Tap Keep this to stay."));
        } catch (Throwable th) {
            Trace.swallow("DisplayGuardService:226", th);
        }
        this.ui.postDelayed(new Runnable() { // from class: com.tb.factoryreset.DisplayGuardService$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                DisplayGuardService.this.lambda$tick$2(j);
            }
        }, 500L);
    }

    private void keep() {
        cancelAlarm();
        DisplayTweaks.setGuard(this, false, 0L);
        Activator.log("Display change kept.");
        removeOverlays();
        stopSelf();
    }

    private void revert(final String str) {
        cancelAlarm();
        DisplayTweaks.setGuard(this, false, 0L);
        removeOverlays();
        new Thread(new Runnable() { // from class: com.tb.factoryreset.DisplayGuardService$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                DisplayGuardService.this.lambda$revert$3(str);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$revert$3(String str) {
        try {
            AdbManager adbManager = Adb.get(this);
            if (Shell.ready(adbManager)) {
                DisplayTweaks.restoreResolution(adbManager, this, true);
            } else {
                Activator.log("Could not reach adb to restore the resolution: " + Adb.lastError + ". The colour settings are restored anyway; open the app and use Restore display now to finish the resolution.");
            }
        } catch (Throwable th) {
            Activator.log("Could not restore the resolution: " + th.getMessage() + ". Open the app and use Restore display now.");
        }
        DisplayTweaks.setColor(this, -1);
        DisplayTweaks.setInvert(this, false);
        Activator.log("Display guard: " + str + ".");
        this.ui.post(new Runnable() { // from class: com.tb.factoryreset.DisplayGuardService$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                DisplayGuardService.this.stopSelf();
            }
        });
    }

    @Override // android.app.Service
    public void onTaskRemoved(Intent intent) {
        removeOverlays();
        DisplayTweaks.setGuard(this, false, 0L);
        cancelAlarm();
        new Thread(new Runnable() { // from class: com.tb.factoryreset.DisplayGuardService$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                DisplayGuardService.this.lambda$onTaskRemoved$4();
            }
        }).start();
        stopSelf();
        super.onTaskRemoved(intent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onTaskRemoved$4() {
        try {
            AdbManager adbManager = Adb.get(this);
            if (adbManager != null) {
                DisplayTweaks.restoreResolution(adbManager, this, true);
            }
        } catch (Throwable th) {
            Trace.swallow("DisplayGuardService:267", th);
        }
    }

    @Override // android.app.Service
    public void onDestroy() {
        RUNNING = false;
        this.token++;
        this.ui.removeCallbacksAndMessages(null);
        removeOverlays();
        this.overlay = null;
        this.countdown = null;
        try {
            ((NotificationManager) getSystemService("notification")).cancel(NOTIF);
        } catch (Throwable th) {
            Trace.swallow("DisplayGuardService:280", th);
        }
        super.onDestroy();
    }
}
