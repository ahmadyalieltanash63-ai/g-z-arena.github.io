package com.tb.factoryreset;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Process;
import android.os.SystemClock;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Cpu {
    private static long prevTotal = -1;
    private static long prevIdle = -1;
    private static long prevCpuMs = -1;
    private static long prevWall = -1;
    private static volatile double lastOwn = -1.0d;
    private static volatile String lastTop = BuildConfig.FLAVOR;

    private Cpu() {
    }

    private static long[][] stat(AdbManager adbManager) throws Exception {
        String strRun = Shell.run(adbManager, "cat /proc/stat");
        if (strRun == null || strRun.trim().isEmpty()) {
            throw new RuntimeException("/proc/stat returned nothing");
        }
        ArrayList arrayList = new ArrayList();
        for (String str : strRun.split("\n")) {
            if (str.startsWith("cpu")) {
                String[] strArrSplit = str.trim().split("\\s+");
                if (strArrSplit.length >= 8) {
                    long[] jArr = new long[strArrSplit.length - 1];
                    for (int i = 1; i < strArrSplit.length; i++) {
                        jArr[i - 1] = Long.parseLong(strArrSplit[i]);
                    }
                    arrayList.add(jArr);
                }
            }
        }
        if (arrayList.isEmpty()) {
            throw new RuntimeException("no cpu lines in /proc/stat");
        }
        return (long[][]) arrayList.toArray(new long[0][]);
    }

    private static long total(long[] jArr) {
        long j = 0;
        for (int i = 0; i < Math.min(8, jArr.length); i++) {
            j += jArr[i];
        }
        return j;
    }

    private static long idle(long[] jArr) {
        return jArr[3] + jArr[4];
    }

    static synchronized double quick(AdbManager adbManager) {
        try {
            if (!Shell.ready(adbManager)) {
                return -1.0d;
            }
            long[][] jArrStat = stat(adbManager);
            long j = total(jArrStat[0]);
            long jIdle = idle(jArrStat[0]);
            long elapsedCpuTime = Process.getElapsedCpuTime();
            long jElapsedRealtime = SystemClock.elapsedRealtime();
            long j2 = prevTotal;
            long j3 = prevIdle;
            long j4 = prevCpuMs;
            long j5 = prevWall;
            if (j2 < 0 || j < j2) {
                Thread.sleep(500L);
                long[][] jArrStat2 = stat(adbManager);
                long j6 = total(jArrStat2[0]);
                long jIdle2 = idle(jArrStat2[0]);
                j2 = j;
                j = j6;
                j3 = jIdle;
                jIdle = jIdle2;
                j4 = elapsedCpuTime;
                j5 = jElapsedRealtime;
                elapsedCpuTime = Process.getElapsedCpuTime();
                jElapsedRealtime = SystemClock.elapsedRealtime();
            }
            prevTotal = j;
            prevIdle = jIdle;
            prevCpuMs = elapsedCpuTime;
            prevWall = jElapsedRealtime;
            long j7 = j - j2;
            long j8 = jIdle - j3;
            if (j7 <= 0) {
                return -1.0d;
            }
            lastOwn = jElapsedRealtime > j5 ? (((elapsedCpuTime - j4) * 100.0d) / (jElapsedRealtime - j5)) / ((double) Math.max(1, jArrStat.length - 1)) : -1.0d;
            return Math.max(0.0d, Math.min(100.0d, ((j7 - j8) * 100.0d) / j7));
        } catch (Throwable th) {
            return -1.0d;
        }
    }

    static String topNow() {
        return lastTop;
    }

    static String topRead(AdbManager adbManager) {
        try {
            if (!Shell.ready(adbManager)) {
                return BuildConfig.FLAVOR;
            }
            String strRun = Shell.run(adbManager, "top -b -n 1 -m 6", 6000L);
            Pattern patternCompile = Pattern.compile("^\\s*(\\d+)\\s+\\S+\\s+.*?\\s([RSDZTtIWX])\\s+(\\d+(?:\\.\\d+)?)\\s+(\\d+(?:\\.\\d+)?)\\s+(\\S+)\\s+(.+)$");
            StringBuilder sb = new StringBuilder();
            int i = 0;
            for (String str : strRun.split("\n")) {
                Matcher matcher = patternCompile.matcher(str);
                if (matcher.find()) {
                    String strTrim = matcher.group(6).trim();
                    if (!strTrim.startsWith("top") && !strTrim.startsWith("sh ") && !strTrim.equals("sh") && !strTrim.startsWith("ps ") && !strTrim.startsWith("grep") && !strTrim.startsWith("cat ") && !strTrim.startsWith("app_process") && !strTrim.contains("InputHelper")) {
                        if (strTrim.length() > 28) {
                            strTrim = strTrim.substring(0, 28);
                        }
                        int i2 = i + 1;
                        if (i > 0) {
                            sb.append(", ");
                        }
                        sb.append(strTrim).append(' ').append(Math.round(Double.parseDouble(matcher.group(3)))).append('%');
                        if (i2 >= 2) {
                            break;
                        }
                        i = i2;
                    }
                }
            }
            lastTop = sb.toString();
            return lastTop;
        } catch (Throwable th) {
            return BuildConfig.FLAVOR;
        }
    }

    static double ownShare() {
        return lastOwn;
    }

    static String sample(Context context, AdbManager adbManager) {
        Throwable th = null;
        String str;
        String str2;
        StringBuilder sb = new StringBuilder();
        if (!Shell.ready(adbManager)) {
            return "CPU load: not readable, no shell connection (" + (Adb.lastError == null ? "no adb and no Shizuku" : Adb.lastError) + ")";
        }
        try {
            long[][] jArrStat = stat(adbManager);
            long elapsedCpuTime = Process.getElapsedCpuTime();
            long jElapsedRealtime = SystemClock.elapsedRealtime();
            Thread.sleep(1200L);
            long[][] jArrStat2 = stat(adbManager);
            long elapsedCpuTime2 = Process.getElapsedCpuTime();
            long jElapsedRealtime2 = SystemClock.elapsedRealtime();
            int iMin = Math.min(jArrStat.length, jArrStat2.length);
            long j = total(jArrStat2[0]) - total(jArrStat[0]);
            long jIdle = idle(jArrStat2[0]) - idle(jArrStat[0]);
            if (j <= 0) {
                return "CPU load: not readable, /proc/stat did not move between two reads";
            }
            str = BuildConfig.FLAVOR;
            double d = ((j - jIdle) * 100.0d) / j;
            try {
                int i = iMin - 1;
                sb.append(String.format(Locale.US, "CPU load now: %.0f%% over %d cores\n", Double.valueOf(d), Integer.valueOf(i)));
                sb.append("Per core: ");
                int i2 = 1;
                while (i2 < iMin) {
                    StringBuilder sb2 = sb;
                    long j2 = total(jArrStat2[i2]) - total(jArrStat[i2]);
                    long j3 = elapsedCpuTime;
                    sb2.append(i2 - 1).append("=").append(j2 <= 0 ? "?" : String.format(Locale.US, "%.0f%%", Double.valueOf(((j2 - (idle(jArrStat2[i2]) - idle(jArrStat[i2]))) * 100.0d) / j2)));
                    if (i2 < i) {
                        sb2.append("  ");
                    }
                    i2++;
                    sb = sb2;
                    elapsedCpuTime = j3;
                    jElapsedRealtime = jElapsedRealtime;
                    jArrStat2 = jArrStat2;
                }
                StringBuilder sb3 = sb;
                sb3.append('\n');
                sb3.append(String.format(Locale.US, "This app's own share: %.1f%% of the whole processor\n", Double.valueOf((((elapsedCpuTime2 - elapsedCpuTime) * 100.0d) / Math.max(1L, jElapsedRealtime2 - jElapsedRealtime)) / ((double) Math.max(1, i)))));
                try {
                    String strRun = Shell.run(adbManager, "cat /sys/devices/system/cpu/cpu*/cpufreq/scaling_cur_freq");
                    if (strRun != null && !strRun.trim().isEmpty()) {
                        sb3.append("Clock (MHz) per core: ");
                        String[] strArrSplit = strRun.trim().split("\n");
                        int i3 = 0;
                        while (i3 < strArrSplit.length) {
                            try {
                                try {
                                    sb3.append(Long.parseLong(strArrSplit[i3].trim()) / 1000).append(i3 < strArrSplit.length + (-1) ? " " : str);
                                } catch (Throwable thc) {
                                    sb3.append("? ");
                                }
                            } catch (Throwable th2) {
                            }
                            i3++;
                        }
                        sb3.append('\n');
                    } else {
                        sb3.append("Clock: not readable (the kernel gave nothing)\n");
                    }
                } catch (Throwable th3) {
                    sb3.append("Clock: not readable (").append(th3.getClass().getSimpleName()).append(")\n");
                }
                return sb3.toString().trim();
            } catch (Throwable th4) {
                th = th4;
                String name = th.getClass().getName();
                if (th.getMessage() == null) {
                    str2 = str;
                } else {
                    str2 = " - " + th.getMessage();
                }
                return "CPU load: not readable: " + name + str2;
            }
        } catch (Throwable th5) {
            th = th5;
            str = BuildConfig.FLAVOR;
        }
        return null;
    }

    private static long freeMb(Context context) {
        try {
            ActivityManager activityManager = (ActivityManager) context.getSystemService("activity");
            ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
            activityManager.getMemoryInfo(memoryInfo);
            return memoryInfo.availMem / 1048576;
        } catch (Throwable th) {
            return -1L;
        }
    }

    static String optimize(Context context, AdbManager adbManager) {
        String strRun;
        String strRun2;
        StringBuilder sb = new StringBuilder();
        if (!Shell.ready(adbManager)) {
            return "Optimize: no shell connection, nothing was done (" + (Adb.lastError == null ? "no adb and no Shizuku" : Adb.lastError) + ")";
        }
        long jFreeMb = freeMb(context);
        sb.append("BEFORE\n").append(sample(context, adbManager)).append("\nFree RAM: ").append(jFreeMb < 0 ? "unreadable" : jFreeMb + " MB").append("\n\n");
        try {
            strRun = Shell.run(adbManager, GameBoost.closeBackgroundCmd());
        } catch (Throwable th) {
            strRun = "FAILED " + th.getClass().getName() + " - " + th.getMessage();
        }
        String str = strRun;
        try {
            strRun2 = Shell.run(adbManager, GameBoost.clearCacheCmd());
        } catch (Throwable th2) {
            strRun2 = "FAILED " + th2.getClass().getName() + " - " + th2.getMessage();
        }
        String strTrim = "done, no message";
        sb.append("Closed background apps (am kill-all): ").append((str == null || str.trim().isEmpty()) ? "done, no message" : str.trim()).append('\n');
        StringBuilder sbAppend = sb.append("Trimmed caches (pm trim-caches): ");
        if (strRun2 != null && !strRun2.trim().isEmpty()) {
            strTrim = strRun2.trim();
        }
        sbAppend.append(strTrim).append('\n');
        try {
            Thread.sleep(1500L);
        } catch (InterruptedException e) {
            Trace.swallow("Cpu.optimize", e);
        }
        long jFreeMb2 = freeMb(context);
        sb.append("\nAFTER\n").append(sample(context, adbManager)).append("\nFree RAM: ").append(jFreeMb2 >= 0 ? jFreeMb2 + " MB" : "unreadable").append('\n');
        if (jFreeMb >= 0 && jFreeMb2 >= 0) {
            long j = jFreeMb2 - jFreeMb;
            sb.append("\nFreed: ").append(j).append(" MB of RAM").append(j <= 0 ? " (Android had nothing more it could safely close)" : BuildConfig.FLAVOR).append('\n');
        }
        sb.append("CPU load is a moment-to-moment reading, so the two figures differ by what was running at each instant, not only by this action.");
        return sb.toString();
    }
}
