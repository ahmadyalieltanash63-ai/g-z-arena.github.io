package com.tb.factoryreset;

import android.content.Context;
import android.content.pm.PackageManager;
import java.util.ArrayList;
import java.util.List;

/**
 * Sets a game up by fixed rules, and never over what he set himself.
 *
 * There is no model on this phone. This is a list of rules written in code: it reads what is saved
 * for one package, keeps every value it finds, and fills only what is missing. Every line it acts on
 * is printed with the reason, and everything it fills can be taken back with one button.
 *
 * What it will not do:
 *   - it never changes resolution or density, so nothing on the screen can drop without him knowing.
 *   - it never touches a value that is already saved for that game.
 *   - it only acts on games: the apps he added to GAMING, or an app Android itself declares a game.
 */
final class Advisor {

  private Advisor() {}

  /** What the rules found for one package: what stays, what they would fill, and what they cannot do. */
  static final class Plan {
    String pkg = "";
    boolean game;
    final List<String> kept = new ArrayList<>();
    final List<String> fill = new ArrayList<>();
    final List<String> no = new ArrayList<>();
    int addPad, addTap;
    int speed = -1, nat = -1, dnd = -1;

    boolean hasWork() { return addPad > 0 || addTap > 0 || speed >= 0 || nat >= 0 || dnd >= 0; }
  }

  /** An app is a game when he put it in GAMING, or when Android itself says so. */
  static boolean isGame(Context c, String pkg) {
    if (pkg == null || pkg.isEmpty()) return false;
    if (GameBoost.myGames(c).contains(pkg)) return true;
    try {
      android.content.pm.ApplicationInfo ai = c.getPackageManager().getApplicationInfo(pkg, 0);
      if (ai != null && ai.category == android.content.pm.ApplicationInfo.CATEGORY_GAME) return true;
    } catch (Throwable e) { Trace.swallow("Advisor.isGame", e); }
    return false;
  }

  /** The rules. Nothing is written here; this only reads and decides. */
  static Plan plan(Context c, String pkg) {
    Plan p = new Plan();
    p.pkg = pkg == null ? "" : pkg;
    if (p.pkg.isEmpty()) { p.no.add("No game is chosen, so there is nothing to set up."); return p; }
    p.game = isGame(c, p.pkg);
    if (!p.game) {
      p.no.add(Profiles.label(c, p.pkg) + " is not a game: it is not in your GAMING list and Android does not mark it as a game. Nothing is filled for it.");
      return p;
    }

    List<Controls.C> list = Controls.load(c, p.pkg);
    boolean hasPad = false, hasPoint = false;
    for (Controls.C k : list) {
      if (k.isPad()) hasPad = true;
      if (k.type == Controls.TAP || k.type == Controls.HOLD) hasPoint = true;
    }
    if (!list.isEmpty()) p.kept.add("Your controls stay exactly as they are: " + list.size() + (list.size() == 1 ? " control" : " controls") + ".");
    if (!hasPad) { p.addPad = 1; p.fill.add("A movement pad at the bottom left, because no pad is saved for this game. It gets keys when you bind them."); }
    if (!hasPoint) { p.addTap = 1; p.fill.add("One tap point on the right, because this game has no click point yet."); }

    int speed = GameBoost.inSpeed(c, p.pkg);
    if (speed > 0) p.kept.add("Pointer speed stays at " + speed + ", the value you chose.");
    else { p.speed = 7; p.fill.add("Pointer speed 7 of 20 for this game, because none is saved. It is put back when you leave the game."); }
    int nat = GameBoost.inNatural(c, p.pkg);
    if (nat >= 0) p.kept.add("Natural scrolling stays " + (nat == 1 ? "on" : "off") + ", as you set it.");
    else { p.nat = 0; p.fill.add("Natural scrolling off for this game, because nothing is saved for it."); }

    if (GameBoost.dndAuto(c)) p.kept.add("Do Not Disturb before a game stays on, as you set it.");
    else if (!GameBoost.dndAllowed(c)) p.no.add("Do Not Disturb cannot be switched on: the one-time notification access has not been granted. Grant it in GAMING and run this again.");
    else { p.dnd = 1; p.fill.add("Do Not Disturb on before the game and back to what the phone was on after it, because you have not switched that on yet."); }

    p.kept.add("Screen: left exactly as it is. These rules never change resolution or density.");
    return p;
  }

  /** The plan as he reads it: kept, filled, and the things that could not be done, each with its reason. */
  static String report(Context c, Plan p) {
    StringBuilder sb = new StringBuilder();
    if (p == null || p.pkg.isEmpty()) return "No game is chosen, so there is nothing to set up.";
    sb.append(Profiles.label(c, p.pkg)).append('\n');
    if (!p.kept.isEmpty()) {
      sb.append("\nKept as you set it:\n");
      for (String s : p.kept) sb.append(" - ").append(s).append('\n');
    }
    if (!p.fill.isEmpty()) {
      sb.append("\nThe rules would fill:\n");
      for (String s : p.fill) sb.append(" - ").append(s).append('\n');
    }
    if (!p.no.isEmpty()) {
      sb.append("\nNot done:\n");
      for (String s : p.no) sb.append(" - ").append(s).append('\n');
    }
    if (!p.hasWork()) sb.append("\nNothing is missing for this game.\n");
    return sb.toString().trim();
  }

  /** Applies only the fills in this plan and returns one line per thing it did, read back where it can be. */
  static String apply(Context c, Plan p) {
    if (p == null || p.pkg.isEmpty()) return "No game chosen, so nothing was set up.";
    StringBuilder sb = new StringBuilder();
    int added = 0;
    if (p.addPad > 0 || p.addTap > 0) {
      List<Controls.C> list = Controls.load(c, p.pkg);
      int w = c.getResources().getDisplayMetrics().widthPixels;
      int h = c.getResources().getDisplayMetrics().heightPixels;
      if (p.addPad > 0) {
        Controls.C pad = Controls.fresh(Controls.PAD, w, h);
        pad.cx = Math.round(w * 0.16f); pad.cy = Math.round(h * 0.74f);
        list.add(pad); added++;
        sb.append("Added a movement pad at (").append(pad.cx).append(",").append(pad.cy).append("), ").append(pad.r).append(" px across.\n");
      }
      if (p.addTap > 0) {
        Controls.C tap = Controls.fresh(Controls.TAP, w, h);
        tap.cx = Math.round(w * 0.86f); tap.cy = Math.round(h * 0.56f);
        list.add(tap); added++;
        sb.append("Added a tap point at (").append(tap.cx).append(",").append(tap.cy).append("), ").append(tap.r).append(" px across.\n");
      }
      Controls.save(c, p.pkg, list);
      if (MappingBridge.running()) MappingBridge.push(c, p.pkg);
      sb.append(MappingBridge.running() ? "Sent to the bridge, " : "Saved; the bridge is not running, so nothing was sent. ").append(list.size()).append(" control(s) now.\n");
    }
    if (p.speed >= 0) {
      GameBoost.setInSpeed(c, p.pkg, p.speed);
      int now = GameBoost.inSpeed(c, p.pkg);
      sb.append("Pointer speed for this game: ").append(now).append(now == p.speed ? " (saved)" : " (the phone kept " + now + ")").append(".\n");
    }
    if (p.nat >= 0) {
      GameBoost.setInNatural(c, p.pkg, p.nat);
      int now = GameBoost.inNatural(c, p.pkg);
      sb.append("Natural scrolling: ").append(now == 1 ? "on" : "off").append(now == p.nat ? " (saved)" : " (the phone kept " + now + ")").append(".\n");
    }
    if (p.dnd >= 0) {
      GameBoost.setDndAuto(c, true);
      sb.append("Do Not Disturb before a game: ").append(GameBoost.dndAuto(c) ? "on" : "did not save").append(".\n");
    }
    GameBoost.p(c).edit().putString("adv:" + p.pkg, p.speed + "," + p.nat + "," + p.dnd + "," + added).commit();
    Activator.log("Rules set up " + p.pkg + ": " + sb.toString().replace('\n', ' '));
    return sb.toString().trim();
  }

  /** Takes back what the rules filled, and only that. Values he set himself are left alone. */
  static String undo(Context c, String pkg) {
    if (pkg == null || pkg.isEmpty()) return "No game chosen, so there is nothing to take back.";
    String rec = GameBoost.p(c).getString("adv:" + pkg, "");
    if (rec == null || rec.trim().isEmpty()) return "The rules have not filled anything for " + Profiles.label(c, pkg) + ", so there is nothing to take back.";
    String[] f = rec.split(",");
    StringBuilder sb = new StringBuilder();
    try {
      int speed = Integer.parseInt(f[0].trim()), nat = Integer.parseInt(f[1].trim()), dnd = Integer.parseInt(f[2].trim()), added = Integer.parseInt(f[3].trim());
      if (speed >= 0 && GameBoost.inSpeed(c, pkg) == speed) { GameBoost.setInSpeed(c, pkg, 0); sb.append("Pointer speed for this game cleared again.\n"); }
      if (nat >= 0 && GameBoost.inNatural(c, pkg) == nat) { GameBoost.setInNatural(c, pkg, -1); sb.append("Natural scrolling for this game cleared again.\n"); }
      if (dnd >= 0 && GameBoost.dndAuto(c)) { GameBoost.setDndAuto(c, false); sb.append("Do Not Disturb before a game switched off again.\n"); }
      if (added > 0) {
        List<Controls.C> list = Controls.load(c, pkg);
        int removed = 0;
        for (int i = list.size() - 1; i >= 0 && removed < added; i--) {
          Controls.C k = list.get(i);
          if (k.keys[0] == 0) { list.remove(i); removed++; }
        }
        if (removed > 0) {
          Controls.save(c, pkg, list);
          if (MappingBridge.running()) MappingBridge.push(c, pkg);
          sb.append("Removed ").append(removed).append(" control(s) the rules added, keeping every one you bound a key to.\n");
        }
      }
    } catch (Throwable e) {
      return "The record of what the rules filled could not be read: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
    }
    GameBoost.p(c).edit().remove("adv:" + pkg).commit();
    if (sb.length() == 0) sb.append("Nothing to take back: you have changed those values yourself since.\n");
    return sb.toString().trim();
  }

  // ---------------------------------------------------------------- by itself

  /** True when he wants a game he has never set up to be filled the first time it comes to the front. */
  static boolean autoOn(Context c) { return GameBoost.p(c).getBoolean("adv_auto", false); }
  static void setAutoOn(Context c, boolean v) { GameBoost.p(c).edit().putBoolean("adv_auto", v).commit(); }

  /**
   * Called when a game comes to the front. Fills the gaps once per game, and only when he switched
   * this on. Returns null when it did nothing, so the caller logs only real work.
   */
  static String auto(Context c, String pkg) {
    if (!autoOn(c)) return null;
    if (pkg == null || pkg.isEmpty()) return null;
    if (!Controls.load(c, pkg).isEmpty()) return null;
    long last = GameBoost.p(c).getLong("adv_auto_at:" + pkg, 0L);
    if (System.currentTimeMillis() - last < 6 * 60 * 60 * 1000L) return null;
    Plan p = plan(c, pkg);
    if (!p.hasWork()) return null;
    GameBoost.p(c).edit().putLong("adv_auto_at:" + pkg, System.currentTimeMillis()).commit();
    return apply(c, p);
  }
}
