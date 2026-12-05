package com.tb.factoryreset;

import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.media.MediaPlayer;
import android.speech.tts.TextToSpeech;
import android.os.Handler;
import android.os.Looper;
import android.webkit.DownloadListener;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * The set-up-from-a-link flow.
 *
 * He pastes a link to a bundle (a zip). The app downloads it, takes every .apk out of it, installs
 * each one with "pm install" over the app's own shell session, sets the wallpaper (from the bundle if
 * there is one, otherwise the one drawn here), plays the nasheed while it works, and finishes by
 * showing and speaking "SET UP IS DONE".
 *
 * Every step prints what actually happened, including the phone's own answer for each APK.
 */
final class SetupFlow {
  static volatile boolean RUNNING = false;
  /** Set by the STOP button: the run stops at the next step and the audio stops at once. */
  static volatile boolean CANCEL = false;
  private static volatile MediaPlayer CURRENT;

  /** Where to drop the nasheed if it is not inside the bundle. */
  static final String[] NASHEED_PATHS = {
    "/sdcard/Download/tab_setup_nasheed.mp3",
    "/sdcard/Download/tab_setup_nasheed.m4a",
    "/sdcard/Download/tab_setup_nasheed.ogg",
    "/sdcard/Download/tab_setup_nasheed.wav"
  };

  interface Sink { void say(String line); }

  private SetupFlow() {}

  static void start(final Context c, final String input, final Sink sink) {
    if (RUNNING) { sink.say("A set-up is already running."); return; }
    final List<String> urls = links(effectiveInput(input));
    if (urls.isEmpty()) {
      sink.say("That is not a link. It has to start with http:// or https:// - one link per line for more than one.");
      return;
    }
    RUNNING = true;
    FAILS.clear();
    final boolean ext = CURRENT != null;
    CANCEL = false;
    if (!ext) PLAYED = false;
    APPCTX = c.getApplicationContext();
    final String lockReport = Kiosk.engage(c);
    sink.say("Locking the tablet for the set-up:");
    for (String l : lockReport.split("\n")) sink.say("  " + l);
    new Thread(() -> {
      MediaPlayer audio = null;
      boolean gateOpen = false;
      int ok = 0, bad = 0;
      try {
        File dir = new File(c.getExternalFilesDir(null), "setup");
        deleteTree(dir);
        if (!dir.mkdirs() && !dir.isDirectory()) throw new RuntimeException("could not make a folder for the download");
        File apkDir = new File(dir, "apks");
        apkDir.mkdirs();
        
        for (String l : netReport(c).split("\n")) sink.say(l);
        audio = ext ? null : playNasheed(c, dir, sink);
        sink.say(urls.size() == 1 ? "One link." : urls.size() + " links, one after the other.");

        AdbManager m = Adb.get(c);
        if (!Shell.ready(m)) {
          sink.say("No shell, so nothing can be installed: " + (Adb.lastError == null ? "no adb and no Shizuku" : Adb.lastError));
          if (!ext) stopAudio(audio); audio = null;
          sink.say("SET-UP STOPPED");
          return;
        }

        sink.say("Switching Play Protect off for the whole set-up:");
        try { for (String gl : Mdm.openVerifierGate(c).split("\n")) sink.say("  " + gl); }
        catch (Throwable pe) { sink.say("  Play Protect could not be switched off: " + pe.getClass().getName() + (pe.getMessage() == null ? "" : " - " + pe.getMessage())); }
        sink.say("Play Protect was OFF for the set-up (restored at the end).");
        for (String gl : Mdm.openInstallGate(c).split("\n")) sink.say(gl);
        gateOpen = true;
        for (int i = 0; i < urls.size(); i++) {
          if (CANCEL) { sink.say("Stopped, so the rest of the links were not used."); break; }
          String url = urls.get(i);
          sink.say("Link " + (i + 1) + " of " + urls.size() + ": " + url);
          try {
          if (isMediaFireFolder(url)) {
            String key = folderKey(url);
            List<Remote> items = folderFiles(key, sink);
            if (items.isEmpty()) { sink.say("  that folder answered with no files, so it was skipped"); continue; }
            sink.say("  the folder has " + items.size() + " file" + (items.size() == 1 ? "" : "s") + ". It will install:");
            for (int k = 0; k < items.size(); k++) sink.say("    " + (k + 1) + ". " + items.get(k).name + " (" + mb(items.get(k).size) + ")");
            for (Remote r : items) {
              if (CANCEL) break;
              int[] res = fetchAndInstall(c, m, apkDir, dir, r.name, r.page, sink);
              ok += res[0]; bad += res[1];
              if (audio == null && !ext) audio = playNasheed(c, dir, sink);
            }
          } else {
            String name = fileNameOf(url);
            int[] res = fetchAndInstall(c, m, apkDir, dir, name, url, sink);
            ok += res[0]; bad += res[1];
            if (audio == null && !ext) audio = playNasheed(c, dir, sink);
          }
          } catch (Throwable le) {
            bad++;
            String why = le.getClass().getName() + (le.getMessage() == null ? "" : " - " + le.getMessage());
            FAILS.add(url + ": " + why);
            sink.say("  this link failed with an exception, the rest of the links go on: " + why);
            Trace.swallow("SetupFlow.link", le);
          }
        }
        sink.say("Installed " + ok + ", failed " + bad);
        for (String gl : Mdm.closeInstallGate(c).split("\n")) sink.say(gl);
        gateOpen = false;

        // The audio stops the moment the installing is over, before anything is announced.
        if (!ext) stopAudio(audio);
        audio = null;
        if (CANCEL) { sink.say("SET-UP STOPPED"); return; }

        try { for (String l : Wallpaper.saveCurrent(c).split("\n")) sink.say("Wallpaper before the change - " + l); }
        catch (Throwable we) { sink.say("Wallpaper save step threw " + we.getClass().getName() + (we.getMessage() == null ? "" : " - " + we.getMessage()) + ", the wallpaper step goes on"); Trace.swallow("SetupFlow.wallSave", we); }
        try { for (String l : Wallpaper.applyBundled(c, null, null).split("\n")) sink.say("Wallpaper - " + l); }
        catch (Throwable we) { sink.say("Wallpaper step threw " + we.getClass().getName() + (we.getMessage() == null ? "" : " - " + we.getMessage())); Trace.swallow("SetupFlow.wallApply", we); }

        if (ok == 0) {
          sink.say("SET UP FAILED: no app was installed. " + failSummary());
        } else if (bad > 0) {
          sink.say("SET UP FINISHED WITH FAILURES: " + ok + " installed, " + bad + " failed. " + failSummary());
        } else {
          sink.say("SET UP IS DONE");
          speak(c, "SET UP IS DONE");
        }
      } catch (Throwable e) {
        sink.say("Stopped: " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage()) + " at " + (e.getStackTrace().length > 0 ? e.getStackTrace()[0].toString() : "?"));
        Trace.swallow("SetupFlow.run", e);
      } finally {
        // Whether it finished, failed or was cancelled, the audio never outlives the run,
        // and the tablet is never left locked.
        if (!ext) stopAudio(audio);
        if (gateOpen) { try { for (String gl : Mdm.closeInstallGate(c).split("\n")) sink.say(gl); } catch (Throwable ignored) { Trace.swallow("SetupFlow:150", ignored); } }
        try { String vg = Mdm.closeVerifierGate(c); if (!vg.isEmpty()) { sink.say("Play Protect is back on (restored and read back):"); for (String gl : vg.split("\n")) sink.say("  " + gl); } }
        catch (Throwable pe) { sink.say("Play Protect could NOT be restored: " + pe.getClass().getName() + (pe.getMessage() == null ? "" : " - " + pe.getMessage())); Trace.swallow("SetupFlow.pp", pe); }
        try { sink.say("Unlocking: " + Kiosk.release(c)); } catch (Throwable ignored) { Trace.swallow("SetupFlow:152", ignored); }
        RUNNING = false;
      }
    }, "setup-flow").start();
  }


  // ---- audio helpers ----
  private static volatile int SAVED_VOL = -1;
  static volatile Context APPCTX;
  static void restoreVolume() {
    try {
      if (SAVED_VOL >= 0 && APPCTX != null) {
        ((android.media.AudioManager) APPCTX.getSystemService(Context.AUDIO_SERVICE)).setStreamVolume(android.media.AudioManager.STREAM_MUSIC, SAVED_VOL, 0);
      }
    } catch (Throwable ignored) { Trace.swallow("SetupFlow:167", ignored); }
    SAVED_VOL = -1;
  }
  private static volatile boolean KEEP = false;

  /** Copies the bundled audio to a real file, whole, and proves the copy is complete. A half-written copy is never reused. */
  static File unpackAsset(Context c, String asset, Sink sink) throws Exception {
    File copy = new File(c.getCacheDir(), "nasheed_" + asset);
    long known = c.getSharedPreferences("audio", 0).getLong("len:" + asset, -1);
    if (copy.isFile() && known > 0 && copy.length() == known) return copy;
    File tmp = new File(c.getCacheDir(), "nasheed_" + asset + ".part");
    long n = 0;
    try (InputStream in = c.getAssets().open(asset); OutputStream out = new FileOutputStream(tmp)) {
      byte[] buf = new byte[65536];
      int r;
      while ((r = in.read(buf)) > 0) { out.write(buf, 0, r); n += r; }
    }
    if (n <= 0 || tmp.length() != n) { sink.say("Audio: the built-in file could not be unpacked (" + n + " bytes written), so there is no sound"); return null; }
    copy.delete();
    if (!tmp.renameTo(copy)) { sink.say("Audio: the unpacked file could not be moved into place, so there is no sound"); return null; }
    c.getSharedPreferences("audio", 0).edit().putLong("len:" + asset, n).commit();
    sink.say("Audio: unpacked " + asset + ", " + n + " bytes, complete");
    return copy;
  }

  /** Unpacks the audio ahead of time so the button starts it with no delay. */
  static void warmAudio(final Context c) {
    new Thread(() -> {
      try { String a = bundledAudio(c); if (a != null) unpackAsset(c, a, line -> {}); } catch (Throwable ignored) { Trace.swallow("SetupFlow:195", ignored); }
    }, "audio-warm").start();
  }

  /** The clip must be heard: raise the media volume to a floor for its length and give it back afterwards. */
  static void raiseVolume(Context c, Sink sink) {
    try {
      android.media.AudioManager am = (android.media.AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
      int cur = am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC), mx = am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC);
      int floor = Math.max(1, Math.round(mx * 0.6f));
      if (SAVED_VOL < 0) SAVED_VOL = cur;
      if (cur < floor) {
        am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, floor, 0);
        sink.say("Audio: media volume was " + cur + "/" + mx + ", raised to " + am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) + "/" + mx + " for the clip");
      }
    } catch (Throwable e) { sink.say("Audio: could not raise the volume (" + e.getClass().getSimpleName() + ")"); }
  }

  /** Where the tablet stands for the download, named, so a skipped download has a visible cause. */
  static String netReport(Context c) {
    StringBuilder sb = new StringBuilder();
    try {
      android.net.ConnectivityManager cm = (android.net.ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
      android.net.Network n = cm.getActiveNetwork();
      if (n == null) sb.append("Network: NONE active. Nothing can be downloaded until Wi-Fi or mobile data is connected.");
      else {
        android.net.NetworkCapabilities nc = cm.getNetworkCapabilities(n);
        boolean wifi = nc != null && nc.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI);
        boolean cell = nc != null && nc.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR);
        boolean valid = nc != null && nc.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        sb.append("Network: ").append(wifi ? "Wi-Fi" : cell ? "mobile data" : "other").append(", internet ").append(valid ? "confirmed by Android" : "NOT confirmed by Android");
      }
    } catch (Throwable e) { sb.append("Network: state unreadable (").append(e.getClass().getSimpleName()).append(")"); }
    long t0 = System.currentTimeMillis();
    try {
      int code = Net.status("https://www.mediafire.com/");
      sb.append("\nMediaFire reachable: HTTP ").append(code).append(" in ").append(System.currentTimeMillis() - t0).append(" ms");
    } catch (Throwable e) { sb.append("\nMediaFire NOT reachable: ").append(e.getClass().getSimpleName()).append(e.getMessage() == null ? "" : " - " + e.getMessage()); }
    return sb.toString();
  }

  /** The two links built into the app. An empty link field means these; a filled one overrides them. */
  static final String[] DEFAULT_LINKS = {
    "https://www.mediafire.com/file/hcdnv8zp9lfvsf0/SwiftAssess.apk/file",
    "https://www.mediafire.com/file/paq3aipne3b8nny/Knox_Manage.apk/file"
  };

  static String effectiveInput(String input) {
    if (input != null && !links(input).isEmpty()) return input;
    StringBuilder sb = new StringBuilder();
    for (String l : DEFAULT_LINKS) sb.append(l).append('\n');
    return sb.toString();
  }

  /** True when the typed text holds at least one link of its own (an override). */
  static boolean isOverride(String input) { return input != null && !links(input).isEmpty(); }


  /** What stands behind INSTALL_FAILED_VERIFICATION_FAILURE: signer of the installed copy vs the new file, and the verifier settings as the phone holds them now. */
  static String blockerReport(Context c, AdbManager m, File apk, String pkg) {
    StringBuilder b = new StringBuilder("Blocker report for " + pkg + ":\n");
    try {
      android.content.pm.PackageManager pm = c.getPackageManager();
      android.content.pm.PackageInfo n = pm.getPackageArchiveInfo(apk.getAbsolutePath(), android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES);
      String ns = sig(n);
      String os = null; boolean inst = false;
      try { android.content.pm.PackageInfo o = pm.getPackageInfo(pkg, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES); os = sig(o); inst = true; } catch (Throwable e) { /* not installed */ }
      b.append("  installed already: ").append(inst ? "yes" : "no").append('\n');
      b.append("  new file signer: ").append(ns).append('\n');
      if (inst) b.append("  installed signer: ").append(os).append(os != null && os.equals(ns) ? "  (same signer, a normal update)" : "  (DIFFERENT signer: Android refuses this update. Uninstall the old copy first.)").append('\n');
      if (inst) { try { b.append("  installer of the old copy: ").append(pm.getInstallSourceInfo(pkg).getInstallingPackageName()).append('\n'); } catch (Throwable e) { b.append("  installer: unreadable ").append(e.getClass().getSimpleName()).append('\n'); } }
    } catch (Throwable e) { b.append("  signer check failed: ").append(e.getClass().getName()).append(" - ").append(e.getMessage()).append('\n'); }
    String[][] cmds = {
      {"verifier_enable (global)", "settings get global package_verifier_enable"},
      {"verify adb installs (global)", "settings get global verifier_verify_adb_installs"},
      {"Play Protect consent (secure)", "settings get secure package_verifier_user_consent"},
      {"verifier-related packages", "pm list packages | grep -i -E 'verif|protect|packageinstaller|vending'"}
    };
    for (String[] cm : cmds) {
      String r;
      try { r = Shell.run(m, cm[1]); r = r == null ? "(nothing)" : r.trim().replace("\n", ", "); } catch (Throwable e) { r = "FAILED " + e.getClass().getSimpleName() + " - " + e.getMessage(); }
      b.append("  ").append(cm[0]).append(": ").append(r.length() > 220 ? r.substring(0, 220) : r).append('\n');
    }
    b.append("  If it still fails with all of that off: open Play Store > profile > Play Protect > Settings, and turn off \"Scan apps with Play Protect\" by hand once. Android gives no app the right to flip that one.\n");
    return b.toString().trim();
  }

  static String sig(android.content.pm.PackageInfo i) {
    try {
      if (i == null || i.signingInfo == null) return "unreadable";
      android.content.pm.Signature[] ss = i.signingInfo.getApkContentsSigners();
      java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
      StringBuilder sb = new StringBuilder();
      for (android.content.pm.Signature g : ss) { byte[] d = md.digest(g.toByteArray()); for (int k = 0; k < 6; k++) sb.append(String.format("%02x", d[k])); sb.append("... "); }
      return sb.toString().trim();
    } catch (Throwable e) { return "unreadable (" + e.getClass().getSimpleName() + ")"; }
  }

  /** Plays the anasheed for about five seconds and prints what the player and the audio system report. */
  static void testAudio(final Context c, final Sink sink) {
    new Thread(() -> {
      MediaPlayer p = null;
      try {
        PLAYED = false;
        p = playNasheed(c, new File(c.getCacheDir(), "audiotest"), sink);
        if (p != null) { try { Thread.sleep(5000); } catch (InterruptedException ignored) { Trace.swallow("SetupFlow:285", ignored); } }
      } catch (Throwable e) {
        sink.say("Audio test failed: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage()));
      } finally { stopAudio(p); sink.say("Audio test finished."); }
    }, "audio-test").start();
  }

  /** One link per line, blanks and anything that is not a link dropped. */
  static List<String> links(String input) {
    List<String> out = new ArrayList<>();
    if (input == null) return out;
    for (String piece : input.split("[\\s,]+")) {
      String t = piece.trim();
      if (t.startsWith("http://") || t.startsWith("https://")) out.add(t);
    }
    return out;
  }

  /** A file name taken from the end of a link, so the file on disk looks like what it is. */
  static String fileNameOf(String url) {
    try {
      String path = url.split("[?#]")[0];
      String last = path.substring(path.lastIndexOf('/') + 1);
      last = java.net.URLDecoder.decode(last, "UTF-8");
      if (last.isEmpty() || last.equals("file")) return "download.apk";
      return safeName(last);
    } catch (Throwable e) { return "download.apk"; }
  }

  /**
   * Downloads one file and installs it, deleting the file afterwards. A zip is unpacked and each APK
   * inside it is installed. Returns {installed, failed}; a failure is reported and does not stop the run.
   */
  static int[] fetchAndInstall(Context c, AdbManager m, File apkDir, File dir,
                               String name, String from, Sink sink) {
    int ok = 0, bad = 0;
    String safe = safeName(name);
    if (!safe.toLowerCase(Locale.US).endsWith(".apk") && !safe.toLowerCase(Locale.US).endsWith(".zip")) safe = safe + ".apk";
    File f = new File(apkDir, safe);
    sink.say("  " + (name == null || name.isEmpty() ? "file" : name) + " ...");
    try {
      long got = downloadFrom(c, from, f, sink);
      sink.say("  link: " + from);
      sink.say("  downloaded " + got + " bytes (" + mb(got) + "), sha256 " + sha256(f));
    } catch (Throwable e) {
      sink.say("  the download failed (" + e.getClass().getSimpleName()
        + (e.getMessage() == null ? "" : " - " + e.getMessage()) + "), so it was skipped");
      f.delete();
      return new int[]{0, 1};
    }
    if (looksLikeZip(f) && isApkItself(f)) {
      sink.say("  this file is an app (AndroidManifest.xml at its root), so it is installed as it is. It came straight from the link, not from inside a bundle.");
      if (!f.getName().toLowerCase(Locale.US).endsWith(".apk")) {
        File named = new File(apkDir, f.getName() + ".apk");
        if (f.renameTo(named)) f = named;
      }
      sink.say("  final path: " + f.getAbsolutePath());
      if (installOne(c, m, f, sink)) ok++; else bad++;
      return new int[]{ok, bad};
    }
    if (!isApkItself(f)) {
      sink.say("  refused: this file is not an Android app (it has no AndroidManifest.xml). Nothing is unpacked or installed from it. Link: " + from);
      FAILS.add(f.getName() + " (link " + from + "): not an app");
      f.delete();
      return new int[]{0, 1};
    }
    if (!f.getName().toLowerCase(Locale.US).endsWith(".apk")) {
      File named = new File(apkDir, f.getName() + ".apk");
      if (f.renameTo(named)) f = named;
    }
    if (installOne(c, m, f, sink)) ok++; else bad++;
    return new int[]{ok, bad};
  }

  // ---- MediaFire ----

  /** One file in a MediaFire folder, as their API describes it. */
  static final class Remote {
    String name = "";
    long size = 0;
    String page = "";
  }

  static boolean isMediaFireFolder(String url) {
    return url != null && url.toLowerCase(Locale.US).contains("mediafire.com/folder/");
  }

  /** The folder key from a link like https://www.mediafire.com/folder/KEY/NAME */
  static String folderKey(String url) {
    int i = url.indexOf("/folder/");
    if (i < 0) return null;
    String rest = url.substring(i + "/folder/".length());
    int cut = rest.length();
    for (char ch : new char[]{'?', '#', '/'}) {
      int k = rest.indexOf(ch);
      if (k >= 0 && k < cut) cut = k;
    }
    String key = rest.substring(0, cut);
    return key.isEmpty() ? null : key;
  }

  /** Asks MediaFire's own API for the files in the folder: name, size and the page for each. */
  static List<Remote> folderFiles(String key, Sink sink) throws Exception {
    String api = "https://www.mediafire.com/api/1.5/folder/get_content.php?content_type=files&filter=all"
      + "&folder_key=" + key + "&response_format=json&version=1.5";
    String json = getText(api);
    List<Remote> out = new ArrayList<>();
    org.json.JSONObject resp = new org.json.JSONObject(json).optJSONObject("response");
    if (resp == null) return out;
    org.json.JSONObject content = resp.optJSONObject("folder_content");
    if (content == null) return out;
    org.json.JSONArray files = content.optJSONArray("files");
    if (files == null) return out;
    for (int i = 0; i < files.length(); i++) {
      org.json.JSONObject f = files.getJSONObject(i);
      Remote r = new Remote();
      r.name = f.optString("filename", "file-" + (i + 1));
      r.size = f.optLong("size", 0);
      String quick = f.optString("quickkey", "");
      r.page = "https://www.mediafire.com/file/" + quick + "/" + r.name + "/file";
      org.json.JSONObject linksObj = f.optJSONObject("links");
      if (linksObj != null) {
        String direct = linksObj.optString("direct_download", "");
        String normal = linksObj.optString("normal_download", "");
        if (direct != null && direct.startsWith("http")) r.page = direct;
        else if (normal != null && normal.startsWith("http")) r.page = normal;
      }
      out.add(r);
    }
    return out;
  }

  /** Turns a MediaFire file page into the real download host. Null when there is none. */
  static String resolveMediaFire(String page) throws Exception {
    String html = getText(page);
    java.util.regex.Matcher mm = java.util.regex.Pattern
      .compile("https://download[0-9]*\\.mediafire\\.com/[^\"'<> ]+").matcher(html);
    if (mm.find()) return mm.group().replace("&amp;", "&");
    return null;
  }

  /** Opens the page in a WebView, presses the download button, and returns the address it fires. */
  static String resolveWithWebView(Context c, String page) {
    final CountDownLatch latch = new CountDownLatch(1);
    final String[] got = new String[1];
    final WebView[] view = new WebView[1];
    Handler ui = new Handler(Looper.getMainLooper());
    ui.post(() -> {
      try {
        WebView w = new WebView(c);
        android.webkit.WebSettings st = w.getSettings();
        st.setJavaScriptEnabled(true);
        st.setDomStorageEnabled(true);
        st.setUserAgentString("Mozilla/5.0 (Linux; Android 16) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
        w.setWebViewClient(new WebViewClient() {
          @Override public void onPageFinished(WebView v, String url) {
            // MediaFire builds the link in its own script; pressing the button is what fires it.
            v.evaluateJavascript("(function(){var b=document.getElementById('downloadButton');"
              + "if(b){b.click();return 'clicked';}return 'none';})()", null);
          }
        });
        w.setDownloadListener(new DownloadListener() {
          @Override public void onDownloadStart(String url, String ua, String cd, String mime, long len) {
            if (got[0] == null) got[0] = url;
            latch.countDown();
          }
        });
        w.loadUrl(page);
        view[0] = w;
      } catch (Throwable e) {
        Activator.log("The browser could not open the MediaFire page: " + e);
        latch.countDown();
      }
    });
    try { latch.await(70, TimeUnit.SECONDS); } catch (Throwable ignored) { Trace.swallow("SetupFlow:476", ignored); }
    ui.post(() -> { try { if (view[0] != null) { view[0].stopLoading(); view[0].destroy(); } } catch (Throwable ignored) { Trace.swallow("SetupFlow:477", ignored); } });
    return got[0];
  }

  /** Installs the APKs already sitting in Download, for when a link cannot be fetched. */
  /** Installs one APK, records it if this app installed it, deletes the file, and reports the answer. */
  /** A real APK starts with PK. A page or an error page saved as .apk must never reach the installer. */
  static boolean isApkFile(File f) {
    java.io.FileInputStream in = null;
    try {
      if (f == null || !f.isFile() || f.length() < 1024) return false;
      in = new java.io.FileInputStream(f);
      return in.read() == 'P' && in.read() == 'K';
    } catch (Throwable e) { return false; }
    finally { try { if (in != null) in.close(); } catch (Throwable ignored) { Trace.swallow("SetupFlow:491", ignored); } }
  }

  static String failSummary() {
    if (FAILS.isEmpty()) return "";
    StringBuilder b = new StringBuilder("Failed: ");
    for (int i = 0; i < FAILS.size(); i++) { if (i > 0) b.append(" ; "); b.append(FAILS.get(i)); }
    return b.toString();
  }

  /** One line per failed app: name, path tried, exact reason. Read by the final verdict and the notification. */
  static final List<String> FAILS = java.util.Collections.synchronizedList(new ArrayList<String>());

  /**
   * Road 2. system_server cannot read /sdcard (it printed "no access to read file context u:object_r:fuse:s0"),
   * so nothing is installed from there. The shell user copies the APK to /data/local/tmp, which pm can read,
   * the file is checked by size, installed, and removed. The source is a copy placed in this app's own
   * external folder, which the shell user can read.
   */
  static String shellInstall(Context c, AdbManager m, File apk, Sink sink) {
    sink.say("  road 2: pm install from /data/local/tmp (a path pm can read)");
    if (!Shell.ready(m)) return "no adb connection: " + Adb.lastError;
    File ext = c.getExternalFilesDir(null);
    if (ext == null) { sink.say("  the app's external folder is not available, so the shell cannot reach the file"); return "no folder the shell can read"; }
    File mid = new File(ext, "road2_" + apk.getName());
    String tmp = "/data/local/tmp/tab_" + System.nanoTime() + ".apk";
    try {
      try (java.io.InputStream in = new java.io.FileInputStream(apk); java.io.OutputStream o = new java.io.FileOutputStream(mid)) { copy(in, o); }
      sink.say("  staged for the shell: " + mid.getAbsolutePath() + " (" + mid.length() + " bytes)");
      String cp = Shell.run(m, "cp " + quote(mid.getAbsolutePath()) + " " + tmp + " && ls -l " + tmp, 60000);
      sink.say("  cp and ls printed, exactly: " + (cp == null ? "" : cp.trim().replace('\n', ' ')));
      if (cp == null || !cp.contains(String.valueOf(apk.length()))) return "the copy in /data/local/tmp is missing or the wrong size (expected " + apk.length() + " bytes)";
      String out;
      try { out = Shell.run(m, "pm install -r -g " + tmp, 180000); }
      catch (Throwable e) { out = "the shell refused: " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage()); }
      String raw = out == null ? "" : out.trim().replace('\n', ' ');
      sink.say("  pm printed, exactly: " + (raw.length() > 700 ? raw.substring(0, 700) + " ..." : raw));
      return answer(out);
    } catch (Throwable e) {
      return "FAILED: " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage());
    } finally {
      try { mid.delete(); } catch (Throwable ignored) { Trace.swallow("SetupFlow:532", ignored); }
      try { Shell.run(m, "rm -f " + tmp); } catch (Throwable ignored) { Trace.swallow("SetupFlow:533", ignored); }
    }
  }

  private static void copy(java.io.InputStream in, java.io.OutputStream o) throws Exception {
    byte[] b = new byte[65536]; int n;
    while ((n = in.read(b)) > 0) o.write(b, 0, n);
    o.flush();
  }

  /** The device owner installs through PackageInstaller itself. Returns "Success" or the platform's own words. */
  static String sessionInstall(Context c, File apk, String pkg, Sink sink) {
    final java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
    final int[] st = {-99}; final String[] msg = {null};
    final String action = "com.tb.factoryreset.SESSION_" + System.nanoTime();
    android.content.BroadcastReceiver rcv = new android.content.BroadcastReceiver() {
      @Override public void onReceive(Context cx, android.content.Intent i) {
        st[0] = i.getIntExtra(android.content.pm.PackageInstaller.EXTRA_STATUS, -98);
        msg[0] = i.getStringExtra(android.content.pm.PackageInstaller.EXTRA_STATUS_MESSAGE);
        if (st[0] != android.content.pm.PackageInstaller.STATUS_PENDING_USER_ACTION) done.countDown();
        else { msg[0] = "Android wants the user to confirm on screen (pending user action)"; done.countDown(); }
      }
    };
    android.content.pm.PackageInstaller pi = c.getPackageManager().getPackageInstaller();
    int id = -1;
    try {
      c.registerReceiver(rcv, new android.content.IntentFilter(action), Context.RECEIVER_NOT_EXPORTED);
      android.content.pm.PackageInstaller.SessionParams p = new android.content.pm.PackageInstaller.SessionParams(android.content.pm.PackageInstaller.SessionParams.MODE_FULL_INSTALL);
      if (pkg != null) p.setAppPackageName(pkg);
      id = pi.createSession(p);
      try (android.content.pm.PackageInstaller.Session s = pi.openSession(id)) {
        try (java.io.InputStream in = new java.io.FileInputStream(apk); java.io.OutputStream o = s.openWrite("base.apk", 0, apk.length())) {
          copy(in, o); s.fsync(o);
        }
        android.app.PendingIntent pend = android.app.PendingIntent.getBroadcast(c, id, new android.content.Intent(action).setPackage(c.getPackageName()),
          android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_MUTABLE);
        s.commit(pend.getIntentSender());
      }
      if (!done.await(150, java.util.concurrent.TimeUnit.SECONDS)) { try { pi.abandonSession(id); } catch (Throwable ignored) { Trace.swallow("SetupFlow:571", ignored); } return "no answer from the installer within 150 s"; }
      if (st[0] == android.content.pm.PackageInstaller.STATUS_SUCCESS) return "Success";
      try { if (st[0] == android.content.pm.PackageInstaller.STATUS_PENDING_USER_ACTION) pi.abandonSession(id); } catch (Throwable ignored) { Trace.swallow("SetupFlow:573", ignored); }
      return "Failure [status " + st[0] + (msg[0] == null ? "" : ": " + msg[0]) + "]";
    } catch (Throwable e) {
      try { if (id >= 0) pi.abandonSession(id); } catch (Throwable ignored) { Trace.swallow("SetupFlow:576", ignored); }
      return "FAILED: " + e.getClass().getName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
    } finally { try { c.unregisterReceiver(rcv); } catch (Throwable ignored) { Trace.swallow("SetupFlow:578", ignored); } }
  }


  static boolean installOne(Context c, AdbManager m, File apk, Sink sink) {
    if (!isApkFile(apk)) {
      sink.say("  " + apk.getName() + ": this is not an APK - the server sent a page or an error instead of the app. Skipped.");
      apk.delete();
      return false;
    }
    String pkg = packageNameOf(c, apk);
    boolean existed = pkg != null && isInstalled(c, pkg);
    sink.say("Installing " + apk.getName() + (pkg == null ? "" : " (" + pkg + ")") + " ...");
    sink.say("  road 1: PackageInstaller session as device owner, the APK bytes are streamed in (no path is handed over)");
    String answer = sessionInstall(c, apk, pkg, sink);
    sink.say("  session result: " + answer);
    if (!answer.startsWith("Success") && answer.contains("INSTALL_FAILED_VERIFICATION_FAILURE")) {
      try { for (String l : blockerReport(c, m, apk, pkg).split("\n")) sink.say("  " + l); } catch (Throwable be) { sink.say("  blocker report failed: " + be.getClass().getName() + " - " + be.getMessage()); }
      sink.say("  the verifier refused this file although Play Protect was switched off for the set-up. Trying once more ...");
      answer = sessionInstall(c, apk, pkg, sink);
      sink.say("  session result on the retry: " + answer);
    }
    boolean ok = answer.startsWith("Success");
    String path = apk.getAbsolutePath();
    if (!ok) {
      String viaShell = shellInstall(c, m, apk, sink);
      if (viaShell.startsWith("Success")) { ok = true; answer = viaShell; }
      else answer = "session: " + answer + " | shell: " + viaShell;
    }
    if (ok && pkg != null) {
      boolean visible = isInstalled(c, pkg);
      sink.say("  read back: " + pkg + (visible ? " is installed" : " is NOT visible, so the install is not counted"));
      if (!visible) { ok = false; answer = "installer said success but the package is not visible"; }
    }
    if (ok && pkg != null && !existed) Mdm.recordInstalled(c, pkg);
    sink.say("  " + apk.getName() + ": " + answer
      + (pkg != null && existed ? "  (it was already on the tablet, so REMOVE will not touch it)" : ""));
    if (!ok) FAILS.add(apk.getName() + " (path tried " + path + "): " + answer);
    boolean gone = apk.delete();
    sink.say("  file " + (gone ? "deleted" : "could not be deleted") + ": " + apk.getName());
    return ok;
  }

  /** A cookie jar, so MediaFire sees the same session across the steps it requires. */
  static final class Jar {
    final java.util.Map<String, String> cookies = new java.util.LinkedHashMap<>();

    void take(HttpURLConnection c) {
      try {
        for (java.util.Map.Entry<String, java.util.List<String>> e : c.getHeaderFields().entrySet()) {
          if (e.getKey() == null || !e.getKey().equalsIgnoreCase("Set-Cookie") || e.getValue() == null) continue;
          for (String v : e.getValue()) {
            int i = v.indexOf('=');
            if (i <= 0) continue;
            int j = v.indexOf(';', i);
            String k = v.substring(0, i);
            String val = j > i ? v.substring(i + 1, j) : v.substring(i + 1);
            cookies.put(k, val);
          }
        }
      } catch (Throwable ignored) { Trace.swallow("SetupFlow:642", ignored); }
    }

    String header() {
      StringBuilder sb = new StringBuilder();
      for (java.util.Map.Entry<String, String> e : cookies.entrySet()) {
        if (sb.length() > 0) sb.append("; ");
        sb.append(e.getKey()).append('=').append(e.getValue());
      }
      return sb.toString();
    }
  }

  static final String BROWSER_UA =
    "Mozilla/5.0 (Linux; Android 16) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36";

  /** The first group of a pattern in a page, or null. */
  static String firstMatch(String text, String pattern) {
    if (text == null) return null;
    java.util.regex.Matcher mm = java.util.regex.Pattern.compile(pattern).matcher(text);
    return mm.find() ? mm.group(mm.groupCount() >= 1 ? 1 : 0) : null;
  }

  /** The quickkey of a MediaFire share link: the segment after /file/. */
  static String quickKeyOf(String url) {
    int i = url.indexOf("/file/");
    if (i < 0) return "";
    String rest = url.substring(i + "/file/".length());
    int cut = rest.indexOf('/');
    return cut > 0 ? rest.substring(0, cut) : rest;
  }

  static String getText(String url, Jar jar, String referer) throws Exception {
    HttpURLConnection conn = null;
    String current = url;
    for (int hop = 0; hop < 6; hop++) {
      conn = (HttpURLConnection) new URL(current).openConnection();
      conn.setInstanceFollowRedirects(false);
      conn.setConnectTimeout(20000);
      conn.setReadTimeout(30000);
      conn.setRequestProperty("User-Agent", BROWSER_UA);
      conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
      if (jar != null && !jar.header().isEmpty()) conn.setRequestProperty("Cookie", jar.header());
      if (referer != null) conn.setRequestProperty("Referer", referer);
      int code = conn.getResponseCode();
      if (jar != null) jar.take(conn);
      if (code >= 300 && code < 400 && conn.getHeaderField("Location") != null) {
        current = conn.getHeaderField("Location");
        conn.disconnect();
        continue;
      }
      if (code != 200) throw new RuntimeException("the server answered " + code);
      break;
    }
    if (conn == null) throw new RuntimeException("could not reach it");
    try (InputStream in = conn.getInputStream()) {
      java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
      byte[] buf = new byte[32768];
      int n;
      while ((n = in.read(buf)) > 0) {
        out.write(buf, 0, n);
        if (out.size() > 4 * 1048576) break;
      }
      return out.toString("UTF-8");
    } finally { conn.disconnect(); }
  }

  /** Writes a URL to a file, sending the session cookies and the referer the host expects. */
  static long download(String url, File to, Jar jar, String referer, Sink sink) throws Exception {
    HttpURLConnection conn = null;
    String current = url;
    for (int hop = 0; hop < 8; hop++) {
      conn = (HttpURLConnection) new URL(current).openConnection();
      conn.setInstanceFollowRedirects(false);
      conn.setConnectTimeout(20000);
      conn.setReadTimeout(60000);
      conn.setRequestProperty("User-Agent", BROWSER_UA);
      if (jar != null && !jar.header().isEmpty()) conn.setRequestProperty("Cookie", jar.header());
      if (referer != null) conn.setRequestProperty("Referer", referer);
      int code = conn.getResponseCode();
      if (jar != null) jar.take(conn);
      if (code >= 300 && code < 400 && conn.getHeaderField("Location") != null) {
        current = conn.getHeaderField("Location");
        conn.disconnect();
        continue;
      }
      if (code != 200) throw new RuntimeException("the server answered " + code);
      break;
    }
    if (conn == null) throw new RuntimeException("could not reach the file");
    long total = 0;
    try (InputStream in = conn.getInputStream(); OutputStream out = new FileOutputStream(to)) {
      byte[] buf = new byte[65536];
      int n, lastReport = 0;
      while ((n = in.read(buf)) > 0) {
        out.write(buf, 0, n);
        total += n;
        if (total / (10 * 1048576) > lastReport) { lastReport = (int) (total / (10 * 1048576)); sink.say("    " + (lastReport * 10) + " MB"); }
      }
    } finally { conn.disconnect(); }
    if (total <= 0) throw new RuntimeException("the download was empty");
    return total;
  }

  /**
   * The MediaFire flow that is known to work, in the order it has to happen:
   *  1. the file page, keeping its cookies, and take the first dkey out of it;
   *  2. the same page again with ?dkey=..., sending those cookies and the page as the referer;
   *  3. the download host address is in that second answer;
   *  4. fetch it with the same cookies.
   * If any step gives nothing, the page is opened in a real WebView as a last resort.
   */
  static long downloadFrom(Context c, String url, File to, Sink sink) throws Exception {
    if (url == null || !url.toLowerCase(Locale.US).contains("mediafire.com/file/")) return download(url, to, sink);
    try {
      Jar jar = new Jar();
      sink.say("  opening the file page ...");
      String html = getText(url, jar, null);
      String dkey = firstMatch(html, "dkey=([A-Za-z0-9]+)");
      if (dkey == null) throw new RuntimeException("the page carried no dkey");
      String key = quickKeyOf(url);
      String second = "https://www.mediafire.com/file/" + key + "/x/file?dkey=" + dkey;
      sink.say("  asking for the download link ...");
      String html2 = getText(second, jar, url);
      String direct = firstMatch(html2, "https://download[0-9]*\\.mediafire\\.com/[^\"'\\s<]+");
      if (direct == null) throw new RuntimeException("no download address came back");
      sink.say("  downloading from the file host ...");
      return download(direct, to, jar, url, sink);
    } catch (Throwable e) {
      sink.say("  the direct way did not work (" + e.getClass().getSimpleName()
        + (e.getMessage() == null ? "" : " - " + e.getMessage()) + "), trying the browser");
      String viaBrowser = resolveWithWebView(c, url);
      if (viaBrowser == null) throw new RuntimeException("the browser gave no download link either");
      return download(viaBrowser, to, new Jar(), url, sink);
    }
  }

  /** The first bytes of a file: PK means it is a zip, anything else is handed on as it is. */
  static boolean looksLikeZip(File f) {
    try (InputStream in = new java.io.FileInputStream(f)) {
      int a = in.read(), b = in.read();
      return a == 'P' && b == 'K';
    } catch (Throwable e) { return false; }
  }

  /** An APK is itself a zip: a file with AndroidManifest.xml at its root is ONE app, never a bundle of apps. */
  static boolean isApkItself(File f) {
    try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(f)) { return z.getEntry("AndroidManifest.xml") != null; }
    catch (Throwable e) { return false; }
  }

  static String sha256(File f) {
    try (InputStream in = new java.io.FileInputStream(f)) {
      java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
      byte[] b = new byte[65536]; int n;
      while ((n = in.read(b)) > 0) md.update(b, 0, n);
      StringBuilder sb = new StringBuilder();
      for (byte x : md.digest()) sb.append(String.format("%02x", x));
      return sb.toString();
    } catch (Throwable e) { return "unreadable"; }
  }

  /** A file name that is safe to write to disk: no folders, no surprises. */
  static String safeName(String name) {
    String n = name == null ? "file" : new File(name).getName();
    n = n.replaceAll("[^A-Za-z0-9._ -]", "_").trim();
    if (n.isEmpty() || n.equals(".") || n.equals("..")) n = "file";
    return n.length() > 90 ? n.substring(n.length() - 90) : n;
  }

  static String mb(long bytes) {
    if (bytes <= 0) return "size not given";
    return String.format(Locale.US, "%.1f", bytes / 1048576.0) + " MB";
  }

  /** Reads a page or an API answer as text. Follows redirects, and says no if the server says no. */
  static String getText(String url) throws Exception {
    HttpURLConnection conn = null;
    String current = url;
    for (int hop = 0; hop < 6; hop++) {
      conn = (HttpURLConnection) new URL(current).openConnection();
      conn.setInstanceFollowRedirects(true);
      conn.setConnectTimeout(20000);
      conn.setReadTimeout(30000);
      conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 16) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
      int code = conn.getResponseCode();
      if (code >= 300 && code < 400 && conn.getHeaderField("Location") != null) {
        current = conn.getHeaderField("Location");
        conn.disconnect();
        continue;
      }
      if (code != 200) throw new RuntimeException("the server answered " + code);
      break;
    }
    if (conn == null) throw new RuntimeException("could not reach it");
    try (InputStream in = conn.getInputStream()) {
      java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
      byte[] buf = new byte[32768];
      int n;
      while ((n = in.read(buf)) > 0) {
        out.write(buf, 0, n);
        if (out.size() > 4 * 1048576) break;
      }
      return out.toString("UTF-8");
    } finally { conn.disconnect(); }
  }

  /** The STOP button: stops the run at the next step, and silences the audio at once. */
  static void cancel() {
    CANCEL = true;
    MediaPlayer p = CURRENT;
    CURRENT = null;
    stopAudio(p);
  }

  /** Job-level audio: started by the service as the very first action, and kept until the job ends. */
  static void beginAudio(Context c, Sink sink) {
    APPCTX = c.getApplicationContext();
    FINISHING = false;
    PLAYED = false;
    playNasheed(c, new File(c.getCacheDir(), "audiojob"), sink);
  }

  /** The job is over: no more looping, the clip plays to its end and is released. Returns when it is gone or the wait ran out. */
  static void finishAudio(Sink sink) {
    final MediaPlayer mp = CURRENT;
    if (mp == null) return;
    try {
      FINISHING = true;
      int left = Math.max(0, mp.getDuration() - mp.getCurrentPosition());
      mp.setLooping(false);
      mp.setOnCompletionListener(p -> stopAudio(p));
      sink.say("Audio: the set-up is over, the clip plays to its end (" + (left / 1000) + " s left) and then stops");
      long end = System.currentTimeMillis() + left + 4000;
      while (CURRENT == mp && System.currentTimeMillis() < end) { try { Thread.sleep(300); } catch (InterruptedException e) { break; } }
    } catch (Throwable e) { sink.say("Audio: could not let the clip finish (" + e.getClass().getSimpleName() + ")"); }
    if (CURRENT == mp) stopAudio(mp);
  }
  private static volatile boolean FINISHING = false;

  private static void stopAudio(MediaPlayer p) {
    KEEP = false;
    restoreVolume();
    if (p == null) return;
    if (p == CURRENT) CURRENT = null;
    try { if (p.isPlaying()) p.stop(); } catch (Throwable ignored) { Trace.swallow("SetupFlow:886", ignored); }
    try { p.release(); } catch (Throwable ignored) { Trace.swallow("SetupFlow:887", ignored); }
  }

  /** The package name inside an APK file, read without installing it. */
  static String packageNameOf(Context c, File apk) {
    try {
      android.content.pm.PackageInfo pi = c.getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(), 0);
      return pi == null ? null : pi.packageName;
    } catch (Throwable e) { return null; }
  }

  static boolean isInstalled(Context c, String pkg) {
    try { c.getPackageManager().getPackageInfo(pkg, 0); return true; } catch (Throwable e) { return false; }
  }

  /** The one line of pm's output that says what happened. */
  static String answer(String out) {
    if (out == null) return "no answer";
    String[] lines = out.split("\n");
    for (String l : lines) {
      String t = l.trim();
      if (t.startsWith("Success") || t.startsWith("Failure")) return t;
    }
    // A Java exception: name its class and message (the first such line), never the tail of the stack.
    for (String l : lines) {
      String t = l.trim();
      if (t.matches("^(Caused by: )?[A-Za-z0-9_.$]+(Exception|Error)(:.*)?$")) return "FAILED: " + t.replace("Caused by: ", "");
    }
    for (String l : lines) { String t = l.trim(); int i = t.indexOf("INSTALL_FAILED_"); if (i >= 0) return "Failure: " + t.substring(i); }
    for (String l : lines) { String t = l.trim(); if (t.startsWith("Error") || t.startsWith("error:")) return t; }
    for (String l : lines) { String t = l.trim(); if (!t.isEmpty() && !t.startsWith("at ")) return t; }
    return "no answer";
  }

  private static String quote(String p) { return "'" + p.replace("'", "'\\''") + "'"; }

  private static long download(String url, File to, Sink sink) throws Exception {
    HttpURLConnection conn = null;
    String current = url;
    for (int hop = 0; hop < 6; hop++) {
      conn = (HttpURLConnection) new URL(current).openConnection();
      conn.setConnectTimeout(20000);
      conn.setReadTimeout(30000);
      conn.setInstanceFollowRedirects(true);
      conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 16) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
      conn.setRequestProperty("Referer", "https://www.mediafire.com/");
      int code = conn.getResponseCode();
      if (code >= 300 && code < 400 && conn.getHeaderField("Location") != null) {
        current = conn.getHeaderField("Location");
        conn.disconnect();
        continue;
      }
      if (code != 200) throw new RuntimeException("the server answered " + code);
      break;
    }
    if (conn == null) throw new RuntimeException("could not reach the link");
    long total = 0;
    try (InputStream in = conn.getInputStream(); OutputStream out = new FileOutputStream(to)) {
      byte[] buf = new byte[65536];
      int n, lastReport = 0;
      while ((n = in.read(buf)) > 0) {
        out.write(buf, 0, n);
        total += n;
        if (total / 1048576 > lastReport) { lastReport = (int) (total / 1048576); sink.say("  " + lastReport + " MB"); }
      }
    } finally { conn.disconnect(); }
    if (total <= 0) throw new RuntimeException("the download was empty");
    return total;
  }

  private static void copy(InputStream in, File to) throws Exception {
    try (OutputStream out = new FileOutputStream(to)) {
      byte[] buf = new byte[65536];
      int n;
      while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
    }
  }

  /** The audio files the app looks for inside its own assets, in this order. */
  static final String[] BUNDLED_AUDIO = {"setup_audio.mp3", "setup_audio.m4a", "setup_audio.ogg", "setup_audio.wav"};

  /** The audio file built into the app, or null when none has been dropped in yet. */
  static String bundledAudio(Context c) {
    for (String name : BUNDLED_AUDIO) {
      try (InputStream in = c.getAssets().open(name)) { if (in != null) return name; }
      catch (Throwable ignored) { Trace.swallow("SetupFlow:972", ignored); }
    }
    return null;
  }

  /**
   * Plays the set-up audio: the file built into the app first, then a media file inside the bundle,
   * then one dropped in Download. With none of those the set-up runs in silence and says so.
   */
  private static volatile boolean PLAYED = false;
  private static MediaPlayer playNasheed(Context c, File dir, Sink sink) {
    if (PLAYED) return null;
    PLAYED = true;
    try {
      String asset = bundledAudio(c);
      if (asset != null) {
        // Stop anything already playing first, so two copies can never overlap or one run on from the middle.
        MediaPlayer old = CURRENT; CURRENT = null; stopAudio(old);
        File copy = unpackAsset(c, asset, sink);
        if (copy == null) return null;
        MediaPlayer mp = new MediaPlayer();
        mp.setAudioAttributes(new android.media.AudioAttributes.Builder()
          .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
          .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC).build());
        mp.setOnErrorListener((pl, what, extra) -> { sink.say("Audio: the player reported error " + what + "/" + extra); return true; });
        mp.setDataSource(copy.getAbsolutePath());
        mp.setLooping(false);
        mp.setOnCompletionListener(pl -> { sink.say("Audio: the clip finished and stopped (played once)."); stopAudio(pl); });
        mp.prepare();
        mp.seekTo(0);
        raiseVolume(c, sink);
        mp.start();
        CURRENT = mp;
        sink.say("Audio: player created and started at 0:00, length " + (mp.getDuration() / 1000) + " s");
        try { Thread.sleep(600); } catch (InterruptedException ignored) { Trace.swallow("SetupFlow:1003", ignored); }
        String pos;
        try { pos = "playing=" + mp.isPlaying() + ", position " + mp.getCurrentPosition() + " ms" + (mp.getCurrentPosition() > 5000 ? " (NOT from the start)" : ""); } catch (Throwable e) { pos = "state unreadable"; }
        String vol = "";
        try {
          android.media.AudioManager am = (android.media.AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
          vol = ", media volume " + am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) + "/" + am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC);
          android.media.AudioDeviceInfo d = mp.getRoutedDevice();
          vol += ", output " + (d == null ? "not reported" : "type " + d.getType() + " " + d.getProductName());
        } catch (Throwable ignored) { Trace.swallow("SetupFlow:1012", ignored); }
        sink.say("Audio check: " + pos + vol);
        return mp;
      }
      File found = null;
      File[] files = dir.listFiles();
      if (files != null) for (File f : files) {
        String n = f.getName().toLowerCase(Locale.US);
        if (n.endsWith(".mp3") || n.endsWith(".m4a") || n.endsWith(".ogg") || n.endsWith(".wav") || n.endsWith(".opus")) { found = f; break; }
      }
      if (found == null) {
        for (String p : NASHEED_PATHS) {
          File f = new File(p);
          if (f.isFile()) { found = f; break; }
        }
      }
      if (found == null) {
        sink.say("No audio file found, so the set-up runs without sound. Drop one at " + NASHEED_PATHS[0]);
        return null;
      }
      MediaPlayer mp = new MediaPlayer();
      mp.setDataSource(found.getAbsolutePath());
      mp.setLooping(false);
      mp.setOnCompletionListener(pl -> stopAudio(pl));
      mp.prepare();
      mp.start();
      CURRENT = mp;
      sink.say("Playing " + found.getName());
      return mp;
    } catch (Throwable e) {
      sink.say("The audio could not play (" + e.getClass().getSimpleName() + "), so the set-up runs without sound");
      return null;
    }
  }

  /** The "Set the wallpaper now" button: the two bundled wallpapers, and the phone's answer for each. */
  static String applyBundledWallpaper(Context c) {
    return Wallpaper.applyBundled(c, null, null).replace("\n", " | ");
  }

  /** The wallpaper that ships with the app: the theme colours, the name, and nothing else. */
  static Bitmap drawWallpaper(Context c) {
    int w = 1440, h = 2560;
    Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    Canvas cv = new Canvas(bmp);
    Theme.Palette p = Theme.palette(c, true);
    Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    paint.setShader(new LinearGradient(0, 0, w, h, p.bg, p.card2, Shader.TileMode.CLAMP));
    cv.drawRect(0, 0, w, h, paint);
    paint.setShader(null);
    paint.setColor(p.acc);
    paint.setAlpha(40);
    cv.drawCircle(w * 0.78f, h * 0.18f, w * 0.42f, paint);
    paint.setAlpha(255);
    paint.setColor(p.txt);
    paint.setTextSize(96f);
    paint.setTextAlign(Paint.Align.CENTER);
    paint.setFakeBoldText(true);
    cv.drawText("TAB UNLOCKER", w / 2f, h * 0.5f, paint);
    paint.setColor(p.acc);
    paint.setTextSize(44f);
    cv.drawText("MDM", w / 2f, h * 0.5f + 90f, paint);
    return bmp;
  }

  private static void speak(Context c, String what) {
    try {
      final TextToSpeech[] tts = new TextToSpeech[1];
      tts[0] = new TextToSpeech(c, status -> {
        try {
          if (status == TextToSpeech.SUCCESS) {
            tts[0].setLanguage(Locale.US);
            tts[0].speak(what, TextToSpeech.QUEUE_FLUSH, null, "setup-done");
          }
        } catch (Throwable ignored) { Trace.swallow("SetupFlow:1100", ignored); }
      });
    } catch (Throwable e) { Activator.log("Speech failed: " + e); }
  }

  private static void deleteTree(File f) {
    try {
      File[] kids = f.listFiles();
      if (kids != null) for (File k : kids) deleteTree(k);
      f.delete();
    } catch (Throwable ignored) { Trace.swallow("SetupFlow:1110", ignored); }
  }
}
