package com.tb.factoryreset;

import android.content.Context;
import android.provider.Settings;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class TouchGate {
    static final String KEY = "block_untrusted_touches";

    private TouchGate() {
    }

    static String direct(Context context) {
        try {
            String string = Settings.Global.getString(context.getContentResolver(), KEY);
            return string == null ? "null" : string.trim();
        } catch (Throwable th) {
            return null;
        }
    }

    static String throughShell(Context context) {
        try {
            AdbManager adbManager = Adb.get(context);
            if (!Shell.ready(adbManager)) {
                return null;
            }
            String strTrim = Shell.run(adbManager, "settings get global block_untrusted_touches 2>&1").trim();
            if (strTrim.isEmpty()) {
                return null;
            }
            return strTrim;
        } catch (Throwable th) {
            return null;
        }
    }

    static String value(Context context) {
        String strDirect = direct(context);
        if (strDirect != null && !strDirect.isEmpty()) {
            return strDirect;
        }
        String strThroughShell = throughShell(context);
        return strThroughShell == null ? BuildConfig.FLAVOR : strThroughShell;
    }

    static boolean isOff(Context context) {
        return "0".equals(value(context));
    }

    static String setOff(Context context) {
        String str = BuildConfig.FLAVOR;
        String strValue = value(context);
        try {
            AdbManager adbManager = Adb.get(context);
            if (!Shell.ready(adbManager)) {
                if (strValue.isEmpty()) {
                    strValue = "could not be read";
                }
                return "block_untrusted_touches: " + strValue + " - no adb and no Shizuku, so it cannot be changed from here.";
            }
            String strTrim = Shell.run(adbManager, "settings put global block_untrusted_touches 0 2>&1").trim();
            String strValue2 = value(context);
            if ("0".equals(strValue2)) {
                if (strValue.isEmpty()) {
                    strValue = "unknown";
                }
                return "block_untrusted_touches: was " + strValue + ", now 0 (read back).";
            }
            if (strValue.isEmpty()) {
                strValue = "unknown";
            }
            if (strValue2.isEmpty()) {
                strValue2 = "unreadable";
            }
            if (!strTrim.isEmpty()) {
                str = " - the phone said: " + strTrim.replace('\n', ' ');
            }
            return "block_untrusted_touches: was " + strValue + ", still " + strValue2 + " after setting it to 0" + str;
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() != null) {
                str = ": " + th.getMessage();
            }
            return "block_untrusted_touches: could not be set - " + simpleName + str;
        }
    }

    static String problem(Context context) {
        String strValue = value(context);
        if ("0".equals(strValue)) {
            return null;
        }
        if (strValue.isEmpty()) {
            return "Injected touches: the block_untrusted_touches setting could not be read, so it is not known whether Android will drop every touch this app injects.";
        }
        return "Injected touches are blocked: block_untrusted_touches is " + strValue + ", so Android drops a touch that lands in another app even when the injection itself worked. ACTIVATE, then REPAIR THE BRIDGE, sets it to 0.";
    }

    static String info(Context context) {
        String str;
        String strValue = value(context);
        if (strValue.isEmpty()) {
            return "block_untrusted_touches: not readable (no adb and no Shizuku, and this app has no secure-settings access)";
        }
        if ("0".equals(strValue)) {
            str = "injected touches are allowed to land in another app";
        } else {
            str = "1".equals(strValue) ? "injected touches are dropped in another app" : "unusual value, read as set";
        }
        return "block_untrusted_touches: " + strValue + " (" + str + ")";
    }
}
