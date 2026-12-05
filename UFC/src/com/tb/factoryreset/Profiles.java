package com.tb.factoryreset;

import android.content.Context;
import android.content.pm.PackageManager;
import java.util.ArrayList;
import java.util.List;

/**
 * One game's settings, swapped for another's in one step.
 *
 * The settings that belong to a game are: its controls, its look area, its pointer speed and
 * natural scrolling, and the screen values saved with it. All of them are already stored per
 * package. This class reads the whole set for one game and puts it on the phone at once, and it
 * prints every part it touched with the answer the phone gave.
 *
 * Two things it will not do:
 *   - it never changes the screen resolution or density. Those restart whatever app is in front,
 *     so they are only applied on the way into a game, by the drawer service, with the values read
 *     before and after.
 *   - it never overwrites a value that is already saved for a game. A switch only reads.
 */
final class Profiles {

  private Profiles() {}

  /** Every package this app has settings for, in the order he added them, then the rest by name. */
  static List<String> known(Context c) {
    List<String> out = new ArrayList<>();
    for (String p : GameBoost.myGames(c)) if (hasSettings(c, p) && !out.contains(p)) out.add(p);
    for (String key : GameBoost.p(c).getAll().keySet()) {
      String pkg = null;
      if (key.startsWith("ctrl:")) pkg = key.substring(5);
      else if (key.startsWith("map:")) pkg = key.substring(4);
      else if (key.startsWith("look:")) pkg = key.substring(5);
      else if (key.startsWith("in_speed:")) pkg = key.substring(9);
      else if (key.startsWith("in_nat:")) pkg = key.substring(7);
      if (pkg != null && !pkg.isEmpty() && hasSettings(c, pkg) && !out.contains(pkg)) out.add(pkg);
    }
    java.util.Collections.sort(out, (a, b) -> label(c, a).compareToIgnoreCase(label(c, b)));
    return out;
  }

  /** True when this game has anything of its own saved: controls, a look area, mouse values or screen values. */
  static boolean hasSettings(Context c, String pkg) {
    if (pkg == null || pkg.isEmpty()) return false;
    if (!Controls.load(c, pkg).isEmpty()) return true;
    if (GameBoost.p(c).contains("look:" + pkg)) return true;
    if (GameBoost.inSpeed(c, pkg) > 0) return true;
    if (GameBoost.inNatural(c, pkg) >= 0) return true;
    return !GameBoost.profile(c, pkg).isEmpty();
  }

  /** The app's own name, or the package when the phone will not give one. */
  static String label(Context c, String pkg) {
    if (pkg == null || pkg.isEmpty()) return "nothing chosen";
    try {
      PackageManager pm = c.getPackageManager();
      String n = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
      if (n != null && !n.trim().isEmpty()) return n;
    } catch (Throwable e) { Trace.swallow("Profiles.label", e); }
    return pkg;
  }

  /** How much this game has of its own, in one line, for the lists. */
  static String summary(Context c, String pkg) {
    int n = Controls.load(c, pkg).size();
    List<String> bits = new ArrayList<>();
    bits.add(n + (n == 1 ? " control" : " controls"));
    if (GameBoost.inSpeed(c, pkg) > 0) bits.add("pointer " + GameBoost.inSpeed(c, pkg));
    if (GameBoost.inNatural(c, pkg) >= 0) bits.add("natural " + (GameBoost.inNatural(c, pkg) == 1 ? "on" : "off"));
    if (GameBoost.profileDres(c, pkg) != 100 || GameBoost.profileDden(c, pkg) > 0) {
      bits.add("screen " + GameBoost.profileDres(c, pkg) + "% / " + GameBoost.profileDden(c, pkg) + " dpi");
    }
    StringBuilder sb = new StringBuilder();
    for (String b : bits) { if (sb.length() > 0) sb.append(", "); sb.append(b); }
    return sb.toString();
  }

  /**
   * Puts this game's whole set on the phone now and returns one line per part, each one saying what
   * happened rather than that it worked.
   */
  static String apply(Context c, String pkg) {
    if (pkg == null || pkg.isEmpty()) return "No game chosen, so nothing was switched.";
    StringBuilder sb = new StringBuilder();
    GameBoost.setGame(c, pkg);
    sb.append("Settings now: ").append(label(c, pkg)).append(" (").append(pkg).append(")\n");

    List<Controls.C> list = Controls.load(c, pkg);
    if (MappingBridge.running()) {
      MappingBridge.push(c, pkg);
      sb.append("Controls: ").append(list.size()).append(list.size() == 1 ? " control sent" : " controls sent")
        .append(" to the bridge.\n");
    } else {
      sb.append("Controls: ").append(list.size()).append(" saved, but the bridge is not running, so nothing was sent. Start it in GAMING.\n");
    }
    sb.append("Look area: ").append(GameBoost.mapLook(c, pkg).replace(",", ", ")).append(".\n");

    String in = GameBoost.applyInput(c, pkg);
    sb.append("Mouse: ").append(in == null || in.trim().isEmpty() ? "nothing to change" : in).append("\n");

    int res = GameBoost.profileDres(c, pkg);
    int den = GameBoost.profileDden(c, pkg);
    if (res != 100 || den > 0) {
      sb.append("Screen: ").append(res).append("% and ").append(den)
        .append(" dpi are saved for this game. They are applied on the way into the game, not now, because changing them restarts the app in front.\n");
    } else {
      sb.append("Screen: nothing is saved for this game, so the screen is left as it is.\n");
    }
    Activator.log("Settings switched to " + pkg + " (" + label(c, pkg) + "): " + summary(c, pkg) + ".");
    return sb.toString().trim();
  }

  /** The next game he has settings for, after the one chosen now. */
  static String next(Context c) {
    List<String> all = known(c);
    if (all.isEmpty()) return "";
    String cur = GameBoost.game(c);
    int at = all.indexOf(cur);
    return all.get((at + 1) % all.size());
  }

  /**
   * Called by the drawer when the app in front changes. When the new app is a game he has controls
   * for, its whole set is put on by itself. Returns null when nothing was switched, so the caller
   * only logs a real change.
   */
  static String auto(Context c, String front, String alreadyOn) {
    if (front == null || front.isEmpty()) return null;
    if (front.equals(alreadyOn)) return null;
    if (front.equals(c.getPackageName())) return null;
    if (!hasSettings(c, front)) return null;
    if (Controls.load(c, front).isEmpty()) return null;
    return apply(c, front);
  }
}
