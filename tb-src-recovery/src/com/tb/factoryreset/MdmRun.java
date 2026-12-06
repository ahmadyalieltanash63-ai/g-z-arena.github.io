package com.tb.factoryreset;

import android.content.Context;

/* JADX INFO: loaded from: classes.dex */
final class MdmRun {
    private MdmRun() {
    }

    static String run(Context context, boolean z, boolean z2) {
        return run(context, z, z2, true);
    }

    static String run(Context context, boolean z, boolean z2, boolean z3) {
        String str;
        String strKeepLine;
        String all;
        String strUninstallInstalled;
        try {
            if (z) {
                str = "Wallpapers before the change:\n" + Wallpaper.saveCurrent(context) + "\n" + Wallpaper.applyBundled(context, null, null);
            } else {
                str = "Wallpapers:\n" + Wallpaper.restoreSaved(context);
            }
        } catch (Throwable th) {
            str = "Wallpapers failed: " + th.getClass().getSimpleName() + " - " + th.getMessage();
        }
        try {
            if (z) {
                strKeepLine = "Wi-Fi:\n" + WifiSetup.add(context);
            } else {
                strKeepLine = WifiSetup.keepLine();
            }
        } catch (Throwable th2) {
            strKeepLine = "Wi-Fi failed: " + th2.getClass().getSimpleName() + " - " + th2.getMessage();
        }
        try {
            all = z ? Mdm.setAll(context, z3) : Mdm.removeAll(context);
        } catch (Throwable th3) {
            all = "Failed: " + th3.getClass().getSimpleName() + " - " + th3.getMessage();
        }
        String str2 = all + "\n\n" + str + "\n\n" + strKeepLine;
        if (!z && z2) {
            try {
                strUninstallInstalled = Mdm.uninstallInstalled(context);
            } catch (Throwable th4) {
                strUninstallInstalled = "Uninstall failed: " + th4.getClass().getSimpleName();
            }
            return str2 + "\n\nApps installed by SET MDM:\n" + strUninstallInstalled;
        }
        return str2;
    }
}
