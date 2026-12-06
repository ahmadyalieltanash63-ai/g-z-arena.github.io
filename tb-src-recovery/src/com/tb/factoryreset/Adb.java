package com.tb.factoryreset;

import android.content.Context;
import android.os.Looper;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Adb {
    private static volatile AdbManager cached;
    private static final Object OPEN = new Object();
    static volatile String lastError = BuildConfig.FLAVOR;
    static volatile boolean connecting = false;
    static volatile long lastAttempt = 0;
    static volatile boolean suspended = false;

    private Adb() {
    }

    static boolean connected() {
        try {
            return cached != null && cached.isConnected();
        } catch (Throwable th) {
            return false;
        }
    }

    static AdbManager get(Context context) {
        String str;
        AdbManager adbManagerOpenSession;
        if (suspended) {
            lastError = "activation is running";
            return null;
        }
        if (connected()) {
            return cached;
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            lastError = connecting ? "the adb session is being opened now; the screen shows the last known state" : "the adb session is opened off the UI thread; what is shown is the last known state";
            return null;
        }
        if (!Activator.isPaired(context) && !Wireless.canWrite(context) && !Wireless.isOn(context)) {
            lastError = "not paired yet, Wireless debugging is off and the app cannot switch it on: pair once on the Connection screen";
            return null;
        }
        synchronized (OPEN) {
            if (suspended) {
                lastError = "activation is running";
                return null;
            }
            if (connected()) {
                return cached;
            }
            connecting = true;
            lastAttempt = System.currentTimeMillis();
            lastError = BuildConfig.FLAVOR;
            long jCount = Log.count();
            try {
                adbManagerOpenSession = Activator.openSession(context);
            } catch (Throwable th) {
                String simpleName = th.getClass().getSimpleName();
                if (th.getMessage() == null) {
                    str = BuildConfig.FLAVOR;
                } else {
                    str = ": " + th.getMessage();
                }
                lastError = simpleName + str;
                adbManagerOpenSession = null;
            }
            connecting = false;
            if (!Shell.ready(adbManagerOpenSession)) {
                if (lastError.isEmpty()) {
                    lastError = reasonSince(jCount);
                }
                cached = null;
                return null;
            }
            cached = adbManagerOpenSession;
            grantWrite(context, adbManagerOpenSession);
            return adbManagerOpenSession;
        }
    }

    static String run(Context context, String str) {
        AdbManager adbManager = get(context);
        if (!Shell.ready(adbManager)) {
            return null;
        }
        String strTrim = Shell.run(adbManager, str).trim();
        if (!connected()) {
            try {
                cached = null;
                adbManager.disconnect();
            } catch (Throwable th) {
                Trace.swallow("Adb:59", th);
            }
            AdbManager adbManager2 = get(context);
            if (Shell.ready(adbManager2)) {
                return Shell.run(adbManager2, str).trim();
            }
            return null;
        }
        return strTrim;
    }

    static String repairStale() {
        long jCurrentTimeMillis = System.currentTimeMillis();
        StringBuilder sb = new StringBuilder();
        if (connecting && lastAttempt > 0 && jCurrentTimeMillis - lastAttempt > 90000) {
            long j = (jCurrentTimeMillis - lastAttempt) / 1000;
            connecting = false;
            lastError = "a session attempt was left open for " + j + " s and was cleared";
            sb.append("An adb session attempt had been open for ").append(j).append(" s and was cleared. ");
        }
        if (cached != null && !connected()) {
            cached = null;
            sb.append("A cached adb session that was no longer connected was dropped. ");
        }
        return sb.toString().trim();
    }

    static boolean autoConnectDue() {
        return (connected() || connecting || System.currentTimeMillis() - lastAttempt <= 60000) ? false : true;
    }

    static void adopt(AdbManager adbManager) {
        if (adbManager == null) {
            return;
        }
        cached = adbManager;
        lastError = BuildConfig.FLAVOR;
        connecting = false;
        lastAttempt = System.currentTimeMillis();
    }

    static void suspend() {
        suspended = true;
        drop();
    }

    static void resume() {
        suspended = false;
    }

    static void drop() {
        try {
            if (cached != null) {
                cached.disconnect();
            }
        } catch (Throwable th) {
            Trace.swallow("Adb:77", th);
        }
        cached = null;
    }

    static String statusLine(Context context) {
        if (connected()) {
            return "adb: connected. The adb items below work.";
        }
        if (connecting) {
            return "adb: connecting ...";
        }
        if (!Activator.isPaired(context)) {
            return "adb: not paired yet. Settings > Activate on this phone > PAIR once, then come back here.";
        }
        if (!Wireless.wifiConnected(context)) {
            return "adb: no Wi-Fi. Connect to a Wi-Fi network; Wireless debugging needs one.";
        }
        if (!Wireless.isOn(context) && !Wireless.canWrite(context)) {
            return "adb: Wireless debugging is off and the app cannot switch it on yet. Turn it on in Developer options, or run ACTIVATE once.";
        }
        if (lastError.isEmpty()) {
            return "adb: not connected yet. Tap Connect now.";
        }
        return "adb: not connected - " + lastError;
    }

    private static void grantWrite(Context context, AdbManager adbManager) {
        try {
            if (Wireless.canWrite(context)) {
                return;
            }
            String strTrim = Shell.run(adbManager, "pm grant " + context.getPackageName() + " android.permission.WRITE_SECURE_SETTINGS").trim();
            if (Wireless.canWrite(context)) {
                Activator.log("The app granted itself WRITE_SECURE_SETTINGS over adb: display and animation settings now change without asking.");
            } else if (!strTrim.isEmpty()) {
                Activator.log("Granting WRITE_SECURE_SETTINGS said: " + strTrim);
            }
        } catch (Throwable th) {
            Activator.log("Granting WRITE_SECURE_SETTINGS failed: " + th.getClass().getSimpleName());
        }
    }

    private static String reasonSince(long j) {
        try {
            String strTrim = Log.lastSince(j).trim();
            if (strTrim.isEmpty()) {
                return "no connection";
            }
            String[] strArrSplit = strTrim.split("\n");
            return strArrSplit[strArrSplit.length - 1].trim();
        } catch (Throwable th) {
            return "no connection";
        }
    }
}
