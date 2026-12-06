package com.tb.factoryreset;

import android.content.Context;
import android.content.SharedPreferences;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
public final class Faith {
    static final String KEY = "answer";
    static final String PREFS = "faith";
    public static final String MUSLIM = "muslim";
    public static final String[] KEYS = {MUSLIM, "christian", "jewish", "buddhist", "other", "skip"};
    public static final String[] LABELS = {"Muslim", "Christian", "Jewish", "Buddhist", "Other", "Prefer not to say"};

    private Faith() {
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, 0);
    }

    public static String answer(Context context) {
        try {
            return prefs(context).getString(KEY, BuildConfig.FLAVOR);
        } catch (Throwable th) {
            return BuildConfig.FLAVOR;
        }
    }

    public static boolean asked(Context context) {
        return !answer(context).isEmpty();
    }

    public static void set(Context context, String str) {
        try {
            prefs(context).edit().putString(KEY, str).apply();
        } catch (Throwable th) {
            Trace.swallow("Faith:27", th);
        }
    }

    public static boolean isMuslim(Context context) {
        return MUSLIM.equals(answer(context));
    }

    public static String label(String str) {
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i].equals(str)) {
                return LABELS[i];
            }
        }
        return str;
    }

    public static String describe(Context context) {
        String strAnswer = answer(context);
        if (strAnswer.isEmpty()) {
            return "Not answered yet. Nothing is scheduled.";
        }
        if (MUSLIM.equals(strAnswer)) {
            return "Muslim: prayer-time reminders and the spoken salawat every three hours are on.";
        }
        return label(strAnswer) + ": nothing is scheduled.";
    }
}
