package com.tb.factoryreset;

import android.app.ActivityManager;
import android.app.NotificationManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.hardware.display.DisplayManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Display;
import android.view.WindowManager;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bouncycastle.asn1.x509.DisplayText;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class GameBoost {
    static final String NAT_KEY = "touchpad_natural_scrolling";
    private static final String PREFS = "gameboost";
    static final String SPEED_KEY = "pointer_speed";
    private static WifiManager.WifiLock lock;
    static final String[] ANIM_KEYS = {"window_animation_scale", "transition_animation_scale", "animator_duration_scale"};
    static final String[] OPT_KEYS = {"wifi", "dnd", "anim", "perf", "downscale", "stop"};
    static final String[] OPT_LABELS = {"Wi-Fi low-latency lock", "Do Not Disturb", "Animation scales off", "Performance mode (adb)", "Lower render resolution (adb)", "Free the background (adb)"};
    private static volatile String cachedLayer = null;
    private static volatile String cachedLayerPkg = null;
    static final String[][] LAUNCH_ACTIONS = {new String[]{"close", "Close background apps (am kill-all)"}, new String[]{"cache", "Trim app caches (pm trim-caches)"}, new String[]{"perf", "Game Mode: performance for the game"}, new String[]{"standby", "Keep the game out of App Standby and Doze"}};
    static final String[] MAP_TYPE = {"hold a touch", "quick tap", "swipe", "drag and hold", "recoil pull"};
    static final int[] STR_STEPS = {60, 100, 140, 180, 220, 280, 360, 460};

    GameBoost() {
    }

    static SharedPreferences p(Context context) {
        return context.getSharedPreferences(PREFS, 0);
    }

    static void ensureDefaults(Context context) {
        try {
            SharedPreferences sharedPreferencesP = p(context);
            if (sharedPreferencesP.getBoolean("optinit3", false)) {
                return;
            }
            sharedPreferencesP.edit().putBoolean("wifi", true).putBoolean("dnd", true).putBoolean("anim", true).putBoolean("perf", true).putBoolean("downscale", false).putBoolean("stop", false).putBoolean("optinit3", true).commit();
        } catch (Throwable th) {
            Trace.swallow("GameBoost:56", th);
        }
    }

    static String game(Context context) {
        return p(context).getString("game", BuildConfig.FLAVOR);
    }

    static String lastFront(Context context) {
        return p(context).getString("lastfront", BuildConfig.FLAVOR);
    }

    static void setLastFront(Context context, String str) {
        if (str == null || str.isEmpty() || str.equals(lastFront(context))) {
            return;
        }
        p(context).edit().putString("lastfront", str).commit();
    }

    static void setGame(Context context, String str) {
        p(context).edit().putString("game", str).commit();
    }

    static String host(Context context) {
        return p(context).getString("host", "8.8.8.8");
    }

    static int port(Context context) {
        return p(context).getInt("port", 53);
    }

    static void setHost(Context context, String str, int i) {
        p(context).edit().putString("host", str).putInt("port", i).commit();
    }

    static boolean opt(Context context, String str) {
        return p(context).getBoolean(str, false);
    }

    static void setOpt(Context context, String str, boolean z) {
        p(context).edit().putBoolean(str, z).commit();
    }

    static boolean active(Context context) {
        return p(context).getBoolean("active", false);
    }

    static void setActive(Context context, boolean z) {
        p(context).edit().putBoolean("active", z).commit();
    }

    static String wifiLock(Context context, boolean z) {
        String str;
        try {
            WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService("wifi");
            if (wifiManager == null) {
                return "no Wi-Fi service";
            }
            if (z) {
                if (lock == null) {
                    lock = wifiManager.createWifiLock(4, "tb:game");
                }
                if (!lock.isHeld()) {
                    lock.acquire();
                }
                return lock.isHeld() ? "on" : "failed";
            }
            if (lock == null || !lock.isHeld()) {
                return "off";
            }
            lock.release();
            return "off";
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = ": " + th.getMessage();
            }
            return "failed: " + simpleName + str;
        }
    }

    static boolean dndAllowed(Context context) {
        try {
            NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
            return notificationManager != null && notificationManager.isNotificationPolicyAccessGranted();
        } catch (Throwable th) {
            return false;
        }
    }

    static String dnd(Context context, boolean z) {
        String str;
        try {
            NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
            if (notificationManager == null) {
                return "no notification service";
            }
            if (!notificationManager.isNotificationPolicyAccessGranted()) {
                return "needs access";
            }
            int i = z ? 2 : 1;
            notificationManager.setInterruptionFilter(i);
            int currentInterruptionFilter = notificationManager.getCurrentInterruptionFilter();
            if (currentInterruptionFilter != i) {
                return "the phone kept " + dndName(currentInterruptionFilter);
            }
            return z ? "priority only" : "back to normal";
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = ": " + th.getMessage();
            }
            return "failed: " + simpleName + str;
        }
    }

    static int dndFilter(Context context) {
        try {
            NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
            if (notificationManager == null) {
                return 0;
            }
            return notificationManager.getCurrentInterruptionFilter();
        } catch (Throwable th) {
            return 0;
        }
    }

    static String dndName(int i) {
        if (i == 1) {
            return "everything comes through";
        }
        if (i == 2) {
            return "priority only";
        }
        if (i == 3) {
            return "total silence";
        }
        return i == 4 ? "alarms only" : "unknown (" + i + ")";
    }

    static String dndSet(Context context, int i) {
        String str;
        String str2;
        try {
            NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
            if (notificationManager == null) {
                return "no notification service";
            }
            if (!notificationManager.isNotificationPolicyAccessGranted()) {
                return "needs access";
            }
            notificationManager.setInterruptionFilter(i);
            int currentInterruptionFilter = notificationManager.getCurrentInterruptionFilter();
            String strDndName = dndName(currentInterruptionFilter);
            if (currentInterruptionFilter == i) {
                str2 = " (put back as it was)";
            } else {
                str2 = " (the phone kept " + dndName(currentInterruptionFilter) + ")";
            }
            return strDndName + str2;
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = ": " + th.getMessage();
            }
            return "failed: " + simpleName + str;
        }
    }

    static int dndPrior(Context context) {
        return p(context).getInt("dnd_prior", -1);
    }

    static void setDndPrior(Context context, int i) {
        p(context).edit().putInt("dnd_prior", i).commit();
    }

    static String dndBegin(Context context) {
        int iDndFilter = dndFilter(context);
        if (!dndByApp(context) || dndPrior(context) < 0) {
            setDndPrior(context, iDndFilter);
        }
        boolean z = true;
        String strDnd = dnd(context, true);
        int iDndFilter2 = dndFilter(context);
        if (!"priority only".equals(strDnd) && (iDndFilter2 == iDndFilter || iDndFilter2 == 0)) {
            z = false;
        }
        setDndByApp(context, z);
        return strDnd + " (the phone was on " + dndName(dndPrior(context)) + "; that is what comes back when you leave)";
    }

    static String dndRestoreOpen(Context context) {
        if (!dndByApp(context)) {
            return BuildConfig.FLAVOR;
        }
        int iDndPrior = dndPrior(context);
        String strDndRestore = dndRestore(context);
        if (strDndRestore.contains("kept") || strDndRestore.contains("needs access") || strDndRestore.startsWith("failed")) {
            setDndPrior(context, iDndPrior);
        } else {
            setDndByApp(context, false);
        }
        return strDndRestore;
    }

    static String dndRestore(Context context) {
        int iDndPrior = dndPrior(context);
        setDndPrior(context, -1);
        return iDndPrior <= 0 ? dnd(context, false) : dndSet(context, iDndPrior);
    }

    static String animCmd(boolean z) {
        String str = z ? "0" : "1";
        return "settings put global window_animation_scale " + str + "; settings put global transition_animation_scale " + str + "; settings put global animator_duration_scale " + str;
    }

    static float animValue(Context context) {
        try {
            float f = Settings.Global.getFloat(context.getContentResolver(), ANIM_KEYS[0], 1.0f);
            for (String str : ANIM_KEYS) {
                if (Math.abs(Settings.Global.getFloat(context.getContentResolver(), str, 1.0f) - f) > 0.001f) {
                    return -1.0f;
                }
            }
            return f;
        } catch (Throwable th) {
            return -1.0f;
        }
    }

    static String animLabel(Context context) {
        float fAnimValue = animValue(context);
        if (fAnimValue < 0.0f) {
            return "the three settings disagree";
        }
        if (Math.abs(fAnimValue) < 0.001f) {
            return "off (0)";
        }
        if (Math.abs(fAnimValue - 0.5f) < 0.001f) {
            return "0.5x";
        }
        if (Math.abs(fAnimValue - 1.0f) < 0.001f) {
            return "1x (normal)";
        }
        return (fAnimValue == ((float) Math.round(fAnimValue)) ? String.valueOf((int) fAnimValue) : String.valueOf(fAnimValue)) + "x";
    }

    static String animSet(Context context, float f) {
        setAnimTarget(context, f);
        if (!Wireless.canWrite(context)) {
            return "needs the adb permission: run ACTIVATE once and the app can change this by itself";
        }
        try {
            for (String str : ANIM_KEYS) {
                Settings.Global.putFloat(context.getContentResolver(), str, f);
            }
            float fAnimValue = animValue(context);
            if (fAnimValue < 0.0f || Math.abs(fAnimValue - f) >= 0.001f) {
                return "the phone kept its own value; change it in Developer options > Animator duration scale";
            }
            setAnimTarget(context, f);
            return null;
        } catch (Throwable th) {
            return "failed: " + th.getClass().getSimpleName() + (th.getMessage() == null ? BuildConfig.FLAVOR : ": " + th.getMessage());
        }
    }

    static void setAnimTarget(Context context, float f) {
        p(context).edit().putFloat("animtarget", f).commit();
    }

    static int injMode(Context context) {
        try {
            return p(context).getInt("injmode", 2) == 0 ? 0 : 2;
        } catch (Throwable th) {
            return 2;
        }
    }

    static void setInjMode(Context context, int i) {
        p(context).edit().putInt("injmode", i == 0 ? 0 : 2).commit();
    }

    static int pollHz(Context context) {
        try {
            return Math.max(50, Math.min(1000, p(context).getInt("pollhz", 125)));
        } catch (Throwable th) {
            return 125;
        }
    }

    static void setPollHz(Context context, int i) {
        p(context).edit().putInt("pollhz", Math.max(50, Math.min(1000, i))).commit();
    }

    static float animChosen(Context context) {
        try {
            SharedPreferences sharedPreferencesP = p(context);
            if (sharedPreferencesP.contains("animtarget")) {
                return sharedPreferencesP.getFloat("animtarget", 1.0f);
            }
            float fAnimValue = animValue(context);
            if (fAnimValue < 0.0f) {
                fAnimValue = 1.0f;
            }
            setAnimTarget(context, fAnimValue);
            return fAnimValue;
        } catch (Throwable th) {
            return 1.0f;
        }
    }

    static String animNumber(float f) {
        return Math.abs(f - ((float) Math.round(f))) < 0.001f ? String.valueOf(Math.round(f)) : String.valueOf(f);
    }

    static String animLabelFor(float f) {
        if (Math.abs(f) < 0.001f) {
            return "0 (off)";
        }
        if (Math.abs(f - 0.5f) < 0.001f) {
            return "0.5x";
        }
        if (Math.abs(f - 1.0f) < 0.001f) {
            return "1 (normal)";
        }
        return animNumber(f) + "x";
    }

    static String anim(Context context, float f) {
        if (!Wireless.canWrite(context)) {
            return "needs the adb permission (ACTIVATE once)";
        }
        try {
            for (String str : ANIM_KEYS) {
                Settings.Global.putFloat(context.getContentResolver(), str, f);
            }
            float fAnimValue = animValue(context);
            if (fAnimValue < 0.0f || Math.abs(fAnimValue - f) >= 0.001f) {
                return "the phone kept its own value (" + animLabel(context) + ")";
            }
            setAnimTarget(context, f);
            return animLabelFor(f);
        } catch (Throwable th) {
            return "failed: " + th.getClass().getSimpleName() + (th.getMessage() == null ? BuildConfig.FLAVOR : ": " + th.getMessage());
        }
    }

    static String animCmd(float f) {
        String strAnimNumber = animNumber(f);
        return "settings put global window_animation_scale " + strAnimNumber + "; settings put global transition_animation_scale " + strAnimNumber + "; settings put global animator_duration_scale " + strAnimNumber;
    }

    static String anim(Context context, boolean z) {
        return anim(context, z ? 0.0f : 1.0f);
    }

    static String gameMode(String str, boolean z) {
        return "cmd game mode " + (z ? "performance" : "default") + " " + str;
    }

    static String downscale(String str, boolean z) {
        return "cmd game set --downscale " + (z ? "0.75" : "disable") + " " + str;
    }

    static List<String> stopCmds(Context context) {
        ArrayList arrayList = new ArrayList();
        arrayList.add("am kill-all");
        return arrayList;
    }

    static String autoStopRule() {
        return "One action, no list to pick. The app asks Android for its own safe close: only processes that are in the background and safe to kill are closed. The game on screen, system and persistent processes, this app and the launcher are never touched, and nothing is force-stopped, so no app loses its data or its notifications.";
    }

    static final class Ping {
        String error;
        int lost;
        int samples;
        double min = -1.0d;
        double max = -1.0d;
        double avg = -1.0d;
        double jitter = -1.0d;

        Ping() {
        }
    }

    /* JADX WARN: Code duplicated, block: B:30:0x0082  */
    /* JADX WARN: Code duplicated, block: B:31:0x0085 A[Catch: all -> 0x00d1, TryCatch #0 {all -> 0x00d1, blocks: (B:28:0x006e, B:32:0x009c, B:31:0x0085), top: B:71:0x006e }] */
    /* JADX WARN: Code duplicated, block: B:39:0x00bc  */
    /* JADX WARN: Code duplicated, block: B:88:0x00cb A[SYNTHETIC] */
    static Ping ping(String str, int i, int i2) {
        Throwable th = null;
        double d;
        String str2;
        Ping ping = new Ping();
        ArrayList arrayList = new ArrayList();
        double d2 = -1.0d;
        for (int i3 = 0; i3 < i2; i3++) {
            Socket socket = new Socket();
            long jNanoTime = System.nanoTime();
            try {
                try {
                    socket.connect(new InetSocketAddress(str, i), 1800);
                    double dNanoTime = (System.nanoTime() - jNanoTime) / 1000000.0d;
                    arrayList.add(Double.valueOf(dNanoTime));
                    if (d2 < 0.0d) {
                        d = 0.0d;
                    } else {
                        d = 0.0d;
                        try {
                            ping.jitter = Math.max(ping.jitter, Math.abs(dNanoTime - d2));
                        } catch (Throwable thc) {
                            thc = thc;
                            try {
                                ping.lost++;
                                String simpleName = th.getClass().getSimpleName();
                                if (th.getMessage() == null) {
                                    str2 = BuildConfig.FLAVOR;
                                } else {
                                    str2 = ": " + th.getMessage();
                                }
                                ping.error = simpleName + str2;
                                try {
                                    socket.close();
                                } catch (Throwable th2) {
                                    Trace.swallow("GameBoost:289", th2);
                                }
                            } catch (Throwable th3) {
                                try {
                                    socket.close();
                                    throw th3;
                                } catch (Throwable th4) {
                                    Trace.swallow("GameBoost:289", th4);
                                    throw th3;
                                }
                            }
                        }
                    }
                    try {
                        socket.close();
                    } catch (Throwable th5) {
                        Trace.swallow("GameBoost:289", th5);
                    }
                    d2 = dNanoTime;
                } catch (Throwable th6) {
                    th = th6;
                    d = 0.0d;
                    ping.lost++;
                    String simpleName2 = th.getClass().getSimpleName();
                    if (th.getMessage() == null) {
                        str2 = BuildConfig.FLAVOR;
                    } else {
                        str2 = ": " + th.getMessage();
                    }
                    ping.error = simpleName2 + str2;
                    socket.close();
                    if (i3 < i2 - 1) {
                        try {
                            Thread.sleep(120L);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                    }
                }
            } catch (Throwable th7) {
                th = th7;
            }
            if (i3 < i2 - 1) {
                try {
                    Thread.sleep(120L);
                } catch (Throwable thE) {
                    Trace.swallow("recovered", thE);
                }
            }
        }
        d = 0.0d;
        ping.samples = arrayList.size();
        if (arrayList.isEmpty()) {
            return ping;
        }
        Iterator it = arrayList.iterator();
        double d3 = d;
        while (it.hasNext()) {
            double dDoubleValue = ((Double) it.next()).doubleValue();
            d3 += dDoubleValue;
            if (ping.min < d || dDoubleValue < ping.min) {
                ping.min = dDoubleValue;
            }
            if (dDoubleValue > ping.max) {
                ping.max = dDoubleValue;
            }
        }
        ping.avg = d3 / ((double) arrayList.size());
        if (ping.jitter < d) {
            ping.jitter = d;
        }
        return ping;
    }

    static Set<String> profile(Context context, String str) {
        String string;
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        if (str == null || str.isEmpty() || (string = p(context).getString("profile:" + str, BuildConfig.FLAVOR)) == null) {
            return linkedHashSet;
        }
        for (String str2 : string.split(",")) {
            if (!str2.trim().isEmpty()) {
                linkedHashSet.add(str2.trim());
            }
        }
        return linkedHashSet;
    }

    static void saveProfile(Context context, String str, Set<String> set) {
        if (str == null || str.isEmpty()) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (String str2 : set) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(str2);
        }
        p(context).edit().putString("profile:" + str, sb.toString()).commit();
    }

    static final class Monitor {
        boolean charging;
        int batteryPct = -1;
        double batteryTempC = -1.0d;
        int thermalCode = -1;
        String thermal = "unknown";
        double refreshHz = -1.0d;
        long availMb = -1;
        long totalMb = -1;
        int linkMbps = -1;

        Monitor() {
        }
    }

    static Monitor monitor(Context context) {
        Monitor monitor = new Monitor();
        try {
            Intent intentRegisterReceiver = context.registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
            if (intentRegisterReceiver != null) {
                int intExtra = intentRegisterReceiver.getIntExtra("level", -1);
                int intExtra2 = intentRegisterReceiver.getIntExtra("scale", -1);
                if (intExtra >= 0 && intExtra2 > 0) {
                    monitor.batteryPct = Math.round((intExtra * 100.0f) / intExtra2);
                }
                int intExtra3 = intentRegisterReceiver.getIntExtra("temperature", Integer.MIN_VALUE);
                if (intExtra3 != Integer.MIN_VALUE) {
                    monitor.batteryTempC = ((double) intExtra3) / 10.0d;
                }
                int intExtra4 = intentRegisterReceiver.getIntExtra("status", -1);
                monitor.charging = intExtra4 == 2 || intExtra4 == 5;
            }
        } catch (Throwable th) {
            Trace.swallow("GameBoost:359", th);
        }
        try {
            PowerManager powerManager = (PowerManager) context.getSystemService("power");
            if (powerManager != null) {
                monitor.thermalCode = powerManager.getCurrentThermalStatus();
                monitor.thermal = thermalName(monitor.thermalCode);
            }
        } catch (Throwable th2) {
            Trace.swallow("GameBoost:363", th2);
        }
        try {
            WindowManager windowManager = (WindowManager) context.getSystemService("window");
            if (windowManager != null) {
                monitor.refreshHz = windowManager.getDefaultDisplay().getRefreshRate();
            }
        } catch (Throwable th3) {
            Trace.swallow("GameBoost:367", th3);
        }
        try {
            ActivityManager activityManager = (ActivityManager) context.getSystemService("activity");
            ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
            activityManager.getMemoryInfo(memoryInfo);
            monitor.availMb = memoryInfo.availMem / 1048576;
            monitor.totalMb = memoryInfo.totalMem / 1048576;
        } catch (Throwable th4) {
            Trace.swallow("GameBoost:374", th4);
        }
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService("connectivity");
            if (connectivityManager != null) {
                for (Network network : connectivityManager.getAllNetworks()) {
                    NetworkCapabilities networkCapabilities = connectivityManager.getNetworkCapabilities(network);
                    if (networkCapabilities != null && networkCapabilities.hasTransport(1) && networkCapabilities.getLinkDownstreamBandwidthKbps() > 0) {
                        monitor.linkMbps = networkCapabilities.getLinkDownstreamBandwidthKbps() / 1000;
                        break;
                    }
                }
            }
        } catch (Throwable th5) {
            Trace.swallow("GameBoost:382", th5);
        }
        return monitor;
    }

    static String thermalName(int i) {
        switch (i) {
            case 0:
                return "none";
            case 1:
                return "light";
            case 2:
                return "moderate";
            case 3:
                return "severe";
            case 4:
                return "critical";
            case 5:
                return "emergency";
            case 6:
                return "shutdown";
            default:
                return "unknown";
        }
    }

    static String layerListCmd() {
        return "dumpsys SurfaceFlinger --list";
    }

    static String q(String str) {
        return "'" + str.replace("'", BuildConfig.FLAVOR) + "'";
    }

    static String latencyCmd(String str) {
        return "dumpsys SurfaceFlinger --latency " + q(str);
    }

    static String latencyClearCmd(String str) {
        return "dumpsys SurfaceFlinger --latency-clear " + q(str);
    }

    static String plainLayerName(String str) {
        String strTrim = str == null ? BuildConfig.FLAVOR : str.trim();
        while (true) {
            if (!strTrim.startsWith("+ ") && !strTrim.startsWith("- ") && !strTrim.startsWith("* ")) {
                break;
            }
            strTrim = strTrim.substring(2).trim();
        }
        int iIndexOf = strTrim.indexOf(123);
        if (iIndexOf > 0 && strTrim.endsWith("}") && strTrim.substring(0, iIndexOf).contains("RequestedLayerState")) {
            return strTrim.substring(iIndexOf + 1, strTrim.length() - 1).trim();
        }
        return strTrim;
    }

    static String cut(String str, int i) {
        if (str == null) {
            return BuildConfig.FLAVOR;
        }
        String strReplace = str.replace('\n', ' ');
        if (strReplace.length() <= i) {
            return strReplace;
        }
        return strReplace.substring(0, i - 3) + "...";
    }

    private static String topActivityName(String str, String str2) {
        int iIndexOf = str.indexOf(str2 + "/");
        if (iIndexOf < 0) {
            return BuildConfig.FLAVOR;
        }
        String strSubstring = str.substring(iIndexOf + str2.length() + 1);
        int iIndexOf2 = strSubstring.indexOf(35);
        return iIndexOf2 >= 0 ? strSubstring.substring(0, iIndexOf2) : strSubstring;
    }

    static double parseFps(String str) {
        double d;
        double d2 = -1.0d;
        if (str == null) {
            return -1.0d;
        }
        String[] strArrSplit = str.split("\n");
        int length = strArrSplit.length;
        long j = Long.MIN_VALUE;
        int i = 0;
        int i2 = 0;
        long j2 = Long.MAX_VALUE;
        while (i < length) {
            String strTrim = strArrSplit[i].trim();
            if (strTrim.isEmpty()) {
                d = d2;
            } else {
                d = d2;
                String[] strArrSplit2 = strTrim.split("\\s+");
                if (strArrSplit2.length == 3) {
                    try {
                        Long.parseLong(strArrSplit2[0]);
                        long j3 = Long.parseLong(strArrSplit2[1]);
                        long j4 = Long.parseLong(strArrSplit2[2]);
                        if (j3 <= 0 || j3 == Long.MAX_VALUE) {
                            j3 = (j4 <= 0 || j4 == Long.MAX_VALUE) ? 0L : j4;
                        }
                        if (j3 > 0) {
                            i2++;
                            if (j3 < j2) {
                                j2 = j3;
                            }
                            if (j3 > j) {
                                j = j3;
                            }
                        }
                    } catch (Exception e) {
                    }
                }
            }
            i++;
            d2 = d;
        }
        double d3 = d2;
        if (i2 < 2 || j <= j2) {
            return d3;
        }
        double d4 = (j - j2) / 1.0E9d;
        return d4 <= 0.0d ? d3 : ((double) (i2 - 1)) / d4;
    }

    static final class Fps {
        double fps = -1.0d;
        String source = BuildConfig.FLAVOR;
        String note = BuildConfig.FLAVOR;
        String detail = BuildConfig.FLAVOR;

        Fps() {
        }

        boolean ok() {
            return this.fps > 0.0d;
        }
    }

    static Fps fpsNow(AdbManager adbManager, String str) {
        return fpsRead(adbManager, str, false);
    }

    static void forgetLayer() {
        cachedLayer = null;
        cachedLayerPkg = null;
    }

    static Fps fpsLayers(AdbManager adbManager, String str, boolean z) {
        Throwable th = null;
        String[] strArr;
        String str2 = BuildConfig.FLAVOR;
        Fps fps = new Fps();
        if (!Shell.ready(adbManager)) {
            fps.note = "no adb connection";
            fps.detail = "The app is not connected to the phone's debugging port.";
            return fps;
        }
        if (str != null && !str.isEmpty()) {
            if (!z && str.equals(cachedLayerPkg) && cachedLayer != null) {
                try {
                    double fps2 = parseFps(Shell.run(adbManager, latencyCmd(cachedLayer), 2500L).trim());
                    if (fps2 >= 5.0d && fps2 <= 240.0d) {
                        fps.fps = fps2;
                        fps.source = "SurfaceFlinger frame timings";
                        return fps;
                    }
                } catch (Throwable thc) {
                    Trace.swallow("fps.cached", thc);
                }
                cachedLayer = null;
            }
            try {
                String strTrim = Shell.run(adbManager, layerListCmd(), z ? 20000L : 6000L).trim();
                if (strTrim.isEmpty()) {
                    fps.note = "the system listed no layers";
                    fps.detail = "dumpsys SurfaceFlinger --list returned nothing at all.";
                    return fps;
                }
                List<String[]> listLayerCandidates = layerCandidates(strTrim, str);
                StringBuilder sb = new StringBuilder();
                if (z) {
                    sb.append("dumpsys SurfaceFlinger --list: ").append(strTrim.split("\n").length).append(" lines, ").append(listLayerCandidates.size()).append(" of them name ").append(str).append('\n');
                }
                if (listLayerCandidates.isEmpty()) {
                    fps.note = "the system lists no layer for this game";
                    fps.detail = sb.append("No line of the list contains ").append(str).append('.').toString();
                    return fps;
                }
                String str3 = BuildConfig.FLAVOR;
                int i = 0;
                for (String[] strArr2 : listLayerCandidates) {
                    int i2 = i + 1;
                    if (i >= (z ? 8 : 6)) {
                        break;
                    }
                    String[] strArr3 = {strArr2[1], strArr2[0]};
                    int i3 = 0;
                    while (i3 < 2) {
                        String str4 = strArr3[i3];
                        if (str4 == null) {
                            strArr = strArr3;
                        } else if (str4.isEmpty()) {
                            strArr = strArr3;
                        } else {
                            if (z) {
                                try {
                                    Shell.run(adbManager, latencyClearCmd(str4));
                                } catch (Throwable th2) {
                                    Trace.swallow("GameBoost:541", th2);
                                }
                            }
                            int i4 = z ? 2 : 1;
                            double d = -1.0d;
                            String strTrim2 = BuildConfig.FLAVOR;
                            int i5 = 0;
                            while (i5 < i4) {
                                if (z) {
                                    Activator.sleep(i5 == 0 ? 900L : 800L);
                                }
                                try {
                                    try {
                                        strTrim2 = Shell.run(adbManager, latencyCmd(str4), z ? 20000L : 2500L).trim();
                                        double fps3 = parseFps(strTrim2);
                                        if (fps3 >= 5.0d && fps3 <= 480.0d) {
                                            fps.fps = fps3;
                                            fps.source = "SurfaceFlinger frame timings";
                                            fps.detail = sb.toString();
                                            if (!z) {
                                                cachedLayer = str4;
                                                cachedLayerPkg = str;
                                            }
                                            return fps;
                                        }
                                        d = fps3;
                                        i5++;
                                        strArr3 = strArr3;
                                        i4 = i4;
                                    } catch (Throwable th3) {
                                        th = th3;
                                        if (z) {
                                            sb.append("  ").append(cut(str4, 100)).append(": read failed (").append(th.getClass().getSimpleName()).append(")\n");
                                        }
                                    }
                                } catch (Throwable th4) {
                                    th = th4;
                                    strArr3 = strArr3;
                                    i4 = i4;
                                }
                            }
                            strArr = strArr3;
                            String str5 = d > 0.0d ? "the system reports a rate that cannot be right" : "no frame timings for this game";
                            if (z) {
                                sb.append("  ").append(cut(str4, 100)).append(": ").append(describeLatency(strTrim2)).append('\n');
                            }
                            str3 = str5;
                        }
                        i3++;
                        strArr3 = strArr;
                    }
                    i = i2;
                }
                if (z) {
                    Fps fpsTimestatsFps = timestatsFps(adbManager, str);
                    if (fpsTimestatsFps.ok()) {
                        fps.fps = fpsTimestatsFps.fps;
                        fps.source = fpsTimestatsFps.source;
                        fps.detail = sb.append("  --timestats: average ").append(Math.round(fpsTimestatsFps.fps)).append(" fps\n").toString();
                        return fps;
                    }
                    sb.append("  --timestats: ").append((fpsTimestatsFps.detail == null || fpsTimestatsFps.detail.isEmpty()) ? "nothing usable" : fpsTimestatsFps.detail).append('\n');
                }
                fps.note = str3;
                fps.detail = sb.toString();
                return fps;
            } catch (Throwable th5) {
                fps.note = "the system would not list its layers";
                String simpleName = th5.getClass().getSimpleName();
                if (th5.getMessage() != null) {
                    str2 = ": " + th5.getMessage();
                }
                fps.detail = "dumpsys SurfaceFlinger --list failed: " + simpleName + str2;
                return fps;
            }
        }
        fps.note = "no game chosen";
        fps.detail = "No game package is selected in GAMING.";
        return fps;
    }

    static Fps fpsRead(AdbManager adbManager, String str, boolean z) {
        Fps fpsFpsLayers = fpsLayers(adbManager, str, z);
        if (fpsFpsLayers.ok() || !Shell.ready(adbManager) || str == null || str.isEmpty() || !z) {
            return fpsFpsLayers;
        }
        String str2 = "nothing";
        StringBuilder sbAppend = new StringBuilder("layer timings: ").append((fpsFpsLayers.note == null || fpsFpsLayers.note.isEmpty()) ? "nothing" : fpsFpsLayers.note);
        Fps fps = z ? new Fps() : timestatsFps(adbManager, str);
        boolean zOk = fps.ok();
        String str3 = BuildConfig.FLAVOR;
        if (zOk) {
            if (fpsFpsLayers.detail != null) {
                str3 = fpsFpsLayers.detail;
            }
            fps.detail = str3;
            return fps;
        }
        if (!z) {
            sbAppend.append("; layer statistics: ").append((fps.detail == null || fps.detail.isEmpty()) ? "nothing" : fps.detail);
        }
        Fps fpsGfxinfoFps = gfxinfoFps(adbManager, str);
        if (fpsGfxinfoFps.ok()) {
            if (fpsFpsLayers.detail != null) {
                str3 = fpsFpsLayers.detail;
            }
            fpsGfxinfoFps.detail = str3;
            return fpsGfxinfoFps;
        }
        StringBuilder sbAppend2 = sbAppend.append("; gfxinfo: ");
        if (fpsGfxinfoFps.detail != null && !fpsGfxinfoFps.detail.isEmpty()) {
            str2 = fpsGfxinfoFps.detail;
        }
        sbAppend2.append(str2);
        fpsFpsLayers.note = sbAppend.toString();
        return fpsFpsLayers;
    }

    static Fps gfxinfoFps(AdbManager adbManager, String str) {
        String str2;
        Fps fps = new Fps();
        try {
            long jGfxFrames = gfxFrames(Shell.run(adbManager, "dumpsys gfxinfo " + str));
            if (jGfxFrames < 0) {
                fps.detail = "no frame counter in its output";
                return fps;
            }
            long jCurrentTimeMillis = System.currentTimeMillis();
            Activator.sleep(1000L);
            long jGfxFrames2 = gfxFrames(Shell.run(adbManager, "dumpsys gfxinfo " + str));
            long jCurrentTimeMillis2 = System.currentTimeMillis() - jCurrentTimeMillis;
            if (jGfxFrames2 >= 0 && jCurrentTimeMillis2 >= 500) {
                if (jGfxFrames2 <= jGfxFrames) {
                    fps.detail = "the counter did not move (" + jGfxFrames + " frames), so this app draws outside the UI toolkit";
                    return fps;
                }
                double d = jCurrentTimeMillis2;
                double d2 = ((jGfxFrames2 - jGfxFrames) * 1000.0d) / d;
                if (d2 < 1.0d || d2 > 240.0d) {
                    fps.detail = "rate out of range: " + Math.round(d2);
                    return fps;
                }
                fps.fps = d2;
                fps.source = "gfxinfo frames over " + (d / 1000.0d) + " s";
                return fps;
            }
            fps.detail = "second read failed";
            return fps;
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str2 = BuildConfig.FLAVOR;
            } else {
                str2 = " - " + th.getMessage();
            }
            fps.detail = simpleName + str2;
        }
        return null;
    }

    private static long gfxFrames(String str) {
        if (str == null) {
            return -1L;
        }
        Matcher matcher = Pattern.compile("Total frames rendered:\\s*(\\d+)").matcher(str);
        if (matcher.find()) {
            return Long.parseLong(matcher.group(1));
        }
        return -1L;
    }

    private static String proofStep(StringBuilder sb, AdbManager adbManager, String str, long j) {
        String strRun;
        String str2 = BuildConfig.FLAVOR;
        try {
            strRun = Shell.run(adbManager, str + "; echo \"[exit=$?]\"", j);
        } catch (Throwable th) {
            strRun = "[threw " + th.getClass().getName() + (th.getMessage() == null ? BuildConfig.FLAVOR : " - " + th.getMessage()) + "]";
        }
        if (strRun != null) {
            str2 = strRun;
        }
        String strTrim = str2.trim();
        sb.append("  command: ").append(str).append('\n');
        int iLastIndexOf = strTrim.lastIndexOf("[exit=");
        sb.append("  exit status: ").append(iLastIndexOf >= 0 ? strTrim.substring(iLastIndexOf) : strTrim.startsWith("[threw") ? strTrim : "(not reported)").append('\n');
        if (iLastIndexOf >= 0) {
            strTrim = strTrim.substring(0, iLastIndexOf).trim();
        }
        String[] strArrSplit = strTrim.isEmpty() ? new String[0] : strTrim.split("\n");
        sb.append("  raw output: ").append(strArrSplit.length).append(" lines");
        if (strArrSplit.length == 0) {
            sb.append(" (empty)");
        }
        sb.append('\n');
        for (int i = 0; i < Math.min(6, strArrSplit.length); i++) {
            sb.append("    | ").append(cut(strArrSplit[i], 140)).append('\n');
        }
        return strTrim;
    }

    static String fpsProof(AdbManager adbManager, String str) {
        String strResumedPackage;
        int i;
        String str2;
        String str3;
        String str4;
        StringBuilder sb = new StringBuilder("=== FRAME COUNTER TEST ===\n");
        sb.append("Android ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append("), ").append(Build.MODEL).append('\n');
        if (!Shell.ready(adbManager)) {
            sb.append("No shell connection: ").append(Adb.lastError == null ? "no adb and no Shizuku" : Adb.lastError).append("\nNothing could be tested.\n");
            return sb.toString();
        }
        try {
            strResumedPackage = resumedPackage(Shell.run(adbManager, "dumpsys activity activities"));
        } catch (Throwable th) {
            sb.append("front app: unreadable (").append(th.getClass().getSimpleName()).append(")\n");
            strResumedPackage = null;
        }
        if (!((strResumedPackage == null || strResumedPackage.isEmpty() || strResumedPackage.startsWith("com.tb.factoryreset") || strResumedPackage.startsWith("com.android.systemui") || strResumedPackage.toLowerCase(Locale.US).contains("launcher")) ? false : true)) {
            StringBuilder sbAppend = sb.append("App in front: ");
            if (strResumedPackage == null) {
                strResumedPackage = "(not found)";
            }
            sbAppend.append(strResumedPackage).append(" is this app, the launcher or System UI, so the GAMING game is used instead: ").append(str).append('\n');
            strResumedPackage = str;
        } else {
            sb.append("App in front: ").append(strResumedPackage).append('\n');
        }
        if (strResumedPackage == null || strResumedPackage.isEmpty()) {
            sb.append("No app to test. Open the game first, then press the test again.\n");
            return sb.toString();
        }
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        sb.append("\n[1] layer list\n");
        List<String[]> listLayerCandidates = layerCandidates(proofStep(sb, adbManager, "dumpsys SurfaceFlinger --list", 20000L), strResumedPackage);
        sb.append("  layers naming ").append(strResumedPackage).append(": ").append(listLayerCandidates.size()).append('\n');
        Iterator<String[]> it = listLayerCandidates.iterator();
        int i2 = 0;
        while (true) {
            if (!it.hasNext()) {
                i = 0;
                break;
            }
            String[] next = it.next();
            int i3 = i2 + 1;
            i = 0;
            if (i2 >= 3) {
                break;
            }
            String str5 = (next[1] == null || next[1].isEmpty()) ? next[0] : next[1];
            sb.append("\n[2.").append(i3).append("] SurfaceFlinger --latency for layer ").append(str5).append('\n');
            proofStep(sb, adbManager, latencyClearCmd(str5), 10000L);
            Activator.sleep(1000L);
            String strProofStep = proofStep(sb, adbManager, latencyCmd(str5), 10000L);
            double fps = parseFps(strProofStep);
            StringBuilder sbAppend2 = sb.append("  number: ");
            if (fps < 5.0d || fps > 240.0d) {
                str4 = "none (" + describeLatency(strProofStep) + ")";
            } else {
                str4 = String.format(Locale.US, "%.1f fps", Double.valueOf(fps));
            }
            sbAppend2.append(str4).append('\n');
            if (fps >= 5.0d && fps <= 240.0d && !linkedHashMap.containsKey("SurfaceFlinger --latency")) {
                linkedHashMap.put("SurfaceFlinger --latency", Double.valueOf(fps));
            }
            i2 = i3;
        }
        sb.append("\n[3] SurfaceFlinger --timestats\n");
        proofStep(sb, adbManager, "dumpsys SurfaceFlinger --timestats -enable", 10000L);
        proofStep(sb, adbManager, "dumpsys SurfaceFlinger --timestats -clear", 10000L);
        System.currentTimeMillis();
        Activator.sleep(1500L);
        proofStep(sb, adbManager, "dumpsys SurfaceFlinger --timestats -dump", 15000L);
        Fps fpsTimestatsFps = timestatsFps(adbManager, strResumedPackage);
        StringBuilder sbAppend3 = sb.append("  number: ");
        if (fpsTimestatsFps.ok()) {
            str2 = String.format(Locale.US, "%.1f fps (%s)", Double.valueOf(fpsTimestatsFps.fps), fpsTimestatsFps.source);
        } else {
            str2 = "none (" + fpsTimestatsFps.detail + ")";
        }
        sbAppend3.append(str2).append('\n');
        if (fpsTimestatsFps.ok()) {
            linkedHashMap.put("SurfaceFlinger layer statistics", Double.valueOf(fpsTimestatsFps.fps));
        }
        sb.append("\n[4] gfxinfo of the package\n");
        proofStep(sb, adbManager, "dumpsys gfxinfo " + strResumedPackage, 15000L);
        Fps fpsGfxinfoFps = gfxinfoFps(adbManager, strResumedPackage);
        StringBuilder sbAppend4 = sb.append("  number: ");
        if (fpsGfxinfoFps.ok()) {
            str3 = String.format(Locale.US, "%.1f fps (%s)", Double.valueOf(fpsGfxinfoFps.fps), fpsGfxinfoFps.source);
        } else {
            str3 = "none (" + fpsGfxinfoFps.detail + ")";
        }
        sbAppend4.append(str3).append('\n');
        if (fpsGfxinfoFps.ok()) {
            linkedHashMap.put("gfxinfo frame counter", Double.valueOf(fpsGfxinfoFps.fps));
        }
        sb.append("\n[5] gfxinfo framestats rows\n");
        String[] strArrSplit = proofStep(sb, adbManager, "dumpsys gfxinfo " + strResumedPackage + " framestats", 15000L).split("\n");
        int length = strArrSplit.length;
        int i4 = i;
        int i5 = i4;
        while (i4 < length) {
            if (strArrSplit[i4].matches("^\\d+,\\d+,.*")) {
                i5++;
            }
            i4++;
        }
        sb.append("  frame rows found: ").append(i5).append(i5 > 0 ? " (rows exist; they hold timestamps, not a live rate, so no number is taken from them)" : BuildConfig.FLAVOR).append('\n');
        sb.append("\n=== RESULT ===\n");
        if (linkedHashMap.isEmpty()) {
            sb.append("No source returned a real number for ").append(strResumedPackage).append(". The panel will say so with each reason. Paste this report.\n");
        } else {
            Map.Entry entry = (Map.Entry) linkedHashMap.entrySet().iterator().next();
            sb.append("Sources that returned a number: ").append(linkedHashMap.keySet()).append('\n');
            sb.append("The counter uses: ").append((String) entry.getKey()).append(" (").append(String.format(Locale.US, "%.1f", entry.getValue())).append(" fps) and the panel names it.\n");
        }
        return sb.toString();
    }

    static String describeLatency(String str) {
        if (str == null || str.trim().isEmpty()) {
            return "returned nothing at all";
        }
        String[] strArrSplit = str.trim().split("\n");
        int i = 0;
        int i2 = 0;
        for (String str2 : strArrSplit) {
            String strTrim = str2.trim();
            if (!strTrim.isEmpty() && strTrim.split("\\s+").length == 3) {
                i++;
                if (!strTrim.startsWith("0 0 0") && !strTrim.contains("9223372036854775807")) {
                    i2++;
                }
            }
        }
        String strCut = strArrSplit.length > 0 ? cut(strArrSplit[0].trim(), 40) : BuildConfig.FLAVOR;
        if (i != 0) {
            return i2 == 0 ? i + " rows, none holding a real frame time" : i + " rows, " + i2 + " holding a real frame time";
        }
        if (strCut.isEmpty()) {
            strCut = "(empty)";
        }
        return "no timing rows (first line: " + strCut + ")";
    }

    static Fps timestatsFps(AdbManager adbManager, String str) {
        int i;
        Fps fps = new Fps();
        try {
            Shell.run(adbManager, "dumpsys SurfaceFlinger --timestats -enable");
            Shell.run(adbManager, "dumpsys SurfaceFlinger --timestats -clear");
            long jCurrentTimeMillis = System.currentTimeMillis();
            Activator.sleep(1500L);
            String strRun = Shell.run(adbManager, "dumpsys SurfaceFlinger --timestats -dump");
            long jCurrentTimeMillis2 = System.currentTimeMillis() - jCurrentTimeMillis;
            Shell.run(adbManager, "dumpsys SurfaceFlinger --timestats -disable");
            if (strRun == null || strRun.trim().isEmpty()) {
                fps.detail = "the phone returned nothing";
                return fps;
            }
            Pattern patternCompile = Pattern.compile("([0-9]+(?:\\.[0-9]+)?)");
            String[] strArrSplit = strRun.split("\n");
            int length = strArrSplit.length;
            long j = -1;
            String strTrim = null;
            double d = -1.0d;
            int i2 = 0;
            while (i2 < length) {
                String strTrim2 = strArrSplit[i2].trim();
                String lowerCase = strTrim2.toLowerCase(Locale.US);
                String[] strArr = strArrSplit;
                int iIndexOf = lowerCase.indexOf("layername");
                if (iIndexOf < 0) {
                    iIndexOf = lowerCase.indexOf("layer_name");
                }
                if (iIndexOf >= 0) {
                    String strSubstring = strTrim2.substring(iIndexOf);
                    int iIndexOf2 = strSubstring.indexOf(34);
                    if (iIndexOf2 >= 0) {
                        int i3 = iIndexOf2 + 1;
                        int iIndexOf3 = strSubstring.indexOf(34, i3);
                        strTrim = iIndexOf3 > iIndexOf2 ? strSubstring.substring(i3, iIndexOf3) : null;
                        i = length;
                    } else {
                        int iIndexOf4 = strSubstring.indexOf(32);
                        strTrim = iIndexOf4 >= 0 ? strSubstring.substring(iIndexOf4 + 1).trim() : null;
                        i = length;
                    }
                } else {
                    int iIndexOf5 = lowerCase.indexOf("totalframes");
                    if (iIndexOf5 < 0) {
                        iIndexOf5 = lowerCase.indexOf("total_frames");
                    }
                    i = length;
                    if (iIndexOf5 >= 0 && strTrim != null && strTrim.contains(str)) {
                        Matcher matcher = patternCompile.matcher(strTrim2.substring(iIndexOf5));
                        if (matcher.find()) {
                            try {
                                j = (long) Double.parseDouble(matcher.group(1));
                            } catch (Throwable th) {
                                Trace.swallow("GameBoost:629", th);
                            }
                        }
                    } else {
                        int iIndexOf6 = lowerCase.indexOf("averagefps");
                        if (iIndexOf6 < 0) {
                            iIndexOf6 = lowerCase.indexOf("average_fps");
                        }
                        if (iIndexOf6 >= 0 && strTrim != null && strTrim.contains(str)) {
                            Matcher matcher2 = patternCompile.matcher(strTrim2.substring(iIndexOf6));
                            if (matcher2.find()) {
                                try {
                                    double d2 = Double.parseDouble(matcher2.group(1));
                                    if (d2 >= 5.0d && d2 <= 240.0d) {
                                        d = d2;
                                    }
                                } catch (Throwable th2) {
                                    Trace.swallow("GameBoost:640", th2);
                                }
                            }
                        }
                    }
                }
                i2++;
                strArrSplit = strArr;
                length = i;
            }
            if (d > 0.0d) {
                fps.fps = d;
                fps.source = "SurfaceFlinger layer statistics";
                return fps;
            }
            if (j > 0 && jCurrentTimeMillis2 > 500) {
                double d3 = jCurrentTimeMillis2;
                double d4 = (j * 1000.0d) / d3;
                if (d4 >= 5.0d && d4 <= 240.0d) {
                    fps.fps = d4;
                    fps.source = "SurfaceFlinger frames over " + (d3 / 1000.0d) + " s";
                    return fps;
                }
            }
            fps.detail = "no average frame rate for " + str + " in its output" + (j > 0 ? " (frames counted: " + j + ")" : BuildConfig.FLAVOR);
            return fps;
        } catch (Throwable th3) {
            fps.detail = "not available (" + th3.getClass().getSimpleName() + ")";
            return fps;
        }
    }

    static String fpsDiagnostic(AdbManager adbManager, String str) {
        String strRun;
        StringBuilder sb = new StringBuilder();
        sb.append("--- Frame rate diagnostic ---\n");
        boolean yVar = Shell.ready(adbManager);
        String strTrim = BuildConfig.FLAVOR;
        if (!yVar) {
            StringBuilder sbAppend = sb.append("No adb connection, so nothing could be read. ");
            if (Adb.lastError != null) {
                strTrim = Adb.lastError;
            }
            sbAppend.append(strTrim).append('\n');
            return sb.toString();
        }
        if (str == null || str.isEmpty()) {
            sb.append("No game package is selected in GAMING.\n");
            return sb.toString();
        }
        sb.append("Game package: ").append(str).append('\n');
        try {
            String strTrim2 = Shell.run(adbManager, layerListCmd()).trim();
            String[] strArrSplit = strTrim2.split("\n");
            StringBuilder sb2 = new StringBuilder();
            int i = 0;
            for (String str2 : strArrSplit) {
                if (str2.contains(str) && (i = i + 1) <= 20) {
                    sb2.append("    ").append(str2.trim()).append('\n');
                }
            }
            sb.append("[1] dumpsys SurfaceFlinger --list: ").append(strArrSplit.length).append(" lines, ").append(i).append(" mention the package");
            if (i > 20) {
                sb.append(" (first 20 shown)");
            }
            sb.append('\n');
            sb.append(sb2.length() == 0 ? "    (no line mentions the package)\n" : sb2.toString());
            List<String[]> listLayerCandidates = layerCandidates(strTrim2, str);
            if (listLayerCandidates.isEmpty()) {
                sb.append("[2] No layer string to use.\n");
                return sb.toString();
            }
            String[] strArr = listLayerCandidates.get(0);
            sb.append("[2] Layer string used: ").append(strArr[1]).append('\n');
            sb.append("[3] dumpsys SurfaceFlinger --latency ").append(q(strArr[1])).append('\n');
            try {
                Shell.run(adbManager, latencyClearCmd(strArr[1]));
            } catch (Throwable th) {
                Trace.swallow("GameBoost:692", th);
            }
            Activator.sleep(900L);
            try {
                strRun = Shell.run(adbManager, latencyCmd(strArr[1]));
            } catch (Throwable th2) {
                sb.append("    read failed: ").append(th2.getClass().getSimpleName()).append('\n');
                strRun = BuildConfig.FLAVOR;
            }
            if (strRun != null) {
                strTrim = strRun.trim();
            }
            if (strTrim.isEmpty()) {
                sb.append("    (no output at all)\n");
            } else {
                String[] strArrSplit2 = strTrim.split("\n");
                for (int i2 = 0; i2 < strArrSplit2.length && i2 < 24; i2++) {
                    sb.append("    ").append(strArrSplit2[i2]).append('\n');
                }
                if (strArrSplit2.length > 24) {
                    sb.append("    ... ").append(strArrSplit2.length - 24).append(" more lines (").append(strArrSplit2.length).append(" in total)\n");
                }
            }
            double fps = parseFps(strTrim);
            sb.append("[4] What the app made of it: ").append(describeLatency(strTrim)).append('\n');
            sb.append("    computed rate: ").append(fps > 0.0d ? Math.round(fps) + " fps" : "none");
            if (fps >= 5.0d && fps <= 240.0d) {
                sb.append(" -> accepted\n");
            } else if (fps > 0.0d) {
                sb.append(" -> rejected, outside 5-240 fps\n");
            } else {
                sb.append(" -> rejected, not enough real frame times\n");
            }
            if (!strArr[1].equals(strArr[0])) {
                sb.append("[5] The same read with the name exactly as the list printed it:\n");
                sb.append("    ").append(cut(strArr[0], 140)).append('\n');
                try {
                    sb.append("    ").append(describeLatency(Shell.run(adbManager, latencyCmd(strArr[0])).trim())).append('\n');
                } catch (Throwable th3) {
                    sb.append("    read failed: ").append(th3.getClass().getSimpleName()).append('\n');
                }
            }
            sb.append("--- end of diagnostic ---\n");
            return sb.toString();
        } catch (Throwable th4) {
            StringBuilder sbAppend2 = sb.append("dumpsys SurfaceFlinger --list failed: ").append(th4.getClass().getSimpleName());
            if (th4.getMessage() != null) {
                strTrim = ": " + th4.getMessage();
            }
            sbAppend2.append(strTrim).append('\n');
            return sb.toString();
        }
    }

    static List<String[]> layerCandidates(String str, String str2) {
        ArrayList arrayList = new ArrayList();
        if (str == null || str2 == null) {
            return arrayList;
        }
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        for (String str3 : str.split("\n")) {
            String strTrim = str3.trim();
            if (!strTrim.isEmpty() && strTrim.contains(str2)) {
                String strPlainLayerName = plainLayerName(strTrim);
                if (!strPlainLayerName.isEmpty() && linkedHashSet.add(strPlainLayerName)) {
                    arrayList.add(new String[]{strTrim, strPlainLayerName});
                }
            }
        }
        arrayList.sort(new Comparator() { // from class: com.tb.factoryreset.GameBoost$$ExternalSyntheticLambda0
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return GameBoost.lambda$layerCandidates$0((String[]) obj, (String[]) obj2);
            }
        });
        return arrayList;
    }

    static /* synthetic */ int lambda$layerCandidates$0(String[] strArr, String[] strArr2) {
        return layerScore(strArr2[1]) - layerScore(strArr[1]);
    }

    private static int layerScore(String str) {
        String lowerCase = str.toLowerCase();
        int i = lowerCase.contains("surfaceview") ? 3 : 0;
        if (lowerCase.contains("blastbufferqueue")) {
            i++;
        }
        if (lowerCase.contains("background for")) {
            i -= 6;
        }
        if (lowerCase.contains("statusbar") || lowerCase.contains("navigationbar") || lowerCase.contains("notification")) {
            i -= 6;
        }
        return lowerCase.contains("splash") ? i - 4 : i;
    }

    static String resumedPackage(String str) {
        int iIndexOf;
        if (str == null) {
            return null;
        }
        for (String str2 : str.split("\n")) {
            String strTrim = str2.trim();
            if ((strTrim.contains("mResumedActivity") || strTrim.contains("topResumedActivity")) && (iIndexOf = strTrim.indexOf(47)) >= 0) {
                int i = iIndexOf;
                while (i > 0) {
                    char cCharAt = strTrim.charAt(i - 1);
                    if (cCharAt == ' ' || cCharAt == '{') {
                        break;
                    }
                    i--;
                }
                String strSubstring = strTrim.substring(i, iIndexOf);
                if (strSubstring.contains(".") && !strSubstring.contains(" ")) {
                    return strSubstring;
                }
            }
        }
        return null;
    }

    private static String day() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    static void addPlaytime(Context context, String str, int i) {
        if (str == null || str.isEmpty() || i <= 0) {
            return;
        }
        SharedPreferences sharedPreferencesP = p(context);
        String strDay = day();
        sharedPreferencesP.edit().putInt("pt:" + str, sharedPreferencesP.getInt("pt:" + str, 0) + i).putInt("ptd:" + str + ":" + strDay, sharedPreferencesP.getInt("ptd:" + str + ":" + strDay, 0) + i).commit();
    }

    static int playtime(Context context, String str) {
        return p(context).getInt("pt:" + str, 0);
    }

    static int playtimeToday(Context context, String str) {
        return p(context).getInt("ptd:" + str + ":" + day(), 0);
    }

    static String dur(int i) {
        if (i <= 0) {
            return "0m";
        }
        int i2 = i / 3600;
        return (i2 > 0 ? new StringBuilder().append(i2).append("h ") : new StringBuilder()).append((i % 3600) / 60).append("m").toString();
    }

    static String playtimeText(Context context, String str) {
        return "Played today " + dur(playtimeToday(context, str)) + ", total " + dur(playtime(context, str));
    }

    static String sideApp(Context context) {
        return p(context).getString("side_app", BuildConfig.FLAVOR);
    }

    static void setSideApp(Context context, String str) {
        SharedPreferences.Editor editorEdit = p(context).edit();
        if (str == null) {
            str = BuildConfig.FLAVOR;
        }
        editorEdit.putString("side_app", str).commit();
    }

    static boolean launchOn(Context context, String str) {
        return p(context).getBoolean("launch:" + str, "close".equals(str));
    }

    static void setLaunch(Context context, String str, boolean z) {
        p(context).edit().putBoolean("launch:" + str, z).commit();
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:19:0x0044  */
    static String runLaunch(Context context, AdbManager adbManager, String str) {
        String strCloseBackgroundCmd;
        String strReplace;
        StringBuilder sb = new StringBuilder();
        boolean z = false;
        for (String[] strArr : LAUNCH_ACTIONS) {
            if (launchOn(context, strArr[0])) {
                switch (strArr[0]) {
                    case "close":
                        strCloseBackgroundCmd = closeBackgroundCmd();
                        break;
                    case "cache":
                        strCloseBackgroundCmd = clearCacheCmd();
                        break;
                    case "perf":
                        strCloseBackgroundCmd = gameMode(str, true);
                        break;
                    default:
                        strCloseBackgroundCmd = standbyCmd(str) + "; " + whitelistCmd(str);
                        break;
                }
                try {
                    String strRun = Shell.run(adbManager, strCloseBackgroundCmd);
                    strReplace = (strRun == null || strRun.trim().isEmpty()) ? "done" : strRun.trim().replace('\n', ' ');
                } catch (Throwable th) {
                    strReplace = "FAILED " + th.getClass().getName() + " - " + th.getMessage();
                }
                if (!strReplace.startsWith("FAILED")) {
                    if ("perf".equals(strArr[0])) {
                        p(context).edit().putString("undo_perf_pkg", str).commit();
                    }
                    if ("standby".equals(strArr[0])) {
                        p(context).edit().putString("undo_standby_pkg", str).commit();
                    }
                }
                sb.append("Game launch: ").append(strArr[1]).append(" -> ").append(strReplace).append('\n');
                z = true;
            }
        }
        return !z ? BuildConfig.FLAVOR : sb.toString().trim();
    }

    static String undoLaunch(Context context, AdbManager adbManager) {
        StringBuilder sb = new StringBuilder();
        String string = p(context).getString("undo_perf_pkg", BuildConfig.FLAVOR);
        String string2 = p(context).getString("undo_standby_pkg", BuildConfig.FLAVOR);
        try {
            if (!string.isEmpty()) {
                sb.append("Game Mode back to default: ").append(runQuiet(adbManager, gameMode(string, false))).append('\n');
                sb.append("Game interventions reset: ").append(runQuiet(adbManager, gameReset(string))).append('\n');
                p(context).edit().remove("undo_perf_pkg").commit();
            }
            if (!string2.isEmpty()) {
                sb.append("Removed from the Doze whitelist: ").append(runQuiet(adbManager, "cmd deviceidle whitelist -" + string2)).append('\n');
                p(context).edit().remove("undo_standby_pkg").commit();
            }
        } catch (Throwable th) {
            sb.append("undo failed: ").append(th.getClass().getSimpleName());
        }
        return sb.length() == 0 ? "no launch action had changed anything that needs undoing" : sb.toString().trim();
    }

    private static String runQuiet(AdbManager adbManager, String str) {
        try {
            String strRun = Shell.run(adbManager, str);
            if (strRun != null && !strRun.trim().isEmpty()) {
                return strRun.trim().replace('\n', ' ');
            }
            return "done";
        } catch (Throwable th) {
            return "FAILED " + th.getClass().getSimpleName();
        }
    }

    static String displayState(AdbManager adbManager, Context context) {
        StringBuilder sb = new StringBuilder();
        try {
            sb.append("size: ").append(Shell.run(adbManager, "wm size").trim().replace("\n", " | "));
        } catch (Throwable th) {
            sb.append("size: unreadable ").append(th.getClass().getSimpleName());
        }
        try {
            sb.append("; density: ").append(Shell.run(adbManager, "wm density").trim().replace("\n", " | "));
        } catch (Throwable th2) {
            sb.append("; density: unreadable");
        }
        try {
            Display.Mode mode = ((DisplayManager) context.getSystemService("display")).getDisplay(0).getMode();
            sb.append("; mode: ").append(mode.getPhysicalWidth()).append("x").append(mode.getPhysicalHeight()).append(" @ ").append(String.format(Locale.US, "%.1f", Float.valueOf(mode.getRefreshRate()))).append(" Hz (id ").append(mode.getModeId()).append(")");
        } catch (Throwable th3) {
            sb.append("; mode: unreadable ").append(th3.getClass().getSimpleName());
        }
        try {
            sb.append("; min/peak refresh: ").append(Shell.run(adbManager, "settings get system min_refresh_rate; settings get system peak_refresh_rate").trim().replace("\n", " / "));
        } catch (Throwable th4) {
            sb.append("; refresh settings unreadable");
        }
        return sb.toString();
    }

    static String mapBindings(Context context, String str) {
        String string;
        return (str == null || str.isEmpty() || (string = p(context).getString(new StringBuilder().append("map:").append(str).toString(), BuildConfig.FLAVOR)) == null) ? BuildConfig.FLAVOR : string;
    }

    static void setMapBindings(Context context, String str, String str2) {
        if (str == null || str.isEmpty()) {
            return;
        }
        SharedPreferences.Editor editorEdit = p(context).edit();
        String str3 = "map:" + str;
        if (str2 == null) {
            str2 = BuildConfig.FLAVOR;
        }
        editorEdit.putString(str3, str2).commit();
    }

    static void addMapBinding(Context context, String str, int i, int i2, int i3) {
        addMapBinding(context, str, i, i2, i3, 0, i2, i3, 250);
    }

    static void addMapBinding(Context context, String str, int i, int i2, int i3, int i4, int i5, int i6, int i7) {
        String strMapBindings = mapBindings(context, str);
        StringBuilder sb = new StringBuilder();
        for (String str2 : strMapBindings.split(";")) {
            if (!str2.trim().isEmpty()) {
                String[] strArrSplit = str2.split(",");
                if (strArrSplit.length < 4 || !strArrSplit[0].trim().equals(String.valueOf(i))) {
                    sb.append(str2.trim()).append(';');
                }
            }
        }
        sb.append(i).append(',').append(i2).append(',').append(i3).append(",1,").append(i4).append(',').append(i5).append(',').append(i6).append(',').append(i7);
        if (i4 == 4) {
            sb.append(',').append(recoilDist(context)).append(',').append(recoilStrength(context)).append(',').append(recoilRepeat(context) ? 1 : 0);
        }
        setMapBindings(context, str, sb.toString());
    }

    static int mapCount(Context context, String str) {
        int i = 0;
        for (String str2 : mapBindings(context, str).split(";")) {
            if (!str2.trim().isEmpty()) {
                i++;
            }
        }
        return i;
    }

    static String mapLook(Context context, String str) {
        String string = null;
        if (str != null && !str.isEmpty()) {
            string = p(context).getString("look:" + str, null);
        }
        return string != null ? string : "540,1200,300,1.2";
    }

    static void setMapLook(Context context, String str, int i, int i2, int i3, float f) {
        if (str == null || str.isEmpty()) {
            return;
        }
        p(context).edit().putString("look:" + str, i + "," + i2 + "," + i3 + "," + f).commit();
    }

    static float mapSens(Context context, String str) {
        try {
            String[] strArrSplit = mapLook(context, str).split(",");
            if (strArrSplit.length >= 4) {
                return Float.parseFloat(strArrSplit[3].trim());
            }
            return 1.2f;
        } catch (Throwable th) {
            return 1.2f;
        }
    }

    static int recoilDist(Context context) {
        if (context == null) {
            return 300;
        }
        return Math.max(20, p(context).getInt("recoil_dist", 300));
    }

    static void setRecoilDist(Context context, int i) {
        p(context).edit().putInt("recoil_dist", Math.max(20, Math.min(2000, i))).commit();
    }

    static int recoilStrength(Context context) {
        return context == null ? DisplayText.DISPLAY_TEXT_MAXIMUM_SIZE : Math.max(20, p(context).getInt("recoil_str", DisplayText.DISPLAY_TEXT_MAXIMUM_SIZE));
    }

    static void setRecoilStrength(Context context, int i) {
        p(context).edit().putInt("recoil_str", Math.max(20, Math.min(2000, i))).commit();
    }

    static int recoilMode(Context context) {
        if (p(context).contains("recoil_mode2")) {
            return p(context).getInt("recoil_mode2", 2);
        }
        return 2;
    }

    static void setRecoilMode(Context context, int i) {
        p(context).edit().putInt("recoil_mode2", Math.max(0, Math.min(2, i))).commit();
    }

    static int strStep(Context context) {
        int iRecoilStrength = recoilStrength(context);
        int i = 0;
        for (int i2 = 0; i2 < STR_STEPS.length; i2++) {
            if (Math.abs(STR_STEPS[i2] - iRecoilStrength) < Math.abs(STR_STEPS[i] - iRecoilStrength)) {
                i = i2;
            }
        }
        return i;
    }

    static String fire(Context context, String str) {
        return p(context).getString("fire:" + str, BuildConfig.FLAVOR);
    }

    static String fireRef(Context context, String str) {
        return p(context).getString("fireref:" + str, BuildConfig.FLAVOR);
    }

    static void setFireRef(Context context, String str, int i, int i2, int i3) {
        p(context).edit().putString("fireref:" + str, i + "," + i2 + "," + i3).commit();
    }

    static void setFireR(Context context, String str, int i) {
        String[] strArrSplit = fire(context, str).split(",");
        if (strArrSplit.length < 3) {
            return;
        }
        p(context).edit().putString("fire:" + str, strArrSplit[0].trim() + "," + strArrSplit[1].trim() + "," + i).commit();
    }

    static void setFire(Context context, String str, int i, int i2, int i3) {
        p(context).edit().putString("fire:" + str, i + "," + i2 + "," + i3).commit();
    }

    static boolean dotOn(Context context, String str) {
        return (str == null || str.isEmpty() || !p(context).getBoolean(new StringBuilder().append("dot:").append(str).toString(), false)) ? false : true;
    }

    static void setDotOn(Context context, String str, boolean z) {
        p(context).edit().putBoolean("dot:" + str, z).commit();
    }

    static int recoilDir(Context context) {
        return p(context).getInt("recoil_dir", 0);
    }

    static void setRecoilDir(Context context, int i) {
        p(context).edit().putInt("recoil_dir", Math.max(0, Math.min(2, i))).commit();
    }

    static boolean recoilRepeat(Context context) {
        if (context == null) {
            return false;
        }
        return p(context).getBoolean("recoil_repeat", false);
    }

    static void setRecoilRepeat(Context context, boolean z) {
        p(context).edit().putBoolean("recoil_repeat", z).commit();
    }

    static int smooth(Context context) {
        if (context == null) {
            return 0;
        }
        return Math.max(0, Math.min(90, p(context).getInt("smooth", 0)));
    }

    static void setSmooth(Context context, int i) {
        p(context).edit().putInt("smooth", Math.max(0, Math.min(90, i))).commit();
    }

    static boolean aimHold(Context context) {
        return context == null || p(context).getBoolean("aim_hold", true);
    }

    static void setAimHold(Context context, boolean z) {
        p(context).edit().putBoolean("aim_hold", z).commit();
    }

    static boolean oneHand(Context context) {
        return context != null && p(context).getBoolean("one_hand", false);
    }

    static void setOneHand(Context context, boolean z) {
        p(context).edit().putBoolean("one_hand", z).commit();
    }

    static void setLaunchDone(Context context, String str) {
        if (str == null || str.isEmpty()) {
            return;
        }
        p(context).edit().putLong("launchdone:" + str, System.currentTimeMillis()).commit();
    }

    static boolean launchDoneRecently(Context context, String str) {
        return (str == null || str.isEmpty() || System.currentTimeMillis() - p(context).getLong(new StringBuilder().append("launchdone:").append(str).toString(), 0L) >= 120000) ? false : true;
    }

    static List<String> myGames(Context context) {
        ArrayList arrayList = new ArrayList();
        String string = p(context).getString("mygames", BuildConfig.FLAVOR);
        if (string == null) {
            return arrayList;
        }
        for (String str : string.split(",")) {
            String strTrim = str.trim();
            if (!strTrim.isEmpty() && !arrayList.contains(strTrim)) {
                arrayList.add(strTrim);
            }
        }
        return arrayList;
    }

    static void setMyGames(Context context, List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (String str : list) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(str);
        }
        p(context).edit().putString("mygames", sb.toString()).commit();
    }

    static void addMyGame(Context context, String str) {
        if (str == null || str.trim().isEmpty()) {
            return;
        }
        List<String> listMyGames = myGames(context);
        if (!listMyGames.contains(str)) {
            listMyGames.add(str);
        }
        setMyGames(context, listMyGames);
    }

    static void removeMyGame(Context context, String str) {
        List<String> listMyGames = myGames(context);
        listMyGames.remove(str);
        setMyGames(context, listMyGames);
    }

    static int inSpeed(Context context, String str) {
        if (str == null || str.isEmpty()) {
            return 0;
        }
        return p(context).getInt("in_speed:" + str, 0);
    }

    static void setInSpeed(Context context, String str, int i) {
        if (str == null || str.isEmpty()) {
            return;
        }
        p(context).edit().putInt("in_speed:" + str, i).commit();
    }

    static int inNatural(Context context, String str) {
        if (str == null || str.isEmpty()) {
            return -1;
        }
        return p(context).getInt("in_nat:" + str, -1);
    }

    static void setInNatural(Context context, String str, int i) {
        if (str == null || str.isEmpty()) {
            return;
        }
        p(context).edit().putInt("in_nat:" + str, i).commit();
    }

    static String applyInput(Context context, String str) {
        if (str == null || str.isEmpty()) {
            return "no game chosen";
        }
        int iInSpeed = inSpeed(context, str);
        int iInNatural = inNatural(context, str);
        if (iInSpeed <= 0 && iInNatural < 0) {
            return "no mouse settings saved for this game";
        }
        if (!Wireless.canWrite(context)) {
            return "needs the adb permission: run ACTIVATE once";
        }
        StringBuilder sb = new StringBuilder();
        ContentResolver contentResolver = context.getContentResolver();
        try {
            if (!p(context).contains("in_orig_speed")) {
                p(context).edit().putInt("in_orig_speed", Settings.System.getInt(contentResolver, SPEED_KEY, -1)).commit();
            }
            if (iInSpeed > 0) {
                Settings.System.putInt(contentResolver, SPEED_KEY, iInSpeed);
                int i = Settings.System.getInt(contentResolver, SPEED_KEY, -2);
                sb.append("pointer speed ").append(iInSpeed).append(i == iInSpeed ? " (applied)" : " (the phone kept " + i + ")");
            }
            if (iInNatural >= 0) {
                if (!p(context).contains("in_orig_nat")) {
                    p(context).edit().putInt("in_orig_nat", Settings.Secure.getInt(contentResolver, NAT_KEY, -1)).commit();
                }
                Settings.Secure.putInt(contentResolver, NAT_KEY, iInNatural);
                int i2 = Settings.Secure.getInt(contentResolver, NAT_KEY, -2);
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append("natural scrolling ").append(iInNatural == 1 ? "on" : "off").append(i2 != iInNatural ? " (the phone kept " + i2 + ")" : " (applied)");
            }
            return sb.toString();
        } catch (Throwable th) {
            return "failed: " + th.getClass().getSimpleName() + (th.getMessage() == null ? BuildConfig.FLAVOR : ": " + th.getMessage());
        }
    }

    static String restoreInput(Context context) {
        ContentResolver contentResolver = context.getContentResolver();
        StringBuilder sb = new StringBuilder();
        try {
            int i = p(context).getInt("in_orig_speed", Integer.MIN_VALUE);
            String str = "the phone's default";
            if (i != Integer.MIN_VALUE) {
                if (i < 0) {
                    Settings.System.putString(contentResolver, SPEED_KEY, null);
                } else {
                    Settings.System.putInt(contentResolver, SPEED_KEY, i);
                }
                p(context).edit().remove("in_orig_speed").commit();
                sb.append("pointer speed back to ").append(i < 0 ? "the phone's default" : String.valueOf(i));
            }
            int i2 = p(context).getInt("in_orig_nat", Integer.MIN_VALUE);
            if (i2 != Integer.MIN_VALUE) {
                if (i2 < 0) {
                    Settings.Secure.putString(contentResolver, NAT_KEY, null);
                } else {
                    Settings.Secure.putInt(contentResolver, NAT_KEY, i2);
                }
                p(context).edit().remove("in_orig_nat").commit();
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                StringBuilder sbAppend = sb.append("natural scrolling back to ");
                if (i2 >= 0) {
                    str = i2 == 1 ? "on" : "off";
                }
                sbAppend.append(str);
            }
            return sb.length() == 0 ? "nothing was changed" : sb.toString();
        } catch (Throwable th) {
            return "failed: " + th.getClass().getSimpleName();
        }
    }

    static int profileDden(Context context, String str) {
        for (String str2 : profile(context, str)) {
            if (str2.startsWith("dden:")) {
                try {
                    int i = Integer.parseInt(str2.substring(5));
                    if (i >= 120 && i <= 1200) {
                        return i;
                    }
                } catch (Exception e) {
                    Trace.swallow("GameBoost.profileDden", e);
                }
            }
        }
        return 0;
    }

    static int dden(Context context) {
        return p(context).getInt("dden", 0);
    }

    static void setDden(Context context, int i) {
        p(context).edit().putInt("dden", Math.max(0, Math.min(1200, i))).commit();
    }

    static boolean dndAuto(Context context) {
        return p(context).getBoolean("dnd_auto", false);
    }

    static void setDndAuto(Context context, boolean z) {
        p(context).edit().putBoolean("dnd_auto", z).commit();
    }

    static boolean dndByApp(Context context) {
        return p(context).getBoolean("dnd_by_app", false);
    }

    static void setDndByApp(Context context, boolean z) {
        p(context).edit().putBoolean("dnd_by_app", z).commit();
    }

    static boolean gameMode(Context context) {
        return p(context).getBoolean("game_mode", false);
    }

    static void setGameMode(Context context, boolean z) {
        p(context).edit().putBoolean("game_mode", z).commit();
    }

    static List<String> gameModeKeep(Context context) {
        ArrayList arrayList = new ArrayList();
        for (String str : p(context).getString("game_mode_keep", BuildConfig.FLAVOR).split(",")) {
            String strTrim = str.trim();
            if (!strTrim.isEmpty() && !arrayList.contains(strTrim)) {
                arrayList.add(strTrim);
            }
        }
        return arrayList;
    }

    static String closeEverythingElse(AdbManager adbManager, Context context, String str) {
        String strTrim;
        String str2 = BuildConfig.FLAVOR;
        if (!Shell.ready(adbManager)) {
            return "Game mode not run: " + Adb.lastError;
        }
        try {
            String strTrim2 = Shell.run(adbManager, "pm list packages -3").trim();
            HashSet hashSet = new HashSet();
            hashSet.add(context.getPackageName());
            if (str != null && !str.isEmpty()) {
                hashSet.add(str);
            }
            hashSet.addAll(gameModeKeep(context));
            int i = 0;
            try {
                String string = Settings.Secure.getString(context.getContentResolver(), "default_input_method");
                if (string != null && string.contains("/")) {
                    hashSet.add(string.substring(0, string.indexOf(47)));
                }
            } catch (Throwable th) {
                Trace.swallow("GameBoost.ime", th);
            }
            ArrayList arrayList = new ArrayList();
            ArrayList arrayList2 = new ArrayList();
            int i2 = 0;
            for (String str3 : strTrim2.split("\n")) {
                String strTrim3 = str3.trim();
                if (strTrim3.startsWith("package:")) {
                    String strTrim4 = strTrim3.substring(8).trim();
                    if (!strTrim4.isEmpty()) {
                        if (hashSet.contains(strTrim4)) {
                            i2++;
                        } else {
                            try {
                                strTrim = Shell.run(adbManager, "am force-stop " + strTrim4).trim();
                            } catch (Throwable th2) {
                                strTrim = "FAILED " + th2.getClass().getSimpleName() + (th2.getMessage() == null ? BuildConfig.FLAVOR : " - " + th2.getMessage());
                            }
                            if (strTrim.isEmpty()) {
                                arrayList.add(strTrim4);
                            } else {
                                arrayList2.add(strTrim4 + ": " + strTrim);
                            }
                        }
                    }
                }
            }
            StringBuilder sbAppend = new StringBuilder("Game mode: closed ").append(arrayList.size()).append(" app");
            if (arrayList.size() != 1) {
                str2 = "s";
            }
            StringBuilder sbAppend2 = sbAppend.append(str2).append(", left ").append(i2).append(" (the game, this app, the keyboard and your keep list). Android's own apps are never touched.");
            int iMin = Math.min(12, arrayList.size());
            while (i < iMin) {
                sbAppend2.append(i == 0 ? "\nClosed: " : ", ").append((String) arrayList.get(i));
                i++;
            }
            if (arrayList.size() > iMin) {
                sbAppend2.append(", and ").append(arrayList.size() - iMin).append(" more");
            }
            Iterator it = arrayList2.iterator();
            while (it.hasNext()) {
                sbAppend2.append("\nNot closed: ").append((String) it.next());
            }
            sbAppend2.append("\nAndroid can start an app again by itself, so this is a clean start, not a wall.");
            return sbAppend2.toString();
        } catch (Throwable th3) {
            String simpleName = th3.getClass().getSimpleName();
            if (th3.getMessage() != null) {
                str2 = " - " + th3.getMessage();
            }
            return "Game mode could not list the apps: " + simpleName + str2;
        }
    }

    static boolean hzBoostOn(Context context) {
        return p(context).getBoolean("hz_boost2", false);
    }

    static void setHzBoost(Context context, boolean z) {
        p(context).edit().putBoolean("hz_boost2", z).commit();
    }

    static boolean cleanLaunch(Context context) {
        return p(context).getBoolean("clean_launch", false);
    }

    static void setCleanLaunch(Context context, boolean z) {
        p(context).edit().putBoolean("clean_launch", z).commit();
    }

    static String launchSummary(Context context, String str) {
        if (cleanLaunch(context)) {
            return "LAUNCH CHANGES: none (clean launch is ON).";
        }
        StringBuilder sb = new StringBuilder("LAUNCH CHANGES: ");
        int iLaunchDres = launchDres(context, str);
        int iLaunchDden = launchDden(context, str);
        sb.append("resolution ").append(iLaunchDres < 100 ? iLaunchDres + "%" : "unchanged").append(", density ").append(iLaunchDden > 0 ? String.valueOf(iLaunchDden) : "unchanged");
        sb.append(", close-all-installed-apps ").append(gameMode(context) ? "ON" : "off");
        for (String[] strArr : LAUNCH_ACTIONS) {
            sb.append(", ").append(strArr[0]).append(' ').append(launchOn(context, strArr[0]) ? "ON" : "off");
        }
        sb.append(", refresh lock ").append(hzBoostOn(context) ? "ON" : "off").append(", do-not-disturb ").append(dndAuto(context) ? "ON" : "off");
        return sb.toString();
    }

    static String hzReport(AdbManager adbManager, Context context) {
        StringBuilder sb = new StringBuilder();
        try {
            Display display = ((DisplayManager) context.getSystemService("display")).getDisplay(0);
            Display.Mode mode = display.getMode();
            sb.append("current ").append(mode.getPhysicalWidth()).append("x").append(mode.getPhysicalHeight()).append(" @ ").append(String.format(Locale.US, "%.1f", Float.valueOf(mode.getRefreshRate()))).append(" Hz; supported: ");
            for (Display.Mode mode2 : display.getSupportedModes()) {
                sb.append(mode2.getPhysicalWidth()).append("x").append(mode2.getPhysicalHeight()).append("@").append(String.format(Locale.US, "%.0f", Float.valueOf(mode2.getRefreshRate()))).append(" ");
            }
        } catch (Throwable th) {
            sb.append("modes unreadable ").append(th.getClass().getSimpleName());
        }
        try {
            sb.append("; min/peak setting: ").append(Shell.run(adbManager, "settings get system min_refresh_rate; settings get system peak_refresh_rate").trim().replace("\n", " / "));
        } catch (Throwable th2) {
            sb.append("; settings unreadable");
        }
        return sb.toString();
    }

    static int hzHighest(Context context) {
        try {
            Display display = ((DisplayManager) context.getSystemService("display")).getDisplay(0);
            Display.Mode mode = display.getMode();
            float fMax = 0.0f;
            for (Display.Mode mode2 : display.getSupportedModes()) {
                if (mode2.getPhysicalWidth() == mode.getPhysicalWidth() && mode2.getPhysicalHeight() == mode.getPhysicalHeight()) {
                    fMax = Math.max(fMax, mode2.getRefreshRate());
                }
            }
            return Math.round(fMax);
        } catch (Throwable th) {
            return 0;
        }
    }

    static String hzBoost(Context context, AdbManager adbManager) {
        String str;
        if (!hzBoostOn(context)) {
            return "Refresh rate: left alone (switch is off).";
        }
        if (!Shell.ready(adbManager)) {
            return "Refresh rate not changed: " + Adb.lastError;
        }
        int iHzHighest = hzHighest(context);
        String strHzReport = hzReport(adbManager, context);
        if (iHzHighest < 30) {
            return "Refresh rate not changed: the display's modes could not be read. " + strHzReport;
        }
        try {
            if (!p(context).getBoolean("hz_by_app", false)) {
                p(context).edit().putString("hz_prior_min", Shell.run(adbManager, "settings get system min_refresh_rate").trim()).putString("hz_prior_peak", Shell.run(adbManager, "settings get system peak_refresh_rate").trim()).putBoolean("hz_by_app", true).commit();
            }
            Shell.run(adbManager, hzLockCmd(iHzHighest));
            return "Refresh rate: asked for " + iHzHighest + " Hz (min and peak). Before: " + strHzReport + ". After: " + hzReport(adbManager, context);
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = " - " + th.getMessage();
            }
            return "Refresh rate change failed: " + simpleName + str;
        }
    }

    static String hzRestore(Context context, AdbManager adbManager) {
        String str;
        String str2;
        if (!p(context).getBoolean("hz_by_app", false)) {
            return BuildConfig.FLAVOR;
        }
        if (!Shell.ready(adbManager)) {
            return "Refresh rate not restored yet: " + Adb.lastError;
        }
        try {
            String string = p(context).getString("hz_prior_min", "null");
            String string2 = p(context).getString("hz_prior_peak", "null");
            StringBuilder sb = new StringBuilder();
            if (string.isEmpty() || string.equals("null")) {
                str = "settings delete system min_refresh_rate";
            } else {
                str = "settings put system min_refresh_rate " + string.replaceAll("[^0-9.]", BuildConfig.FLAVOR);
            }
            sb.append(str);
            StringBuilder sbAppend = sb.append("; ");
            if (string2.isEmpty() || string2.equals("null")) {
                str2 = "settings delete system peak_refresh_rate";
            } else {
                str2 = "settings put system peak_refresh_rate " + string2.replaceAll("[^0-9.]", BuildConfig.FLAVOR);
            }
            sbAppend.append(str2);
            Shell.run(adbManager, sb.toString());
            p(context).edit().putBoolean("hz_by_app", false).commit();
            return "Refresh rate back to yours (min " + string + ", peak " + string2 + ").";
        } catch (Throwable th) {
            return "Refresh rate not restored: " + th.getClass().getSimpleName();
        }
    }

    static String hzLockCmd(int i) {
        return "settings put system min_refresh_rate " + i + "; settings put system peak_refresh_rate " + i;
    }

    static String hzUnlockCmd() {
        return "settings delete system min_refresh_rate; settings delete system peak_refresh_rate";
    }

    static String gameFpsCap(String str, int i) {
        return "cmd game set --fps " + i + " " + str;
    }

    static String gameReset(String str) {
        return "cmd game reset " + str;
    }

    static String standbyCmd(String str) {
        return "am set-standby-bucket " + str + " active";
    }

    static String whitelistCmd(String str) {
        return "cmd deviceidle whitelist +" + str;
    }

    static String clearCacheCmd() {
        return "pm trim-caches 1G";
    }

    static String closeBackgroundCmd() {
        return "am kill-all";
    }

    static int profileDres(Context context, String str) {
        for (String str2 : profile(context, str)) {
            if (str2.startsWith("dres:")) {
                try {
                    int i = Integer.parseInt(str2.substring(5));
                    if (i > 0 && i <= 100) {
                        return i;
                    }
                } catch (Exception e) {
                    Trace.swallow("GameBoost:1056", e);
                }
            }
        }
        return 100;
    }

    static String session(Context context) {
        return p(context).getString("session", BuildConfig.FLAVOR);
    }

    static void setSession(Context context, String str) {
        SharedPreferences.Editor editorEdit = p(context).edit();
        if (str == null) {
            str = BuildConfig.FLAVOR;
        }
        editorEdit.putString("session", str).commit();
    }

    static int launchDres(Context context, String str) {
        int iProfileDres = profileDres(context, str);
        return iProfileDres < 100 ? iProfileDres : dres(context);
    }

    static int launchDden(Context context, String str) {
        int iProfileDden = profileDden(context, str);
        return iProfileDden > 0 ? iProfileDden : dden(context);
    }

    static int dres(Context context) {
        return p(context).getInt("dres", 100);
    }

    static void setDres(Context context, int i) {
        p(context).edit().putInt("dres", i).commit();
    }
}
