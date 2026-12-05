package com.tb.factoryreset;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

/**
 * Look of the app: light/dark, one of twenty palettes, and text size. All saved on the phone.
 *
 * Each palette sets the background, the two card surfaces, the text tones and two accent colours
 * together, so a theme change is a whole look and not a different shade of one colour. The first six
 * ids are the ones earlier versions saved, so an old choice still opens the same way.
 */
final class Theme {
  private static final String PREFS = "ui";
  private static final String K_MODE = "mode", K_THEME = "theme", K_ACCENT = "accent", K_TEXT = "text";

  static final String[] MODES = {"system", "light", "dark"};
  static final String[] MODE_NAMES = {"Follow system", "Light", "Dark"};

  static final String[] THEMES = {
    "blue", "teal", "violet", "amber", "rose", "mono",
    "lime", "ember", "cyan", "magenta", "ice", "blood",
    "emerald", "indigo", "sand", "steel", "mint", "coral", "gold", "synth"
  };
  static final String[] THEME_NAMES = {
    "Blue", "Teal", "Violet", "Amber", "Rose", "Graphite",
    "Lime", "Ember", "Cyan", "Magenta", "Ice", "Blood",
    "Emerald", "Indigo", "Sand", "Steel", "Mint", "Coral", "Gold", "Synth"
  };

  // The names the rest of the app already calls these.
  static final String[] ACCENTS = THEMES;
  static final String[] ACCENT_NAMES = THEME_NAMES;

  /** bg, card, card2, accent, on-accent, second accent, the accent used in light mode. */
  private static final int[][] DARK = {
    {0xFF0F1115, 0xFF1A1D24, 0xFF232732, 0xFF8AB4FF, 0xFF0B2A5B, 0xFF6FD6C4, 0xFF2F6BDB}, // blue
    {0xFF0B1412, 0xFF15201D, 0xFF1E2C28, 0xFF6FD6C4, 0xFF04352E, 0xFF8AB4FF, 0xFF0E7C6B}, // teal
    {0xFF0F0C16, 0xFF1A1626, 0xFF241F33, 0xFFC0AEFF, 0xFF231449, 0xFFFF9FB1, 0xFF5B3FD0}, // violet
    {0xFF0F0D08, 0xFF1C1810, 0xFF26211A, 0xFFFFC46B, 0xFF3A2400, 0xFF6FD6C4, 0xFF9A5B00}, // amber
    {0xFF100A0E, 0xFF1E151B, 0xFF291E25, 0xFFFF9FB1, 0xFF3E0B16, 0xFFC0AEFF, 0xFFB62F4B}, // rose
    {0xFF0C0D0F, 0xFF17181C, 0xFF212228, 0xFFE6E8EC, 0xFF14171C, 0xFF9AA3B2, 0xFF1C1F24}, // graphite
    {0xFF080A08, 0xFF141814, 0xFF1E241E, 0xFFC6FF3D, 0xFF16200A, 0xFF7CFFB2, 0xFF4E7A00}, // lime
    {0xFF100A07, 0xFF1C130E, 0xFF271B15, 0xFFFF6B3D, 0xFF200A03, 0xFFFFC24B, 0xFFC4471E}, // ember
    {0xFF060E10, 0xFF111C1F, 0xFF1A282C, 0xFF4ADEDE, 0xFF03292B, 0xFF8AB4FF, 0xFF0B7C82}, // cyan
    {0xFF100710, 0xFF1D121D, 0xFF281A28, 0xFFFF7AD9, 0xFF33062B, 0xFFC0AEFF, 0xFFB31E8F}, // magenta
    {0xFF080D14, 0xFF121A24, 0xFF1B2531, 0xFF9FD8FF, 0xFF06243A, 0xFF4ADEDE, 0xFF1E6FA8}, // ice
    {0xFF0E0608, 0xFF1B1013, 0xFF25161A, 0xFFFF6B7A, 0xFF3A0810, 0xFFFFC24B, 0xFFB31026}, // blood
    {0xFF06110B, 0xFF111D16, 0xFF1A2820, 0xFF6BE39B, 0xFF04331A, 0xFFC6FF3D, 0xFF107A42}, // emerald
    {0xFF090B16, 0xFF131726, 0xFF1C2133, 0xFFA3B4FF, 0xFF0B1442, 0xFF6FD6C4, 0xFF3341C4}, // indigo
    {0xFF0F0C08, 0xFF1C1812, 0xFF27221A, 0xFFE6C08A, 0xFF2A1F0E, 0xFFC6FF3D, 0xFF8A6532}, // sand
    {0xFF0B0D10, 0xFF15181D, 0xFF1E2229, 0xFFB8C6D8, 0xFF101820, 0xFF8AB4FF, 0xFF4A5A6E}, // steel
    {0xFF06110E, 0xFF111D19, 0xFF1A2823, 0xFF8CF0C6, 0xFF03352A, 0xFF9FD8FF, 0xFF0F7C5C}, // mint
    {0xFF100908, 0xFF1D1413, 0xFF281C1B, 0xFFFFA08A, 0xFF3A1108, 0xFFFFC46B, 0xFFB24429}, // coral
    {0xFF0F0E06, 0xFF1C1A10, 0xFF27241A, 0xFFF5D36B, 0xFF33280A, 0xFFE6C08A, 0xFF8A6A00}, // gold
    {0xFF0B0714, 0xFF171026, 0xFF211733, 0xFFFF5AD9, 0xFF32052A, 0xFF4ADEDE, 0xFFA3169B}  // synth
  };

  static SharedPreferences p(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

  static String mode(Context c) { return p(c).getString(K_MODE, "system"); }
  static void setMode(Context c, String m) { p(c).edit().putString(K_MODE, m).commit(); }

  /** The chosen palette id. Falls back to whatever an older version saved, then to blue. */
  static String theme(Context c) {
    String t = p(c).getString(K_THEME, null);
    if (t == null) t = p(c).getString(K_ACCENT, "blue");
    return valid(t);
  }
  static void setTheme(Context c, String id) {
    p(c).edit().putString(K_THEME, valid(id)).putString(K_ACCENT, valid(id)).commit();
  }
  static String accent(Context c) { return theme(c); }
  static int indexOf(String id) {
    for (int i = 0; i < THEMES.length; i++) if (THEMES[i].equals(id)) return i;
    return 0;
  }
  static String valid(String id) { return THEMES[indexOf(id == null ? "" : id)]; }
  static String name(String id) { return THEME_NAMES[indexOf(id)]; }

  static float textScale(Context c) { return p(c).getFloat(K_TEXT, 1f); }
  static void setTextScale(Context c, float f) { p(c).edit().putFloat(K_TEXT, f).commit(); }

  /** System setting, unless the user picked light or dark. */
  static boolean night(Context c) {
    String m = mode(c);
    if ("light".equals(m)) return false;
    if ("dark".equals(m)) return true;
    return (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
      == Configuration.UI_MODE_NIGHT_YES;
  }

  static final class Palette {
    int bg, card, card2, txt, sub, acc, acc2, onacc, warn, line;
  }

  static Palette palette(Context c, boolean night) { return paletteFor(theme(c), night); }

  /** Palette for one theme id, without touching the saved choice (used to draw the swatches). */
  static Palette paletteFor(String id, boolean night) {
    int[] d = DARK[indexOf(id)];
    Palette p = new Palette();
    if (night) {
      p.bg = d[0]; p.card = d[1]; p.card2 = d[2];
      p.acc = d[3]; p.onacc = d[4]; p.acc2 = d[5];
      p.txt = 0xFFECEFF4; p.sub = 0xFF9AA3B2; p.warn = 0xFFFFB454; p.line = 0x22FFFFFF;
    } else {
      p.bg = 0xFFF6F7FA; p.card = 0xFFFFFFFF; p.card2 = 0xFFEDF0F6;
      p.txt = 0xFF14171C; p.sub = 0xFF5A6472; p.warn = 0xFFB86E00; p.line = 0x14000000;
      p.acc = d[6]; p.onacc = 0xFFFFFFFF; p.acc2 = d[5];
    }
    return p;
  }
}
