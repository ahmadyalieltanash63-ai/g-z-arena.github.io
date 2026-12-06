package com.tb.factoryreset;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.provider.Settings;
import android.view.Display;
import android.view.WindowManager;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class DisplayTweaks {
    static final int[] COLORS = {-1, 0, 11, 12, 13};
    static final String[] COLOR_NAMES = {"Off", "Grayscale", "Red-weak", "Green-weak", "Blue-weak"};
    private static final String K_DEADLINE = "guard_deadline";
    private static final String K_GUARD = "guard_pending";
    private static final String K_MOD = "modified";
    private static final String K_ORIG_DENSITY = "orig_density";
    private static final String K_ORIG_SIZE = "orig_size";
    private static final String K_PRIOR_DEN = "prior_density";
    private static final String K_PRIOR_SIZE = "prior_size";
    private static final String PREFS = "display";

    DisplayTweaks() {
    }

    static SharedPreferences p(Context context) {
        return context.getSharedPreferences(PREFS, 0);
    }

    static boolean modified(Context context) {
        return p(context).getBoolean(K_MOD, false);
    }

    static boolean guardPending(Context context) {
        return p(context).getBoolean(K_GUARD, false);
    }

    static long guardDeadline(Context context) {
        return p(context).getLong(K_DEADLINE, 0L);
    }

    static void setGuard(Context context, boolean z, long j) {
        p(context).edit().putBoolean(K_GUARD, z).putLong(K_DEADLINE, j).commit();
    }

    static String parseSize(String str) {
        String str2 = null;
        if (str == null) {
            return null;
        }
        for (String str3 : str.split("\n")) {
            String strTrim = str3.trim();
            int iIndexOf = strTrim.indexOf(58);
            if (iIndexOf >= 0) {
                String strTrim2 = strTrim.substring(iIndexOf + 1).trim();
                if (!strTrim2.matches("\\d+x\\d+")) {
                    continue;
                } else {
                    if (strTrim.toLowerCase().startsWith("physical")) {
                        return strTrim2;
                    }
                    str2 = strTrim2;
                }
            }
        }
        return str2;
    }

    static String parseOverride(String str) {
        int iIndexOf;
        if (str == null) {
            return null;
        }
        for (String str2 : str.split("\n")) {
            String strTrim = str2.trim();
            if (strTrim.toLowerCase().startsWith("override") && (iIndexOf = strTrim.indexOf(58)) >= 0) {
                String strTrim2 = strTrim.substring(iIndexOf + 1).trim();
                if (strTrim2.matches("\\d+x\\d+") || strTrim2.matches("\\d+")) {
                    return strTrim2;
                }
            }
        }
        return null;
    }

    private static void savePrior(Context context, String str, String str2) {
        String override = parseOverride(str);
        String override2 = parseOverride(str2);
        SharedPreferences.Editor editorEdit = p(context).edit();
        if (override == null) {
            override = BuildConfig.FLAVOR;
        }
        SharedPreferences.Editor editorPutString = editorEdit.putString(K_PRIOR_SIZE, override);
        if (override2 == null) {
            override2 = BuildConfig.FLAVOR;
        }
        editorPutString.putString(K_PRIOR_DEN, override2).commit();
    }

    static String parseDensity(String str) {
        String str2 = null;
        if (str == null) {
            return null;
        }
        for (String str3 : str.split("\n")) {
            String strTrim = str3.trim();
            int iIndexOf = strTrim.indexOf(58);
            if (iIndexOf >= 0) {
                String strTrim2 = strTrim.substring(iIndexOf + 1).trim();
                if (!strTrim2.matches("\\d+")) {
                    continue;
                } else {
                    if (strTrim.toLowerCase().startsWith("physical")) {
                        return strTrim2;
                    }
                    str2 = strTrim2;
                }
            }
        }
        return str2;
    }

    static String scaleSize(String str, int i) {
        if (str == null) {
            return null;
        }
        String[] strArrSplit = str.split("x");
        if (strArrSplit.length != 2) {
            return null;
        }
        try {
            int i2 = Integer.parseInt(strArrSplit[0].trim());
            int i3 = Integer.parseInt(strArrSplit[1].trim());
            return Math.max(320, Math.round(((i2 * i) / 100.0f) / 2.0f) * 2) + "x" + Math.max(320, Math.round(((i3 * i) / 100.0f) / 2.0f) * 2);
        } catch (Exception e) {
            return null;
        }
    }

    static String colorName(int i) {
        for (int i2 = 0; i2 < COLORS.length; i2++) {
            if (COLORS[i2] == i) {
                return COLOR_NAMES[i2];
            }
        }
        return "Off";
    }

    static int color(Context context) {
        try {
            if (Settings.Secure.getInt(context.getContentResolver(), "accessibility_display_daltonizer_enabled", 0) != 1) {
                return -1;
            }
            return Settings.Secure.getInt(context.getContentResolver(), "accessibility_display_daltonizer", 12);
        } catch (Throwable th) {
            return -1;
        }
    }

    static boolean invert(Context context) {
        try {
            return Settings.Secure.getInt(context.getContentResolver(), "accessibility_display_inversion_enabled", 0) == 1;
        } catch (Throwable th) {
            return false;
        }
    }

    static String setColor(Context context, int i) {
        if (!Wireless.canWrite(context)) {
            return "needs the adb permission (ACTIVATE once)";
        }
        try {
            if (i < 0) {
                if (color(context) < 0) {
                    return "off (already)";
                }
                Settings.Secure.putInt(context.getContentResolver(), "accessibility_display_daltonizer_enabled", 0);
                return "off";
            }
            if (color(context) == i) {
                return colorName(i) + " (already)";
            }
            Settings.Secure.putInt(context.getContentResolver(), "accessibility_display_daltonizer", i);
            Settings.Secure.putInt(context.getContentResolver(), "accessibility_display_daltonizer_enabled", 1);
            return colorName(i);
        } catch (Throwable th) {
            return "failed: " + th.getMessage();
        }
    }

    static String setInvert(Context context, boolean z) {
        if (!Wireless.canWrite(context)) {
            return "needs the adb permission (ACTIVATE once)";
        }
        try {
            if (invert(context) == z) {
                return (z ? "on" : "off") + " (already)";
            }
            Settings.Secure.putInt(context.getContentResolver(), "accessibility_display_inversion_enabled", z ? 1 : 0);
            return z ? "on" : "off";
        } catch (Throwable th) {
            return "failed: " + th.getMessage();
        }
    }

    static int maxHz(Context context) {
        try {
            int iRound = 60;
            for (Display.Mode mode : ((WindowManager) context.getSystemService("window")).getDefaultDisplay().getSupportedModes()) {
                if (mode.getRefreshRate() > iRound + 0.5f) {
                    iRound = Math.round(mode.getRefreshRate());
                }
            }
            return iRound;
        } catch (Throwable th) {
            return 60;
        }
    }

    static int currentHz(Context context) {
        try {
            return Math.round(((WindowManager) context.getSystemService("window")).getDefaultDisplay().getRefreshRate());
        } catch (Throwable th) {
            return -1;
        }
    }

    static String applyResolution(AdbManager adbManager, Context context, int i) {
        String str = BuildConfig.FLAVOR;
        try {
            String strTrim = Shell.run(adbManager, "wm size").trim();
            String strTrim2 = Shell.run(adbManager, "wm density").trim();
            String size = parseSize(strTrim);
            String density = parseDensity(strTrim2);
            if (size == null) {
                return "could not read the screen size";
            }
            if (!modified(context)) {
                SharedPreferences.Editor editorPutString = p(context).edit().putString(K_ORIG_SIZE, size);
                if (density == null) {
                    density = BuildConfig.FLAVOR;
                }
                editorPutString.putString(K_ORIG_DENSITY, density).commit();
                savePrior(context, strTrim, strTrim2);
            }
            if (i >= 100) {
                Shell.run(adbManager, "wm size reset");
                Shell.run(adbManager, "wm density reset");
                p(context).edit().putBoolean(K_MOD, false).commit();
                return "back to the phone's own resolution";
            }
            String strScaleSize = scaleSize(size, i);
            if (strScaleSize == null) {
                return "could not work out the new size";
            }
            String strTrim3 = Shell.run(adbManager, "wm size " + strScaleSize).trim();
            p(context).edit().putBoolean(K_MOD, true).commit();
            return strScaleSize + (strTrim3.isEmpty() ? BuildConfig.FLAVOR : " (" + strTrim3 + ")");
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() != null) {
                str = ": " + th.getMessage();
            }
            return "failed: " + simpleName + str;
        }
    }

    static String state(AdbManager adbManager) {
        try {
            return Shell.run(adbManager, "wm size").trim().replace("\n", " | ") + "; " + Shell.run(adbManager, "wm density").trim().replace("\n", " | ");
        } catch (Throwable th) {
            return "unreadable (" + th.getClass().getSimpleName() + ")";
        }
    }

    static String applyProfile(AdbManager adbManager, Context context, int i, int i2) {
        String str = BuildConfig.FLAVOR;
        try {
            String strState = state(adbManager);
            boolean z = i > 0 && i < 100;
            boolean z2 = i2 > 0;
            if (!z && !z2) {
                return "nothing saved for this game, so the screen was NOT changed. Read: " + strState;
            }
            String size = parseSize(Shell.run(adbManager, "wm size").trim());
            String density = parseDensity(Shell.run(adbManager, "wm density").trim());
            if (size == null) {
                return "could not read the screen size, so nothing was changed. Read: " + strState;
            }
            if (!modified(context)) {
                SharedPreferences.Editor editorPutString = p(context).edit().putString(K_ORIG_SIZE, size);
                if (density == null) {
                    density = BuildConfig.FLAVOR;
                }
                editorPutString.putString(K_ORIG_DENSITY, density).commit();
                savePrior(context, Shell.run(adbManager, "wm size"), Shell.run(adbManager, "wm density"));
            }
            StringBuilder sbAppend = new StringBuilder("BEFORE: ").append(strState).append('\n');
            if (z) {
                String strScaleSize = scaleSize(size, i);
                if (strScaleSize == null) {
                    sbAppend.append("size: could not work out ").append(i).append("% of ").append(size).append(", left alone\n");
                } else {
                    String strTrim = Shell.run(adbManager, "wm size " + strScaleSize).trim();
                    p(context).edit().putBoolean(K_MOD, true).commit();
                    sbAppend.append("size set to ").append(strScaleSize).append(" (").append(i).append("% of ").append(size).append(")").append(strTrim.isEmpty() ? BuildConfig.FLAVOR : ": " + strTrim).append('\n');
                }
            } else {
                sbAppend.append("size: none saved for this game, left alone\n");
            }
            if (z2) {
                String strTrim2 = Shell.run(adbManager, "wm density " + i2).trim();
                p(context).edit().putBoolean(K_MOD, true).commit();
                sbAppend.append("density set to ").append(i2).append(" dpi").append(strTrim2.isEmpty() ? BuildConfig.FLAVOR : ": " + strTrim2).append('\n');
            } else {
                sbAppend.append("density: none saved for this game, left alone\n");
            }
            sbAppend.append("AFTER: ").append(state(adbManager));
            return sbAppend.toString();
        } catch (Throwable th) {
            String name = th.getClass().getName();
            if (th.getMessage() != null) {
                str = " - " + th.getMessage();
            }
            return "failed: " + name + str;
        }
    }

    static String frontApp(AdbManager adbManager) {
        try {
            return GameBoost.resumedPackage(Shell.run(adbManager, "dumpsys activity activities"));
        } catch (Throwable th) {
            Trace.swallow("DisplayTweaks.frontApp", th);
            return null;
        }
    }

    private static boolean harmless(Context context, String str) {
        if (str == null || str.equals(context.getPackageName()) || str.equals("com.android.systemui")) {
            return true;
        }
        try {
            ResolveInfo resolveInfoResolveActivity = context.getPackageManager().resolveActivity(new Intent("android.intent.action.MAIN").addCategory("android.intent.category.HOME"), 0);
            if (resolveInfoResolveActivity != null && resolveInfoResolveActivity.activityInfo != null && str.equals(resolveInfoResolveActivity.activityInfo.packageName)) {
                return true;
            }
            return false;
        } catch (Throwable th) {
            Trace.swallow("DisplayTweaks.harmless", th);
            return false;
        }
    }

    static String restoreResolution(AdbManager adbManager, Context context) {
        return restoreResolution(adbManager, context, false);
    }

    /* JADX WARN: Code duplicated, block: B:24:0x00aa  */
    /* JADX WARN: Code duplicated, block: B:32:0x00e0  */
    /* JADX WARN: Code duplicated, block: B:41:0x0110 A[DONT_INVERT] */
    /* JADX WARN: Code duplicated, block: B:42:0x0112  */
    /* JADX WARN: Code duplicated, block: B:43:0x0113 A[Catch: all -> 0x029c, TryCatch #0 {all -> 0x029c, blocks: (B:3:0x0006, B:5:0x000c, B:7:0x0012, B:9:0x002c, B:11:0x004e, B:13:0x005a, B:15:0x0060, B:17:0x006c, B:19:0x007b, B:21:0x0081, B:25:0x00ab, B:27:0x00b1, B:29:0x00b7, B:33:0x00e1, B:39:0x010a, B:49:0x011f, B:52:0x0134, B:54:0x013a, B:91:0x022b, B:93:0x0280, B:92:0x0258, B:61:0x014c, B:63:0x0152, B:72:0x0165, B:82:0x01d6, B:84:0x01dc, B:88:0x0214, B:87:0x01e4, B:73:0x017d, B:77:0x0199, B:81:0x01b5, B:80:0x01a2, B:76:0x0186, B:43:0x0113, B:37:0x0104, B:31:0x00d5, B:23:0x009f), top: B:102:0x0006 }] */
    /* JADX WARN: Code duplicated, block: B:45:0x0119  */
    /* JADX WARN: Code duplicated, block: B:46:0x011a  */
    /* JADX WARN: Code duplicated, block: B:49:0x011f A[Catch: all -> 0x029c, TryCatch #0 {all -> 0x029c, blocks: (B:3:0x0006, B:5:0x000c, B:7:0x0012, B:9:0x002c, B:11:0x004e, B:13:0x005a, B:15:0x0060, B:17:0x006c, B:19:0x007b, B:21:0x0081, B:25:0x00ab, B:27:0x00b1, B:29:0x00b7, B:33:0x00e1, B:39:0x010a, B:49:0x011f, B:52:0x0134, B:54:0x013a, B:91:0x022b, B:93:0x0280, B:92:0x0258, B:61:0x014c, B:63:0x0152, B:72:0x0165, B:82:0x01d6, B:84:0x01dc, B:88:0x0214, B:87:0x01e4, B:73:0x017d, B:77:0x0199, B:81:0x01b5, B:80:0x01a2, B:76:0x0186, B:43:0x0113, B:37:0x0104, B:31:0x00d5, B:23:0x009f), top: B:102:0x0006 }] */
    /* JADX WARN: Code duplicated, block: B:51:0x0132 A[ADDED_TO_REGION] */
    /* JADX WARN: Code duplicated, block: B:60:0x0148  */
    /* JADX WARN: Code duplicated, block: B:61:0x014c A[Catch: all -> 0x029c, TryCatch #0 {all -> 0x029c, blocks: (B:3:0x0006, B:5:0x000c, B:7:0x0012, B:9:0x002c, B:11:0x004e, B:13:0x005a, B:15:0x0060, B:17:0x006c, B:19:0x007b, B:21:0x0081, B:25:0x00ab, B:27:0x00b1, B:29:0x00b7, B:33:0x00e1, B:39:0x010a, B:49:0x011f, B:52:0x0134, B:54:0x013a, B:91:0x022b, B:93:0x0280, B:92:0x0258, B:61:0x014c, B:63:0x0152, B:72:0x0165, B:82:0x01d6, B:84:0x01dc, B:88:0x0214, B:87:0x01e4, B:73:0x017d, B:77:0x0199, B:81:0x01b5, B:80:0x01a2, B:76:0x0186, B:43:0x0113, B:37:0x0104, B:31:0x00d5, B:23:0x009f), top: B:102:0x0006 }] */
    /* JADX WARN: Code duplicated, block: B:63:0x0152 A[Catch: all -> 0x029c, TryCatch #0 {all -> 0x029c, blocks: (B:3:0x0006, B:5:0x000c, B:7:0x0012, B:9:0x002c, B:11:0x004e, B:13:0x005a, B:15:0x0060, B:17:0x006c, B:19:0x007b, B:21:0x0081, B:25:0x00ab, B:27:0x00b1, B:29:0x00b7, B:33:0x00e1, B:39:0x010a, B:49:0x011f, B:52:0x0134, B:54:0x013a, B:91:0x022b, B:93:0x0280, B:92:0x0258, B:61:0x014c, B:63:0x0152, B:72:0x0165, B:82:0x01d6, B:84:0x01dc, B:88:0x0214, B:87:0x01e4, B:73:0x017d, B:77:0x0199, B:81:0x01b5, B:80:0x01a2, B:76:0x0186, B:43:0x0113, B:37:0x0104, B:31:0x00d5, B:23:0x009f), top: B:102:0x0006 }] */
    /* JADX WARN: Code duplicated, block: B:73:0x017d A[Catch: all -> 0x029c, TryCatch #0 {all -> 0x029c, blocks: (B:3:0x0006, B:5:0x000c, B:7:0x0012, B:9:0x002c, B:11:0x004e, B:13:0x005a, B:15:0x0060, B:17:0x006c, B:19:0x007b, B:21:0x0081, B:25:0x00ab, B:27:0x00b1, B:29:0x00b7, B:33:0x00e1, B:39:0x010a, B:49:0x011f, B:52:0x0134, B:54:0x013a, B:91:0x022b, B:93:0x0280, B:92:0x0258, B:61:0x014c, B:63:0x0152, B:72:0x0165, B:82:0x01d6, B:84:0x01dc, B:88:0x0214, B:87:0x01e4, B:73:0x017d, B:77:0x0199, B:81:0x01b5, B:80:0x01a2, B:76:0x0186, B:43:0x0113, B:37:0x0104, B:31:0x00d5, B:23:0x009f), top: B:102:0x0006 }] */
    /* JADX WARN: Code duplicated, block: B:75:0x0183  */
    /* JADX WARN: Code duplicated, block: B:76:0x0186 A[Catch: all -> 0x029c, TryCatch #0 {all -> 0x029c, blocks: (B:3:0x0006, B:5:0x000c, B:7:0x0012, B:9:0x002c, B:11:0x004e, B:13:0x005a, B:15:0x0060, B:17:0x006c, B:19:0x007b, B:21:0x0081, B:25:0x00ab, B:27:0x00b1, B:29:0x00b7, B:33:0x00e1, B:39:0x010a, B:49:0x011f, B:52:0x0134, B:54:0x013a, B:91:0x022b, B:93:0x0280, B:92:0x0258, B:61:0x014c, B:63:0x0152, B:72:0x0165, B:82:0x01d6, B:84:0x01dc, B:88:0x0214, B:87:0x01e4, B:73:0x017d, B:77:0x0199, B:81:0x01b5, B:80:0x01a2, B:76:0x0186, B:43:0x0113, B:37:0x0104, B:31:0x00d5, B:23:0x009f), top: B:102:0x0006 }] */
    /* JADX WARN: Code duplicated, block: B:79:0x019f  */
    /* JADX WARN: Code duplicated, block: B:80:0x01a2 A[Catch: all -> 0x029c, TryCatch #0 {all -> 0x029c, blocks: (B:3:0x0006, B:5:0x000c, B:7:0x0012, B:9:0x002c, B:11:0x004e, B:13:0x005a, B:15:0x0060, B:17:0x006c, B:19:0x007b, B:21:0x0081, B:25:0x00ab, B:27:0x00b1, B:29:0x00b7, B:33:0x00e1, B:39:0x010a, B:49:0x011f, B:52:0x0134, B:54:0x013a, B:91:0x022b, B:93:0x0280, B:92:0x0258, B:61:0x014c, B:63:0x0152, B:72:0x0165, B:82:0x01d6, B:84:0x01dc, B:88:0x0214, B:87:0x01e4, B:73:0x017d, B:77:0x0199, B:81:0x01b5, B:80:0x01a2, B:76:0x0186, B:43:0x0113, B:37:0x0104, B:31:0x00d5, B:23:0x009f), top: B:102:0x0006 }] */
    /* JADX WARN: Code duplicated, block: B:84:0x01dc A[Catch: all -> 0x029c, TryCatch #0 {all -> 0x029c, blocks: (B:3:0x0006, B:5:0x000c, B:7:0x0012, B:9:0x002c, B:11:0x004e, B:13:0x005a, B:15:0x0060, B:17:0x006c, B:19:0x007b, B:21:0x0081, B:25:0x00ab, B:27:0x00b1, B:29:0x00b7, B:33:0x00e1, B:39:0x010a, B:49:0x011f, B:52:0x0134, B:54:0x013a, B:91:0x022b, B:93:0x0280, B:92:0x0258, B:61:0x014c, B:63:0x0152, B:72:0x0165, B:82:0x01d6, B:84:0x01dc, B:88:0x0214, B:87:0x01e4, B:73:0x017d, B:77:0x0199, B:81:0x01b5, B:80:0x01a2, B:76:0x0186, B:43:0x0113, B:37:0x0104, B:31:0x00d5, B:23:0x009f), top: B:102:0x0006 }] */
    /* JADX WARN: Code duplicated, block: B:87:0x01e4 A[Catch: all -> 0x029c, TryCatch #0 {all -> 0x029c, blocks: (B:3:0x0006, B:5:0x000c, B:7:0x0012, B:9:0x002c, B:11:0x004e, B:13:0x005a, B:15:0x0060, B:17:0x006c, B:19:0x007b, B:21:0x0081, B:25:0x00ab, B:27:0x00b1, B:29:0x00b7, B:33:0x00e1, B:39:0x010a, B:49:0x011f, B:52:0x0134, B:54:0x013a, B:91:0x022b, B:93:0x0280, B:92:0x0258, B:61:0x014c, B:63:0x0152, B:72:0x0165, B:82:0x01d6, B:84:0x01dc, B:88:0x0214, B:87:0x01e4, B:73:0x017d, B:77:0x0199, B:81:0x01b5, B:80:0x01a2, B:76:0x0186, B:43:0x0113, B:37:0x0104, B:31:0x00d5, B:23:0x009f), top: B:102:0x0006 }] */
    /* JADX WARN: Code duplicated, block: B:91:0x022b A[Catch: all -> 0x029c, TryCatch #0 {all -> 0x029c, blocks: (B:3:0x0006, B:5:0x000c, B:7:0x0012, B:9:0x002c, B:11:0x004e, B:13:0x005a, B:15:0x0060, B:17:0x006c, B:19:0x007b, B:21:0x0081, B:25:0x00ab, B:27:0x00b1, B:29:0x00b7, B:33:0x00e1, B:39:0x010a, B:49:0x011f, B:52:0x0134, B:54:0x013a, B:91:0x022b, B:93:0x0280, B:92:0x0258, B:61:0x014c, B:63:0x0152, B:72:0x0165, B:82:0x01d6, B:84:0x01dc, B:88:0x0214, B:87:0x01e4, B:73:0x017d, B:77:0x0199, B:81:0x01b5, B:80:0x01a2, B:76:0x0186, B:43:0x0113, B:37:0x0104, B:31:0x00d5, B:23:0x009f), top: B:102:0x0006 }] */
    /* JADX WARN: Code duplicated, block: B:92:0x0258 A[Catch: all -> 0x029c, TryCatch #0 {all -> 0x029c, blocks: (B:3:0x0006, B:5:0x000c, B:7:0x0012, B:9:0x002c, B:11:0x004e, B:13:0x005a, B:15:0x0060, B:17:0x006c, B:19:0x007b, B:21:0x0081, B:25:0x00ab, B:27:0x00b1, B:29:0x00b7, B:33:0x00e1, B:39:0x010a, B:49:0x011f, B:52:0x0134, B:54:0x013a, B:91:0x022b, B:93:0x0280, B:92:0x0258, B:61:0x014c, B:63:0x0152, B:72:0x0165, B:82:0x01d6, B:84:0x01dc, B:88:0x0214, B:87:0x01e4, B:73:0x017d, B:77:0x0199, B:81:0x01b5, B:80:0x01a2, B:76:0x0186, B:43:0x0113, B:37:0x0104, B:31:0x00d5, B:23:0x009f), top: B:102:0x0006 }] */
    static String restoreResolution(AdbManager adbManager, Context context, boolean z) {
        String strTrim;
        String strTrim2;
        boolean z2 = false;
        String str;
        String str2;
        String str3;
        String str4;
        String str5;
        StringBuilder sbAppend;
        String str6 = BuildConfig.FLAVOR;
        try {
            String strFrontApp = frontApp(adbManager);
            if (!z && !harmless(context, strFrontApp)) {
                return "NOT put back: " + strFrontApp + " is in front, and changing the screen size restarts the app in front, which can close a game. Nothing was changed. Leave the game first, then use Put the screen back.";
            }
            String strTrim3 = Shell.run(adbManager, "wm size").trim();
            String strTrim4 = Shell.run(adbManager, "wm density").trim();
            boolean zContains = strTrim3.contains("Override size");
            boolean zContains2 = strTrim4.contains("Override density");
            String string = modified(context) ? p(context).getString(K_PRIOR_SIZE, BuildConfig.FLAVOR) : BuildConfig.FLAVOR;
            String string2 = modified(context) ? p(context).getString(K_PRIOR_DEN, BuildConfig.FLAVOR) : BuildConfig.FLAVOR;
            String override = parseOverride(strTrim3);
            String override2 = parseOverride(strTrim4);
            if (string.isEmpty()) {
                if (zContains) {
                    strTrim = Shell.run(adbManager, "wm size reset").trim();
                } else {
                    strTrim = BuildConfig.FLAVOR;
                }
            } else if (string.equals(override)) {
                strTrim = BuildConfig.FLAVOR;
            } else {
                strTrim = Shell.run(adbManager, "wm size " + string).trim();
            }
            if (string2.isEmpty()) {
                if (zContains2) {
                    strTrim2 = Shell.run(adbManager, "wm density reset").trim();
                } else {
                    strTrim2 = BuildConfig.FLAVOR;
                }
            } else if (string2.equals(override2)) {
                strTrim2 = BuildConfig.FLAVOR;
            } else {
                strTrim2 = Shell.run(adbManager, "wm density " + string2).trim();
            }
            String strTrim5 = Shell.run(adbManager, "wm size").trim();
            String strTrim6 = Shell.run(adbManager, "wm density").trim();
            String override3 = parseOverride(strTrim5);
            String override4 = parseOverride(strTrim6);
            boolean z3 = true;
            if (string.isEmpty()) {
                if (override3 == null) {
                    if (string2.isEmpty()) {
                        if (override4 == null) {
                            z2 = false;
                        }
                    } else if (!string2.equals(override4)) {
                        z2 = false;
                    }
                }
                if (!z2) {
                    p(context).edit().putBoolean(K_MOD, false).commit();
                }
                if (!zContains && !zContains2 && string.isEmpty() && string2.isEmpty()) {
                    z3 = false;
                }
                if (z3) {
                    if (string.isEmpty() || !string2.isEmpty()) {
                        if (string.isEmpty()) {
                            str = "size reset";
                        } else {
                            str = "size " + string;
                        }
                        if (string2.isEmpty()) {
                            str2 = "density reset";
                        } else {
                            str2 = "density " + string2;
                        }
                        str3 = "put back to the values the phone had before (" + str + ", " + str2 + ")";
                    } else {
                        str3 = "reset" + (zContains ? " size" : BuildConfig.FLAVOR) + (zContains2 ? " density" : BuildConfig.FLAVOR);
                    }
                    if (strTrim.isEmpty() || !strTrim2.isEmpty()) {
                        str4 = " (" + (strTrim + " " + strTrim2).trim() + ")";
                    } else {
                        str4 = BuildConfig.FLAVOR;
                    }
                    str5 = str3 + str4;
                } else {
                    str5 = "the screen already had its own resolution, so nothing was touched";
                }
                if (z2) {
                    sbAppend = new StringBuilder().append("NOT as it was (").append((strTrim5 + " " + strTrim6).replace('\n', ' ')).append(")");
                } else {
                    sbAppend = new StringBuilder().append("as it was before, ").append((strTrim5 + " " + strTrim6).replace('\n', ' '));
                }
                return str5 + "; read back: " + sbAppend.toString();
            }
            if (string.equals(override3)) {
                if (string2.isEmpty()) {
                    if (override4 == null) {
                        z2 = false;
                    }
                } else if (!string2.equals(override4)) {
                    z2 = false;
                }
            }
            if (!z2) {
                p(context).edit().putBoolean(K_MOD, false).commit();
            }
            if (!zContains) {
                z3 = false;
            }
            if (z3) {
                str5 = "the screen already had its own resolution, so nothing was touched";
            } else {
                if (string.isEmpty()) {
                    if (string.isEmpty()) {
                        str = "size reset";
                    } else {
                        str = "size " + string;
                    }
                    if (string2.isEmpty()) {
                        str2 = "density reset";
                    } else {
                        str2 = "density " + string2;
                    }
                    str3 = "put back to the values the phone had before (" + str + ", " + str2 + ")";
                } else {
                    if (string.isEmpty()) {
                        str = "size reset";
                    } else {
                        str = "size " + string;
                    }
                    if (string2.isEmpty()) {
                        str2 = "density reset";
                    } else {
                        str2 = "density " + string2;
                    }
                    str3 = "put back to the values the phone had before (" + str + ", " + str2 + ")";
                }
                if (strTrim.isEmpty()) {
                    str4 = " (" + (strTrim + " " + strTrim2).trim() + ")";
                } else {
                    str4 = " (" + (strTrim + " " + strTrim2).trim() + ")";
                }
                str5 = str3 + str4;
            }
            if (z2) {
                sbAppend = new StringBuilder().append("NOT as it was (").append((strTrim5 + " " + strTrim6).replace('\n', ' ')).append(")");
            } else {
                sbAppend = new StringBuilder().append("as it was before, ").append((strTrim5 + " " + strTrim6).replace('\n', ' '));
            }
            return str5 + "; read back: " + sbAppend.toString();
            z2 = true;
            if (!z2) {
                p(context).edit().putBoolean(K_MOD, false).commit();
            }
            if (!zContains) {
                z3 = false;
            }
            if (z3) {
                str5 = "the screen already had its own resolution, so nothing was touched";
            } else {
                if (string.isEmpty()) {
                    if (string.isEmpty()) {
                        str = "size reset";
                    } else {
                        str = "size " + string;
                    }
                    if (string2.isEmpty()) {
                        str2 = "density reset";
                    } else {
                        str2 = "density " + string2;
                    }
                    str3 = "put back to the values the phone had before (" + str + ", " + str2 + ")";
                } else {
                    if (string.isEmpty()) {
                        str = "size reset";
                    } else {
                        str = "size " + string;
                    }
                    if (string2.isEmpty()) {
                        str2 = "density reset";
                    } else {
                        str2 = "density " + string2;
                    }
                    str3 = "put back to the values the phone had before (" + str + ", " + str2 + ")";
                }
                if (strTrim.isEmpty()) {
                    str4 = " (" + (strTrim + " " + strTrim2).trim() + ")";
                } else {
                    str4 = " (" + (strTrim + " " + strTrim2).trim() + ")";
                }
                str5 = str3 + str4;
            }
            if (z2) {
                sbAppend = new StringBuilder().append("NOT as it was (").append((strTrim5 + " " + strTrim6).replace('\n', ' ')).append(")");
            } else {
                sbAppend = new StringBuilder().append("as it was before, ").append((strTrim5 + " " + strTrim6).replace('\n', ' '));
            }
            return str5 + "; read back: " + sbAppend.toString();
        } catch (Throwable th) {
            Trace.swallow("DisplayTweaks.restoreResolution", th);
            String name = th.getClass().getName();
            if (th.getMessage() != null) {
                str6 = " - " + th.getMessage();
            }
            return "failed: " + name + str6;
        }
    }

    static String restoreAll(AdbManager adbManager, Context context) {
        StringBuilder sb = new StringBuilder();
        sb.append("resolution: ").append(adbManager == null ? "no adb session, use Restore display on the GAMING screen" : restoreResolution(adbManager, context)).append('\n');
        sb.append("colour: ").append(setColor(context, -1)).append('\n');
        sb.append("inversion: ").append(setInvert(context, false));
        return sb.toString();
    }
}
