package com.tb.factoryreset;

import android.content.Context;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Map;

/* JADX INFO: loaded from: classes.dex */
final class Guard {
    private static final Map<String, long[]> FAILS = new HashMap();

    private Guard() {
    }

    static synchronized boolean failed(Context context, String str, Throwable th) {
        boolean z;
        try {
            StringWriter stringWriter = new StringWriter();
            th.printStackTrace(new PrintWriter(stringWriter));
            Log.add("guard", 'E', str + " failed and was kept from crashing the app: " + String.valueOf(stringWriter));
        } catch (Throwable th2) {
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        long[] jArr = FAILS.get(str);
        if (jArr == null || jCurrentTimeMillis - jArr[0] > 120000) {
            jArr = new long[]{jCurrentTimeMillis, 0};
            FAILS.put(str, jArr);
        }
        jArr[1] = jArr[1] + 1;
        z = jArr[1] < 3;
        if (z && context != null) {
            try {
                Background.scheduleRevival(context, jArr[1] * 5000, str + " failed");
            } catch (Throwable th3) {
                Trace.swallow("Guard.revive", th3);
            }
        }
        return z;
    }
}
