package com.tb.factoryreset;

import android.content.Context;
import android.provider.Settings;

/**
 * The one phone setting that decides whether an injected touch is allowed to land in another app.
 *
 * From Android 12 the system silently drops touches that were injected from outside the app they
 * land in, unless "block_untrusted_touches" is 0. A dropped touch looks exactly like a broken
 * injector, which is why the value is read, set, read back, and printed on PROBLEMS and INFO.
 *
 * The value is read from the phone twice: through this app's own settings access when it has it,
 * and through the shell user (adb or Shizuku) when it does not. Whatever is returned is what is
 * shown; nothing here assumes a value it did not read.
 */
final class TouchGate {

  static final String KEY = "block_untrusted_touches";

  private TouchGate() { }

  /** The value this app itself can read, or null when it has no secure-settings access. */
  static String direct(Context c) {
    try {
      String v = Settings.Global.getString(c.getContentResolver(), KEY);
      return v == null ? "null" : v.trim();
    } catch (Throwable e) {
      return null;
    }
  }

  /** The value the shell user reads, or null when no shell is available. */
  static String throughShell(Context c) {
    try {
      AdbManager m = Adb.get(c);
      if (!Shell.ready(m)) return null;
      String v = Shell.run(m, "settings get global " + KEY + " 2>&1").trim();
      if (v.isEmpty()) return null;
      return v;
    } catch (Throwable e) {
      return null;
    }
  }

  /** The best value that could be read: this app's own read first, the shell's when that fails. */
  static String value(Context c) {
    String v = direct(c);
    if (v != null && !v.isEmpty()) return v;
    v = throughShell(c);
    return v == null ? "" : v;
  }

  /** True only when the value was read and is 0. Unknown is not the same as off. */
  static boolean isOff(Context c) {
    return "0".equals(value(c));
  }

  /**
   * Sets it to 0 and reads it back. Returns one line that names the value before, the value after,
   * and the phone's own words when it refused. A refusal is never reported as success.
   */
  static String setOff(Context c) {
    String before = value(c);
    String wrote;
    try {
      AdbManager m = Adb.get(c);
      if (!Shell.ready(m)) {
        return KEY + ": " + (before.isEmpty() ? "could not be read" : before)
          + " - no adb and no Shizuku, so it cannot be changed from here.";
      }
      wrote = Shell.run(m, "settings put global " + KEY + " 0 2>&1").trim();
    } catch (Throwable e) {
      return KEY + ": could not be set - " + e.getClass().getSimpleName()
        + (e.getMessage() == null ? "" : ": " + e.getMessage());
    }
    String after = value(c);
    if ("0".equals(after)) {
      return KEY + ": was " + (before.isEmpty() ? "unknown" : before) + ", now 0 (read back).";
    }
    return KEY + ": was " + (before.isEmpty() ? "unknown" : before) + ", still "
      + (after.isEmpty() ? "unreadable" : after) + " after setting it to 0"
      + (wrote.isEmpty() ? "" : " - the phone said: " + wrote.replace('\n', ' '));
  }

  /** A PROBLEMS line, or null when the value was read and is 0. */
  static String problem(Context c) {
    String v = value(c);
    if ("0".equals(v)) return null;
    if (v.isEmpty()) {
      return "Injected touches: the " + KEY + " setting could not be read, so it is not known whether Android will drop every touch this app injects.";
    }
    return "Injected touches are blocked: " + KEY + " is " + v
      + ", so Android drops a touch that lands in another app even when the injection itself worked. ACTIVATE, then REPAIR THE BRIDGE, sets it to 0.";
  }

  /** One INFO line, always printed so a report never needs a question about it. */
  static String info(Context c) {
    String v = value(c);
    if (v.isEmpty()) return KEY + ": not readable (no adb and no Shizuku, and this app has no secure-settings access)";
    String meaning = "0".equals(v) ? "injected touches are allowed to land in another app"
      : "1".equals(v) ? "injected touches are dropped in another app" : "unusual value, read as set";
    return KEY + ": " + v + " (" + meaning + ")";
  }
}
