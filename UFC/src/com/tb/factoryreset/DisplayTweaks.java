package com.tb.factoryreset;

import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;

/**
 * Screen-side effects, all of them the system's own settings:
 *   - resolution and density through "wm size" / "wm density" over the app's adb session;
 *   - colour correction (the accessibility daltonizer) and colour inversion through Settings.Secure.
 *
 * Everything is recorded before it is changed and can be put back with one call. Nothing here
 * touches a game's files, memory or graphics settings.
 */
final class DisplayTweaks {
  private static final String PREFS = "display";
  private static final String K_ORIG_SIZE = "orig_size", K_ORIG_DENSITY = "orig_density", K_MOD = "modified";
  private static final String K_GUARD = "guard_pending", K_DEADLINE = "guard_deadline";

  /** AccessibilityManager daltonizer modes, as the system stores them. */
  static final int[] COLORS = {-1, 0, 11, 12, 13};
  static final String[] COLOR_NAMES = {"Off", "Grayscale", "Red-weak", "Green-weak", "Blue-weak"};

  static SharedPreferences p(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
  static boolean modified(Context c) { return p(c).getBoolean(K_MOD, false); }
  /** True while a display change is waiting for Keep or Revert. */
  static boolean guardPending(Context c) { return p(c).getBoolean(K_GUARD, false); }
  static long guardDeadline(Context c) { return p(c).getLong(K_DEADLINE, 0L); }
  static void setGuard(Context c, boolean pending, long deadline) {
    p(c).edit().putBoolean(K_GUARD, pending).putLong(K_DEADLINE, deadline).commit();
  }

  /** "Physical size: 1080x2400" or "Override size: 918x2040" -> "1080x2400". */
  static String parseSize(String out) {
    if (out == null) return null;
    String best = null;
    for (String line : out.split("\n")) {
      String t = line.trim();
      int i = t.indexOf(':');
      if (i < 0) continue;
      String val = t.substring(i + 1).trim();
      if (!val.matches("\\d+x\\d+")) continue;
      if (t.toLowerCase().startsWith("physical")) return val;
      best = val;
    }
    return best;
  }

  /** "Physical density: 420" -> "420". */
  static String parseDensity(String out) {
    if (out == null) return null;
    String best = null;
    for (String line : out.split("\n")) {
      String t = line.trim();
      int i = t.indexOf(':');
      if (i < 0) continue;
      String val = t.substring(i + 1).trim();
      if (!val.matches("\\d+")) continue;
      if (t.toLowerCase().startsWith("physical")) return val;
      best = val;
    }
    return best;
  }

  /** "1080x2400" at 85% -> "918x2040". Both sides rounded to an even number. */
  static String scaleSize(String size, int pct) {
    if (size == null) return null;
    String[] parts = size.split("x");
    if (parts.length != 2) return null;
    try {
      int w = Integer.parseInt(parts[0].trim()), h = Integer.parseInt(parts[1].trim());
      int nw = Math.max(320, Math.round(w * pct / 100f / 2f) * 2);
      int nh = Math.max(320, Math.round(h * pct / 100f / 2f) * 2);
      return nw + "x" + nh;
    } catch (Exception e) { return null; }
  }

  static String colorName(int mode) {
    for (int i = 0; i < COLORS.length; i++) if (COLORS[i] == mode) return COLOR_NAMES[i];
    return "Off";
  }

  // ---------------------------------------------------------------- colour (Settings.Secure)

  static int color(Context c) {
    try {
      int enabled = Settings.Secure.getInt(c.getContentResolver(), "accessibility_display_daltonizer_enabled", 0);
      if (enabled != 1) return -1;
      return Settings.Secure.getInt(c.getContentResolver(), "accessibility_display_daltonizer", 12);
    } catch (Throwable e) { return -1; }
  }

  static boolean invert(Context c) {
    try { return Settings.Secure.getInt(c.getContentResolver(), "accessibility_display_inversion_enabled", 0) == 1; }
    catch (Throwable e) { return false; }
  }

  static String setColor(Context c, int mode) {
    if (!Wireless.canWrite(c)) return "needs the adb permission (ACTIVATE once)";
    try {
      // Writing the same value again makes the system reconfigure the display for nothing, which
      // shows up as a flash. Only a real change is written.
      if (mode < 0) {
        if (color(c) < 0) return "off (already)";
        Settings.Secure.putInt(c.getContentResolver(), "accessibility_display_daltonizer_enabled", 0);
        return "off";
      }
      if (color(c) == mode) return colorName(mode) + " (already)";
      Settings.Secure.putInt(c.getContentResolver(), "accessibility_display_daltonizer", mode);
      Settings.Secure.putInt(c.getContentResolver(), "accessibility_display_daltonizer_enabled", 1);
      return colorName(mode);
    } catch (Throwable e) { return "failed: " + e.getMessage(); }
  }

  static String setInvert(Context c, boolean on) {
    if (!Wireless.canWrite(c)) return "needs the adb permission (ACTIVATE once)";
    try {
      if (invert(c) == on) return (on ? "on" : "off") + " (already)";
      Settings.Secure.putInt(c.getContentResolver(), "accessibility_display_inversion_enabled", on ? 1 : 0);
      return on ? "on" : "off";
    } catch (Throwable e) { return "failed: " + e.getMessage(); }
  }

  // ---------------------------------------------------------------- resolution (adb)

  /** Reads the current size and density, then lowers the resolution when pct < 100. */
  /** The fastest refresh rate this panel offers, in whole Hz. */
  static int maxHz(Context c) {
    try {
      android.view.WindowManager wm = (android.view.WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
      android.view.Display d = wm.getDefaultDisplay();
      android.view.Display.Mode[] modes = d.getSupportedModes();
      int best = 60;
      for (android.view.Display.Mode m : modes) {
        if (m.getRefreshRate() > best + 0.5f) best = Math.round(m.getRefreshRate());
      }
      return best;
    } catch (Throwable e) { return 60; }
  }

  /** The refresh rate the phone is using right now. */
  static int currentHz(Context c) {
    try {
      android.view.WindowManager wm = (android.view.WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
      return Math.round(wm.getDefaultDisplay().getRefreshRate());
    } catch (Throwable e) { return -1; }
  }

  static String applyResolution(AdbManager m, Context c, int pct) {
    try {
      String sizeOut = Shell.run(m, "wm size").trim();
      String densityOut = Shell.run(m, "wm density").trim();
      String size = parseSize(sizeOut);
      String density = parseDensity(densityOut);
      if (size == null) return "could not read the screen size";
      if (!modified(c)) {
        p(c).edit().putString(K_ORIG_SIZE, size).putString(K_ORIG_DENSITY, density == null ? "" : density).commit();
      }
      if (pct >= 100) {
        Shell.run(m, "wm size reset");
        Shell.run(m, "wm density reset");
        p(c).edit().putBoolean(K_MOD, false).commit();
        return "back to the phone's own resolution";
      }
      String scaled = scaleSize(size, pct);
      if (scaled == null) return "could not work out the new size";
      String out = Shell.run(m, "wm size " + scaled).trim();
      p(c).edit().putBoolean(K_MOD, true).commit();
      return scaled + (out.isEmpty() ? "" : " (" + out + ")");
    } catch (Throwable e) {
      return "failed: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
    }
  }

  /** The screen as the phone reports it right now, size and density in one line. */
  static String state(AdbManager m) {
    try {
      String s = Shell.run(m, "wm size").trim().replace("\n", " | ");
      String d = Shell.run(m, "wm density").trim().replace("\n", " | ");
      return s + "; " + d;
    } catch (Throwable e) { return "unreadable (" + e.getClass().getSimpleName() + ")"; }
  }

  /**
   * Applies the display settings saved for a game: a resolution percentage and a density. Both are read
   * back before and after, and neither is guessed: a value that was never saved is left alone, and when
   * nothing is saved at all the screen is not touched and the answer says so.
   */
  static String applyProfile(AdbManager m, Context c, int pct, int dpi) {
    try {
      String before = state(m);
      boolean wantSize = pct > 0 && pct < 100;
      boolean wantDensity = dpi > 0;
      if (!wantSize && !wantDensity) return "nothing saved for this game, so the screen was NOT changed. Read: " + before;
      String size = parseSize(Shell.run(m, "wm size").trim());
      String density = parseDensity(Shell.run(m, "wm density").trim());
      if (size == null) return "could not read the screen size, so nothing was changed. Read: " + before;
      if (!modified(c)) p(c).edit().putString(K_ORIG_SIZE, size).putString(K_ORIG_DENSITY, density == null ? "" : density).commit();
      StringBuilder sb = new StringBuilder("BEFORE: ").append(before).append('\n');
      if (wantSize) {
        String scaled = scaleSize(size, pct);
        if (scaled == null) {
          sb.append("size: could not work out ").append(pct).append("% of ").append(size).append(", left alone\n");
        } else {
          String out = Shell.run(m, "wm size " + scaled).trim();
          p(c).edit().putBoolean(K_MOD, true).commit();
          sb.append("size set to ").append(scaled).append(" (").append(pct).append("% of ").append(size).append(")")
            .append(out.isEmpty() ? "" : ": " + out).append('\n');
        }
      } else {
        sb.append("size: none saved for this game, left alone\n");
      }
      if (wantDensity) {
        String out = Shell.run(m, "wm density " + dpi).trim();
        p(c).edit().putBoolean(K_MOD, true).commit();
        sb.append("density set to ").append(dpi).append(" dpi").append(out.isEmpty() ? "" : ": " + out).append('\n');
      } else {
        sb.append("density: none saved for this game, left alone\n");
      }
      sb.append("AFTER: ").append(state(m));
      return sb.toString();
    } catch (Throwable e) {
      return "failed: " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage());
    }
  }

  /** The app in front, or null when it cannot be read. */
  static String frontApp(AdbManager m) {
    try { return GameBoost.resumedPackage(Shell.run(m, "dumpsys activity activities")); }
    catch (Throwable e) { Trace.swallow("DisplayTweaks.frontApp", e); return null; }
  }

  private static boolean harmless(Context c, String pkg) {
    if (pkg == null) return true;
    if (pkg.equals(c.getPackageName()) || pkg.equals("com.android.systemui")) return true;
    try {
      android.content.pm.ResolveInfo ri = c.getPackageManager().resolveActivity(
        new android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_HOME), 0);
      return ri != null && ri.activityInfo != null && pkg.equals(ri.activityInfo.packageName);
    } catch (Throwable e) { Trace.swallow("DisplayTweaks.harmless", e); return false; }
  }

  /** Puts the phone's own resolution and density back. Safe to call when nothing was changed. Never while another app is in front. */
  static String restoreResolution(AdbManager m, Context c) { return restoreResolution(m, c, false); }

  /**
   * Changing the screen size or density makes Android restart the app in front, and a game that does not
   * handle that closes. So this refuses while any app other than this one, the launcher or System UI is in
   * front, and says so. force is only for the 30-second safety revert of an unconfirmed change.
   */
  static String restoreResolution(AdbManager m, Context c, boolean force) {
    try {
      String front = frontApp(m);
      if (!force && !harmless(c, front)) {
        return "NOT put back: " + front + " is in front, and changing the screen size restarts the app in front, which can close a game. Nothing was changed. Leave the game first, then use Put the screen back.";
      }
      String sz = Shell.run(m, "wm size").trim();
      String dn = Shell.run(m, "wm density").trim();
      boolean sizeOver = sz.contains("Override size"), denOver = dn.contains("Override density");
      String a = "", b = "";
      if (sizeOver) a = Shell.run(m, "wm size reset").trim();
      if (denOver) b = Shell.run(m, "wm density reset").trim();
      String sz2 = Shell.run(m, "wm size").trim(), dn2 = Shell.run(m, "wm density").trim();
      boolean still = sz2.contains("Override size") || dn2.contains("Override density");
      if (!still) p(c).edit().putBoolean(K_MOD, false).commit();
      return (!sizeOver && !denOver ? "the screen already had its own resolution, so nothing was touched"
        : "reset" + (sizeOver ? " size" : "") + (denOver ? " density" : "") + (a.isEmpty() && b.isEmpty() ? "" : " (" + (a + " " + b).trim() + ")"))
        + "; read back: " + (still ? "STILL overridden (" + (sz2 + " " + dn2).replace('\n', ' ') + ")" : "no override left");
    } catch (Throwable e) { Trace.swallow("DisplayTweaks.restoreResolution", e); return "failed: " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage()); }
  }

  /** Everything back to normal: resolution, density, colour, inversion. */
  static String restoreAll(AdbManager m, Context c) {
    StringBuilder sb = new StringBuilder();
    sb.append("resolution: ").append(m == null ? "no adb session, use Restore display on the GAMING screen" : restoreResolution(m, c)).append('\n');
    sb.append("colour: ").append(setColor(c, -1)).append('\n');
    sb.append("inversion: ").append(setInvert(c, false));
    return sb.toString();
  }
}
