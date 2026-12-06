package com.tb.factoryreset;

import android.content.Context;
import android.util.Base64;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import org.bouncycastle.asn1.x509.DisplayText;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Controls {
    static final int COMBO = 10;
    static final int DRAG = 4;
    static final int HOLD = 2;
    static final int INFINITE = 7;
    static final int LONGPRESS = 8;
    static final int MAX_PAGES = 6;
    static final int PAD = 0;
    static final int RECOIL = 5;
    static final int SENSSWITCH = 9;
    static final int SWIPE = 3;
    static final int TAP = 1;
    static final int TAP2 = 6;
    static final String[] NAMES = {"Movement pad", "Tap", "Hold", "Swipe", "Drag", "Recoil circle", "Double click", "Infinite click", "Long press", "Sensitivity switch", "Aim and fire (one press, two controls)"};
    static final String[] SHORT = {"PAD", "TAP", "HOLD", "SWIPE", "DRAG", "RECOIL", "2X TAP", "INFINITE", "LONG", "SENS", "AIM+FIRE"};
    static final String[] DIRS = {"down", "up", "both (down then up)"};
    static final String[] WHAT = {"A pad your movement keys push: W A S D move one held finger inside the circle.", "One press sends one tap at the spot.", "The touch is held at the spot while the key is down, and lifted when you let go.", "One press sends one swipe along the line you drew.", "One press drags along the line and holds there until you let go.", "A press pulls the aim straight down inside the circle, at the strength you set.", "One press sends two taps 90 ms apart, for a control that wants a double tap.", "The spot is tapped again and again while the key is held, 60 ms apart, and stops the moment you let go.", "One press holds the spot for the time you set, then lifts, even if you keep the key down.", "One press switches the look sensitivity between two values you set, and the next press switches back.", "One press holds this spot and presses the second control at the same time, and lets go of both when you let go. One press, two controls; it does not aim for you."};

    static final class C {
        int cx;
        int cy;
        int type;
        int r = 60;
        int[] keys = new int[4];
        int[] p = new int[4];

        C(int i) {
            this.type = i;
        }

        boolean isPad() {
            return this.type == 0;
        }

        boolean isRecoil() {
            return this.type == 5;
        }

        int keyCount() {
            return this.type == 0 ? 4 : 1;
        }
    }

    private Controls() {
    }

    static String prefsKey(String str) {
        return "ctrl:" + str;
    }

    static String prefsKey(String str, int i) {
        String strPrefsKey = prefsKey(str);
        return i <= 0 ? strPrefsKey : strPrefsKey + "#" + i;
    }

    static int pageCount(Context context, String str) {
        int iMax = 1;
        if (str == null || str.isEmpty()) {
            return 1;
        }
        for (int i = 0; i < 6; i++) {
            String string = GameBoost.p(context).getString(prefsKey(str, i), BuildConfig.FLAVOR);
            if (string != null && !string.trim().isEmpty()) {
                iMax = Math.max(iMax, i + 1);
            }
        }
        return iMax;
    }

    static int activePage(Context context, String str) {
        if (str == null || str.isEmpty()) {
            return 0;
        }
        return Math.max(0, Math.min(5, GameBoost.p(context).getInt("ctrlpage:" + str, 0)));
    }

    static void setActivePage(Context context, String str, int i) {
        if (str == null || str.isEmpty()) {
            return;
        }
        GameBoost.p(context).edit().putInt("ctrlpage:" + str, Math.max(0, Math.min(5, i))).commit();
    }

    static List<C> load(Context context, String str) {
        return load(context, str, activePage(context, str));
    }

    static List<C> load(Context context, String str, int i) {
        if (str == null || str.isEmpty()) {
            return new ArrayList();
        }
        String string = GameBoost.p(context).getString(prefsKey(str, i), BuildConfig.FLAVOR);
        if (string == null || string.trim().isEmpty()) {
            List<C> listMigrate = migrate(GameBoost.p(context).getString("map:" + str, BuildConfig.FLAVOR));
            if (!listMigrate.isEmpty()) {
                save(context, str, listMigrate);
            }
            return listMigrate;
        }
        return parse(string);
    }

    static int reach(Context context, String str) {
        List<C> list;
        int i;
        Context context2 = context;
        if (str == null || str.isEmpty() || context2 == null) {
            return 0;
        }
        int i2 = context2.getResources().getDisplayMetrics().widthPixels;
        int i3 = context2.getResources().getDisplayMetrics().heightPixels;
        int iActivePage = activePage(context, str);
        int i4 = 0;
        int size = 0;
        while (true) {
            int i5 = 1;
            if (i4 < Math.max(1, pageCount(context, str))) {
                String str2 = "reachbk:" + str + "#" + i4;
                String string = GameBoost.p(context2).getString(str2, BuildConfig.FLAVOR);
                if (string == null || string.isEmpty()) {
                    List<C> listLoad = load(context2, str, i4);
                    if (!listLoad.isEmpty()) {
                        GameBoost.p(context2).edit().putString(str2, serialize(listLoad)).commit();
                    }
                    list = listLoad;
                } else {
                    list = parse(string);
                }
                Iterator<C> it = list.iterator();
                while (it.hasNext()) {
                    C next = it.next();
                    double d = i2;
                    double d2 = 0.56d * d;
                    int i6 = size;
                    List<C> list2 = list;
                    Iterator<C> it2 = it;
                    double d3 = d * 0.36d;
                    int iMax = (int) (((((double) next.cx) / ((double) Math.max(i5, i2))) * d3) + d2);
                    double d4 = ((double) i3) * 0.46d;
                    int iMax2 = (int) (d4 + ((((double) next.cy) / ((double) Math.max(1, i3))) * d4));
                    if (next.type == 3 || next.type == 4) {
                        int iMax3 = (int) (d2 + ((((double) next.p[0]) / ((double) Math.max(1, i2))) * d3));
                        i = 1;
                        int iMax4 = (int) (d4 + ((((double) next.p[1]) / ((double) Math.max(1, i3))) * d4));
                        next.p[0] = iMax3;
                        next.p[1] = iMax4;
                    } else {
                        i = 1;
                    }
                    if (next.type == 5) {
                        int iMax5 = Math.max(i, next.r);
                        iMax = Math.max(iMax5, Math.min(i2 - iMax5, iMax));
                        iMax2 = Math.max(iMax5, Math.min(i3 - iMax5, iMax2));
                    }
                    next.cx = iMax;
                    next.cy = iMax2;
                    i5 = i;
                    size = i6;
                    list = list2;
                    it = it2;
                }
                List<C> list3 = list;
                GameBoost.p(context).edit().putString(prefsKey(str, i4), serialize(list3)).commit();
                size += list3.size();
                if (i4 == iActivePage) {
                    list3.size();
                }
                i4++;
                context2 = context;
            } else {
                return size;
            }
        }
    }

    static void save(Context context, String str, List<C> list) {
        save(context, str, activePage(context, str), list);
    }

    static void save(Context context, String str, int i, List<C> list) {
        if (str == null || str.isEmpty()) {
            return;
        }
        GameBoost.p(context).edit().putString(prefsKey(str, i), serialize(list)).remove("reachbk:" + str + "#" + i).commit();
    }

    static List<C> migrate(String str) {
        C c;
        ArrayList arrayList = new ArrayList();
        if (str == null || str.trim().isEmpty()) {
            return arrayList;
        }
        for (String str2 : str.split(";")) {
            String strTrim = str2.trim();
            if (!strTrim.isEmpty()) {
                String[] strArrSplit = strTrim.split(",");
                if (strArrSplit.length >= 4) {
                    try {
                        int i = Integer.parseInt(strArrSplit[0].trim());
                        int i2 = Integer.parseInt(strArrSplit[1].trim());
                        int i3 = Integer.parseInt(strArrSplit[2].trim());
                        int i4 = strArrSplit.length > 4 ? Integer.parseInt(strArrSplit[4].trim()) : 0;
                        if (i4 == 0) {
                            c = new C(2);
                        } else if (i4 == 1) {
                            c = new C(1);
                        } else if (i4 == 2) {
                            c = new C(3);
                        } else {
                            c = i4 == 3 ? new C(4) : new C(5);
                        }
                        c.cx = i2;
                        c.cy = i3;
                        c.r = 70;
                        c.keys[0] = i;
                        if (c.type == 3 || c.type == 4) {
                            int[] iArr = c.p;
                            if (strArrSplit.length > 5) {
                                i2 = Integer.parseInt(strArrSplit[5].trim());
                            }
                            iArr[0] = i2;
                            int[] iArr2 = c.p;
                            if (strArrSplit.length > 6) {
                                i3 = Integer.parseInt(strArrSplit[6].trim());
                            }
                            iArr2[1] = i3;
                            c.p[2] = strArrSplit.length > 7 ? Integer.parseInt(strArrSplit[7].trim()) : 250;
                        } else if (c.type == 5) {
                            c.p[0] = strArrSplit.length > 8 ? Integer.parseInt(strArrSplit[8].trim()) : 300;
                            c.p[1] = strArrSplit.length > 9 ? Integer.parseInt(strArrSplit[9].trim()) : DisplayText.DISPLAY_TEXT_MAXIMUM_SIZE;
                            c.p[2] = strArrSplit.length > 10 ? Integer.parseInt(strArrSplit[10].trim()) : 0;
                        }
                        arrayList.add(c);
                    } catch (Throwable th) {
                        Trace.swallow("Controls.migrate", th);
                    }
                }
            }
        }
        return arrayList;
    }

    static String serialize(List<C> list) {
        StringBuilder sb = new StringBuilder();
        for (C c : list) {
            if (sb.length() > 0) {
                sb.append(';');
            }
            sb.append(c.type).append('|').append(c.cx).append(',').append(c.cy).append('|').append(c.r).append('|');
            for (int i = 0; i < 4; i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(c.keys[i]);
            }
            sb.append('|');
            for (int i2 = 0; i2 < 4; i2++) {
                if (i2 > 0) {
                    sb.append(',');
                }
                sb.append(c.p[i2]);
            }
        }
        return sb.toString();
    }

    static String shareCode(List<C> list) {
        try {
            return "TBF1:" + Base64.encodeToString(serialize(list).getBytes("UTF-8"), 2);
        } catch (Throwable th) {
            return BuildConfig.FLAVOR;
        }
    }

    static List<C> readCode(String str) {
        String strTrim;
        int iIndexOf;
        if (str != null && (iIndexOf = (strTrim = str.trim()).indexOf("TBF1:")) >= 0) {
            String strTrim2 = strTrim.substring(iIndexOf + 5).trim();
            int iIndexOf2 = strTrim2.indexOf(32);
            if (iIndexOf2 > 0) {
                strTrim2 = strTrim2.substring(0, iIndexOf2);
            }
            try {
                return parse(new String(Base64.decode(strTrim2, 2), "UTF-8"));
            } catch (Throwable th) {
                return new ArrayList();
            }
        }
        return new ArrayList();
    }

    static List<C> parse(String str) {
        ArrayList arrayList = new ArrayList();
        if (str == null || str.trim().isEmpty()) {
            return arrayList;
        }
        for (String str2 : str.split(";")) {
            String strTrim = str2.trim();
            if (!strTrim.isEmpty()) {
                String[] strArrSplit = strTrim.split("\\|");
                if (strArrSplit.length >= 5) {
                    try {
                        int i = Integer.parseInt(strArrSplit[0].trim());
                        if (i >= 0 && i <= 9) {
                            C c = new C(i);
                            String[] strArrSplit2 = strArrSplit[1].split(",");
                            c.cx = Integer.parseInt(strArrSplit2[0].trim());
                            c.cy = Integer.parseInt(strArrSplit2[1].trim());
                            c.r = Math.max(20, Integer.parseInt(strArrSplit[2].trim()));
                            String[] strArrSplit3 = strArrSplit[3].split(",");
                            for (int i2 = 0; i2 < 4 && i2 < strArrSplit3.length; i2++) {
                                c.keys[i2] = Integer.parseInt(strArrSplit3[i2].trim());
                            }
                            String[] strArrSplit4 = strArrSplit[4].split(",");
                            for (int i3 = 0; i3 < 4 && i3 < strArrSplit4.length; i3++) {
                                c.p[i3] = Integer.parseInt(strArrSplit4[i3].trim());
                            }
                            arrayList.add(c);
                        }
                    } catch (Throwable th) {
                        Trace.swallow("Controls.parse", th);
                    }
                }
            }
        }
        return arrayList;
    }

    static String keysText(C c) {
        if (!c.isPad()) {
            return c.keys[0] == 0 ? "no key yet" : Keys.label(c.keys[0]);
        }
        String[] strArr = {"up", "down", "left", "right"};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(c.keys[i] == 0 ? strArr[i] + "-" : Keys.label(c.keys[i]));
        }
        return sb.toString();
    }

    static String line(C c) {
        String str = "(" + c.cx + "," + c.cy + ")";
        switch (c.type) {
            case 0:
                return "Movement pad at " + str + ", " + c.r + " px: " + keysText(c);
            case 1:
                return "Tap at " + str + ": " + keysText(c);
            case 2:
                return "Hold at " + str + ": " + keysText(c);
            case 3:
                return "Swipe at " + str + " to (" + c.p[0] + "," + c.p[1] + ") in " + c.p[2] + " ms: " + keysText(c);
            case 4:
                return "Drag at " + str + " to (" + c.p[0] + "," + c.p[1] + ") in " + c.p[2] + " ms: " + keysText(c);
            case 5:
            default:
                return "Recoil circle at " + str + ", " + c.r + " px: " + keysText(c) + ", pulls " + DIRS[Math.max(0, Math.min(2, c.p[3]))] + " " + c.p[0] + " px at " + c.p[1] + " px/s" + (c.p[2] == 1 ? ", again and again" : ", once per press");
            case 6:
                return "Double click at " + str + ": " + keysText(c) + ", two taps 90 ms apart";
            case 7:
                return "Infinite click at " + str + ": " + keysText(c) + ", taps every 60 ms while held";
            case 8:
                return "Long press at " + str + ": " + keysText(c) + ", holds " + c.p[0] + " ms then lifts";
            case 9:
                return "Sensitivity switch: " + keysText(c) + ", " + sensText(c);
        }
    }

    static String sensText(C c) {
        return String.format(Locale.US, "%.2fx, then %.2fx", Float.valueOf((c.p[0] <= 0 ? 120 : c.p[0]) / 100.0f), Float.valueOf((c.p[1] <= 0 ? 60 : c.p[1]) / 100.0f));
    }

    static C fresh(int i, int i2, int i3) {
        C c = new C(i);
        c.cx = i2 / 2;
        c.cy = i3 / 2;
        if (i == 0) {
            c.r = Math.max(90, Math.min(i2, i3) / 6);
        } else if (i == 5) {
            c.r = Math.max(60, Math.min(i2, i3) / 8);
            c.p[0] = Math.min(c.r, DisplayText.DISPLAY_TEXT_MAXIMUM_SIZE);
            c.p[1] = 200;
        } else {
            c.r = Math.max(50, Math.min(i2, i3) / 12);
        }
        if (i == 8) {
            c.p[0] = 700;
        }
        if (i == 9) {
            c.p[0] = 120;
            c.p[1] = 60;
        }
        if (i == 3 || i == 4) {
            c.p[0] = c.cx;
            c.p[1] = c.cy - (c.r * 2);
            c.p[2] = 250;
        }
        return c;
    }
}
