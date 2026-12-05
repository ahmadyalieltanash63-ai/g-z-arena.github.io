package com.tb.factoryreset;

import android.content.Context;

/**
 * Macros: a short sequence of the snap points he already placed, each with a hold time and a wait
 * before the next one, run in order when he presses the macro. Nothing here runs on its own, nothing
 * repeats, and nothing looks at the game: a macro is a list of fixed moves he built himself.
 */
final class Macros {

  static final class M {
    String name = "";
    java.util.List<String> steps = new java.util.ArrayList<>();
    int holdMs = 120;
    int waitMs = 250;
  }

  private Macros() {}

  private static String key(String pkg) { return "macros:" + pkg; }

  static java.util.List<M> load(Context c, String pkg) {
    java.util.ArrayList<M> out = new java.util.ArrayList<>();
    if (pkg == null || pkg.isEmpty()) return out;
    String all = GameBoost.p(c).getString(key(pkg), "");
    if (all == null || all.trim().isEmpty()) return out;
    for (String part : all.split(";")) {
      String t = part.trim();
      if (t.isEmpty()) continue;
      String[] f = t.split("\\|", -1);
      if (f.length < 4) continue;
      try {
        M m = new M();
        m.name = f[0].replace("~", "|");
        m.holdMs = Integer.parseInt(f[2].trim());
        m.waitMs = Integer.parseInt(f[3].trim());
        for (String s : f[1].split(",")) if (!s.trim().isEmpty()) m.steps.add(s.trim());
        out.add(m);
      } catch (Throwable e) { Trace.swallow("macros.parse", e); }
    }
    return out;
  }

  static void save(Context c, String pkg, java.util.List<M> list) {
    if (pkg == null || pkg.isEmpty()) return;
    StringBuilder sb = new StringBuilder();
    for (M m : list) {
      sb.append(m.name.replace("|", "~")).append('|');
      for (int i = 0; i < m.steps.size(); i++) { if (i > 0) sb.append(','); sb.append(m.steps.get(i)); }
      sb.append('|').append(m.holdMs).append('|').append(m.waitMs).append(';');
    }
    GameBoost.p(c).edit().putString(key(pkg), sb.toString()).commit();
  }

  /** Runs one macro, in order, on the calling thread. Every step's command is in the answer. */
  static String run(Context c, String pkg, M m) {
    if (m.steps.isEmpty()) return m.name + ": it has no steps.";
    StringBuilder sb = new StringBuilder();
    int sent = 0;
    for (String step : m.steps) {
      Snaps.S s = null;
      for (Snaps.S o : Snaps.load(c, pkg)) if (o.name.equals(step)) { s = o; break; }
      if (s == null) { sb.append("step \"").append(step).append("\" has no snap point any more. "); continue; }
      boolean ok = Injector.stroke(c, s.x, s.y, s.x, s.y, Math.max(40, m.holdMs));
      sent++;
      if (!ok) { sb.append("step \"").append(step).append("\" could not be sent. "); break; }
      try { Thread.sleep(Math.max(20, m.waitMs)); } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
    }
    return m.name + ": " + sent + " of " + m.steps.size() + " step" + (m.steps.size() == 1 ? "" : "s") + " sent. " + sb.toString().trim();
  }

  static String line(M m) {
    return m.name + "  (" + m.steps.size() + " step" + (m.steps.size() == 1 ? "" : "s") + ": "
      + (m.steps.isEmpty() ? "none" : join(m.steps)) + ")";
  }

  private static String join(java.util.List<String> steps) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < steps.size(); i++) { if (i > 0) sb.append(" > "); sb.append(steps.get(i)); }
    return sb.toString();
  }
}
