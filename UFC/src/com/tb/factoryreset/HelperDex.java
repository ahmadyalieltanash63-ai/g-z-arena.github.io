package com.tb.factoryreset;

/**
 * The dex the helper runs from, taken out of our own apk and left where the shell user can read it.
 *
 * Running app_process against a plain dex in /data/local/tmp is the form that is known to work on this
 * device class, and it removes two questions at once: whether an installed apk may be used as a
 * classpath, and whether a compressed classes.dex inside that apk can be read at all. The extraction
 * is done by the shell user, which is the only account that can write there, and every step's answer
 * is kept so the report says what happened rather than what was intended.
 */
final class HelperDex {

  static final String DEX = "/data/local/tmp/tbfr.dex";

  private HelperDex() {}

  /** Writes the dex and reads it back. One line: what was done, and what the file is. */
  static String prepare(AdbManager m, String apkPath) {
    if (!Shell.ready(m)) return "no adb session, so nothing was written: " + Adb.lastError;
    String cmd = "cd /data/local/tmp 2>&1"
      + " && (unzip -o " + apkPath + " classes.dex >/dev/null 2>&1"
      + " || busybox unzip -o " + apkPath + " classes.dex >/dev/null 2>&1"
      + " || toybox unzip -o " + apkPath + " classes.dex >/dev/null 2>&1)"
      + " ; mv -f classes.dex tbfr.dex 2>&1"
      + " ; ls -l " + DEX + " 2>&1"
      + " ; [ \"$(head -c 4 " + DEX + " 2>/dev/null)\" = dex ] && echo dex-ok || echo dex-bad";
    String out;
    try { out = Shell.run(m, cmd, 20000).trim().replace('\n', ' '); }
    catch (Throwable e) { return "the dex could not be written: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage()); }
    boolean ok = out.contains("dex-ok");
    return (ok ? "written from the apk: " : "not written: ") + out;
  }
}
