package com.tb.factoryreset;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;

import java.io.File;

/**
 * Self-update from one URL he sets. Version file (optional) = the URL without ".apk" plus ".json":
 * {"versionName":"1.49","versionCode":50,"sha256":"...","size":13170052}.
 * Never installs a file whose sha256 or size disagrees with the version file. Without a version file
 * the APK itself is downloaded to read its version, and it must carry this app's package name, a higher
 * versionCode and the SAME signing certificate as the installed copy (its sha256 is logged, but there is
 * nothing to compare it with, and that is said plainly).
 */
final class Updater {
  private Updater() {}

  static SharedPreferences p(Context c) { return c.getSharedPreferences("updater", 0); }
  static String url(Context c) { return p(c).getString("url", ""); }
  static void setUrl(Context c, String u) { p(c).edit().putString("url", u == null ? "" : u.trim()).commit(); }
  static volatile boolean BUSY = false;
  /** The last thing the updater said, so the Home screen can show it instead of doing it invisibly. */
  static volatile String lastLine = "";

  static long installedCode(Context c) {
    try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).getLongVersionCode(); } catch (Throwable e) { return -1; }
  }
  static String installedName(Context c) {
    try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; } catch (Throwable e) { return "?"; }
  }

  static String versionFileUrl(String u) {
    String base = u;
    int q = base.indexOf('?'); String tail = "";
    if (q >= 0) { tail = base.substring(q); base = base.substring(0, q); }
    if (base.toLowerCase(java.util.Locale.US).endsWith(".apk")) base = base.substring(0, base.length() - 4);
    return base + ".json" + tail;
  }

  /** Called when the app opens: reads back the result of an update that was in flight when the process was replaced. */
  static void afterLaunch(Context c, SetupFlow.Sink sink) {
    try {
      SharedPreferences sp = p(c);
      long want = sp.getLong("expect_code", -1);
      if (want < 0) return;
      long now = installedCode(c);
      sp.edit().remove("expect_code").commit();
      if (now == want) sink.say("Update read back: installed " + installedName(c) + " (versionCode " + now + ") is the version that was downloaded. The update TOOK.");
      else sink.say("Update read back: the installer was asked for versionCode " + want + " but the installed one is " + now + ". The update did NOT take.");
    } catch (Throwable e) { sink.say("Update read-back failed: " + e.getClass().getName() + " - " + e.getMessage()); }
  }

  static void run(final Context c, final boolean install, final boolean manual, final SetupFlow.Sink sink0) {
    if (BUSY) { sink0.say("Update: a check is already running."); return; }
    BUSY = true;
    final SetupFlow.Sink sink = line -> { lastLine = line; try { Activator.log("Update: " + line); } catch (Throwable ignored) { Trace.swallow("Updater.log", ignored); } sink0.say(line); };
    new Thread(() -> {
      File dir = new File(c.getCacheDir(), "update");
      try {
        String url = url(c);
        long have = installedCode(c);
        sink.say("URL: " + (url.isEmpty() ? "(not set)" : url));
        sink.say("Installed: " + installedName(c) + " (versionCode " + have + ")");
        if (url.isEmpty()) { sink.say("No update URL is set. Type it in the field and press Check for updates."); return; }
        if (!url.toLowerCase(java.util.Locale.US).startsWith("http://") && !url.toLowerCase(java.util.Locale.US).startsWith("https://")) { sink.say("That is not a link. It has to start with http:// or https://"); return; }
        deleteTree(dir); dir.mkdirs();
        long vCode = -1, vSize = -1; String vName = null, vSha = null;
        String vurl = versionFileUrl(url);
        try {
          File vf = new File(dir, "version.json");
          SetupFlow.download(vurl, vf, null, null, line -> {});
          String txt = new String(java.nio.file.Files.readAllBytes(vf.toPath()), "UTF-8").trim();
          org.json.JSONObject j = new org.json.JSONObject(txt);
          vCode = j.getLong("versionCode"); vName = j.optString("versionName", "?");
          vSha = j.optString("sha256", "").trim().toLowerCase(java.util.Locale.US); vSize = j.optLong("size", -1);
          sink.say("Version file " + vurl + ": " + vName + " (versionCode " + vCode + "), size " + (vSize < 0 ? "not given" : vSize) + ", sha256 " + (vSha.isEmpty() ? "not given" : vSha));
        } catch (Throwable e) {
          sink.say("No usable version file at " + vurl + " (" + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage()) + "). The APK itself will be read for its version.");
        }
        if (vCode >= 0 && vCode <= have) { sink.say("UP TO DATE. Server versionCode " + vCode + ", installed " + have + "."); return; }
        if (vCode < 0 && !manual && !install) return;
        if (vCode > have && !install) { sink.say("UPDATE AVAILABLE: " + vName + " (versionCode " + vCode + "), installed " + have + "."); return; }
        long failed = p(c).getLong("failed_code", -1);
        if (vCode > 0 && vCode == failed && !manual) { sink.say("Update " + vCode + " already failed once; not retrying on launch. Press Check for updates to try again."); return; }

        File apk = new File(dir, "update.apk");
        long got;
        try { got = SetupFlow.downloadFrom(c, url, apk, line -> sink.say(line.trim())); }
        catch (Throwable e) { sink.say("DOWNLOAD FAILED: " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage())); return; }
        String sha = SetupFlow.sha256(apk);
        sink.say("Downloaded " + got + " bytes, sha256 " + sha);
        if (!SetupFlow.isApkItself(apk)) { sink.say("REFUSED: the file is not an APK (the server sent a page or an error)."); return; }
        if (vSize >= 0 && vSize != got) { sink.say("REFUSED: size " + got + " does not match the version file (" + vSize + "). Not installed."); return; }
        if (vSha != null && !vSha.isEmpty()) {
          if (!vSha.equals(sha)) { sink.say("REFUSED: sha256 does not match the version file.\n  file:    " + sha + "\n  expected: " + vSha + "\nNot installed."); return; }
          sink.say("sha256 matches the version file.");
        } else sink.say("No sha256 in the version file, so there is nothing to compare it with. The checks left are the package name, a higher versionCode and the same signing certificate.");
        PackageManager pm = c.getPackageManager();
        PackageInfo ni = pm.getPackageArchiveInfo(apk.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);
        if (ni == null) { sink.say("REFUSED: Android could not read the downloaded file as an app."); return; }
        long nCode = ni.getLongVersionCode();
        sink.say("File holds " + ni.packageName + " " + ni.versionName + " (versionCode " + nCode + ")");
        if (!c.getPackageName().equals(ni.packageName)) { sink.say("REFUSED: the file is " + ni.packageName + ", not this app."); return; }
        if (vCode >= 0 && nCode != vCode) { sink.say("REFUSED: the file's versionCode " + nCode + " differs from the version file's " + vCode + "."); return; }
        if (nCode <= have) { sink.say("UP TO DATE. The file's versionCode " + nCode + " is not newer than the installed " + have + "."); return; }
        String ns = SetupFlow.sig(ni), os = SetupFlow.sig(pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES));
        if (ns.startsWith("unreadable") || !ns.equals(os)) { sink.say("REFUSED: signing certificate differs or is unreadable (new " + ns + ", installed " + os + ")."); return; }
        sink.say("Signer matches the installed app.");
        if (!install) { sink.say("UPDATE AVAILABLE: " + ni.versionName + " (versionCode " + nCode + ")."); return; }
        p(c).edit().putLong("expect_code", nCode).commit();
        sink.say("Installing through the PackageInstaller session (the bytes are streamed in). The app may restart when it finishes.");
        String ans = SetupFlow.sessionInstall(c, apk, c.getPackageName(), sink);
        sink.say("Installer answer: " + ans);
        long after = installedCode(c);
        if (ans.startsWith("Success") || after == nCode) {
          p(c).edit().remove("expect_code").remove("failed_code").commit();
          sink.say(after == nCode ? "READ BACK: installed is now " + installedName(c) + " (versionCode " + after + "). The update TOOK." : "The installer said Success but the installed versionCode is still " + after + ". The update did NOT take.");
        } else {
          p(c).edit().remove("expect_code").putLong("failed_code", nCode).commit();
          sink.say("UPDATE FAILED. Installed is still versionCode " + after + ".");
        }
      } catch (Throwable e) {
        sink.say("UPDATE STOPPED: " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage()));
        Trace.swallow("Updater.run", e);
      } finally {
        BUSY = false;
        try { deleteTree(dir); } catch (Throwable ignored) { Trace.swallow("Updater.clean", ignored); }
      }
    }, "updater").start();
  }

  private static void deleteTree(File f) {
    File[] k = f.listFiles();
    if (k != null) for (File x : k) deleteTree(x);
    f.delete();
  }
}
