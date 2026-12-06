package com.tb.factoryreset;

import android.content.Context;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Target {
    private Target() {
    }

    static String pkg(Context context) {
        String strGame = GameBoost.game(context);
        if (strGame != null && !strGame.isEmpty()) {
            return strGame;
        }
        String strLastFront = GameBoost.lastFront(context);
        return strLastFront == null ? BuildConfig.FLAVOR : strLastFront;
    }

    static boolean fellBack(Context context) {
        String strGame = GameBoost.game(context);
        return (strGame == null || strGame.isEmpty()) && pkg(context).length() > 0;
    }

    static String note(Context context) {
        String strPkg = pkg(context);
        if (strPkg.isEmpty()) {
            return "Nothing to work on yet: open the game once, or choose one in GAMING, then come back.";
        }
        if (!fellBack(context)) {
            return BuildConfig.FLAVOR;
        }
        return "Using " + Profiles.label(context, strPkg) + ", the app that was last in front. Choose a game in GAMING to work on another one.";
    }
}
