package com.tb.factoryreset;

import android.content.Context;

/**
 * Sensitivity profiles: a saved look sensitivity per weapon, each with its own key, per game.
 *
 * The app cannot see which weapon he is holding and nothing here tries to: a profile is applied when
 * he presses its key or its USE button, and never on its own. The value is the same multiplier the
 * drawer's camera sensitivity uses, so applying one changes nothing else.
 */
final class Sens {

  static final class P {
    String name = "";
    float value = 1.2f;
    int key = -1;
  }

  private Sens() {}

  private static String key(String pkg) { return "sens:" + pkg; }

  static java.util.List<P> load(Context c, String pkg) {
    java.util.ArrayList<P> out = new java.util.ArrayList<>();
    if (pkg == null || pkg.isEmpty()) return out;
    String all = GameBoost.p(c).getString(key(pkg), "");
    if (all == null || all.trim().isEmpty()) return out;
    for (String part : all.split(";")) {
      String t = part.trim();
      if (t.isEmpty()) continue;
      String[] f = t.split("\\|", -1);
      if (f.length < 3) continue;
      try {
        P p = new P();
        p.name = f[0].replace("~", "|");
        p.value = Float.parseFloat(f[1].trim());
        p.key = Integer.parseInt(f[2].trim());
        out.add(p);
      } catch (Throwable e) { Trace.swallow("sens.parse", e); }
    }
    return out;
  }

  static void save(Context c, String pkg, java.util.List<P> list) {
    if (pkg == null || pkg.isEmpty()) return;
    StringBuilder sb = new StringBuilder();
    for (P p : list) {
      sb.append(p.name.replace("|", "~")).append('|')
        .append(String.format(java.util.Locale.US, "%.2f", p.value)).append('|').append(p.key).append(';');
    }
    GameBoost.p(c).edit().putString(key(pkg), sb.toString()).commit();
  }

  static String line(P p) {
    return p.name + "  " + String.format(java.util.Locale.US, "%.2f", p.value) + "x"
      + (p.key < 0 ? "  no key yet" : "  key " + p.key);
  }
}
