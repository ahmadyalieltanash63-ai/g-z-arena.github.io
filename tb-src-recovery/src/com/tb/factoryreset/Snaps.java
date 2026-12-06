package com.tb.factoryreset;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Snaps {

    static final class S {
        int x;
        int y;
        String name = BuildConfig.FLAVOR;
        int key = -1;

        S() {
        }
    }

    private Snaps() {
    }

    private static String storeKey(String str) {
        return "snaps:" + str;
    }

    private static String lastKey(String str) {
        return "snaps:last:" + str;
    }

    static List<S> load(Context context, String str) {
        String string;
        ArrayList arrayList = new ArrayList();
        if (str == null || str.isEmpty() || (string = GameBoost.p(context).getString(storeKey(str), BuildConfig.FLAVOR)) == null || string.trim().isEmpty()) {
            return arrayList;
        }
        for (String str2 : string.split(";")) {
            String strTrim = str2.trim();
            if (!strTrim.isEmpty()) {
                String[] strArrSplit = strTrim.split("\\|", -1);
                if (strArrSplit.length >= 4) {
                    try {
                        S s = new S();
                        s.name = strArrSplit[0].replace("~", "|");
                        s.x = Integer.parseInt(strArrSplit[1].trim());
                        s.y = Integer.parseInt(strArrSplit[2].trim());
                        s.key = Integer.parseInt(strArrSplit[3].trim());
                        arrayList.add(s);
                    } catch (Throwable th) {
                        Trace.swallow("snaps.parse", th);
                    }
                }
            }
        }
        return arrayList;
    }

    static void save(Context context, String str, List<S> list) {
        if (str == null || str.isEmpty()) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (S s : list) {
            sb.append(s.name.replace("|", "~")).append('|').append(s.x).append('|').append(s.y).append('|').append(s.key).append(';');
        }
        GameBoost.p(context).edit().putString(storeKey(str), sb.toString()).commit();
    }

    static String last(Context context, String str) {
        String string = GameBoost.p(context).getString(lastKey(str), BuildConfig.FLAVOR);
        return string == null ? BuildConfig.FLAVOR : string;
    }

    static void setLast(Context context, String str, String str2) {
        SharedPreferences.Editor editorEdit = GameBoost.p(context).edit();
        String strLastKey = lastKey(str);
        if (str2 == null) {
            str2 = BuildConfig.FLAVOR;
        }
        editorEdit.putString(strLastKey, str2).commit();
    }

    static String command(int i, int i2, int i3, int i4, int i5) {
        return "input swipe " + i + " " + i2 + " " + i3 + " " + i4 + " " + i5;
    }

    static int duration(int i, int i2, int i3, int i4, int i5) {
        return Math.max(90, Math.min(700, (int) Math.round((Math.hypot(i3 - i, i4 - i2) * 1000.0d) / ((double) Math.max(40, i5)))));
    }

    static String fire(Context context, String str, S s, int i, int i2) {
        int iDuration = duration(i, i2, s.x, s.y, GameBoost.recoilStrength(context));
        String strCommand = command(i, i2, s.x, s.y, iDuration);
        boolean zStroke = Injector.stroke(context, i, i2, s.x, s.y, iDuration);
        setLast(context, str, s.name);
        return (zStroke ? "sent: " : "not sent: ") + strCommand;
    }

    static String back(Context context, String str, int i, int i2) {
        S next;
        String strLast = last(context, str);
        Iterator<S> it = load(context, str).iterator();
        do {
            if (!it.hasNext()) {
                next = null;
                break;
            }
            next = it.next();
        } while (!next.name.equals(strLast));
        if (next == null) {
            return "Nothing to go back from: no snap point has been used yet, so the app does not know how far the view was moved.";
        }
        int iDuration = duration(next.x, next.y, i, i2, GameBoost.recoilStrength(context));
        String strCommand = command(next.x, next.y, i, i2, iDuration);
        boolean zStroke = Injector.stroke(context, next.x, next.y, i, i2, iDuration);
        setLast(context, str, BuildConfig.FLAVOR);
        return (zStroke ? "sent: " : "not sent: ") + strCommand;
    }

    static String line(S s) {
        String str;
        String str2 = s.name;
        int i = s.x;
        int i2 = s.y;
        if (s.key < 0) {
            str = "  no key yet";
        } else {
            str = "  key " + s.key;
        }
        return str2 + "  (" + i + "," + i2 + ")" + str;
    }
}
