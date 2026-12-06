package com.tb.factoryreset;

import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class HelperDex {
    static final String DEX = "/data/local/tmp/tbfr.dex";

    private HelperDex() {
    }

    static String prepare(AdbManager adbManager, String str) {
        String str2;
        if (!Shell.ready(adbManager)) {
            return "no adb session, so nothing was written: " + Adb.lastError;
        }
        try {
            String strReplace = Shell.run(adbManager, "cd /data/local/tmp 2>&1 && (unzip -o " + str + " classes.dex >/dev/null 2>&1 || busybox unzip -o " + str + " classes.dex >/dev/null 2>&1 || toybox unzip -o " + str + " classes.dex >/dev/null 2>&1) ; mv -f classes.dex tbfr.dex 2>&1 ; ls -l /data/local/tmp/tbfr.dex 2>&1 ; [ \"$(head -c 4 /data/local/tmp/tbfr.dex 2>/dev/null)\" = dex ] && echo dex-ok || echo dex-bad", 20000L).trim().replace('\n', ' ');
            return (strReplace.contains("dex-ok") ? "written from the apk: " : "not written: ") + strReplace;
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str2 = BuildConfig.FLAVOR;
            } else {
                str2 = " - " + th.getMessage();
            }
            return "the dex could not be written: " + simpleName + str2;
        }
    }
}
