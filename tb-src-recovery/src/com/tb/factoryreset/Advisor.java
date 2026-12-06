package com.tb.factoryreset;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Advisor {
    private Advisor() {
    }

    static final class Plan {
        int addPad;
        int addTap;
        boolean game;
        String pkg = BuildConfig.FLAVOR;
        final List<String> kept = new ArrayList();
        final List<String> fill = new ArrayList();
        final List<String> no = new ArrayList();
        int speed = -1;
        int nat = -1;
        int dnd = -1;

        Plan() {
        }

        boolean hasWork() {
            return this.addPad > 0 || this.addTap > 0 || this.speed >= 0 || this.nat >= 0 || this.dnd >= 0;
        }
    }

    static boolean isGame(Context context, String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        if (GameBoost.myGames(context).contains(str)) {
            return true;
        }
        try {
            ApplicationInfo applicationInfo = context.getPackageManager().getApplicationInfo(str, 0);
            return applicationInfo != null && applicationInfo.category == 0;
        } catch (Throwable th) {
            Trace.swallow("Advisor.isGame", th);
        }
        return true;
    }

    static Plan plan(Context context, String str) {
        Plan plan = new Plan();
        if (str == null) {
            str = BuildConfig.FLAVOR;
        }
        plan.pkg = str;
        if (plan.pkg.isEmpty()) {
            plan.no.add("No game is chosen, so there is nothing to set up.");
            return plan;
        }
        plan.game = isGame(context, plan.pkg);
        if (!plan.game) {
            plan.no.add(Profiles.label(context, plan.pkg) + " is not a game: it is not in your GAMING list and Android does not mark it as a game. Nothing is filled for it.");
            return plan;
        }
        List<Controls.C> listLoad = Controls.load(context, plan.pkg);
        boolean z = false;
        boolean z2 = false;
        for (Controls.C c : listLoad) {
            if (c.isPad()) {
                z = true;
            }
            if (c.type == 1 || c.type == 2) {
                z2 = true;
            }
        }
        if (!listLoad.isEmpty()) {
            plan.kept.add("Your controls stay exactly as they are: " + listLoad.size() + (listLoad.size() == 1 ? " control" : " controls") + ".");
        }
        if (!z) {
            plan.addPad = 1;
            plan.fill.add("A movement pad at the bottom left, because no pad is saved for this game. It gets keys when you bind them.");
        }
        if (!z2) {
            plan.addTap = 1;
            plan.fill.add("One tap point on the right, because this game has no click point yet.");
        }
        int iInSpeed = GameBoost.inSpeed(context, plan.pkg);
        if (iInSpeed > 0) {
            plan.kept.add("Pointer speed stays at " + iInSpeed + ", the value you chose.");
        } else {
            plan.speed = 7;
            plan.fill.add("Pointer speed 7 of 20 for this game, because none is saved. It is put back when you leave the game.");
        }
        int iInNatural = GameBoost.inNatural(context, plan.pkg);
        if (iInNatural >= 0) {
            plan.kept.add("Natural scrolling stays " + (iInNatural == 1 ? "on" : "off") + ", as you set it.");
        } else {
            plan.nat = 0;
            plan.fill.add("Natural scrolling off for this game, because nothing is saved for it.");
        }
        if (GameBoost.dndAuto(context)) {
            plan.kept.add("Do Not Disturb before a game stays on, as you set it.");
        } else if (GameBoost.dndAllowed(context)) {
            plan.dnd = 1;
            plan.fill.add("Do Not Disturb on before the game and back to what the phone was on after it, because you have not switched that on yet.");
        } else {
            plan.no.add("Do Not Disturb cannot be switched on: the one-time notification access has not been granted. Grant it in GAMING and run this again.");
        }
        plan.kept.add("Screen: left exactly as it is. These rules never change resolution or density.");
        return plan;
    }

    static String report(Context context, Plan plan) {
        StringBuilder sb = new StringBuilder();
        if (plan == null || plan.pkg.isEmpty()) {
            return "No game is chosen, so there is nothing to set up.";
        }
        sb.append(Profiles.label(context, plan.pkg)).append('\n');
        if (!plan.kept.isEmpty()) {
            sb.append("\nKept as you set it:\n");
            Iterator<String> it = plan.kept.iterator();
            while (it.hasNext()) {
                sb.append(" - ").append(it.next()).append('\n');
            }
        }
        if (!plan.fill.isEmpty()) {
            sb.append("\nThe rules would fill:\n");
            Iterator<String> it2 = plan.fill.iterator();
            while (it2.hasNext()) {
                sb.append(" - ").append(it2.next()).append('\n');
            }
        }
        if (!plan.no.isEmpty()) {
            sb.append("\nNot done:\n");
            Iterator<String> it3 = plan.no.iterator();
            while (it3.hasNext()) {
                sb.append(" - ").append(it3.next()).append('\n');
            }
        }
        if (!plan.hasWork()) {
            sb.append("\nNothing is missing for this game.\n");
        }
        return sb.toString().trim();
    }

    static String apply(Context context, Plan plan) {
        if (plan == null || plan.pkg.isEmpty()) {
            return "No game chosen, so nothing was set up.";
        }
        StringBuilder sb = new StringBuilder();
        int i = 0;
        if (plan.addPad > 0 || plan.addTap > 0) {
            List<Controls.C> listLoad = Controls.load(context, plan.pkg);
            int i2 = context.getResources().getDisplayMetrics().widthPixels;
            int i3 = context.getResources().getDisplayMetrics().heightPixels;
            if (plan.addPad > 0) {
                Controls.C cFresh = Controls.fresh(0, i2, i3);
                cFresh.cx = Math.round(i2 * 0.16f);
                cFresh.cy = Math.round(i3 * 0.74f);
                listLoad.add(cFresh);
                sb.append("Added a movement pad at (").append(cFresh.cx).append(",").append(cFresh.cy).append("), ").append(cFresh.r).append(" px across.\n");
                i = 1;
            }
            if (plan.addTap > 0) {
                Controls.C cFresh2 = Controls.fresh(1, i2, i3);
                cFresh2.cx = Math.round(i2 * 0.86f);
                cFresh2.cy = Math.round(i3 * 0.56f);
                listLoad.add(cFresh2);
                i++;
                sb.append("Added a tap point at (").append(cFresh2.cx).append(",").append(cFresh2.cy).append("), ").append(cFresh2.r).append(" px across.\n");
            }
            Controls.save(context, plan.pkg, listLoad);
            if (MappingBridge.running()) {
                MappingBridge.push(context, plan.pkg);
            }
            sb.append(MappingBridge.running() ? "Sent to the bridge, " : "Saved; the bridge is not running, so nothing was sent. ").append(listLoad.size()).append(" control(s) now.\n");
        }
        if (plan.speed >= 0) {
            GameBoost.setInSpeed(context, plan.pkg, plan.speed);
            int iInSpeed = GameBoost.inSpeed(context, plan.pkg);
            sb.append("Pointer speed for this game: ").append(iInSpeed).append(iInSpeed == plan.speed ? " (saved)" : " (the phone kept " + iInSpeed + ")").append(".\n");
        }
        if (plan.nat >= 0) {
            GameBoost.setInNatural(context, plan.pkg, plan.nat);
            int iInNatural = GameBoost.inNatural(context, plan.pkg);
            sb.append("Natural scrolling: ").append(iInNatural == 1 ? "on" : "off").append(iInNatural != plan.nat ? " (the phone kept " + iInNatural + ")" : " (saved)").append(".\n");
        }
        if (plan.dnd >= 0) {
            GameBoost.setDndAuto(context, true);
            sb.append("Do Not Disturb before a game: ").append(GameBoost.dndAuto(context) ? "on" : "did not save").append(".\n");
        }
        GameBoost.p(context).edit().putString("adv:" + plan.pkg, plan.speed + "," + plan.nat + "," + plan.dnd + "," + i).commit();
        Activator.log("Rules set up " + plan.pkg + ": " + sb.toString().replace('\n', ' '));
        return sb.toString().trim();
    }

    static String undo(Context context, String str) {
        if (str == null || str.isEmpty()) {
            return "No game chosen, so there is nothing to take back.";
        }
        String str2 = BuildConfig.FLAVOR;
        String string = GameBoost.p(context).getString("adv:" + str, BuildConfig.FLAVOR);
        if (string == null || string.trim().isEmpty()) {
            return "The rules have not filled anything for " + Profiles.label(context, str) + ", so there is nothing to take back.";
        }
        String[] strArrSplit = string.split(",");
        StringBuilder sb = new StringBuilder();
        try {
            int i = Integer.parseInt(strArrSplit[0].trim());
            int i2 = Integer.parseInt(strArrSplit[1].trim());
            int i3 = Integer.parseInt(strArrSplit[2].trim());
            int i4 = Integer.parseInt(strArrSplit[3].trim());
            if (i >= 0 && GameBoost.inSpeed(context, str) == i) {
                GameBoost.setInSpeed(context, str, 0);
                sb.append("Pointer speed for this game cleared again.\n");
            }
            if (i2 >= 0 && GameBoost.inNatural(context, str) == i2) {
                GameBoost.setInNatural(context, str, -1);
                sb.append("Natural scrolling for this game cleared again.\n");
            }
            if (i3 >= 0 && GameBoost.dndAuto(context)) {
                GameBoost.setDndAuto(context, false);
                sb.append("Do Not Disturb before a game switched off again.\n");
            }
            if (i4 > 0) {
                List<Controls.C> listLoad = Controls.load(context, str);
                int i5 = 0;
                for (int size = listLoad.size() - 1; size >= 0 && i5 < i4; size--) {
                    if (listLoad.get(size).keys[0] == 0) {
                        listLoad.remove(size);
                        i5++;
                    }
                }
                if (i5 > 0) {
                    Controls.save(context, str, listLoad);
                    if (MappingBridge.running()) {
                        MappingBridge.push(context, str);
                    }
                    sb.append("Removed ").append(i5).append(" control(s) the rules added, keeping every one you bound a key to.\n");
                }
            }
            GameBoost.p(context).edit().remove("adv:" + str).commit();
            if (sb.length() == 0) {
                sb.append("Nothing to take back: you have changed those values yourself since.\n");
            }
            return sb.toString().trim();
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() != null) {
                str2 = ": " + th.getMessage();
            }
            return "The record of what the rules filled could not be read: " + simpleName + str2;
        }
    }

    static boolean autoOn(Context context) {
        return GameBoost.p(context).getBoolean("adv_auto", false);
    }

    static void setAutoOn(Context context, boolean z) {
        GameBoost.p(context).edit().putBoolean("adv_auto", z).commit();
    }

    static String auto(Context context, String str) {
        if (!autoOn(context) || str == null || str.isEmpty() || !Controls.load(context, str).isEmpty()) {
            return null;
        }
        if (System.currentTimeMillis() - GameBoost.p(context).getLong("adv_auto_at:" + str, 0L) < 21600000) {
            return null;
        }
        Plan plan = plan(context, str);
        if (!plan.hasWork()) {
            return null;
        }
        GameBoost.p(context).edit().putLong("adv_auto_at:" + str, System.currentTimeMillis()).commit();
        return apply(context, plan);
    }
}
