package com.tb.factoryreset;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import java.util.ArrayList;
import java.util.List;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class ActivateAll {
    private ActivateAll() {
    }

    static final class Step {
        final Intent ask;
        final Runnable direct;
        final String name;
        final boolean on;
        final String state;

        Step(String str, boolean z, String str2, Intent intent, Runnable runnable) {
            this.name = str;
            this.on = z;
            this.state = str2;
            this.ask = intent;
            this.direct = runnable;
        }
    }

    static boolean isOwner(Context context) {
        DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService("device_policy");
        if (devicePolicyManager != null) {
            try {
                return devicePolicyManager.isDeviceOwnerApp(context.getPackageName());
            } catch (Throwable th) {
                return false;
            }
        }
        return false;
    }

    static boolean canInstall(Context context) {
        try {
            return context.getPackageManager().canRequestPackageInstalls();
        } catch (Throwable th) {
            return false;
        }
    }

    static List<Step> steps(final Activity activity) {
        ArrayList arrayList = new ArrayList();
        String packageName = activity.getPackageName();
        arrayList.add(new Step("Device owner", isOwner(activity), isOwner(activity) ? "granted. Left alone: it comes from Settings, and this button never touches it." : "not device owner. That one is set from Settings by hand; this button does not ask for it.", null, null));
        arrayList.add(new Step("Display over other apps", Settings.canDrawOverlays(activity), Settings.canDrawOverlays(activity) ? "granted. The drawer and the counter can draw over a game." : "not granted. Android's own screen opens to allow it.", new Intent("android.settings.action.MANAGE_OVERLAY_PERMISSION", Uri.parse("package:" + packageName)), null));
        arrayList.add(new Step("Do Not Disturb access", GameBoost.dndAllowed(activity), GameBoost.dndAllowed(activity) ? "granted. Do Not Disturb can be switched before a game and put back after it." : "not granted. Android's own screen opens to allow it.", new Intent("android.settings.NOTIFICATION_POLICY_ACCESS_SETTINGS"), null));
        arrayList.add(new Step("Install updates from this app", canInstall(activity), canInstall(activity) ? "granted. The updater can install what it downloads." : "not granted. Android's own screen opens to allow it.", new Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES", Uri.parse("package:" + packageName)), null));
        boolean zBatteryFree = KeepAliveService.batteryFree(activity);
        arrayList.add(new Step("Battery: no restrictions", zBatteryFree, zBatteryFree ? "granted. Android will not put the app to sleep in the background." : "not granted. Android's own question opens to allow it.", new Intent("android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS", Uri.parse("package:" + packageName)), null));
        boolean zCanWrite = Wireless.canWrite(activity);
        arrayList.add(new Step("Wireless debugging permission (one grant for everything)", zCanWrite, zCanWrite ? "granted once, and every feature reads this same grant: display, animation, the bridge and the updater. Nothing turns it off when another feature is switched on." : "not granted yet. It is given once by ACTIVATE (the pairing step) and then used by every feature; it is never asked for twice.", null, null));
        boolean zRunning = MappingBridge.running();
        arrayList.add(new Step("Touch bridge (keys and touches into a game)", zRunning, zRunning ? "running. Keys, mouse and the recoil pull reach the game through it." : "not running. It is started here; it needs the wireless debugging session below.", null, new Runnable() { // from class: com.tb.factoryreset.ActivateAll$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                ActivateAll.lambda$steps$0(activity);
            }
        }));
        boolean zConnected = Adb.connected();
        arrayList.add(new Step("Wireless debugging session", zConnected, zConnected ? "connected. The app can read and set what Android hides from ordinary apps." : "not connected. It needs the one-time pairing: open Pair and activate, put the pairing code in, and this line turns green.", null, null));
        arrayList.add(new Step("Drawer and frame counter", true, FpsOverlayService.RUNNING ? "running (a game is open). It closes by itself when you leave the game." : "starts when you open a game and closes when you leave it. ACTIVATE does not start it.", null, null));
        arrayList.add(new Step("Keep alive in the background", KeepAliveService.on(activity), KeepAliveService.on(activity) ? "on. The app comes back after a restart of the phone." : "off. Switched on here.", null, new Runnable() { // from class: com.tb.factoryreset.ActivateAll$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                ActivateAll.lambda$steps$1(activity);
            }
        }));
        return arrayList;
    }

    static /* synthetic */ void lambda$steps$0(Activity activity) {
        if (MappingBridge.running()) {
            return;
        }
        for (String str : MappingBridge.start(activity).split("\n")) {
            Activator.log("ACTIVATE ALL, bridge: " + str);
        }
    }

    static /* synthetic */ void lambda$steps$1(Activity activity) {
        if (KeepAliveService.on(activity)) {
            return;
        }
        KeepAliveService.setOn(activity, true);
    }

    static String report(Activity activity) {
        StringBuilder sb = new StringBuilder();
        for (Step step : steps(activity)) {
            sb.append(step.on ? "✓ " : "✗ ").append(step.name).append(": ").append(step.state).append('\n');
        }
        return sb.toString().trim();
    }

    static List<Intent> screens(Activity activity) {
        ArrayList arrayList = new ArrayList();
        for (Step step : steps(activity)) {
            if (!step.on && step.ask != null) {
                arrayList.add(step.ask);
            }
        }
        return arrayList;
    }

    static String direct(Activity activity) {
        StringBuilder sb = new StringBuilder();
        for (Step step : steps(activity)) {
            if (!step.on && step.direct != null) {
                try {
                    step.direct.run();
                    sb.append("Did: ").append(step.name).append(".\n");
                } catch (Throwable th) {
                    sb.append("Failed: ").append(step.name).append(": ").append(th.getClass().getSimpleName()).append(th.getMessage() == null ? BuildConfig.FLAVOR : " - " + th.getMessage()).append('\n');
                }
            }
        }
        return sb.toString().trim();
    }
}
