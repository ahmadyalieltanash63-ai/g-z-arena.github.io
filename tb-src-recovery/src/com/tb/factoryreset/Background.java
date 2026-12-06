package com.tb.factoryreset;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Background {
    private Background() {
    }

    static SharedPreferences p(Context context) {
        return context.getSharedPreferences("background", 0);
    }

    static boolean overlayWanted(Context context) {
        return p(context).getBoolean("overlay", false);
    }

    static void setOverlayWanted(Context context, boolean z) {
        p(context).edit().putBoolean("overlay", z).commit();
    }

    static void scheduleRevival(Context context, long j, String str) {
        try {
            ((AlarmManager) context.getSystemService("alarm")).setAndAllowWhileIdle(0, System.currentTimeMillis() + j, PendingIntent.getBroadcast(context, 31, new Intent(context, (Class<?>) RevivalReceiver.class).setAction("com.tb.factoryreset.REVIVE").putExtra("why", str), 201326592));
            Activator.log("Background: revival alarm set in " + (j / 1000) + " s (" + str + ")");
        } catch (Throwable th) {
            Activator.log("Background: revival alarm failed: " + th.getClass().getSimpleName());
        }
    }

    static String revive(Context context) {
        String str;
        StringBuilder sb = new StringBuilder();
        try {
            if (KeepAliveService.on(context) && !KeepAliveService.RUNNING) {
                context.startForegroundService(new Intent(context, (Class<?>) KeepAliveService.class));
                sb.append("background service restarted; ");
            }
        } catch (Throwable th) {
            StringBuilder sbAppend = sb.append("restart refused: ").append(th.getClass().getName());
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = " - " + th.getMessage();
            }
            sbAppend.append(str);
        }
        return sb.toString();
    }

    private static String run(AdbManager adbManager, String str) {
        String str2 = BuildConfig.FLAVOR;
        try {
            String strRun = Shell.run(adbManager, str);
            return strRun == null ? BuildConfig.FLAVOR : strRun.trim();
        } catch (Throwable th) {
            String name = th.getClass().getName();
            if (th.getMessage() != null) {
                str2 = " - " + th.getMessage();
            }
            return "FAILED " + name + str2;
        }
    }

    private static String one(String str) {
        if (str == null || str.isEmpty()) {
            return "(no output)";
        }
        String strTrim = str.replace('\n', ' ').trim();
        if (strTrim.length() <= 160) {
            return strTrim;
        }
        return strTrim.substring(0, 157) + "...";
    }

    static String allow(AdbManager adbManager, Context context, String str, boolean z) {
        StringBuilder sb = new StringBuilder();
        sb.append(str).append(":\n");
        String strRun = run(adbManager, "dumpsys deviceidle whitelist +" + str);
        boolean z2 = false;
        for (String str2 : run(adbManager, "dumpsys deviceidle whitelist").split("\n")) {
            if (str2.contains(str)) {
                z2 = true;
                break;
            }
        }
        sb.append("  battery allow-list: ").append(z2 ? "ON, read back from the list" : "NOT in the list after the change").append(" (answer: ").append(one(strRun)).append(")\n");
        if (z) {
            sb.append("  Android's own check isIgnoringBatteryOptimizations: ").append(KeepAliveService.batteryFree(context) ? "true" : "false").append('\n');
        }
        String strRun2 = run(adbManager, "cmd appops set " + str + " RUN_ANY_IN_BACKGROUND allow");
        run(adbManager, "cmd appops set " + str + " RUN_IN_BACKGROUND allow");
        StringBuilder sbAppend = sb.append("  run in background: ").append(one(run(adbManager, "cmd appops get " + str + " RUN_ANY_IN_BACKGROUND")));
        boolean zIsEmpty = strRun2.isEmpty();
        String str3 = BuildConfig.FLAVOR;
        sbAppend.append(zIsEmpty ? BuildConfig.FLAVOR : " (set said: " + one(strRun2) + ")").append('\n');
        String strRun3 = run(adbManager, "am set-standby-bucket " + str + " active");
        StringBuilder sbAppend2 = sb.append("  standby bucket: ").append(one(run(adbManager, "am get-standby-bucket " + str))).append(" (10 = active)");
        if (!strRun3.isEmpty()) {
            str3 = " (set said: " + one(strRun3) + ")";
        }
        sbAppend2.append(str3).append('\n');
        return sb.toString();
    }

    static String harden(Context context) {
        AdbManager adbManager = Adb.get(context);
        if (!Shell.ready(adbManager)) {
            return "No adb connection, so nothing could be changed: " + Adb.lastError;
        }
        StringBuilder sb = new StringBuilder("--- Background: what the phone answered ---\n");
        sb.append(allow(adbManager, context, context.getPackageName(), true));
        List<String> listMyGames = GameBoost.myGames(context);
        String strGame = GameBoost.game(context);
        if (strGame != null && !strGame.isEmpty() && !listMyGames.contains(strGame)) {
            ArrayList arrayList = new ArrayList(listMyGames);
            arrayList.add(strGame);
            listMyGames = arrayList;
        }
        int i = 0;
        for (String str : listMyGames) {
            if (str != null && !str.isEmpty() && !str.equals(context.getPackageName())) {
                sb.append(allow(adbManager, context, str, false));
                i++;
            }
        }
        if (i == 0) {
            sb.append("No games added in GAMING yet, so only this app was changed.\n");
        }
        String strRun = run(adbManager, "device_config put activity_manager max_phantom_processes 2147483647");
        String strRun2 = run(adbManager, "device_config get activity_manager max_phantom_processes");
        String strRun3 = run(adbManager, "settings put global settings_enable_monitor_phantom_procs false");
        String strRun4 = run(adbManager, "settings get global settings_enable_monitor_phantom_procs");
        StringBuilder sbAppend = sb.append("phantom-process limit (keeps the bridge helper from being killed): ").append(one(strRun2));
        boolean zIsEmpty = strRun.isEmpty();
        String str2 = BuildConfig.FLAVOR;
        sbAppend.append(zIsEmpty ? BuildConfig.FLAVOR : " (set said: " + one(strRun) + ")").append('\n');
        StringBuilder sbAppend2 = sb.append("phantom-process monitor: ").append(one(strRun4)).append(" (false = off)");
        if (!strRun3.isEmpty()) {
            str2 = " (set said: " + one(strRun3) + ")";
        }
        sbAppend2.append(str2).append('\n');
        sb.append("Overlay wanted: ").append(overlayWanted(context) ? "yes" : "no").append("; background service: ").append(KeepAliveService.RUNNING ? "running" : "not running").append('\n');
        sb.append("Not possible from an app: Samsung's own \"sleeping apps\" list and Android's low-memory killer. If a game still closes with the screen off, add it to Never sleeping apps in Battery settings by hand.\n");
        sb.append("--- end ---");
        Activator.log(sb.toString());
        return sb.toString();
    }
}
