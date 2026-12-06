package com.tb.factoryreset;

import java.util.HashMap;
import java.util.Map;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Trace {
    private static final Map<String, Integer> SEEN = new HashMap();

    private Trace() {
    }

    static void step(String str) {
        Log.auto(str);
    }

    static void swallow(String str, Throwable th) {
        int iIntValue;
        String str2;
        String str3;
        try {
            synchronized (SEEN) {
                Integer num = SEEN.get(str);
                iIntValue = 1;
                if (num != null) {
                    iIntValue = 1 + num.intValue();
                }
                SEEN.put(str, Integer.valueOf(iIntValue));
            }
            if (th == null) {
                str3 = "?";
            } else {
                String name = th.getClass().getName();
                if (th.getMessage() == null) {
                    str2 = BuildConfig.FLAVOR;
                } else {
                    str2 = " - " + th.getMessage();
                }
                str3 = name + str2;
            }
            String str4 = "caught at " + str + ": " + str3;
            if (iIntValue <= 3 || iIntValue % 100 == 0) {
                Log.add("trace", 'E', str4 + (iIntValue > 3 ? " (" + iIntValue + " times)" : BuildConfig.FLAVOR));
            }
        } catch (Throwable th2) {
        }
    }

    static String dump() {
        return Log.last(80);
    }
}
