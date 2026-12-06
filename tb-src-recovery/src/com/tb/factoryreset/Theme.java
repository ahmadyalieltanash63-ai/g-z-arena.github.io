package com.tb.factoryreset;

import android.content.Context;
import android.content.SharedPreferences;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Theme {
    private static final String K_ACCENT = "accent";
    private static final String K_MODE = "mode";
    private static final String K_TEXT = "text";
    private static final String K_THEME = "theme";
    private static final String PREFS = "ui";
    static final String[] MODES = {"system", "light", "dark"};
    static final String[] MODE_NAMES = {"Follow system", "Light", "Dark"};
    static final String[] THEMES = {"blue", "teal", "violet", "amber", "rose", "mono", "lime", "ember", "cyan", "magenta", "ice", "blood", "emerald", "indigo", "sand", "steel", "mint", "coral", "gold", "synth"};
    static final String[] THEME_NAMES = {"Blue", "Teal", "Violet", "Amber", "Rose", "Graphite", "Lime", "Ember", "Cyan", "Magenta", "Ice", "Blood", "Emerald", "Indigo", "Sand", "Steel", "Mint", "Coral", "Gold", "Synth"};
    static final String[] ACCENTS = THEMES;
    static final String[] ACCENT_NAMES = THEME_NAMES;
    private static final int[][] DARK = {new int[]{-15789803, -15065820, -14473422, -7686913, -16045477, -9447740, -13669413}, new int[]{-16051182, -15392739, -14799832, -9447740, -16501458, -7686913, -15827861}, new int[]{-15791082, -15067610, -14409933, -4149505, -14478263, -24655, -10797104}, new int[]{-15790840, -14936048, -14278374, -15253, -12966912, -9447740, -6661376}, new int[]{-15726066, -14805733, -14082523, -24655, -12711146, -4149505, -4837557}, new int[]{-15987441, -15263716, -14605784, -1644308, -15460580, -6642766, -14934236}, new int[]{-16250360, -15460332, -14801890, -3735747, -15327222, -8585294, -11634176}, new int[]{-15726073, -14937330, -14214379, -38083, -14677501, -15797, -3913954}, new int[]{-16380400, -15655905, -15062996, -11870498, -16570069, -7686913, -16024446}, new int[]{-15726832, -14872035, -14149080, -34087, -13433301, -4149505, -5038449}, new int[]{-16249580, -15590876, -14998223, -6301441, -16374726, -11870498, -14782552}, new int[]{-15858168, -15003629, -14346726, -38022, -12974064, -15797, -5042138}, new int[]{-16379637, -15655658, -15063008, -9706597, -16501990, -3735747, -15697342}, new int[]{-16184554, -15526106, -14933709, -6048513, -16051134, -9447740, -13418044}, new int[]{-15791096, -14936046, -14212582, -1654646, -14016754, -3735747, -7707342}, new int[]{-16052976, -15394787, -14802391, -4667688, -15722464, -7686913, -11904402}, new int[]{-16379634, -15655655, -15063005, -7540538, -16566998, -6301441, -15762340}, new int[]{-15726328, -14871533, -14148581, -24438, -12971768, -15253, -5094359}, new int[]{-15790586, -14935536, -14212070, -666773, -13424630, -1654646, -7706112}, new int[]{-16054508, -15265754, -14608589, -42279, -13499094, -11870498, -6089061}};

    Theme() {
    }

    static SharedPreferences p(Context context) {
        return context.getSharedPreferences(PREFS, 0);
    }

    static String mode(Context context) {
        return p(context).getString(K_MODE, "system");
    }

    static void setMode(Context context, String str) {
        p(context).edit().putString(K_MODE, str).commit();
    }

    static String theme(Context context) {
        String string = p(context).getString(K_THEME, null);
        if (string == null) {
            string = p(context).getString(K_ACCENT, "blue");
        }
        return valid(string);
    }

    static void setTheme(Context context, String str) {
        p(context).edit().putString(K_THEME, valid(str)).putString(K_ACCENT, valid(str)).commit();
    }

    static String accent(Context context) {
        return theme(context);
    }

    static int indexOf(String str) {
        for (int i = 0; i < THEMES.length; i++) {
            if (THEMES[i].equals(str)) {
                return i;
            }
        }
        return 0;
    }

    static String valid(String str) {
        String[] strArr = THEMES;
        if (str == null) {
            str = BuildConfig.FLAVOR;
        }
        return strArr[indexOf(str)];
    }

    static String name(String str) {
        return THEME_NAMES[indexOf(str)];
    }

    static float textScale(Context context) {
        return p(context).getFloat("text", 1.0f);
    }

    static void setTextScale(Context context, float f) {
        p(context).edit().putFloat("text", f).commit();
    }

    static boolean night(Context context) {
        String strMode = mode(context);
        if ("light".equals(strMode)) {
            return false;
        }
        return "dark".equals(strMode) || (context.getResources().getConfiguration().uiMode & 48) == 32;
    }

    static final class Palette {
        int acc;
        int acc2;
        int bg;
        int card;
        int card2;
        int line;
        int onacc;
        int sub;
        int txt;
        int warn;

        Palette() {
        }
    }

    static Palette palette(Context context, boolean z) {
        return paletteFor(theme(context), z);
    }

    static Palette paletteFor(String str, boolean z) {
        int[] iArr = DARK[indexOf(str)];
        Palette palette = new Palette();
        if (z) {
            palette.bg = iArr[0];
            palette.card = iArr[1];
            palette.card2 = iArr[2];
            palette.acc = iArr[3];
            palette.onacc = iArr[4];
            palette.acc2 = iArr[5];
            palette.txt = -1249292;
            palette.sub = -6642766;
            palette.warn = -19372;
            palette.line = 587202559;
        } else {
            palette.bg = -591878;
            palette.card = -1;
            palette.card2 = -1183498;
            palette.txt = -15460580;
            palette.sub = -10853262;
            palette.warn = -4690432;
            palette.line = 335544320;
            palette.acc = iArr[6];
            palette.onacc = -1;
            palette.acc2 = iArr[5];
        }
        return palette;
    }
}
