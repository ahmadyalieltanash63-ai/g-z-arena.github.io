package com.tb.factoryreset;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The parts of the activation diagnostics that do not touch adb or the screen: reading a shell
 * stream to its end marker, splitting the marked output, and deciding which Android rule blocked
 * set-device-owner. Kept free of Android classes so it can be tested on a desktop JVM.
 */
final class Diag {
  /** Appended to every shell command so the read can stop at the end of the output. */
  static final String END = "@@TBDONE@@";

  /** One script, one stream: every check comes back in a marked section. */
  static final String DIAG_SCRIPT =
      "echo @@USERS; pm list users 2>&1; "
    + "echo @@ACCOUNTS; dumpsys account 2>&1; "
    + "echo @@OWNERS; dpm list-owners 2>&1; "
    + "echo @@PACKAGE; dumpsys package com.tb.factoryreset 2>&1; "
    + "echo @@PROV; settings get global device_provisioned 2>&1; "
    + "echo @@SETUP; settings get secure user_setup_complete 2>&1; "
    + "echo @@ADBWIFI; settings get global adb_wifi_enabled 2>&1; "
    + "echo @@DEVSET; settings get global development_settings_enabled 2>&1; "
    + "echo @@POLICY; dumpsys device_policy 2>&1 | head -120; "
    + "echo @@GETOWNER; dpm get-device-owner 2>&1; "
    + "echo @@ADVPROT; settings get global advanced_protection_mode 2>&1";

  /** What one read from a shell stream produced. */
  static final class ReadResult {
    String text = "";
    boolean complete = false;
    String error = null;
  }

  /**
   * Reads a shell stream until the end marker appears, the stream closes, or the timeout passes.
   * The read runs on its own thread so a command that never answers cannot hang the app, and a
   * "Stream closed" while reading keeps whatever text already arrived.
   */
  static ReadResult readUntil(InputStream in, String end, long timeoutMs) {
    final ReadResult r = new ReadResult();
    final ByteArrayOutputStream bo = new ByteArrayOutputStream();
    final InputStream src = in;
    Thread reader = new Thread(() -> {
      byte[] buf = new byte[4096];
      try {
        while (true) {
          int n = src.read(buf);
          if (n <= 0) break;
          synchronized (bo) { bo.write(buf, 0, n); }
          String sofar = new String(bo.toByteArray(), StandardCharsets.UTF_8);
          if (sofar.indexOf(end) >= 0) { r.complete = true; break; }
        }
      } catch (Throwable e) {
        r.error = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
      }
    });
    reader.setDaemon(true);
    reader.start();
    try { reader.join(timeoutMs); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    if (reader.isAlive()) {
      if (r.error == null) r.error = "timed out after " + (timeoutMs / 1000) + "s";
      try { src.close(); } catch (Throwable e) { Trace.swallow("Diag:71", e); }
      try { reader.join(1000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
    String out;
    synchronized (bo) { out = new String(bo.toByteArray(), StandardCharsets.UTF_8); }
    int k = out.indexOf(end);
    if (k >= 0) out = out.substring(0, k);
    r.text = out.replace("\r", "").trim();
    return r;
  }

  /** Splits marker-delimited shell output into sections keyed by the @@NAME line. */
  static HashMap<String, String> sections(String out) {
    HashMap<String, String> map = new HashMap<>();
    String cur = null;
    StringBuilder sb = new StringBuilder();
    for (String line : out.split("\n")) {
      String t = line.trim();
      if (t.startsWith("@@") && !t.contains(" ")) {
        if (cur != null) map.put(cur, sb.toString());
        cur = t;
        sb = new StringBuilder();
      } else if (cur != null) sb.append(line).append('\n');
    }
    if (cur != null) map.put(cur, sb.toString());
    return map;
  }

  static String join(List<String> items) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < items.size(); i++) { if (i > 0) sb.append(", "); sb.append(items.get(i)); }
    return sb.toString();
  }

  /** What the phone looks like right now, as far as the checks that block set-device-owner go. */
  static final class Info {
    boolean usersKnown = false; int userCount = 0; final List<String> userLines = new ArrayList<>();
    boolean accountKnown = false; int accountCount = 0; final List<String> accountTypes = new ArrayList<>();
    boolean ownerSet = false; String ownerLine = "none";
    Boolean receiverPresent = null;
    String provisioned = "unknown", setup = "unknown";
    String adbWifi = "unknown", devSettings = "unknown";
    boolean profileOwner = false; String profileOwnerLine = "none";
    final List<String> accountByUser = new ArrayList<>();
    String advancedProtection = "unknown";
    boolean failed = false;
  }

  /** Turns the marked output of DIAG_SCRIPT into an Info. Pure, so it can be tested off the phone. */
  static Info parseDiag(String out) {
    Info d = new Info();
    if (out == null || out.trim().isEmpty()) { d.failed = true; return d; }
    HashMap<String, String> sec = sections(out);

    String users = sec.get("@@USERS");
    if (users != null && !users.trim().isEmpty()) {
      d.usersKnown = users.contains("Users:") || users.contains("UserInfo{");
      for (String line : users.split("\n")) {
        String t = line.trim();
        if (t.contains("UserInfo{")) { d.userCount++; d.userLines.add(t); }
      }
    }

    String acc = sec.get("@@ACCOUNTS");
    if (acc != null && !acc.trim().isEmpty()) {
      d.accountKnown = acc.contains("Accounts:") || acc.contains("Account {");
      TreeSet<String> types = new TreeSet<>();
      Pattern p = Pattern.compile("type=([A-Za-z0-9._-]+)");
      for (String line : acc.split("\n")) {
        String t = line.trim();
        if (!t.startsWith("Account {name=")) continue;
        d.accountCount++;
        Matcher mt = p.matcher(t);
        if (mt.find()) types.add(mt.group(1));
      }
      d.accountTypes.addAll(types);
      // Which user each account sits in: the phone groups its dump by user, and that decides whether
      // removing a second user also removes the account.
      java.util.LinkedHashMap<Integer, TreeSet<String>> perUser = new java.util.LinkedHashMap<>();
      Integer cur = null;
      Pattern up = Pattern.compile("User UserInfo\\{(\\d+):");
      for (String line : acc.split("\n")) {
        String t = line.trim();
        Matcher mu = up.matcher(t);
        if (mu.find()) { try { cur = Integer.valueOf(mu.group(1)); } catch (Throwable ignored) { Trace.swallow("Diag:155", ignored); } continue; }
        if (!t.startsWith("Account {name=") || cur == null) continue;
        TreeSet<String> set = perUser.get(cur);
        if (set == null) { set = new TreeSet<>(); perUser.put(cur, set); }
        Matcher mt = p.matcher(t);
        if (mt.find()) set.add(mt.group(1));
      }
      for (java.util.Map.Entry<Integer, TreeSet<String>> e : perUser.entrySet())
        d.accountByUser.add("user " + e.getKey() + ": " + join(new ArrayList<>(e.getValue())));
      if (d.accountByUser.isEmpty() && d.accountCount > 0)
        d.accountByUser.add("the phone did not say which user they are in");
    }

    String owners = sec.get("@@OWNERS");
    boolean ownersRead = false;
    if (owners != null) {
      for (String line : owners.split("\n")) {
        String t = line.trim();
        if (t.isEmpty()) continue;
        if (t.contains("ComponentInfo{")) { d.ownerSet = true; d.ownerLine = t; ownersRead = true; }
        else if (t.toLowerCase().contains("no owner")) { d.ownerSet = false; d.ownerLine = "none"; ownersRead = true; }
      }
    }
    if (!ownersRead) d.ownerLine = "could not read";

    String pk = sec.get("@@PACKAGE");
    if (pk != null && !pk.trim().isEmpty()) {
      d.receiverPresent = pk.contains("AdminReceiver") || pk.contains("DEVICE_ADMIN_ENABLED");
    }

    String prov = sec.get("@@PROV");
    String setup = sec.get("@@SETUP");
    if (prov != null && !prov.trim().isEmpty()) d.provisioned = prov.trim();
    if (setup != null && !setup.trim().isEmpty()) d.setup = setup.trim();
    String getOwner = sec.get("@@GETOWNER");
    if (getOwner != null) {
      for (String line : getOwner.split("\n")) {
        String t = line.trim();
        if (t.contains("ComponentInfo{")) { d.ownerSet = true; d.ownerLine = t; }
      }
    }
    String policy = sec.get("@@POLICY");
    if (policy != null) {
      for (String line : policy.split("\n")) {
        String t = line.trim();
        String l = t.toLowerCase();
        if (l.contains("profile owner") && (t.contains("ComponentInfo{") || l.contains("admin="))) {
          d.profileOwner = true; d.profileOwnerLine = t;
        }
      }
    }
    String adv = sec.get("@@ADVPROT");
    if (adv != null && !adv.trim().isEmpty()) d.advancedProtection = adv.trim();
    String wifi = sec.get("@@ADBWIFI");
    String dev = sec.get("@@DEVSET");
    if (wifi != null && !wifi.trim().isEmpty()) d.adbWifi = wifi.trim();
    if (dev != null && !dev.trim().isEmpty()) d.devSettings = dev.trim();
    return d;
  }

  /** The user id on a "UserInfo{95:DUAL_APP:20001010}" line, or -1. */
  static int userId(String line) {
    if (line == null) return -1;
    Matcher m = Pattern.compile("UserInfo\\{(\\d+):").matcher(line.trim());
    if (m.find()) { try { return Integer.parseInt(m.group(1)); } catch (Throwable ignored) { Trace.swallow("Diag:219", ignored); } }
    return -1;
  }

  /** The name the phone gives that user, "DUAL_APP" in "UserInfo{95:DUAL_APP:20001010}". */
  static String userLabel(String line) {
    if (line == null) return "";
    String t = line.trim();
    int a = t.indexOf(':');
    if (a < 0) return "";
    int b = t.indexOf(':', a + 1);
    return b > a ? t.substring(a + 1, b).trim() : "";
  }

  /** True for a user line that is not this phone's owner (user 0). */
  static boolean otherUser(String line) {
    if (line == null) return false;
    String t = line.trim();
    if (!t.startsWith("UserInfo{")) return false;
    return !t.startsWith("UserInfo{0:") && !t.startsWith("UserInfo{0 ");
  }

  /** What kind of second user a "pm list users" line is, so the next step can name the right screen. */
  static String userKind(String line) {
    String l = line == null ? "" : line.toLowerCase();
    if (l.contains("dual_app") || l.contains("dual app")) return "dual";
    if (l.contains("secure folder") || l.contains("knox")) return "secure";
    if (l.contains("private space")) return "private";
    if (l.contains("work profile") || l.contains("managed profile")) return "work";
    if (l.contains("guest")) return "guest";
    if (l.contains("clone") || l.contains("clon")) return "clone";
    return "other";
  }

  /** The screen that removes that second user, in the owner's own words. */
  static String userFix(String kind) {
    switch (kind) {
      case "dual":
        return "That is Samsung Dual Messenger. Open Settings > Advanced features > Dual Messenger and turn it off (all apps, not one). It runs a second copy of an app as a second user, and Android refuses device owner while a phone has more than one user. Turning it off deletes that second copy and its data, including its chats, so it is your call; set it up again after ACTIVATE succeeds. Faster: use \"Remove this user\" on this screen, which runs pm remove-user over adb and does the same thing.";
      case "secure":
        return "That is Secure Folder. Open Settings > Security and privacy > Secure Folder and remove it (its contents are deleted, so it is your call). It is a separate user, and Android refuses device owner while more than one user exists.";
      case "private":
        return "That is Private space. Open Settings > Security and privacy > Private space and delete it (its apps and files are deleted, so it is your call). It is a separate user, and Android refuses device owner while more than one user exists.";
      case "work":
        return "That is a work profile. Open Settings > Accounts, pick the work profile and remove it. Android refuses device owner while a work profile or a second user exists.";
      case "guest":
        return "A guest user exists. Open Settings > System > Multiple users and remove the guest, then tap ACTIVATE again.";
      case "clone":
        return "A cloned app or cloned user exists. Open Settings > Advanced features (or Dual Messenger / App clone) and turn the clone off. Android refuses device owner while more than one user exists.";
      default:
        return "Open Settings > System > Multiple users and remove every user except the owner's own account, then tap ACTIVATE again. Android refuses device owner while more than one user exists.";
    }
  }

  /**
   * Every rule that blocks set-device-owner right now, each with its own next step. All of them are
   * listed, not just the first: the phone refuses for all of them at once, so naming one sends the
   * owner round the same loop again.
   */
  static List<String[]> blockers(Info d) {
    List<String[]> out = new ArrayList<>();
    if (d == null) return out;
    if (d.ownerSet) out.add(new String[] {
      "a device owner is already set on this phone (" + d.ownerLine + ")",
      "Android allows one device owner per phone. Remove the other management app, or release its owner status, then tap ACTIVATE again." });
    if (d.usersKnown) {
      for (String line : d.userLines) {
        if (!otherUser(line)) continue;
        out.add(new String[] {
          "a second user is on the phone: " + line,
          userFix(userKind(line)) });
      }
    }
    if (d.profileOwner) out.add(new String[] {
      "a profile owner is already set on this phone (" + d.profileOwnerLine + ")",
      "Android refuses device owner while a profile owner exists. Remove the work profile or the app that owns it, then tap ACTIVATE again." });
    if (d.accountKnown && d.accountCount > 0) out.add(new String[] {
      "the phone still has " + d.accountCount + " account" + (d.accountCount == 1 ? "" : "s")
        + (d.accountTypes.isEmpty() ? "" : " (" + join(d.accountTypes) + ")"),
      "Android grants device owner only on a phone with no accounts. Open Settings > Passwords and accounts and remove every account. Uninstalling an app does not always remove its account record: if the app is gone, install it again, remove the account, then uninstall it. Removing an account signs you out of that app and can delete its local data, including secret chats, so it is your call; add it back after ACTIVATE succeeds." });
    if (d.receiverPresent != null && !d.receiverPresent) out.add(new String[] {
      "this APK's admin receiver was not found in the installed package",
      "Reinstall the APK and try again. If it still fails, send this log." });
    if ("1".equals(d.advancedProtection)) out.add(new String[] {
      "Advanced Protection mode is on",
      "Open Settings > Security and privacy > Advanced protection and turn it off while ACTIVATE runs. It blocks device owner setup, and it can be turned back on afterwards." });
    return out;
  }

  /** Did "pm remove-user" report success? Silence counts as success; an error message does not. */
  static boolean removedOk(String out) {
    if (out == null) return false;
    String l = out.toLowerCase();
    if (l.contains("error") || l.contains("exception") || l.contains("cannot") || l.contains("unknown")
        || l.contains("not allowed") || l.contains("denied")) return false;
    return l.contains("success") || l.trim().isEmpty();
  }

  /** The first rule that blocked it, or null. Kept for the short checks before the command runs. */
  static String[] verdict(Info d) {
    List<String[]> all = blockers(d);
    return all.isEmpty() ? null : all.get(0);
  }

  /**
   * Why the command failed, after it failed: every condition the app can see is checked first, then
   * the phone's own message, and only then the general answer.
   */
  static String[] afterFailure(Info d, String raw) {
    List<String[]> all = blockers(d);
    if (!all.isEmpty()) return all.get(0);
    String l = raw == null ? "" : raw.toLowerCase();
    if (l.contains("already") && l.contains("owner")) return new String[] {
      "the phone says something already owns this device",
      "Open Settings > Security and privacy > Device admin apps and remove any management app, then tap ACTIVATE again." };
    return new String[] {
      "the phone refused the command without naming one of the conditions the app can see",
      "Tap Copy log and send it; the phone's own message is in it. The app has already checked accounts, every extra user or profile, an existing device owner, a profile owner, the admin receiver and Advanced Protection. If all of those are clear, the route Android documents for a phone that is already set up is to reset it and provision it during setup (the QR or 6-tap flow in this app). That erases everything on the phone, so it is your call." };
  }
}
