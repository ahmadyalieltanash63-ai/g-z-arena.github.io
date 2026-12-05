package com.tb.factoryreset;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInstaller;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The downloadable-app catalog. The address is a setting the owner fills in; with no address the
 * screen shows an empty state and nothing else happens.
 *
 * Format (a JSON array, one object per app):
 *   [
 *     {"name": "App name", "version": "1.2", "url": "https://.../app.apk",
 *      "sha256": "hex or base64 sha-256 of that file", "icon": "https://.../icon.png"}
 *   ]
 * Only "name", "version", "url" and "sha256" are used; "icon" is optional and only shown when it
 * is an https address.
 *
 * Downloads only happen over https, only from the address the owner set, and the file is installed
 * only when its SHA-256 matches the catalog. Installation always goes through Android's own
 * installer prompt; nothing is installed silently.
 */
final class Catalog {
  private static final String PREFS = "catalog";

  static SharedPreferences p(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
  static String url(Context c) { String v = p(c).getString("url", ""); return v == null ? "" : v.trim(); }
  static void setUrl(Context c, String v) { p(c).edit().putString("url", v == null ? "" : v.trim()).commit(); }

  static boolean isHttps(String u) {
    return u != null && u.toLowerCase(Locale.US).startsWith("https://") && u.length() > 8;
  }

  static final class Item {
    String name = "", version = "", url = "", sha256 = "", icon = "";
    String problem;   // why this entry cannot be installed, or null
  }

  // ---------------------------------------------------------------- parsing

  /** Parses the catalog JSON. Tolerates a top-level object with an "apps" array too. */
  static List<Item> parse(String json) {
    List<Item> out = new ArrayList<>();
    if (json == null) return out;
    Object root;
    Mini mini = new Mini(json);
    try { root = mini.parseValue(); } catch (Throwable e) { return out; }
    if (!mini.allConsumed()) return out;   // truncated or malformed: say nothing rather than half a catalog
    List<?> list = null;
    if (root instanceof List) list = (List<?>) root;
    else if (root instanceof Map) {
      Object apps = ((Map<?, ?>) root).get("apps");
      if (apps instanceof List) list = (List<?>) apps;
    }
    if (list == null) return out;
    for (Object o : list) {
      if (!(o instanceof Map)) continue;
      Map<?, ?> m = (Map<?, ?>) o;
      Item it = new Item();
      it.name = str(m.get("name"));
      it.version = str(m.get("version"));
      it.url = str(m.get("url"));
      it.sha256 = str(m.get("sha256"));
      it.icon = str(m.get("icon"));
      if (it.name.isEmpty()) it.name = it.url.isEmpty() ? "(unnamed)" : it.url;
      if (it.url.isEmpty()) it.problem = "no APK address";
      else if (!isHttps(it.url)) it.problem = "the APK address is not https";
      else if (it.sha256.isEmpty()) it.problem = "no SHA-256 in the catalog";
      out.add(it);
    }
    return out;
  }

  private static String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }

  /** Small JSON reader: objects, arrays, strings, numbers, true/false/null. Enough for a catalog. */
  static final class Mini {
    private final String s;
    private int i = 0;
    private boolean error = false;
    Mini(String s) { this.s = s; }

    Object parseValue() {
      skip();
      if (i >= s.length()) return null;
      char c = s.charAt(i);
      if (c == '{') return parseObject();
      if (c == '[') return parseArray();
      if (c == '"') return parseString();
      if (c == 't' || c == 'f') { boolean v = c == 't'; i += v ? 4 : 5; return v; }
      if (c == 'n') { i += 4; return null; }
      return parseNumber();
    }

    private Map<String, Object> parseObject() {
      Map<String, Object> m = new LinkedHashMap<>();
      i++; skip();
      if (i < s.length() && s.charAt(i) == '}') { i++; return m; }
      while (i < s.length()) {
        skip();
        if (i >= s.length() || s.charAt(i) != '"') break;
        String k = parseString();
        skip();
        if (i < s.length() && s.charAt(i) == ':') i++;
        Object v = parseValue();
        m.put(k, v);
        skip();
        if (i < s.length() && s.charAt(i) == ',') { i++; continue; }
        if (i < s.length() && s.charAt(i) == '}') { i++; break; }
        error = true;
        break;
      }
      return m;
    }

    private List<Object> parseArray() {
      List<Object> l = new ArrayList<>();
      i++; skip();
      if (i < s.length() && s.charAt(i) == ']') { i++; return l; }
      while (i < s.length()) {
        l.add(parseValue());
        skip();
        if (i < s.length() && s.charAt(i) == ',') { i++; continue; }
        if (i < s.length() && s.charAt(i) == ']') { i++; break; }
        error = true;
        break;
      }
      return l;
    }

    private String parseString() {
      StringBuilder sb = new StringBuilder();
      i++;
      while (i < s.length()) {
        char c = s.charAt(i++);
        if (c == '"') break;
        if (c == '\\' && i < s.length()) {
          char e = s.charAt(i++);
          switch (e) {
            case 'n': sb.append('\n'); break;
            case 't': sb.append('\t'); break;
            case 'r': sb.append('\r'); break;
            case 'u':
              if (i + 4 <= s.length()) { try { sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); } catch (Exception x) { Trace.swallow("Catalog:159", x); } i += 4; }
              break;
            default: sb.append(e);
          }
        } else sb.append(c);
      }
      return sb.toString();
    }

    private Object parseNumber() {
      int start = i;
      while (i < s.length() && "-+.eE0123456789".indexOf(s.charAt(i)) >= 0) i++;
      String num = s.substring(start, i);
      try { return Double.valueOf(num); } catch (Exception e) { return null; }
    }

    private void skip() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }

    /** True when the whole input was read, so a truncated catalog is not half-accepted. */
    boolean allConsumed() { skip(); return !error && i >= s.length(); }
  }

  // ---------------------------------------------------------------- fetch, verify, install

  /** Fetches the catalog text. Throws with a readable message on anything unexpected. */
  static String fetch(String url) throws Exception {
    if (!isHttps(url)) throw new Exception("the catalog address must start with https://");
    return Net.getText(url, 2L * 1024 * 1024);
  }

  static String sha256Hex(File f) throws Exception {
    MessageDigest md = MessageDigest.getInstance("SHA-256");
    FileInputStream in = new FileInputStream(f);
    byte[] buf = new byte[65536];
    int n;
    while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
    in.close();
    StringBuilder sb = new StringBuilder();
    for (byte b : md.digest()) sb.append(String.format("%02x", b));
    return sb.toString();
  }

  /** Downloads to dest, refusing anything that is not https and not the expected SHA-256. */
  static void download(String url, File dest, String expectedSha) throws Exception {
    if (!isHttps(url)) throw new Exception("the APK address must start with https://");
    String finalUrl = Net.download(url, dest, 300L * 1024 * 1024, null, null);
    if (!isHttps(finalUrl)) {
      dest.delete();
      throw new Exception("the download was redirected away from https");
    }
    String got = sha256Hex(dest);
    if (!got.equalsIgnoreCase(expectedSha.trim())) {
      dest.delete();
      throw new Exception("SHA-256 does not match. Expected " + expectedSha.trim() + " but got " + got + ". Nothing was installed.");
    }
  }

  /**
   * Hands the verified APK to Android's own installer. The user still has to confirm the install;
   * this only opens the session.
   */
  static void install(Context c, File apk, String label) throws Exception {
    PackageInstaller pi = c.getPackageManager().getPackageInstaller();
    PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
    params.setAppLabel(label);
    int id = pi.createSession(params);
    PackageInstaller.Session s = pi.openSession(id);
    try {
      OutputStream out = s.openWrite("base.apk", 0, apk.length());
      FileInputStream in = new FileInputStream(apk);
      byte[] buf = new byte[65536];
      int n;
      long written = 0;
      while ((n = in.read(buf)) > 0) { out.write(buf, 0, n); written += n; }
      out.close();
      in.close();
      s.fsync(out);
      Intent result = new Intent(c, InstallReceiver.class).setAction(InstallReceiver.ACTION);
      int flags = PendingIntent.FLAG_UPDATE_CURRENT | (android.os.Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
      s.commit(PendingIntent.getBroadcast(c, id, result, flags).getIntentSender());
    } finally {
      s.close();
    }
  }
}
