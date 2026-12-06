package com.tb.factoryreset;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Probe {
    static final String P_AT = "probe_at";
    static final String P_RATE = "probe_rate";
    static final String P_RATE_CMD = "probe_rate_cmd";
    static final String P_ROUTE = "probe_route";
    static final String P_TEXT = "probe_text";
    static final String P_TOUCH = "probe_touch";
    static final String P_UINPUT = "probe_uinput";

    private Probe() {
    }

    static SharedPreferences p(Context context) {
        return GameBoost.p(context);
    }

    static String text(Context context) {
        return p(context).getString(P_TEXT, BuildConfig.FLAVOR);
    }

    static String at(Context context) {
        return p(context).getString(P_AT, BuildConfig.FLAVOR);
    }

    static String route(Context context) {
        return p(context).getString(P_ROUTE, BuildConfig.FLAVOR);
    }

    static String touch(Context context) {
        return p(context).getString(P_TOUCH, BuildConfig.FLAVOR);
    }

    static String uinput(Context context) {
        return p(context).getString(P_UINPUT, BuildConfig.FLAVOR);
    }

    static String rate(Context context) {
        return p(context).getString(P_RATE, BuildConfig.FLAVOR);
    }

    static boolean tested(Context context) {
        return !text(context).isEmpty();
    }

    static String summary(Context context) {
        if (!tested(context)) {
            return "not tested yet. Run the mapping test in GAMING.";
        }
        return "touchscreen " + touch(context) + ", uinput " + uinput(context) + ", route " + route(context) + ", rate " + rate(context) + " (tested " + at(context) + ")";
    }

    static String run(Context context) {
        String strTrim;
        String str = null;
        int i = 0;
        long j = 0L;
        int i2 = 0;
        String str2 = null;
        char c;
        String str3;
        long j2;
        int i3;
        String str4;
        char c2;
        String str5;
        AdbManager adbManager = Adb.get(context);
        if (!Shell.ready(adbManager)) {
            return "No adb connection: " + Adb.lastError;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("who the shell is: ").append(Shell.run(adbManager, "id").trim()).append('\n');
        sb.append("SELinux: ").append(Shell.run(adbManager, "getenforce").trim()).append('\n');
        String strTrim2 = Shell.run(adbManager, "pm path " + context.getPackageName()).trim();
        int iIndexOf = strTrim2.indexOf(58);
        String str6 = BuildConfig.FLAVOR;
        try {
            strTrim = Shell.run(adbManager, "CLASSPATH=" + (iIndexOf >= 0 ? strTrim2.substring(iIndexOf + 1).trim() : BuildConfig.FLAVOR) + " app_process /system/bin com.tb.factoryreset.ShellProbe 2>&1", 30000L).trim();
            while (true) {
                str2 = str;
                if (i >= 3) {
                    break;
                }
                long jNanoTime = System.nanoTime();
                String str7 = str6;
                String strTrim3 = Shell.run(adbManager, "input tap 1 1 2>&1; echo rc=$?", 12000L).trim();
                long jNanoTime2 = System.nanoTime() - jNanoTime;
                long j3 = j;
                long j4 = jNanoTime2 / 1000000;
                long j5 = j3 + j4;
                if (strTrim3.contains("rc=0")) {
                    i2++;
                }
                StringBuilder sbAppend = sb.append("  input tap: ").append(j4).append(" ms");
                if (strTrim3.contains("rc=0")) {
                    str5 = str7;
                    c2 = '\n';
                } else {
                    c2 = '\n';
                    str5 = " (" + strTrim3.replace('\n', ' ') + ")";
                }
                sbAppend.append(str5).append(c2);
                i++;
                str = str2;
                j = j5;
                str6 = str7;
            }
        } catch (Throwable th) {
            strTrim = "app_process could not be started: " + th.getClass().getSimpleName();
        }
        sb.append(strTrim).append('\n');
        str = "\n";
        String strTrim4 = "unknown";
        String strTrim5 = "unknown";
        for (String str8 : strTrim.split("\n")) {
            String strTrim6 = str8.trim();
            if (strTrim6.startsWith("touchscreen: ")) {
                strTrim5 = strTrim6.substring("touchscreen: ".length()).trim();
            }
        }
        for (String str9 : strTrim.split("\n")) {
            if (str9.contains("/dev/uinput") || str9.contains("exists=")) {
                strTrim4 = str9.trim();
                break;
            }
        }
        sb.append("INPUT COMMAND ROUTE\n");
        i = 0;
        j = 0;
        i2 = 0;
        String str10 = str6;
        long j6 = j / ((long) 3);
        String str11 = i2 == 0 ? "the input command failed" : j6 + " ms per touch, about " + (j6 <= 0 ? 0L : Math.round(1000.0d / j6)) + " touches a second";
        sb.append("  ").append(str11).append('\n');
        long jNanoTime3 = System.nanoTime();
        String strTrim7 = Shell.run(adbManager, "input swipe 1 1 1 3 200 2>&1; echo rc=$?", 15000L).trim();
        StringBuilder sbAppend2 = sb.append("  input swipe (200 ms of movement inside one call): ").append((System.nanoTime() - jNanoTime3) / 1000000).append(" ms");
        if (strTrim7.contains("rc=0")) {
            str3 = str10;
            c = '\n';
        } else {
            c = '\n';
            str3 = " (" + strTrim7.replace('\n', ' ') + ")";
        }
        sbAppend2.append(str3).append(c);
        sb.append("SHIZUKU ROUTE\n");
        sb.append("  installed=").append(ShizukuState.installed(context)).append(", running=").append(ShizukuState.running()).append(", this app allowed=").append(ShizukuState.granted()).append(", uid=").append(ShizukuState.uid()).append('\n');
        if (ShizukuState.ready()) {
            long jNanoTime4 = System.nanoTime();
            i3 = 0;
            for (int i4 = 0; i4 < 5; i4++) {
                if (Shell.shizuku("input tap 1 1 2>&1; echo rc=$?", 12000L).trim().contains("rc=0")) {
                    i3++;
                }
            }
            long jNanoTime5 = ((System.nanoTime() - jNanoTime4) / 1000000) / 5;
            sb.append("  input tap through Shizuku: ").append(jNanoTime5).append(" ms per touch, ").append(i3).append(" of 5 accepted").append('\n');
            long jNanoTime6 = System.nanoTime();
            int i5 = 0;
            while (System.nanoTime() - jNanoTime6 < 1000000000 && i5 < 40) {
                long j7 = jNanoTime5;
                if (Shell.shizuku("input tap 1 1 2>&1; echo rc=$?", 8000L).contains("rc=0")) {
                    i5++;
                }
                jNanoTime5 = j7;
            }
            sb.append("  burst: ").append(i5).append(" touches accepted in one second").append('\n');
            j2 = jNanoTime5;
        } else {
            sb.append("  not usable now: ").append(ShizukuState.action(context)).append('\n');
            j2 = 0;
            i3 = 0;
        }
        String strTrim8 = str10;
        for (String str12 : strTrim.split(str2)) {
            if (str12.trim().startsWith("call returned:")) {
                strTrim8 = str12.trim();
            }
        }
        if (strTrim8.contains("true")) {
            str4 = "helper InputManager.injectInputEvent";
        } else if (i3 > 0) {
            str4 = "Shizuku (shell user), input command, " + j2 + " ms per touch";
        } else {
            str4 = i2 > 0 ? "the platform input command over adb" : "none yet";
        }
        sb.append("ROUTE\n  ").append(str4).append('\n');
        sb.append("  rate: ").append(str11).append('\n');
        sb.append("END\n");
        String string = sb.toString();
        p(context).edit().putString(P_TEXT, string).putString(P_AT, new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date())).putString(P_ROUTE, str4).putString(P_TOUCH, strTrim5).putString(P_UINPUT, strTrim4).putString(P_RATE, str11).putString(P_RATE_CMD, String.valueOf(j6)).commit();
        return string;
    }
}
