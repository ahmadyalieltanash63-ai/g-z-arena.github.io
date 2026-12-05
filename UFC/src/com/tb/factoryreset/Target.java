package com.tb.factoryreset;

import android.content.Context;

/**
 * Which app a screen is working on. The game chosen in GAMING wins; when nothing is chosen, the app
 * that was last in front is used, so a screen never refuses just because no game was picked.
 */
final class Target {
  private Target() {}

  static String pkg(Context c) {
    String g = GameBoost.game(c);
    if (g != null && !g.isEmpty()) return g;
    String f = GameBoost.lastFront(c);
    return f == null ? "" : f;
  }

  /** True when the app came from the last-in-front fallback rather than the chosen game. */
  static boolean fellBack(Context c) {
    String g = GameBoost.game(c);
    return (g == null || g.isEmpty()) && pkg(c).length() > 0;
  }

  /** One line a screen can show instead of refusing. */
  static String note(Context c) {
    String p = pkg(c);
    if (p.isEmpty()) return "Nothing to work on yet: open the game once, or choose one in GAMING, then come back.";
    if (fellBack(c)) return "Using " + Profiles.label(c, p) + ", the app that was last in front. Choose a game in GAMING to work on another one.";
    return "";
  }
}
