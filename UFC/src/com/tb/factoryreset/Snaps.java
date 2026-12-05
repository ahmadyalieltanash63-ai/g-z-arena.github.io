package com.tb.factoryreset;

import android.content.Context;

/**
 * Snap points: a fixed move of the view from the middle of the screen to a place he put, by the same
 * distance every time. Several per game, each with its own name and its own key, saved like the
 * controls.
 *
 * Nothing here reads the screen, looks at the game, or knows where the view is pointing. A snap is one
 * drag; "back" is the same drag reversed, from the point that was last used to the middle. It is a
 * fixed move to a fixed place, and the app says so on the section itself.
 */
final class Snaps {

  static final class S {
    String name = "";
    int x, y;
    int key = -1;
  }

  private Snaps() {}

  private static String storeKey(String pkg) { return "snaps:" + pkg; }
  private static String lastKey(String pkg) { return "snaps:last:" + pkg; }

  static java.util.List<S> load(Context c, String pkg) {
    java.util.ArrayList<S> out = new java.util.ArrayList<>();
    if (pkg == null || pkg.isEmpty()) return out;
    String all = GameBoost.p(c).getString(storeKey(pkg), "");
    if (all == null || all.trim().isEmpty()) return out;
    for (String part : all.split(";")) {
      String t = part.trim();
      if (t.isEmpty()) continue;
      String[] f = t.split("\\|", -1);
      if (f.length < 4) continue;
      try {
        S s = new S();
        s.name = f[0].replace("~", "|");
        s.x = Integer.parseInt(f[1].trim());
        s.y = Integer.parseInt(f[2].trim());
        s.key = Integer.parseInt(f[3].trim());
        out.add(s);
      } catch (Throwable e) { Trace.swallow("snaps.parse", e); }
    }
    return out;
  }

  static void save(Context c, String pkg, java.util.List<S> list) {
    if (pkg == null || pkg.isEmpty()) return;
    StringBuilder sb = new StringBuilder();
    for (S s : list) {
      sb.append(s.name.replace("|", "~")).append('|').append(s.x).append('|').append(s.y)
        .append('|').append(s.key).append(';');
    }
    GameBoost.p(c).edit().putString(storeKey(pkg), sb.toString()).commit();
  }

  /** The last point used, so "back" knows what to undo. Empty when nothing has been used yet. */
  static String last(Context c, String pkg) {
    String v = GameBoost.p(c).getString(lastKey(pkg), "");
    return v == null ? "" : v;
  }

  static void setLast(Context c, String pkg, String name) {
    GameBoost.p(c).edit().putString(lastKey(pkg), name == null ? "" : name).commit();
  }

  /** The exact command one snap sends, printed wherever a snap fires. */
  static String command(int x1, int y1, int x2, int y2, int ms) {
    return "input swipe " + x1 + " " + y1 + " " + x2 + " " + y2 + " " + ms;
  }

  /** How long the drag takes: the distance over the speed he set for the recoil, kept readable. */
  static int duration(int x1, int y1, int x2, int y2, int speed) {
    double d = Math.hypot(x2 - x1, y2 - y1);
    int ms = (int) Math.round(d * 1000.0 / Math.max(40, speed));
    return Math.max(90, Math.min(700, ms));
  }

  /** One snap, from the middle of the screen to the point. Runs on the calling thread. */
  static String fire(Context c, String pkg, S s, int cx, int cy) {
    int ms = duration(cx, cy, s.x, s.y, GameBoost.recoilStrength(c));
    String cmd = command(cx, cy, s.x, s.y, ms);
    boolean ok = Injector.stroke(c, cx, cy, s.x, s.y, ms);
    setLast(c, pkg, s.name);
    return (ok ? "sent: " : "not sent: ") + cmd;
  }

  /**
   * Back: the same move reversed. The view went from the middle towards the point, so a drag from the
   * point back to the middle moves it by the opposite amount. Nothing is assumed about where the view
   * is pointing; this only undoes the last snap.
   */
  static String back(Context c, String pkg, int cx, int cy) {
    String name = last(c, pkg);
    S s = null;
    for (S o : load(c, pkg)) if (o.name.equals(name)) { s = o; break; }
    if (s == null) {
      return "Nothing to go back from: no snap point has been used yet, so the app does not know how far the view was moved.";
    }
    int ms = duration(s.x, s.y, cx, cy, GameBoost.recoilStrength(c));
    String cmd = command(s.x, s.y, cx, cy, ms);
    boolean ok = Injector.stroke(c, s.x, s.y, cx, cy, ms);
    setLast(c, pkg, "");
    return (ok ? "sent: " : "not sent: ") + cmd;
  }

  /** One line for a list: name, where it is, and the key it answers to. */
  static String line(S s) {
    return s.name + "  (" + s.x + "," + s.y + ")" + (s.key < 0 ? "  no key yet" : "  key " + s.key);
  }
}
