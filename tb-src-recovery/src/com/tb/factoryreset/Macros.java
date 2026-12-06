package com.tb.factoryreset;

import android.content.Context;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Macros {

    static final class M {
        String name = BuildConfig.FLAVOR;
        List<String> steps = new ArrayList();
        int holdMs = 120;
        int waitMs = 250;

        M() {
        }
    }

    private Macros() {
    }

    private static String key(String str) {
        return "macros:" + str;
    }

    static List<M> load(Context context, String str) {
        String string;
        ArrayList arrayList = new ArrayList();
        if (str == null || str.isEmpty() || (string = GameBoost.p(context).getString(key(str), BuildConfig.FLAVOR)) == null || string.trim().isEmpty()) {
            return arrayList;
        }
        for (String str2 : string.split(";")) {
            String strTrim = str2.trim();
            if (!strTrim.isEmpty()) {
                String[] strArrSplit = strTrim.split("\\|", -1);
                if (strArrSplit.length >= 4) {
                    try {
                        M m = new M();
                        m.name = strArrSplit[0].replace("~", "|");
                        m.holdMs = Integer.parseInt(strArrSplit[2].trim());
                        m.waitMs = Integer.parseInt(strArrSplit[3].trim());
                        for (String str3 : strArrSplit[1].split(",")) {
                            if (!str3.trim().isEmpty()) {
                                m.steps.add(str3.trim());
                            }
                        }
                        arrayList.add(m);
                    } catch (Throwable th) {
                        Trace.swallow("macros.parse", th);
                    }
                }
            }
        }
        return arrayList;
    }

    static void save(Context context, String str, List<M> list) {
        if (str == null || str.isEmpty()) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (M m : list) {
            sb.append(m.name.replace("|", "~")).append('|');
            for (int i = 0; i < m.steps.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(m.steps.get(i));
            }
            sb.append('|').append(m.holdMs).append('|').append(m.waitMs).append(';');
        }
        GameBoost.p(context).edit().putString(key(str), sb.toString()).commit();
    }

    static String run(Context context, String str, M m) {
        Snaps.S next;
        if (m.steps.isEmpty()) {
            return m.name + ": it has no steps.";
        }
        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (String str2 : m.steps) {
            Iterator<Snaps.S> it = Snaps.load(context, str).iterator();
            do {
                if (!it.hasNext()) {
                    next = null;
                    break;
                }
                next = it.next();
            } while (!next.name.equals(str2));
            if (next == null) {
                sb.append("step \"").append(str2).append("\" has no snap point any more. ");
            } else {
                Context context2 = context;
                i++;
                if (!Injector.stroke(context2, next.x, next.y, next.x, next.y, Math.max(40, m.holdMs))) {
                    sb.append("step \"").append(str2).append("\" could not be sent. ");
                    break;
                }
                try {
                    Thread.sleep(Math.max(20, m.waitMs));
                    context = context2;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }
        return m.name + ": " + i + " of " + m.steps.size() + " step" + (m.steps.size() == 1 ? BuildConfig.FLAVOR : "s") + " sent. " + sb.toString().trim();
    }

    static String line(M m) {
        return m.name + "  (" + m.steps.size() + " step" + (m.steps.size() == 1 ? BuildConfig.FLAVOR : "s") + ": " + (m.steps.isEmpty() ? "none" : join(m.steps)) + ")";
    }

    private static String join(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(" > ");
            }
            sb.append(list.get(i));
        }
        return sb.toString();
    }
}
