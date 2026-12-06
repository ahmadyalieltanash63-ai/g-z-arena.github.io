package com.tb.factoryreset;

import android.content.Context;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Sens {

    static final class P {
        String name = BuildConfig.FLAVOR;
        float value = 1.2f;
        int key = -1;

        P() {
        }
    }

    private Sens() {
    }

    private static String key(String str) {
        return "sens:" + str;
    }

    static List<P> load(Context context, String str) {
        String string;
        ArrayList arrayList = new ArrayList();
        if (str == null || str.isEmpty() || (string = GameBoost.p(context).getString(key(str), BuildConfig.FLAVOR)) == null || string.trim().isEmpty()) {
            return arrayList;
        }
        for (String str2 : string.split(";")) {
            String strTrim = str2.trim();
            if (!strTrim.isEmpty()) {
                String[] strArrSplit = strTrim.split("\\|", -1);
                if (strArrSplit.length >= 3) {
                    try {
                        P p = new P();
                        p.name = strArrSplit[0].replace("~", "|");
                        p.value = Float.parseFloat(strArrSplit[1].trim());
                        p.key = Integer.parseInt(strArrSplit[2].trim());
                        arrayList.add(p);
                    } catch (Throwable th) {
                        Trace.swallow("sens.parse", th);
                    }
                }
            }
        }
        return arrayList;
    }

    static void save(Context context, String str, List<P> list) {
        if (str == null || str.isEmpty()) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (P p : list) {
            sb.append(p.name.replace("|", "~")).append('|').append(String.format(Locale.US, "%.2f", Float.valueOf(p.value))).append('|').append(p.key).append(';');
        }
        GameBoost.p(context).edit().putString(key(str), sb.toString()).commit();
    }

    static String line(P p) {
        String str;
        String str2 = p.name;
        String str3 = String.format(Locale.US, "%.2f", Float.valueOf(p.value));
        if (p.key < 0) {
            str = "  no key yet";
        } else {
            str = "  key " + p.key;
        }
        return str2 + "  " + str3 + "x" + str;
    }
}
