package com.tb.factoryreset;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.UserHandle;
import android.os.UserManager;
import android.provider.Settings;
import android.service.notification.StatusBarNotification;
import io.github.muntashirakon.adb.AdbPairingRequiredException;
import io.github.muntashirakon.adb.AdbStream;
import io.github.muntashirakon.adb.android.AdbMdns;
import java.net.InetAddress;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Activator {
    static final String CHANNEL = "activation";
    static final String CMD = "dpm set-device-owner com.tb.factoryreset/.AdminReceiver";
    static final String CMD_USER0 = "dpm set-device-owner --user 0 com.tb.factoryreset/.AdminReceiver";
    private static final String K_PAIRED = "paired";
    private static final String K_PAIRED_AT = "paired_at";
    static final int NOTIF = 4711;
    private static final String PREFS = "activation";
    static volatile Diag.Info lastInfo;
    static volatile Runnable listener;
    static volatile Runnable pairedListener;
    static AdbMdns pairingMdns;
    static volatile boolean needAccountsFix = false;
    static volatile int pairingPort = 0;
    static volatile int connectPort = 0;
    static volatile boolean watching = false;
    static final Handler UI = new Handler(Looper.getMainLooper());
    private static long lastNotify = 0;
    private static boolean notifyPending = false;

    Activator() {
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("activation", 0);
    }

    static boolean isPaired(Context context) {
        return prefs(context).getBoolean(K_PAIRED, false);
    }

    static void setPaired(Context context, boolean z) {
        prefs(context).edit().putBoolean(K_PAIRED, z).putLong(K_PAIRED_AT, z ? System.currentTimeMillis() : 0L).commit();
    }

    static String pairedWhen(Context context) {
        long j = prefs(context).getLong(K_PAIRED_AT, 0L);
        return j <= 0 ? BuildConfig.FLAVOR : new SimpleDateFormat("d MMM, HH:mm", Locale.US).format(new Date(j));
    }

    static synchronized void log(String str) {
        Log.auto(str);
        Runnable runnable = listener;
        if (runnable != null) {
            long jUptimeMillis = SystemClock.uptimeMillis();
            if (jUptimeMillis - lastNotify >= 1000) {
                lastNotify = jUptimeMillis;
                notifyPending = false;
                UI.post(runnable);
            } else if (!notifyPending) {
                notifyPending = true;
                UI.postDelayed(new Runnable() { // from class: com.tb.factoryreset.Activator$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        Activator.lambda$log$0();
                    }
                }, 1000 - (jUptimeMillis - lastNotify));
            }
        }
    }

    static /* synthetic */ void lambda$log$0() {
        notifyPending = false;
        lastNotify = SystemClock.uptimeMillis();
        Runnable runnable = listener;
        if (runnable != null) {
            runnable.run();
        }
    }

    static String logText() {
        return Log.chrono();
    }

    static void channel(Context context) {
        ((NotificationManager) context.getSystemService("notification")).createNotificationChannel(new NotificationChannel("activation", "Activation", 4));
    }

    static boolean post(Context context, String str, String str2, boolean z) {
        try {
            channel(context);
            Notification.Builder autoCancel = new Notification.Builder(context, "activation").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(str).setContentText(str2).setOnlyAlertOnce(true).setAutoCancel(!z);
            if (z) {
                autoCancel.addAction(new Notification.Action.Builder((Icon) null, "Enter pairing code", PendingIntent.getService(context, 1, new Intent(context, (Class<?>) ActivationService.class).putExtra("port", pairingPort), (Build.VERSION.SDK_INT >= 31 ? 33554432 : 0) | 134217728)).addRemoteInput(new RemoteInput.Builder("code").setLabel("6-digit pairing code").build()).build());
            }
            NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
            if (!notificationManager.areNotificationsEnabled()) {
                log("Notifications are blocked for this app, so the notification cannot show.");
                return false;
            }
            notificationManager.notify(NOTIF, autoCancel.build());
            for (StatusBarNotification statusBarNotification : notificationManager.getActiveNotifications()) {
                if (statusBarNotification.getId() == NOTIF) {
                    return true;
                }
            }
            log("The system did not show the notification. Check the 'Activation' notification channel in the app's notification settings.");
            return false;
        } catch (Throwable th) {
            log("Notification failed: " + th.getClass().getSimpleName() + ": " + th.getMessage());
            return false;
        }
    }

    static synchronized void startPairingWatch(Context context) {
        stopPairingWatch();
        final Context applicationContext = context.getApplicationContext();
        pairingPort = 0;
        pairingMdns = new AdbMdns(applicationContext, AdbMdns.SERVICE_TYPE_TLS_PAIRING, new AdbMdns.OnAdbDaemonDiscoveredListener() { // from class: com.tb.factoryreset.Activator.1
            @Override // io.github.muntashirakon.adb.android.AdbMdns.OnAdbDaemonDiscoveredListener
            public void onPortChanged(InetAddress inetAddress, int i) {
                if (i > 0) {
                    Activator.pairingPort = i;
                    Activator.log("Pairing service found on port " + i + ". Enter the 6-digit code in the notification.");
                    Activator.post(applicationContext, "Pairing code needed", "Type the 6-digit code shown in Wireless debugging.", true);
                }
            }
        });
        pairingMdns.start();
        watching = true;
        log("Waiting for the pairing screen. In Settings > Developer options > Wireless debugging tap Pair device with pairing code.");
    }

    static synchronized void stopPairingWatch() {
        if (pairingMdns != null) {
            try {
                pairingMdns.stop();
            } catch (Throwable th) {
                Trace.swallow("Activator:126", th);
            }
            pairingMdns = null;
        }
        watching = false;
    }

    static boolean isWatching() {
        return watching;
    }

    static void step(int i, int i2, String str, String str2) {
        log("[" + i + "/" + i2 + "] " + str + ": " + str2);
    }

    static boolean fail(String str, String str2) {
        log("RESULT: not activated.");
        log("WHY: " + str);
        log("WHAT TO DO: " + str2);
        return false;
    }

    static void sleep(long j) {
        try {
            Thread.sleep(j);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static final class PortWatch {
        private final AdbMdns md;
        private volatile int port;

        PortWatch(Context context, String str) {
            String str2;
            this.md = new AdbMdns(context.getApplicationContext(), str, new AdbMdns.OnAdbDaemonDiscoveredListener() { // from class: com.tb.factoryreset.Activator.PortWatch.1
                @Override // io.github.muntashirakon.adb.android.AdbMdns.OnAdbDaemonDiscoveredListener
                public void onPortChanged(InetAddress inetAddress, int i) {
                    if (i > 0) {
                        PortWatch.this.port = i;
                    }
                }
            });
            try {
                this.md.start();
            } catch (Throwable th) {
                String simpleName = th.getClass().getSimpleName();
                if (th.getMessage() == null) {
                    str2 = BuildConfig.FLAVOR;
                } else {
                    str2 = ": " + th.getMessage();
                }
                Activator.log("Port discovery could not start: " + simpleName + str2 + ".");
            }
        }

        int await(int i) {
            long jCurrentTimeMillis = System.currentTimeMillis() + ((long) i);
            while (System.currentTimeMillis() < jCurrentTimeMillis) {
                if (this.port > 0) {
                    return this.port;
                }
                Activator.sleep(250L);
            }
            return this.port;
        }

        void stop() {
            try {
                this.md.stop();
            } catch (Throwable th) {
                Trace.swallow("Activator:189", th);
            }
        }
    }

    static AdbManager openSession(Context context) {
        try {
            AdbManager adbManager = AdbManager.get(context);
            if (adbManager.isConnected()) {
                return adbManager;
            }
            boolean zCanWrite = Wireless.canWrite(context);
            if (!Wireless.isOn(context) && zCanWrite) {
                log("Turning Wireless debugging on for this action ...");
                Wireless.setOn(context, true);
                for (int i = 0; i < 24 && !Wireless.isOn(context); i++) {
                    sleep(250L);
                }
            }
            if (!Wireless.isOn(context) && !zCanWrite) {
                log("Wireless debugging is off and this app cannot switch it on yet. Turn it on in Settings > Developer options, or tap ACTIVATE once, then try again.");
                return null;
            }
            int iDiscover = discover(context, zCanWrite);
            if (iDiscover <= 0) {
                log("No connect port found for this action.");
                return null;
            }
            if (!adbManager.connect("127.0.0.1", iDiscover)) {
                log("Could not connect for this action.");
                return null;
            }
            log("Connected.");
            return adbManager;
        } catch (Throwable th) {
            log("adb session failed: " + th.getClass().getSimpleName() + (th.getMessage() == null ? BuildConfig.FLAVOR : ": " + th.getMessage()));
            return null;
        }
    }

    static int discover(Context context, boolean z) {
        PortWatch portWatch = new PortWatch(context, AdbMdns.SERVICE_TYPE_TLS_CONNECT);
        log("Looking for the connect port ...");
        int iAwait = portWatch.await(9000);
        if (iAwait <= 0 && !Wireless.isOn(context) && z) {
            log("No port yet. Switching Wireless debugging on and listening again ...");
            Wireless.setOn(context, true);
            iAwait = portWatch.await(10000);
        }
        if (iAwait <= 0 && Wireless.isOn(context) && z && !Adb.connected()) {
            log("Still no port, and nothing is connected. Restarting Wireless debugging once so the phone advertises again ...");
            Wireless.setOn(context, false);
            sleep(1500L);
            Wireless.setOn(context, true);
            iAwait = portWatch.await(12000);
        } else if (iAwait <= 0 && Adb.connected()) {
            log("No new port, but a session is already open, so Wireless debugging is left alone.");
        }
        if (iAwait <= 0 && !Wireless.wifiConnected(context)) {
            log("Wi-Fi dropped while looking. Waiting for it again ...");
            for (int i = 0; i < 10 && !Wireless.wifiConnected(context); i++) {
                sleep(1000L);
            }
            if (Wireless.wifiConnected(context)) {
                iAwait = portWatch.await(8000);
            }
        }
        portWatch.stop();
        if (iAwait > 0) {
            log("Connect port found: " + iAwait);
        }
        return iAwait;
    }

    static String friendly(String str) {
        if (str == null) {
            return null;
        }
        String lowerCase = str.toLowerCase();
        if (lowerCase.contains("already some accounts") || lowerCase.contains("accounts on the device")) {
            return "Android refuses because accounts are still on the phone. Remove every account in Settings > Passwords and accounts (Google, Samsung, WhatsApp, work), not just sign out of them, then tap ACTIVATE again.";
        }
        if (lowerCase.contains("several users") || lowerCase.contains("more than one user") || lowerCase.contains("already has a user")) {
            return "Android refuses because the phone has more than one user, a work profile, a clone, a private space or a guest. Remove them, then tap ACTIVATE again.";
        }
        if (lowerCase.contains("manage_device_admins") || lowerCase.contains("neither user") || lowerCase.contains("does not have android.permission")) {
            return "The system blocked the command itself. On Xiaomi, Redmi, Poco, Oppo, Realme and Vivo, turn on Developer options > 'USB debugging (Security settings)' (it needs an account on the phone, so it can only be done before removing accounts). On Samsung, make sure 'Wireless debugging' stays on while ACTIVATE runs.";
        }
        if (lowerCase.contains("already set") || lowerCase.contains("device owner is already") || lowerCase.contains("already has a device owner")) {
            return "A device owner is already set on this phone. Android allows one: remove the other management app, or release its owner status, then tap ACTIVATE again.";
        }
        if (lowerCase.contains("unknown admin") || lowerCase.contains("bad admin") || lowerCase.contains("componentinfo")) {
            return "Android does not recognise this app's admin component. Reinstall this APK (the admin receiver is part of it) and tap ACTIVATE again.";
        }
        if (!lowerCase.contains("not allowed to set the device owner")) {
            return null;
        }
        return "Android refused the device owner request. The phone check above names the rule it used; fix that one thing and tap ACTIVATE again.";
    }

    static String sh(AdbManager adbManager, String str) {
        return sh(adbManager, str, 20000L);
    }

    static String sh(AdbManager adbManager, String str, long j) {
        Throwable th = null;
        AdbStream adbStreamOpenStream;
        int i = 0;
        String str2 = null;
        while (true) {
            String str3 = BuildConfig.FLAVOR;
            if (i >= 2) {
                log("Shell command gave nothing: " + str + " (" + str2 + ")");
                return BuildConfig.FLAVOR;
            }
            try {
                adbStreamOpenStream = adbManager.openStream("shell:" + str + "; echo @@TBDONE@@");
                try {
                    Diag.ReadResult until = Diag.readUntil(adbStreamOpenStream.openInputStream(), "@@TBDONE@@", j);
                    if (until.error != null) {
                        str2 = until.error;
                    }
                    if (!until.complete && until.text.isEmpty()) {
                        if (str2 == null) {
                            str2 = "no output";
                        }
                        if (adbStreamOpenStream != null) {
                            try {
                                adbStreamOpenStream.close();
                            } catch (Throwable thc) {
                                Trace.swallow("Activator:293", thc);
                            }
                        }
                        i++;
                    }
                    String str4 = until.text;
                    if (adbStreamOpenStream != null) {
                        try {
                            adbStreamOpenStream.close();
                        } catch (Throwable th2) {
                            Trace.swallow("Activator:293", th2);
                        }
                    }
                    return str4;
                } catch (Throwable th3) {
                    th = th3;
                    try {
                        String simpleName = th.getClass().getSimpleName();
                        if (th.getMessage() != null) {
                            str3 = ": " + th.getMessage();
                        }
                        str2 = simpleName + str3;
                        if (adbStreamOpenStream != null) {
                            adbStreamOpenStream.close();
                        }
                    } catch (Throwable th4) {
                        if (adbStreamOpenStream != null) {
                            try {
                                adbStreamOpenStream.close();
                            } catch (Throwable th5) {
                                Trace.swallow("Activator:293", th5);
                            }
                        }
                        throw th4;
                    }
                }
            } catch (Throwable th6) {
                th = th6;
                adbStreamOpenStream = null;
            }
        }
    }

    static boolean reconnect(AdbManager adbManager, Context context, int i) {
        try {
            adbManager.disconnect();
        } catch (Throwable th) {
            Trace.swallow("Activator:303", th);
        }
        try {
            return i > 0 ? adbManager.connect("127.0.0.1", i) : adbManager.connectTls(context, 12000L);
        } catch (Throwable th2) {
            log("Reconnect failed: " + th2.getClass().getSimpleName() + ": " + th2.getMessage());
            return false;
        }
    }

    static String clean(String str) {
        if (str == null) {
            return BuildConfig.FLAVOR;
        }
        String strTrim = str.trim();
        return (strTrim.startsWith("!") || strTrim.isEmpty()) ? "unknown" : strTrim;
    }

    static Diag.Info diagnose(AdbManager adbManager, Context context, int i) {
        String strSh = sh(adbManager, "echo @@USERS; pm list users 2>&1; echo @@ACCOUNTS; dumpsys account 2>&1; echo @@OWNERS; dpm list-owners 2>&1; echo @@PACKAGE; dumpsys package com.tb.factoryreset 2>&1; echo @@PROV; settings get global device_provisioned 2>&1; echo @@SETUP; settings get secure user_setup_complete 2>&1; echo @@ADBWIFI; settings get global adb_wifi_enabled 2>&1; echo @@DEVSET; settings get global development_settings_enabled 2>&1; echo @@POLICY; dumpsys device_policy 2>&1 | head -120; echo @@GETOWNER; dpm get-device-owner 2>&1; echo @@ADVPROT; settings get global advanced_protection_mode 2>&1", 60000L);
        if (strSh.isEmpty()) {
            log("The shell channel gave nothing. Reconnecting and trying once more ...");
            if (reconnect(adbManager, context, i)) {
                strSh = sh(adbManager, "echo @@USERS; pm list users 2>&1; echo @@ACCOUNTS; dumpsys account 2>&1; echo @@OWNERS; dpm list-owners 2>&1; echo @@PACKAGE; dumpsys package com.tb.factoryreset 2>&1; echo @@PROV; settings get global device_provisioned 2>&1; echo @@SETUP; settings get secure user_setup_complete 2>&1; echo @@ADBWIFI; settings get global adb_wifi_enabled 2>&1; echo @@DEVSET; settings get global development_settings_enabled 2>&1; echo @@POLICY; dumpsys device_policy 2>&1 | head -120; echo @@GETOWNER; dpm get-device-owner 2>&1; echo @@ADVPROT; settings get global advanced_protection_mode 2>&1", 60000L);
            }
        }
        Diag.Info diag = Diag.parseDiag(strSh);
        if (strSh.isEmpty()) {
            diag.failed = true;
            log("Still nothing from the shell, so some checks are missing.");
        }
        lastInfo = diag;
        return diag;
    }

    static List<String[]> secondUsers() {
        ArrayList arrayList = new ArrayList();
        Diag.Info info = lastInfo;
        if (info == null) {
            return arrayList;
        }
        for (String str : info.userLines) {
            if (Diag.otherUser(str)) {
                arrayList.add(new String[]{str, String.valueOf(Diag.userId(str)), Diag.userLabel(str)});
            }
        }
        return arrayList;
    }

    static String removeUser(Context context, int i, String str) {
        Throwable th = null;
        AdbManager adbManagerOpenSession;
        String str2 = BuildConfig.FLAVOR;
        try {
            adbManagerOpenSession = openSession(context);
            try {
                if (adbManagerOpenSession == null) {
                    String str3 = "Could not reach the phone over adb, so user " + i + " was not removed.";
                    if (adbManagerOpenSession != null) {
                        try {
                            adbManagerOpenSession.disconnect();
                        } catch (Throwable thc) {
                            Trace.swallow("Activator:379", thc);
                        }
                    }
                    return str3;
                }
                log(BuildConfig.FLAVOR);
                log("Removing user " + i + " (" + str + ") over adb ...");
                String strTrim = sh(adbManagerOpenSession, "pm remove-user " + i).trim();
                log("  pm remove-user " + i + ": " + (strTrim.isEmpty() ? "(no output)" : strTrim.replace("\n", " ")));
                if (!Diag.removedOk(strTrim)) {
                    log("  that did not remove it. Stopping the user first, then trying again:");
                    String strTrim2 = sh(adbManagerOpenSession, "am stop-user " + i).trim();
                    log("  am stop-user " + i + ": " + (strTrim2.isEmpty() ? "(no output)" : strTrim2.replace("\n", " ")));
                    sleep(800L);
                    String strTrim3 = sh(adbManagerOpenSession, "pm remove-user " + i).trim();
                    log("  pm remove-user " + i + " (second try): " + (strTrim3.isEmpty() ? "(no output)" : strTrim3.replace("\n", " ")));
                }
                log("  checking the phone again:");
                Diag.Info diag = Diag.parseDiag(sh(adbManagerOpenSession, "echo @@USERS; pm list users 2>&1; echo @@ACCOUNTS; dumpsys account 2>&1; echo @@OWNERS; dpm list-owners 2>&1; echo @@PACKAGE; dumpsys package com.tb.factoryreset 2>&1; echo @@PROV; settings get global device_provisioned 2>&1; echo @@SETUP; settings get secure user_setup_complete 2>&1; echo @@ADBWIFI; settings get global adb_wifi_enabled 2>&1; echo @@DEVSET; settings get global development_settings_enabled 2>&1; echo @@POLICY; dumpsys device_policy 2>&1 | head -120; echo @@GETOWNER; dpm get-device-owner 2>&1; echo @@ADVPROT; settings get global advanced_protection_mode 2>&1", 60000L));
                lastInfo = diag;
                logDiag(diag);
                boolean z = true;
                for (String str4 : diag.userLines) {
                    if (Diag.otherUser(str4) && Diag.userId(str4) == i) {
                        z = false;
                    }
                }
                if (z) {
                    String str5 = "User " + i + " (" + str + ") is gone. The phone check ran again; try ACTIVATE now.";
                    if (adbManagerOpenSession != null) {
                        try {
                            adbManagerOpenSession.disconnect();
                        } catch (Throwable th2) {
                            Trace.swallow("Activator:379", th2);
                        }
                    }
                    return str5;
                }
                String str6 = "The phone still lists user " + i + ". Its own message is in the log above; the manual path is Settings > Advanced features > Dual Messenger.";
                if (adbManagerOpenSession != null) {
                    try {
                        adbManagerOpenSession.disconnect();
                    } catch (Throwable th3) {
                        Trace.swallow("Activator:379", th3);
                    }
                }
                return str6;
            } catch (Throwable th4) {
                th = th4;
                try {
                    String simpleName = th.getClass().getSimpleName();
                    if (th.getMessage() != null) {
                        str2 = ": " + th.getMessage();
                    }
                    return "Removing the user failed: " + simpleName + str2;
                } finally {
                    if (adbManagerOpenSession != null) {
                        try {
                            adbManagerOpenSession.disconnect();
                        } catch (Throwable th5) {
                            Trace.swallow("Activator:379", th5);
                        }
                    }
                }
            }
        } catch (Throwable th6) {
            th = th6;
            adbManagerOpenSession = null;
        }
        return null;
    }

    static void logDiag(Diag.Info info) {
        StringBuilder sb = new StringBuilder("Phone check:");
        String str = "could not read";
        sb.append("\n  users: ").append(info.usersKnown ? String.valueOf(info.userCount) : "could not read");
        Iterator<String> it = info.userLines.iterator();
        while (it.hasNext()) {
            sb.append("\n    ").append(it.next());
        }
        if (info.accountKnown) {
            sb.append("\n  accounts: ").append(info.accountCount);
            if (!info.accountTypes.isEmpty()) {
                sb.append(" (types: ").append(Diag.join(info.accountTypes)).append(")");
            }
        } else {
            sb.append("\n  accounts: could not read");
        }
        sb.append("\n  device owner: ").append(info.ownerLine);
        if (!info.accountByUser.isEmpty()) {
            Iterator<String> it2 = info.accountByUser.iterator();
            while (it2.hasNext()) {
                sb.append("\n    in ").append(it2.next());
            }
        }
        sb.append("\n  profile owner: ").append(info.profileOwner ? info.profileOwnerLine : "none");
        sb.append("\n  advanced protection: ").append(info.advancedProtection);
        StringBuilder sbAppend = sb.append("\n  admin receiver in this APK: ");
        if (info.receiverPresent != null) {
            str = info.receiverPresent.booleanValue() ? "present" : "NOT FOUND";
        }
        sbAppend.append(str);
        sb.append("\n  device_provisioned=").append(info.provisioned).append("  user_setup_complete=").append(info.setup);
        sb.append("\n  wireless debugging=").append(info.adbWifi).append("  developer options=").append(info.devSettings);
        log(sb.toString());
    }

    static void logLogcat(AdbManager adbManager) {
        String strSh = sh(adbManager, "logcat -d -t 600");
        if (strSh.startsWith("!")) {
            log("Could not read the system log: " + strSh.substring(1));
            return;
        }
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        for (String str : strSh.split("\n")) {
            String strTrim = str.trim();
            if (!strTrim.isEmpty()) {
                String lowerCase = strTrim.toLowerCase();
                if (lowerCase.contains("devicepolicy") || lowerCase.contains("device owner") || lowerCase.contains("deviceowner") || lowerCase.contains("factoryreset") || lowerCase.contains("setdeviceowner")) {
                    if (strTrim.length() > 240) {
                        strTrim = strTrim.substring(0, 240) + "...";
                    }
                    linkedHashSet.add(strTrim);
                }
            }
        }
        if (linkedHashSet.isEmpty()) {
            log("The system log has no device-policy lines about this attempt.");
            return;
        }
        ArrayList arrayList = new ArrayList(linkedHashSet);
        int iMax = Math.max(0, arrayList.size() - 10);
        log("System log, last " + (arrayList.size() - iMax) + " device-policy line(s):");
        while (iMax < arrayList.size()) {
            log("  " + ((String) arrayList.get(iMax)));
            iMax++;
        }
    }

    /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:13:0x0048 -> B:36:0x006a). Please report as a decompilation issue!!! */
    static void logPreflight(Context context) {
        boolean z;
        log("Phone check, read on the phone itself:");
        boolean z2 = true;
        try {
            UserManager userManager = (UserManager) context.getSystemService("user");
            if (userManager != null) {
                List<UserHandle> userProfiles = userManager.getUserProfiles();
                log("  profiles of this user: " + userProfiles.size() + (userProfiles.size() > 1 ? "  (a work profile or clone is present, which blocks device owner)" : BuildConfig.FLAVOR));
            } else {
                log("  profiles of this user: could not read");
            }
        } catch (Throwable th) {
            log("  profiles of this user: could not read (" + th.getClass().getSimpleName() + ")");
        }
        try {
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService("device_policy");
            ComponentName componentName = new ComponentName(context, (Class<?>) AdminReceiver.class);
            if (devicePolicyManager != null && devicePolicyManager.isDeviceOwnerApp(context.getPackageName())) {
                z = true;
            } else {
                z = false;
            }
            log("  this app is device owner now: " + z);
            if (devicePolicyManager == null || !devicePolicyManager.isAdminActive(componentName)) {
                z2 = false;
            }
            log("  this app's admin component is active: " + z2);
        } catch (Throwable th2) {
            log("  device owner state: could not read (" + th2.getClass().getSimpleName() + ")");
        }
        try {
            log("  device_provisioned=" + Settings.Global.getInt(context.getContentResolver(), "device_provisioned", -1) + "  user_setup_complete=" + Settings.Secure.getInt(context.getContentResolver(), "user_setup_complete", -1));
        } catch (Throwable th3) {
            log("  provisioned flags: could not read (" + th3.getClass().getSimpleName() + ")");
        }
        log("  developer options=" + Wireless.devOptions(context) + "  wireless debugging=" + Wireless.isOn(context) + "  this app can switch it on by itself=" + Wireless.canWrite(context));
        log("  accounts: read over adb below (Android does not let an app list them without a permission this one does not ask for)");
    }

    static boolean runPair(Context context, int i, String str) {
        String str2 = BuildConfig.FLAVOR;
        log(BuildConfig.FLAVOR);
        log("--- PAIR ---");
        if (i <= 0) {
            log("[1/4] Pairing port: NOT FOUND");
            return fail("the app has not seen the pairing port", "Open Settings > Developer options > Wireless debugging, tap 'Pair device with pairing code', wait two seconds, then tap PAIR. You can also type the port shown in that popup.");
        }
        step(1, 4, "Pairing port", String.valueOf(i));
        if (str == null || str.trim().isEmpty()) {
            step(2, 4, "Pairing code", "NOT ENTERED");
            return fail("no pairing code was entered", "Type the 6-digit code shown in the pairing popup into the notification and submit it.");
        }
        step(2, 4, "Pairing code", str.trim().length() + " digits entered");
        try {
            Adb.suspend();
            AdbManager adbManager = AdbManager.get(context);
            try {
                adbManager.disconnect();
            } catch (Throwable th) {
                Trace.swallow("Activator:486", th);
            }
            log("  pairing on 127.0.0.1:" + i + " ...");
            boolean zPair = adbManager.pair("127.0.0.1", i, str.trim());
            try {
                adbManager.disconnect();
            } catch (Throwable th2) {
                Trace.swallow("Activator:489", th2);
            }
            step(3, 4, "Pairing", zPair ? "accepted by the phone" : "refused");
            if (!zPair) {
                boolean zFail = fail("the phone refused the pairing", "Check that the code matches the popup and that the popup is still open, then tap PAIR again. The pairing port changes every time that popup is opened, so use the port it shows now.");
                Adb.resume();
                return zFail;
            }
            setPaired(context, true);
            stopPairingWatch();
            Runnable runnable = pairedListener;
            if (runnable != null) {
                UI.post(runnable);
            }
            step(4, 4, "Saved on this phone", "yes. ACTIVATE reuses it, so the code is never needed again.");
            log("RESULT: paired. Return to Connection; it will reconnect automatically if Wireless debugging is on.");
            Adb.resume();
            return true;
        } catch (Throwable th3) {
            try {
                String simpleName = th3.getClass().getSimpleName();
                if (th3.getMessage() != null) {
                    str2 = ": " + th3.getMessage();
                }
                step(3, 4, "Pairing", "error: " + simpleName + str2);
                return fail("the pairing step threw an error: " + th3.getClass().getSimpleName(), "Tap PAIR again. If it repeats, open LOG, tap Copy and paste it here.");
            } finally {
                Adb.resume();
            }
        }
    }

    /* JADX WARN: Type inference failed for: r17v0 */
    /* JADX WARN: Type inference failed for: r17v1, types: [boolean] */
    /* JADX WARN: Type inference failed for: r17v4 */
    static boolean runActivate(Context context, int i) {
        int r17;
        int iDiscover;
        String str;
        boolean z;
        String str2 = BuildConfig.FLAVOR;
        log(BuildConfig.FLAVOR);
        log("--- ACTIVATE ---");
        stopPairingWatch();
        needAccountsFix = false;
        Adb.suspend();
        try {
            AdbManager adbManager = AdbManager.get(context);
            try {
                adbManager.disconnect();
            } catch (Throwable th) {
                Trace.swallow("Activator:524", th);
            }
            logPreflight(context);
            int iWifiState = Wireless.wifiState(context);
            if (iWifiState == 0) {
                for (int i2 = 0; i2 < 4 && Wireless.wifiState(context) == 0; i2++) {
                    sleep(1000L);
                }
                iWifiState = Wireless.wifiState(context);
            }
            String strIp = Wireless.ip(context);
            boolean z2 = true;
            step(1, 7, "Wi-Fi", iWifiState == 1 ? "connected" + (strIp == null ? BuildConfig.FLAVOR : " (" + strIp + ")") : iWifiState == 0 ? "NOT connected. Wireless debugging runs over Wi-Fi, so this may fail; trying anyway" : "could not be read. Trying anyway");
            if (!Wireless.devOptions(context)) {
                log("  note: Developer options look off. Android only starts adb when they are on (About phone > Build number, seven taps).");
            }
            boolean zCanWrite = Wireless.canWrite(context);
            boolean zIsOn = Wireless.isOn(context);
            if (zIsOn || !zCanWrite) {
                r17 = 1;
            } else {
                log("  switching Wireless debugging on ...");
                Wireless.setOn(context, true);
                int i3 = 0;
                while (true) {
                    z = z2;
                    if (i3 >= 24 || Wireless.isOn(context)) {
                        break;
                    }
                    sleep(250L);
                    i3++;
                    z2 = z;
                }
                zIsOn = Wireless.isOn(context);
                r17 = z ? 1 : 0;
            }
            step(2, 7, "Wireless debugging", (zIsOn ? "on" : "off") + (zCanWrite ? " (this app can switch it: yes)" : " (this app cannot switch it on yet)"));
            if (!zIsOn && !zCanWrite) {
                boolean zFail = fail("Wireless debugging is off and this app has no permission to switch it on", "Turn it on by hand once: Settings > Developer options > Wireless debugging. Then tap ACTIVATE. From the first successful connection the app can switch it on by itself.");
                Adb.resume();
                return zFail;
            }
            if (!zIsOn) {
                boolean zFail2 = fail("Wireless debugging did not stay on", "Turn it on in Settings > Developer options > Wireless debugging and tap ACTIVATE again. Android switches it off whenever Wi-Fi drops or the network changes.");
                Adb.resume();
                return zFail2;
            }
            if (i > 0) {
                step(3, 7, "Connect port", i + " (typed by hand)");
                iDiscover = i;
            } else {
                iDiscover = discover(context, zCanWrite);
                step(3, 7, "Connect port", iDiscover > 0 ? iDiscover + " (found by mDNS)" : "NOT FOUND");
            }
            if (iDiscover <= 0) {
                boolean zFail3 = fail("the phone is not advertising its Wireless debugging port", "Open Settings > Developer options > Wireless debugging and read the port there (like 192.168.1.20:37123). Type the number after the colon in the field above and tap ACTIVATE. Turning that switch off and on again also gives a fresh port.");
                Adb.resume();
                return zFail3;
            }
            connectPort = iDiscover;
            try {
                boolean zConnect = adbManager.connect("127.0.0.1", iDiscover);
                step(4, 7, "Connection", (zConnect ? new StringBuilder().append("connected to 127.0.0.1:").append(iDiscover) : new StringBuilder().append("FAILED to 127.0.0.1:").append(iDiscover)).toString());
                if (!zConnect) {
                    boolean zFail4 = fail("the phone advertised port " + iDiscover + " but the connection was refused", "Wireless debugging may have restarted on a new port. Tap ACTIVATE again, or type the current port from the Wireless debugging screen.");
                    Adb.resume();
                    return zFail4;
                }
                if (Wireless.canWrite(context)) {
                    step(5, 7, "WRITE_SECURE_SETTINGS", "already granted");
                } else {
                    String strTrim = sh(adbManager, "pm grant com.tb.factoryreset android.permission.WRITE_SECURE_SETTINGS").trim();
                    for (int i4 = 0; i4 < 12 && !Wireless.canWrite(context); i4++) {
                        sleep(250L);
                    }
                    if (Wireless.canWrite(context)) {
                        str = "granted";
                    } else {
                        str = "not granted" + (strTrim.isEmpty() ? " (the shell said nothing)" : " (" + strTrim.replace("\n", " ") + ")");
                    }
                    step(5, 7, "WRITE_SECURE_SETTINGS", str);
                }
                log("[6/7] Phone check over adb:");
                Diag.Info infoDiagnose = diagnose(adbManager, context, iDiscover);
                logDiag(infoDiagnose);
                List<String[]> listBlockers = Diag.blockers(infoDiagnose);
                needAccountsFix = false;
                Iterator<String[]> it = listBlockers.iterator();
                while (it.hasNext()) {
                    if (it.next()[0].contains("account")) {
                        needAccountsFix = r17 != 0;
                    }
                }
                if (!listBlockers.isEmpty()) {
                    log("  this will be refused until every one of these is cleared:");
                    int i5 = 0;
                    while (i5 < listBlockers.size()) {
                        int i6 = i5 + 1;
                        log("    " + i6 + ") " + listBlockers.get(i5)[0]);
                        log("       what to do: " + listBlockers.get(i5)[r17]);
                        i5 = i6;
                    }
                    log("  running the command anyway so the phone's own message is recorded below.");
                }
                log("[7/7] Command: dpm set-device-owner com.tb.factoryreset/.AdminReceiver");
                String strTrim2 = sh(adbManager, CMD).trim();
                log("  raw output: " + (strTrim2.isEmpty() ? "(nothing at all: the shell returned no text)" : strTrim2.replace("\n", "\n  ")));
                if (strTrim2.toLowerCase().contains("success")) {
                    boolean zConfirmOwner = confirmOwner(context, adbManager);
                    Adb.resume();
                    return zConfirmOwner;
                }
                log("  that form did not succeed. Trying the same command with --user 0:");
                log("  Command: dpm set-device-owner --user 0 com.tb.factoryreset/.AdminReceiver");
                String strTrim3 = sh(adbManager, CMD_USER0).trim();
                log("  raw output: " + (strTrim3.isEmpty() ? "(nothing at all: the shell returned no text)" : strTrim3.replace("\n", "\n  ")));
                if (strTrim3.toLowerCase().contains("success")) {
                    boolean zConfirmOwner2 = confirmOwner(context, adbManager);
                    Adb.resume();
                    return zConfirmOwner2;
                }
                log("  reading the system log for the phone's own reason ...");
                logLogcat(adbManager);
                String[] strArrAfterFailure = Diag.afterFailure(infoDiagnose, strTrim2 + " " + strTrim3);
                if (strArrAfterFailure[0].contains("account")) {
                    needAccountsFix = r17 != 0;
                }
                String str3 = strArrAfterFailure[0];
                String strFriendly = strArrAfterFailure != null ? strArrAfterFailure[r17] : null;
                if (strFriendly == null) {
                    strFriendly = friendly(strTrim2);
                }
                if (strFriendly == null) {
                    strFriendly = friendly(strTrim3);
                }
                if (strFriendly == null) {
                    strFriendly = "Open LOG, tap Copy and paste it here; it has the phone's own message. The same command from a PC over USB shows the full error: adb shell dpm set-device-owner com.tb.factoryreset/.AdminReceiver";
                }
                boolean zFail5 = fail(str3, strFriendly + " The pairing is kept, so you will not need the pairing code again.");
                Adb.resume();
                return zFail5;
            } catch (AdbPairingRequiredException e) {
                setPaired(context, false);
                step(4, 7, "Connection", "refused: the phone does not trust this app any more");
                boolean zFail6 = fail("the phone asks for pairing again", "Tap PAIR and type the code from the pairing popup. Android forgets a pairing after 'Revoke USB debugging authorizations' or when Wireless debugging is reset.");
                Adb.resume();
                return zFail6;
            }
        } catch (Throwable th2) {
            try {
                String simpleName = th2.getClass().getSimpleName();
                if (th2.getMessage() != null) {
                    str2 = ": " + th2.getMessage();
                }
                return fail("the app hit an unexpected error: " + simpleName + str2, "Tap ACTIVATE again. If it happens again, open LOG, tap Copy and paste it here.");
            } finally {
                Adb.resume();
            }
        }
    }

    static boolean confirmOwner(Context context, AdbManager adbManager) {
        log("  the command reported success. Confirming with the phone ...");
        String strTrim = sh(adbManager, "dpm list-owners").trim();
        log("  dpm list-owners: " + (strTrim.isEmpty() ? "(no output)" : strTrim.replace("\n", " ")));
        boolean z = false;
        try {
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService("device_policy");
            if (devicePolicyManager != null && devicePolicyManager.isDeviceOwnerApp(context.getPackageName())) {
                z = true;
            }
        } catch (Throwable th) {
            Trace.swallow("Activator:662", th);
        }
        log("  this app reports device owner: " + z);
        try {
            adbManager.disconnect();
        } catch (Throwable th2) {
            Trace.swallow("Activator:664", th2);
        }
        if (!z) {
            return fail("the command said success but this app does not see itself as device owner", "Close the app completely and open it again. If it still says not active, open LOG, tap Copy and paste it here.");
        }
        log("RESULT: Device Owner is active on this phone.");
        log("Wireless debugging is still on; turn it off from this screen when you are done.");
        return true;
    }
}
