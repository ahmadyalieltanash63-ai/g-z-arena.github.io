package com.tb.factoryreset;

import android.content.Context;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class ShizukuState {
    private ShizukuState() {
    }

    static boolean installed(Context context) {
        return Shell.shizukuInstalled();
    }

    static boolean running() {
        return Shell.shizukuRunning();
    }

    static boolean granted() {
        return Shell.shizukuAllowed();
    }

    static boolean ready() {
        return Shell.shizukuReady();
    }

    static int uid() {
        return Shell.shizukuUid();
    }

    static int version() {
        return Shell.shizukuVersion();
    }

    static String action(Context context) {
        if (!installed(context)) {
            return "Shizuku is not installed. Install moe.shizuku.manager and start it once; without it touches use the slower adb command.";
        }
        if (running()) {
            return !granted() ? "Shizuku is running. Allow this app in Shizuku's app list once; the grant stays." : BuildConfig.FLAVOR;
        }
        return "Shizuku is installed but not running. Open Shizuku and start it (it needs wireless debugging), then come back.";
    }

    static String report(Context context) {
        StringBuilder sb = new StringBuilder();
        sb.append("Shizuku installed: ").append(installed(context) ? "yes (moe.shizuku.manager)" : "no").append('\n');
        sb.append("Shizuku running: ").append(running() ? "yes" : "no").append('\n');
        sb.append("This app allowed in Shizuku: ").append(granted() ? "yes" : "no").append('\n');
        if (running()) {
            sb.append("Shizuku uid: ").append(uid()).append(" (2000 is the shell user), version ").append(version()).append('\n');
        }
        sb.append("Route for touches now: ").append(Injector.name(context)).append('\n');
        String strAction = action(context);
        if (!strAction.isEmpty()) {
            sb.append("What to do: ").append(strAction).append('\n');
        }
        return sb.toString();
    }

    static String fix(Context context) {
        if (!installed(context)) {
            return "Shizuku is not installed. Its package is moe.shizuku.manager.";
        }
        if (running()) {
            return !granted() ? Shell.askPermission() : "Shizuku is ready and this app is allowed.";
        }
        return Shell.openManager(context) + " Start it there, then press this again.";
    }
}
