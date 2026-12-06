package com.tb.factoryreset;

import android.content.Context;

/* JADX INFO: loaded from: classes.dex */
final class Injector {
    static final int BRIDGE = 1;
    static final int INPUT_CMD = 2;
    static final int NONE = 0;
    static final int SHIZUKU = 3;

    private Injector() {
    }

    static int path(Context context) {
        if (MappingBridge.running()) {
            return 1;
        }
        if (ShizukuState.ready()) {
            return 3;
        }
        return Adb.connected() ? 2 : 0;
    }

    static boolean any(Context context) {
        return path(context) != 0;
    }

    static String name(Context context) {
        switch (path(context)) {
            case 1:
                return "the bridge helper";
            case 2:
                return "the phone's input command over adb";
            case 3:
                return "Shizuku (shell user), input command";
            default:
                return "nothing yet";
        }
    }

    static String line(Context context) {
        switch (path(context)) {
            case 1:
                return "Touches go through the bridge helper (adb). It also reads the keyboard and the mouse.";
            case 2:
                return "Touches go through the phone's own input command over adb: no helper needed. Each touch is one command, so it is slower than the helper.";
            case 3:
                return "Touches go through Shizuku, which runs them as the shell user: no adb session and no helper needed. Each touch is one command, so it is slower than the helper.";
            default:
                return "No way to touch the screen yet: no adb connection and no helper. Run REPAIR THE BRIDGE.";
        }
    }

    static boolean tap(Context context, int i, int i2) {
        if (MappingBridge.running()) {
            return false;
        }
        AdbManager adbManager = Adb.get(context);
        if (!Shell.ready(adbManager)) {
            return false;
        }
        try {
            return Shell.run(adbManager, "input tap " + i + " " + i2 + " 2>&1; echo rc=$?", 12000L).contains("rc=0");
        } catch (Throwable th) {
            Trace.swallow("Injector.tap", th);
            return false;
        }
    }

    static boolean stroke(Context context, int i, int i2, int i3, int i4, int i5) {
        AdbManager adbManager = Adb.get(context);
        if (!Shell.ready(adbManager)) {
            return false;
        }
        try {
            return Shell.run(adbManager, "input swipe " + i + " " + i2 + " " + i3 + " " + i4 + " " + Math.max(20, i5) + " 2>&1; echo rc=$?", 15000L).contains("rc=0");
        } catch (Throwable th) {
            Trace.swallow("Injector.stroke", th);
            return false;
        }
    }
}
