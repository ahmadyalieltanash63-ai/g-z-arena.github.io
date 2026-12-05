package com.tb.factoryreset;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Environment;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * One press: find the installed GG Mouse on this phone, take every APK it is made of (base plus
 * splits), zip them into one file named after the package, and upload that zip to tmpfiles.org,
 * which needs no account and no key. Nothing here reports a step it did not read back: every path
 * is checked on disk, the zip is re-read for its size and sha256, and the link only appears when
 * the server's own answer contained one.
 */
final class GgPull {

  /** The upload host. No account, no key, and the only place this class sends anything. */
  static final String UPLOAD = "https://tmpfiles.org/api/v1/upload";

  /** The direct link from the last successful upload, empty when there was none. */
  static String lastLink = "";
  /** The page link tmpfiles answers with, kept so both can be shown. */
  static String lastPage = "";
  /** The zip left on this phone, empty when nothing was written. */
  static String lastZip = "";

  private GgPull() { }

  /** Every installed package whose name looks like GG Mouse, as {package, app name}. */
  static List<String[]> candidates(Context c) {
    List<String[]> out = new ArrayList<>();
    PackageManager pm = c.getPackageManager();
    if (pm == null) return out;
    List<ApplicationInfo> apps;
    try { apps = pm.getInstalledApplications(0); } catch (Throwable e) { return out; }
    for (ApplicationInfo a : apps) {
      if (a == null || a.packageName == null) continue;
      String p = a.packageName.toLowerCase(Locale.US);
      if (!(p.contains("zjx") || p.contains("ggmouse") || p.contains("gg_mouse")
        || p.contains("ztezscreenshot") || p.contains("ggmousepro"))) continue;
      String label = "";
      try { label = String.valueOf(a.loadLabel(pm)); } catch (Throwable ignored) { Trace.swallow("GgPull:62", ignored); }
      out.add(new String[]{a.packageName, label});
    }
    return out;
  }

  /**
   * What is on the phone, when the search found nothing: how many packages were looked at, and the
   * ones whose name is close enough to be worth a look. So an empty result says whether the app is
   * simply not installed here or whether the name is different from the one we expected.
   */
  static String survey(Context c) {
    PackageManager pm = c.getPackageManager();
    if (pm == null) return "The package list could not be read at all.";
    List<ApplicationInfo> apps;
    try { apps = pm.getInstalledApplications(0); } catch (Throwable e) {
      return "The package list could not be read: " + e.getClass().getSimpleName();
    }
    StringBuilder sb = new StringBuilder("It looked at " + apps.size() + " installed packages.");
    StringBuilder near = new StringBuilder();
    for (ApplicationInfo a : apps) {
      if (a == null || a.packageName == null) continue;
      String p = a.packageName.toLowerCase(Locale.US);
      String label = "";
      try { label = String.valueOf(a.loadLabel(pm)); } catch (Throwable ignored) { Trace.swallow("GgPull.survey", ignored); }
      String hay = p + " " + label.toLowerCase(Locale.US);
      if (!(hay.contains("mouse") || hay.contains("gg") || hay.contains("touch") || hay.contains("clicker")
        || hay.contains("zte") || hay.contains("auto") || hay.contains("key"))) continue;
      if (near.length() > 0) near.append(", ");
      near.append(a.packageName);
      if (near.length() > 260) { near.append(", ..."); break; }
    }
    sb.append(near.length() == 0 ? " Nothing on it looks like a mouse or touch tool."
      : " Close names it did see: " + near + ".");
    return sb.toString();
  }

  /** Every APK file this package is made of: base, splits, and the public source when it differs. */
  static String[] pathsFor(Context c, String pkg) {
    LinkedHashSet<String> set = new LinkedHashSet<>();
    PackageManager pm = c.getPackageManager();
    try {
      PackageInfo pi = pm.getPackageInfo(pkg, 0);
      ApplicationInfo ai = pi.applicationInfo;
      if (ai != null) {
        if (ai.sourceDir != null) set.add(ai.sourceDir);
        if (ai.publicSourceDir != null) set.add(ai.publicSourceDir);
        if (ai.splitSourceDirs != null) for (String s : ai.splitSourceDirs) if (s != null) set.add(s);
        if (ai.splitPublicSourceDirs != null) for (String s : ai.splitPublicSourceDirs) if (s != null) set.add(s);
      }
    } catch (Throwable e) {
      Trace.swallow("GgPull:83", e);
    }
    List<String> keep = new ArrayList<>();
    for (String p : set) if (new File(p).isFile()) keep.add(p);
    return keep.toArray(new String[0]);
  }

  /**
   * The whole job, blocking. {@code say} gets one line per step as it happens so the screen can
   * show progress; the returned text is the final report, and it always says where the zip is.
   */
  static String pull(Context c, String pkg, Consumer<String> say) {
    lastLink = "";
    lastPage = "";
    lastZip = "";
    StringBuilder sb = new StringBuilder();
    sb.append("GG Mouse package: ").append(pkg).append('\n');
    say.accept("Package: " + pkg);

    String[] paths = pathsFor(c, pkg);
    if (paths.length == 0) {
      return sb + "This package returned no APK file this app can read, so nothing was zipped and nothing was uploaded.";
    }
    sb.append("APK files in it: ").append(paths.length).append('\n');

    File base = c.getExternalFilesDir(null);
    if (base == null) base = c.getFilesDir();
    File stage = new File(base, "ggpull/" + pkg);
    try {
      stage.mkdirs();
      File[] old = stage.listFiles();
      if (old != null) for (File f : old) { if (!f.delete()) Trace.swallow("GgPull:117", new java.io.IOException("could not delete " + f)); }
      long total = 0;
      for (String p : paths) {
        File src = new File(p);
        File dst = new File(stage, src.getName());
        copyFile(src, dst);
        total += dst.length();
        sb.append("  ").append(p).append("  ").append(dst.length()).append(" bytes\n");
        say.accept("Read " + src.getName() + " (" + dst.length() + " bytes)");
      }
      say.accept("Copied " + total + " bytes in " + paths.length + " file(s)");
    } catch (Throwable e) {
      return sb + "Could not copy the APK files: " + e.getClass().getSimpleName()
        + (e.getMessage() == null ? "" : ": " + e.getMessage()) + ". Nothing was uploaded.";
    }

    File zip = new File(base, pkg + ".zip");
    try {
      makeZip(stage, zip);
      say.accept("Zipped: " + zip.getAbsolutePath());
    } catch (Throwable e) {
      return sb + "Could not write the zip: " + e.getClass().getSimpleName()
        + (e.getMessage() == null ? "" : ": " + e.getMessage()) + ". Nothing was uploaded.";
    }

    // The zip is put where a file manager can see it too, so a failed upload never loses it.
    String shown = zip.getAbsolutePath();
    File dl = new File(Environment.getExternalStorageDirectory(), "Download");
    try {
      if (Environment.isExternalStorageManager()) {
        dl.mkdirs();
        File out = new File(dl, zip.getName());
        copyFile(zip, out);
        shown = out.getAbsolutePath();
      } else {
        AdbManager m = Adb.get(c);
        if (Shell.ready(m)) {
          String r = Shell.run(m, "mkdir -p /sdcard/Download; cp -f '" + zip.getAbsolutePath()
            + "' '/sdcard/Download/" + zip.getName() + "' 2>&1; ls -l '/sdcard/Download/" + zip.getName() + "' 2>&1");
          if (r != null && r.contains(zip.getName())) shown = "/sdcard/Download/" + zip.getName();
        }
      }
    } catch (Throwable e) {
      Trace.swallow("GgPull:152", e);
    }
    lastZip = shown;

    String sha;
    try { sha = sha256(zip); } catch (Throwable e) { sha = "could not be read: " + e.getClass().getSimpleName(); }
    sb.append("Zip: ").append(shown).append('\n')
      .append("Size: ").append(zip.length()).append(" bytes\n")
      .append("SHA-256: ").append(sha).append('\n');
    say.accept("Uploading " + zip.length() + " bytes to tmpfiles.org");

    String err = upload(zip);
    if (err == null) {
      sb.append("Link: ").append(lastLink).append('\n')
        .append("Page: ").append(lastPage).append('\n')
        .append("The host keeps the file for 48 hours. Press Copy the link, then send that link.");
    } else {
      sb.append(err).append('\n')
        .append("The zip is still on this phone at ").append(shown).append('\n')
        .append("Nothing else was sent anywhere.");
    }
    return sb.toString();
  }

  /** One multipart POST, built by OkHttp rather than by hand. */
  private static String upload(File zip) {
    try {
      java.util.Map<String, String> fields = new java.util.LinkedHashMap<>();
      // The host deletes a file after one hour unless asked otherwise; 48 hours is its maximum, so
      // the link is still good when the other side reads it.
      fields.put("expire", "172800");
      String body = Net.postFile(UPLOAD, zip, "file", "application/zip", fields, 8L * 1024 * 1024);
      Matcher m = Pattern.compile("\"url\"\\s*:\\s*\"([^\"]+)\"").matcher(body);
      if (!m.find()) return "Upload answered with no link in it: " + cut(body);
      String page = m.group(1).replace("\\/", "/");
      lastPage = page;
      lastLink = page.contains("/dl/") ? page : page.replaceFirst("tmpfiles\\.org/", "tmpfiles.org/dl/");
      return null;
    } catch (Throwable e) {
      return "Upload failed: " + e.getClass().getSimpleName()
        + (e.getMessage() == null ? "" : ": " + e.getMessage());
    }
  }

  private static String cut(String s) {
    if (s == null) return "(no answer body)";
    String t = s.replace('\n', ' ').replace('\r', ' ').trim();
    return t.length() > 220 ? t.substring(0, 220) + "..." : t;
  }

  private static void makeZip(File dir, File zip) throws Exception {
    File[] files = dir.listFiles();
    if (files == null || files.length == 0) throw new java.io.IOException("the staging folder is empty");
    ZipOutputStream z = new ZipOutputStream(new FileOutputStream(zip));
    try {
      java.util.Arrays.sort(files);
      for (File f : files) {
        if (!f.isFile()) continue;
        ZipEntry e = new ZipEntry(f.getName());
        e.setTime(f.lastModified());
        z.putNextEntry(e);
        copyFile(f, z);
        z.closeEntry();
      }
    } finally {
      z.close();
    }
  }

  static String sha256(File f) throws Exception {
    MessageDigest md = MessageDigest.getInstance("SHA-256");
    InputStream in = new FileInputStream(f);
    try {
      byte[] buf = new byte[65536];
      int n;
      while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
    } finally { in.close(); }
    StringBuilder sb = new StringBuilder();
    for (byte x : md.digest()) sb.append(String.format(Locale.US, "%02x", x));
    return sb.toString();
  }

  private static String readAll(InputStream in) throws Exception {
    if (in == null) return "";
    java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
    byte[] buf = new byte[8192];
    int n;
    while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
    in.close();
    return new String(bo.toByteArray(), "UTF-8");
  }

  private static void copyFile(File from, File to) throws Exception {
    InputStream in = new FileInputStream(from);
    try {
      OutputStream out = new FileOutputStream(to);
      try { copyFile(in, out); } finally { out.close(); }
    } finally { in.close(); }
  }

  private static void copyFile(File from, OutputStream out) throws Exception {
    InputStream in = new FileInputStream(from);
    try { copyFile(in, out); } finally { in.close(); }
  }

  private static void copyFile(InputStream in, OutputStream out) throws Exception {
    byte[] buf = new byte[65536];
    int n;
    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
  }
}
