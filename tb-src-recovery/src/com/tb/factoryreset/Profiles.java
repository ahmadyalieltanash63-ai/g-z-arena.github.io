package com.tb.factoryreset;

import android.content.Context;
import android.content.pm.PackageManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Profiles {
    private Profiles() {
    }

    static List<String> known(final Context context) {
        String strSubstring;
        ArrayList arrayList = new ArrayList();
        for (String str : GameBoost.myGames(context)) {
            if (hasSettings(context, str) && !arrayList.contains(str)) {
                arrayList.add(str);
            }
        }
        for (String str2 : GameBoost.p(context).getAll().keySet()) {
            if (str2.startsWith("ctrl:")) {
                strSubstring = str2.substring(5);
            } else if (str2.startsWith("map:")) {
                strSubstring = str2.substring(4);
            } else if (str2.startsWith("look:")) {
                strSubstring = str2.substring(5);
            } else if (str2.startsWith("in_speed:")) {
                strSubstring = str2.substring(9);
            } else {
                strSubstring = str2.startsWith("in_nat:") ? str2.substring(7) : null;
            }
            if (strSubstring != null && !strSubstring.isEmpty() && hasSettings(context, strSubstring) && !arrayList.contains(strSubstring)) {
                arrayList.add(strSubstring);
            }
        }
        Collections.sort(arrayList, new Comparator() { // from class: com.tb.factoryreset.Profiles$$ExternalSyntheticLambda0
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                Context context2 = context;
                return Profiles.label(context2, (String) obj).compareToIgnoreCase(Profiles.label(context2, (String) obj2));
            }
        });
        return arrayList;
    }

    static boolean hasSettings(Context context, String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        if (Controls.load(context, str).isEmpty() && !GameBoost.p(context).contains("look:" + str) && GameBoost.inSpeed(context, str) <= 0 && GameBoost.inNatural(context, str) < 0) {
            return !GameBoost.profile(context, str).isEmpty();
        }
        return true;
    }

    static String label(Context context, String str) {
        if (str == null || str.isEmpty()) {
            return "nothing chosen";
        }
        try {
            PackageManager packageManager = context.getPackageManager();
            String string = packageManager.getApplicationLabel(packageManager.getApplicationInfo(str, 0)).toString();
            return (string == null || string.trim().isEmpty()) ? str : string;
        } catch (Throwable th) {
            Trace.swallow("Profiles.label", th);
        }
        return null;
    }

    static String summary(Context context, String str) {
        int size = Controls.load(context, str).size();
        ArrayList<String> arrayList = new ArrayList();
        arrayList.add(size + (size == 1 ? " control" : " controls"));
        if (GameBoost.inSpeed(context, str) > 0) {
            arrayList.add("pointer " + GameBoost.inSpeed(context, str));
        }
        if (GameBoost.inNatural(context, str) >= 0) {
            arrayList.add("natural " + (GameBoost.inNatural(context, str) == 1 ? "on" : "off"));
        }
        if (GameBoost.profileDres(context, str) != 100 || GameBoost.profileDden(context, str) > 0) {
            arrayList.add("screen " + GameBoost.profileDres(context, str) + "% / " + GameBoost.profileDden(context, str) + " dpi");
        }
        StringBuilder sb = new StringBuilder();
        for (String str2 : arrayList) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(str2);
        }
        return sb.toString();
    }

    static String apply(Context context, String str) {
        if (str == null || str.isEmpty()) {
            return "No game chosen, so nothing was switched.";
        }
        StringBuilder sb = new StringBuilder();
        GameBoost.setGame(context, str);
        sb.append("Settings now: ").append(label(context, str)).append(" (").append(str).append(")\n");
        List<Controls.C> listLoad = Controls.load(context, str);
        if (MappingBridge.running()) {
            MappingBridge.push(context, str);
            sb.append("Controls: ").append(listLoad.size()).append(listLoad.size() == 1 ? " control sent" : " controls sent").append(" to the bridge.\n");
        } else {
            sb.append("Controls: ").append(listLoad.size()).append(" saved, but the bridge is not running, so nothing was sent. Start it in GAMING.\n");
        }
        sb.append("Look area: ").append(GameBoost.mapLook(context, str).replace(",", ", ")).append(".\n");
        String strApplyInput = GameBoost.applyInput(context, str);
        StringBuilder sbAppend = sb.append("Mouse: ");
        if (strApplyInput == null || strApplyInput.trim().isEmpty()) {
            strApplyInput = "nothing to change";
        }
        sbAppend.append(strApplyInput).append("\n");
        int iProfileDres = GameBoost.profileDres(context, str);
        int iProfileDden = GameBoost.profileDden(context, str);
        if (iProfileDres != 100 || iProfileDden > 0) {
            sb.append("Screen: ").append(iProfileDres).append("% and ").append(iProfileDden).append(" dpi are saved for this game. They are applied on the way into the game, not now, because changing them restarts the app in front.\n");
        } else {
            sb.append("Screen: nothing is saved for this game, so the screen is left as it is.\n");
        }
        Activator.log("Settings switched to " + str + " (" + label(context, str) + "): " + summary(context, str) + ".");
        return sb.toString().trim();
    }

    static String next(Context context) {
        List<String> listKnown = known(context);
        return listKnown.isEmpty() ? BuildConfig.FLAVOR : listKnown.get((listKnown.indexOf(GameBoost.game(context)) + 1) % listKnown.size());
    }

    static String auto(Context context, String str, String str2) {
        if (str == null || str.isEmpty() || str.equals(str2) || str.equals(context.getPackageName()) || !hasSettings(context, str) || Controls.load(context, str).isEmpty()) {
            return null;
        }
        return apply(context, str);
    }
}
