package com.tb.factoryreset;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Iterator;
import java.util.concurrent.CopyOnWriteArrayList;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class SetupState {
    static final CopyOnWriteArrayList<Listener> LISTENERS = new CopyOnWriteArrayList<>();
    static volatile String STEP = BuildConfig.FLAVOR;
    static volatile boolean RUNNING = false;

    interface Listener {
        void line(String str);
    }

    private SetupState() {
    }

    static SharedPreferences p(Context context) {
        return context.getSharedPreferences("setup_job", 0);
    }

    static boolean pending(Context context) {
        return p(context).getBoolean("pending", false);
    }

    static String kind(Context context) {
        return p(context).getString("kind", "everything");
    }

    static String typed(Context context) {
        return p(context).getString("typed", BuildConfig.FLAVOR);
    }

    static String stage(Context context) {
        return p(context).getString("stage", "policies");
    }

    static void stage(Context context, String str) {
        p(context).edit().putString("stage", str).commit();
    }

    static boolean wifiPending(Context context) {
        return p(context).getBoolean("wifi_pending", false);
    }

    static void wifiPending(Context context, boolean z) {
        p(context).edit().putBoolean("wifi_pending", z).commit();
    }

    static void begin(Context context, String str, String str2) {
        SharedPreferences.Editor editorPutString = p(context).edit().putBoolean("pending", true).putString("kind", str);
        if (str2 == null) {
            str2 = BuildConfig.FLAVOR;
        }
        editorPutString.putString("typed", str2).putString("stage", "policies").putBoolean("wifi_pending", false).putLong("started", System.currentTimeMillis()).commit();
    }

    static void finish(Context context) {
        p(context).edit().putBoolean("pending", false).putBoolean("wifi_pending", false).commit();
    }

    static void add(Context context, String str) {
        if (str == null) {
            return;
        }
        Log.add("MDM set-up", 'I', str);
        Iterator<Listener> it = LISTENERS.iterator();
        while (it.hasNext()) {
            try {
                it.next().line(str);
            } catch (Throwable th) {
                Trace.swallow("SetupState:54", th);
            }
        }
    }
}
