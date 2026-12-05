package com.tb.factoryreset;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Why this exists: the owner reported that settings were not kept between launches. Every setting is
 * already written to SharedPreferences, so the app now proves on the phone whether the data really
 * survives instead of guessing: a launch counter is kept in two places (a preference file and a
 * plain file in filesDir), and the Settings screen shows both numbers, the files' timestamps, the
 * stored values, and a write-and-read test.
 */
final class Persistence {
  private static final String PREFS = "persistence";
  private static final String WITNESS = "launch.witness";

  static SharedPreferences p(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

  /** Counts this launch in both stores and says what they disagree about. Called once from onCreate. */
  static String noteLaunch(Context c) {
    int prefsCount = p(c).getInt("launches", 0) + 1;
    boolean prefsOk;
    try {
      prefsOk = p(c).edit().putInt("launches", prefsCount)
        .putLong("last_launch", System.currentTimeMillis()).commit();
    } catch (Throwable e) { prefsOk = false; }
    int fileCount = 0;
    String fileNote = "";
    try {
      File f = new File(c.getFilesDir(), WITNESS);
      if (f.exists()) {
        String s = read(f).replaceAll("[^0-9]", "");
        if (!s.isEmpty()) { try { fileCount = Integer.parseInt(s); } catch (Throwable ignored) { Trace.swallow("Persistence:37", ignored); } }
      }
      fileCount++;
      java.io.FileOutputStream o = new java.io.FileOutputStream(f);
      try { o.write(String.valueOf(fileCount).getBytes(java.nio.charset.StandardCharsets.UTF_8)); } finally { o.close(); }
    } catch (Throwable e) { fileNote = "the plain file could not be written: " + e.getClass().getSimpleName(); }
    StringBuilder b = new StringBuilder();
    b.append("Saved data at launch: the settings file says launch ").append(prefsCount)
     .append(", the app's own plain file says launch ").append(fileCount).append('.');
    if (prefsCount == 1 && fileCount > 1)
      b.append(" The settings file was empty while the plain file was not, so something cleared the saved settings.");
    else if (prefsCount > 1 && fileCount <= 1)
      b.append(" The plain file was missing while the settings file was not.");
    else if (prefsCount == 1 && fileCount == 1)
      b.append(" First launch with this data.");
    if (!prefsOk) b.append(" Writing the settings file FAILED.");
    if (!fileNote.isEmpty()) b.append(' ').append(fileNote);
    return b.toString();
  }

  /** Where the settings live and what they hold right now, in plain words. */
  static String report(Context c) {
    StringBuilder b = new StringBuilder();
    try { b.append("Data folder: ").append(c.getDataDir().getAbsolutePath()).append('\n'); } catch (Throwable ignored) { Trace.swallow("Persistence:60", ignored); }
    try { b.append("App user id: ").append(android.os.Process.myUid()).append('\n'); } catch (Throwable ignored) { Trace.swallow("Persistence:61", ignored); }
    b.append("Launches in the settings file: ").append(p(c).getInt("launches", 0)).append('\n');
    try {
      File f = new File(c.getFilesDir(), WITNESS);
      b.append("Launches in the plain file: ").append(f.exists() ? read(f) : "file missing").append('\n');
    } catch (Throwable e) { b.append("Plain file: ").append(e.getClass().getSimpleName()).append('\n'); }
    String dir;
    try { dir = c.getApplicationInfo().dataDir + "/shared_prefs/"; } catch (Throwable e) { dir = null; }
    if (dir != null) {
      for (String n : new String[]{"gameboost", "ui", "display", "activation", "catalog", "persistence"}) {
        File f = new File(dir + n + ".xml");
        b.append(n).append(".xml: ");
        if (!f.exists()) b.append("not created yet");
        else b.append(f.length()).append(" bytes, ")
               .append(new SimpleDateFormat("d MMM HH:mm:ss", Locale.US).format(new Date(f.lastModified())));
        b.append('\n');
      }
    }
    b.append('\n');
    b.append("Game chosen: ").append(GameBoost.game(c).isEmpty() ? "(none)" : GameBoost.game(c)).append('\n');
    b.append("Gaming options: Wi-Fi ").append(GameBoost.opt(c, "wifi"))
     .append(", Do Not Disturb ").append(GameBoost.opt(c, "dnd"))
     .append(", animations ").append(GameBoost.opt(c, "anim"))
     .append(", performance ").append(GameBoost.opt(c, "perf"))
     .append(", lower resolution ").append(GameBoost.opt(c, "downscale"))
     .append(", stop apps ").append(GameBoost.opt(c, "stop")).append('\n');
    b.append("Resolution setting: ").append(GameBoost.dres(c)).append("%\n");
    b.append("Animation speed on the phone: ").append(GameBoost.animLabel(c)).append('\n');
    b.append("Theme: mode ").append(Theme.mode(c)).append(", accent ").append(Theme.accent(c))
     .append(", text size ").append(Theme.textScale(c)).append('\n');
    b.append("Pairing saved: ").append(Activator.isPaired(c)).append('\n');
    return b.toString();
  }

  private static String read(File f) {
    try {
      return new String(java.nio.file.Files.readAllBytes(f.toPath()), java.nio.charset.StandardCharsets.UTF_8).trim();
    } catch (Throwable e) { return "?"; }
  }

  /**
   * A flag written just before Device Owner is released. Some phones restart the app when its device
   * owner is cleared, so this is how the next launch knows the release was not a crash.
   */
  static void markRelease(Context c, boolean attempted) {
    try {
      File f = new File(c.getFilesDir(), "release.flag");
      if (!attempted) { f.delete(); return; }
      java.io.FileOutputStream o = new java.io.FileOutputStream(f);
      try { o.write("attempted".getBytes(java.nio.charset.StandardCharsets.UTF_8)); } finally { o.close(); }
    } catch (Throwable ignored) { Trace.swallow("Persistence:111", ignored); }
  }

  static boolean releaseAttempted(Context c) {
    try { return new File(c.getFilesDir(), "release.flag").exists(); } catch (Throwable e) { return false; }
  }

  /** Writes a value, reads it back and says whether it stuck. */
  static String probe(Context c) {
    long stamp = System.currentTimeMillis();
    boolean wrote;
    try { wrote = p(c).edit().putLong("probe", stamp).commit(); } catch (Throwable e) { wrote = false; }
    long back = p(c).getLong("probe", -1L);
    if (!wrote) return "The phone refused the write to the settings file. Settings cannot be saved.";
    if (back != stamp) return "The write went through but the value did not come back. Settings cannot be saved.";
    return "Saving works: wrote a value and read it back at "
      + new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(stamp)) + ".";
  }
}
