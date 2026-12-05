package com.tb.factoryreset;

import android.content.Context;
import android.content.SharedPreferences;

/** The religion answer from the first launch question. Stored once, changeable from Settings. */
public final class Faith {
  static final String PREFS = "faith";
  static final String KEY = "answer";
  public static final String MUSLIM = "muslim";
  /** The answers the screen offers, in order. "skip" is the last one. */
  public static final String[] KEYS = {"muslim", "christian", "jewish", "buddhist", "other", "skip"};
  public static final String[] LABELS = {"Muslim", "Christian", "Jewish", "Buddhist", "Other", "Prefer not to say"};

  private Faith() {}

  static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

  /** Empty until he answers. */
  public static String answer(Context c) {
    try { return prefs(c).getString(KEY, ""); } catch (Throwable e) { return ""; }
  }

  public static boolean asked(Context c) { return !answer(c).isEmpty(); }

  public static void set(Context c, String key) {
    try { prefs(c).edit().putString(KEY, key).apply(); } catch (Throwable ignored) { Trace.swallow("Faith:27", ignored); }
  }

  /** Only this answer schedules anything. */
  public static boolean isMuslim(Context c) { return MUSLIM.equals(answer(c)); }

  public static String label(String key) {
    for (int i = 0; i < KEYS.length; i++) if (KEYS[i].equals(key)) return LABELS[i];
    return key;
  }

  /** One line for the screen: what the current answer turns on. */
  public static String describe(Context c) {
    String a = answer(c);
    if (a.isEmpty()) return "Not answered yet. Nothing is scheduled.";
    if (MUSLIM.equals(a)) return "Muslim: prayer-time reminders and the spoken salawat every three hours are on.";
    return label(a) + ": nothing is scheduled.";
  }
}
