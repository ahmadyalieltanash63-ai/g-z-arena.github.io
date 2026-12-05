package com.tb.factoryreset;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import io.github.muntashirakon.adb.AdbStream;
import io.github.muntashirakon.adb.android.AdbMdns;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.InetAddress;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Talks to this phone's own adbd over Wireless debugging (libadb-android, Apache-2.0 option).
 *
 * Pairing and activation are deliberately separate. Pairing is done once and its result is stored
 * on the phone, so a failed activation can be retried alone without the pairing code.
 *
 * Activation checks the phone first (accounts, users/profiles, existing owner, admin receiver) and
 * reads the system log after a failure, because "dpm set-device-owner" only reports a generic error.
 * Nothing here bypasses an Android check: when Android refuses, the log explains which rule blocked
 * it and what the phone's owner has to change.
 */
final class Activator {
  static final String CHANNEL = "activation";
  static final int NOTIF = 4711;
  static final String CMD = "dpm set-device-owner com.tb.factoryreset/.AdminReceiver";
  static final String CMD_USER0 = "dpm set-device-owner --user 0 com.tb.factoryreset/.AdminReceiver";
  static final StringBuilder LOG = new StringBuilder();
  static volatile Runnable listener;
  /** True when the last ACTIVATE was refused because accounts are still on the phone. */
  static volatile boolean needAccountsFix = false;
  /** The last phone check, so the screen can offer a button for each second user it found. */
  static volatile Diag.Info lastInfo;
  static volatile int pairingPort = 0;
  static volatile int connectPort = 0;
  static AdbMdns pairingMdns;
  static volatile boolean watching = false;
  static final Handler UI = new Handler(Looper.getMainLooper());

  // Pairing state, kept on this phone so it survives closing the app.
  private static final String PREFS = "activation";
  private static final String K_PAIRED = "paired";
  private static final String K_PAIRED_AT = "paired_at";

  static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
  static boolean isPaired(Context c) { return prefs(c).getBoolean(K_PAIRED, false); }
  static void setPaired(Context c, boolean v) {
    prefs(c).edit().putBoolean(K_PAIRED, v).putLong(K_PAIRED_AT, v ? System.currentTimeMillis() : 0L).commit();
  }
  /** When the last successful pairing happened, as a short local string, or "" if none. */
  static String pairedWhen(Context c) {
    long t = prefs(c).getLong(K_PAIRED_AT, 0L);
    return t <= 0 ? "" : new SimpleDateFormat("d MMM, HH:mm", Locale.US).format(new Date(t));
  }

  static synchronized void log(String s) {
    LOG.append(s).append('\n');
    if (LOG.length() > 200000) LOG.delete(0, LOG.length() - 150000);
    Trace.step(s.length() > 200 ? s.substring(0, 200) : s);
    Runnable l = listener; if (l != null) UI.post(l);
  }
  static synchronized String logText() { return LOG.toString(); }
  static void channel(Context c) {
    NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Activation", NotificationManager.IMPORTANCE_HIGH));
  }
  static boolean post(Context c, String title, String text, boolean withInput) {
    try {
      channel(c);
      Notification.Builder b = new Notification.Builder(c, CHANNEL).setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle(title).setContentText(text).setOnlyAlertOnce(true).setAutoCancel(!withInput);
      if (withInput) {
        Intent i = new Intent(c, ActivationService.class).putExtra("port", pairingPort);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | (android.os.Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
        PendingIntent pi = PendingIntent.getService(c, 1, i, flags);
        RemoteInput ri = new RemoteInput.Builder("code").setLabel("Pairing code").build();
        Notification.Action a = new Notification.Action.Builder(null, "Enter pairing code", pi).addRemoteInput(ri).build();
        b.addAction(a);
      }
      NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
      if (!nm.areNotificationsEnabled()) { log("Notifications are blocked for this app, so the notification cannot show."); return false; }
      nm.notify(NOTIF, b.build());
      for (android.service.notification.StatusBarNotification n : nm.getActiveNotifications()) if (n.getId() == NOTIF) return true;
      log("The system did not show the notification. Check the 'Activation' notification channel in the app's notification settings.");
      return false;
    } catch (Throwable e) { log("Notification failed: " + e.getClass().getSimpleName() + ": " + e.getMessage()); return false; }
  }

  /** Watches for the pairing service that appears while "Pair device with pairing code" is open. */
  static synchronized void startPairingWatch(Context c) {
    stopPairingWatch();
    final Context app = c.getApplicationContext();
    pairingPort = 0;
    pairingMdns = new AdbMdns(app, AdbMdns.SERVICE_TYPE_TLS_PAIRING, new AdbMdns.OnAdbDaemonDiscoveredListener() {
      @Override public void onPortChanged(InetAddress host, int port) {
        if (port > 0) {
          pairingPort = port;
          log("Pairing service found on port " + port + ". Enter the code in the notification or in this screen.");
          post(app, "Pairing code needed", "Type the 6-digit code shown in Wireless debugging.", true);
        }
      }
    });
    pairingMdns.start();
    watching = true;
    log("Waiting for the pairing screen. In Settings > Developer options > Wireless debugging tap Pair device with pairing code.");
  }
  static synchronized void stopPairingWatch() {
    if (pairingMdns != null) { try { pairingMdns.stop(); } catch (Throwable e) { Trace.swallow("Activator:126", e); } pairingMdns = null; }
    watching = false;
  }
  static boolean isWatching() { return watching; }

  /** One numbered step with its result, so the log always reads as a sequence, never as "failed". */
  static void step(int n, int of, String what, String result) {
    log("[" + n + "/" + of + "] " + what + ": " + result);
  }

  /** The one way ACTIVATE ends when it did not work: why, and what to change. */
  static boolean fail(String why, String what) {
    log("RESULT: not activated.");
    log("WHY: " + why);
    log("WHAT TO DO: " + what);
    return false;
  }

  static void sleep(long ms) {
    try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
  }

  /** Keeps the newest port mDNS reports, so a port that appears late is not missed. */
  static final class PortWatch {
    private final AdbMdns md;
    private volatile int port;
    PortWatch(Context c, String service) {
      md = new AdbMdns(c.getApplicationContext(), service, new AdbMdns.OnAdbDaemonDiscoveredListener() {
        @Override public void onPortChanged(InetAddress host, int p) { if (p > 0) port = p; }
      });
      try { md.start(); } catch (Throwable e) {
        log("Port discovery could not start: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage()) + ".");
      }
    }
    int await(int ms) {
      long end = System.currentTimeMillis() + ms;
      while (System.currentTimeMillis() < end) {
        if (port > 0) return port;
        sleep(250);
      }
      return port;
    }
    void stop() { try { md.stop(); } catch (Throwable e) { Trace.swallow("Activator:189", e); } }
  }

  /**
   * Opens a short adb session for another screen (Game Boost): Wireless debugging on when this app
   * is allowed to, port discovery, connect. Returns null when it cannot connect, after logging why.
   */
  static AdbManager openSession(Context c) {
    try {
      AdbManager m = AdbManager.get(c);
      if (m.isConnected()) return m;
      boolean canWrite = Wireless.canWrite(c);
      if (!Wireless.isOn(c) && canWrite) {
        log("Turning Wireless debugging on for this action ...");
        Wireless.setOn(c, true);
        for (int i = 0; i < 24 && !Wireless.isOn(c); i++) sleep(250);
      }
      if (!Wireless.isOn(c) && !canWrite) {
        log("Wireless debugging is off and this app cannot switch it on yet. Turn it on in Settings > Developer options, or tap ACTIVATE once, then try again.");
        return null;
      }
      int port = discover(c, canWrite);
      if (port <= 0) { log("No connect port found for this action."); return null; }
      if (!m.connect("127.0.0.1", port)) { log("Could not connect for this action."); return null; }
      log("Connected.");
      return m;
    } catch (Throwable e) {
      log("adb session failed: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage()));
      return null;
    }
  }

  /**
   * Looks for the connect port, giving the phone time and a nudge: one watch that keeps listening,
   * then Wireless debugging switched on if it was off, then one off/on cycle so adbd advertises
   * again. Returns the port, or 0.
   */
  static int discover(Context c, boolean canWrite) {
    PortWatch w = new PortWatch(c, AdbMdns.SERVICE_TYPE_TLS_CONNECT);
    log("Looking for the connect port ...");
    int port = w.await(9000);
    if (port <= 0 && !Wireless.isOn(c) && canWrite) {
      log("No port yet. Switching Wireless debugging on and listening again ...");
      Wireless.setOn(c, true);
      port = w.await(10000);
    }
    // Never cycle the switch while a session is live: switching Wireless debugging off and on again
    // drops that session and every feature using it, which is what made one thing look like it
    // switched another off.
    if (port <= 0 && Wireless.isOn(c) && canWrite && !Adb.connected()) {
      log("Still no port, and nothing is connected. Restarting Wireless debugging once so the phone advertises again ...");
      Wireless.setOn(c, false);
      sleep(1500);
      Wireless.setOn(c, true);
      port = w.await(12000);
    } else if (port <= 0 && Adb.connected()) {
      log("No new port, but a session is already open, so Wireless debugging is left alone.");
    }
    if (port <= 0 && !Wireless.wifiConnected(c)) {
      log("Wi-Fi dropped while looking. Waiting for it again ...");
      for (int i = 0; i < 10 && !Wireless.wifiConnected(c); i++) sleep(1000);
      if (Wireless.wifiConnected(c)) port = w.await(8000);
    }
    w.stop();
    if (port > 0) log("Connect port found: " + port);
    return port;
  }

  static String friendly(String out) {
    if (out == null) return null;
    String o = out.toLowerCase();
    if (o.contains("already some accounts") || o.contains("accounts on the device"))
      return "Android refuses because accounts are still on the phone. Remove every account in Settings > Passwords and accounts (Google, Samsung, WhatsApp, work), not just sign out of them, then tap ACTIVATE again.";
    if (o.contains("several users") || o.contains("more than one user") || o.contains("already has a user"))
      return "Android refuses because the phone has more than one user, a work profile, a clone, a private space or a guest. Remove them, then tap ACTIVATE again.";
    if (o.contains("manage_device_admins") || o.contains("neither user") || o.contains("does not have android.permission"))
      return "The system blocked the command itself. On Xiaomi, Redmi, Poco, Oppo, Realme and Vivo, turn on Developer options > 'USB debugging (Security settings)' (it needs an account on the phone, so it can only be done before removing accounts). On Samsung, make sure 'Wireless debugging' stays on while ACTIVATE runs.";
    if (o.contains("already set") || o.contains("device owner is already") || o.contains("already has a device owner"))
      return "A device owner is already set on this phone. Android allows one: remove the other management app, or release its owner status, then tap ACTIVATE again.";
    if (o.contains("unknown admin") || o.contains("bad admin") || o.contains("componentinfo"))
      return "Android does not recognise this app's admin component. Reinstall this APK (the admin receiver is part of it) and tap ACTIVATE again.";
    if (o.contains("not allowed to set the device owner"))
      return "Android refused the device owner request. The phone check above names the rule it used; fix that one thing and tap ACTIVATE again.";
    return null;
  }

  // ---------------------------------------------------------------- shell helpers



  /**
   * Runs one shell command on its own stream. Every command gets a fresh stream and a marker, so a
   * command whose stream closes early still returns what it printed. Retries once.
   */
  static String sh(AdbManager m, String cmd) { return sh(m, cmd, 20000); }

  static String sh(AdbManager m, String cmd, long timeoutMs) {
    String lastErr = null;
    for (int attempt = 0; attempt < 2; attempt++) {
      AdbStream s = null;
      try {
        s = m.openStream("shell:" + cmd + "; echo " + Diag.END);
        Diag.ReadResult r = Diag.readUntil(s.openInputStream(), Diag.END, timeoutMs);
        if (r.error != null) lastErr = r.error;
        if (r.complete || !r.text.isEmpty()) return r.text;
        if (lastErr == null) lastErr = "no output";
      } catch (Throwable e) {
        lastErr = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
      } finally {
        if (s != null) { try { s.close(); } catch (Throwable e) { Trace.swallow("Activator:293", e); } }
      }
    }
    log("Shell command gave nothing: " + cmd + " (" + lastErr + ")");
    return "";
  }


  /** Drops the connection and opens a new one, for when a stream failure left it unusable. */
  static boolean reconnect(AdbManager m, Context c, int port) {
    try { m.disconnect(); } catch (Throwable e) { Trace.swallow("Activator:303", e); }
    try {
      return port > 0 ? m.connect("127.0.0.1", port) : m.connectTls(c, 12000);
    } catch (Throwable e) {
      log("Reconnect failed: " + e.getClass().getSimpleName() + ": " + e.getMessage());
      return false;
    }
  }

  static String clean(String s) {
    if (s == null) return "";
    String t = s.trim();
    if (t.startsWith("!")) return "unknown";
    return t.isEmpty() ? "unknown" : t;
  }


  /** Reads the phone's state for the diagnostics, reconnecting once if the shell gave nothing. */
  static Diag.Info diagnose(AdbManager m, Context c, int port) {
    // The phone check runs several commands, and "dumpsys account" alone can take ten seconds on a
    // busy phone, so it gets a longer read window than a single command.
    String out = sh(m, Diag.DIAG_SCRIPT, 60000);
    if (out.isEmpty()) {
      log("The shell channel gave nothing. Reconnecting and trying once more ...");
      if (reconnect(m, c, port)) out = sh(m, Diag.DIAG_SCRIPT, 60000);
    }
    Diag.Info d = Diag.parseDiag(out);
    if (out.isEmpty()) { d.failed = true; log("Still nothing from the shell, so some checks are missing."); }
    lastInfo = d;
    return d;
  }

  /** Every extra user the last phone check found, as {line, id, label} ready for a button. */
  static java.util.List<String[]> secondUsers() {
    java.util.List<String[]> out = new java.util.ArrayList<>();
    Diag.Info d = lastInfo;
    if (d == null) return out;
    for (String line : d.userLines) {
      if (!Diag.otherUser(line)) continue;
      out.add(new String[]{line, String.valueOf(Diag.userId(line)), Diag.userLabel(line)});
    }
    return out;
  }

  /**
   * Removes an extra user over the app's own adb shell, then runs the phone check again and prints
   * what the phone says now. Nothing is guessed: if the phone refuses, its own message is in the log.
   */
  static String removeUser(Context c, int id, String label) {
    AdbManager m = null;
    try {
      m = openSession(c);
      if (m == null) return "Could not reach the phone over adb, so user " + id + " was not removed.";
      log("");
      log("Removing user " + id + " (" + label + ") over adb ...");
      String out = sh(m, "pm remove-user " + id).trim();
      log("  pm remove-user " + id + ": " + (out.isEmpty() ? "(no output)" : out.replace("\n", " ")));
      if (!Diag.removedOk(out)) {
        log("  that did not remove it. Stopping the user first, then trying again:");
        String stop = sh(m, "am stop-user " + id).trim();
        log("  am stop-user " + id + ": " + (stop.isEmpty() ? "(no output)" : stop.replace("\n", " ")));
        sleep(800);
        out = sh(m, "pm remove-user " + id).trim();
        log("  pm remove-user " + id + " (second try): " + (out.isEmpty() ? "(no output)" : out.replace("\n", " ")));
      }
      log("  checking the phone again:");
      Diag.Info d = Diag.parseDiag(sh(m, Diag.DIAG_SCRIPT, 60000));
      lastInfo = d;
      logDiag(d);
      boolean gone = true;
      for (String line : d.userLines) if (Diag.otherUser(line) && Diag.userId(line) == id) gone = false;
      if (gone) return "User " + id + " (" + label + ") is gone. The phone check ran again; try ACTIVATE now.";
      return "The phone still lists user " + id + ". Its own message is in the log above; the manual path is Settings > Advanced features > Dual Messenger.";
    } catch (Throwable e) {
      return "Removing the user failed: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
    } finally {
      if (m != null) { try { m.disconnect(); } catch (Throwable ignored) { Trace.swallow("Activator:379", ignored); } }
    }
  }

  static void logDiag(Diag.Info d) {
    StringBuilder sb = new StringBuilder("Phone check:");
    sb.append("\n  users: ").append(d.usersKnown ? String.valueOf(d.userCount) : "could not read");
    for (String u : d.userLines) sb.append("\n    ").append(u);
    if (d.accountKnown) {
      sb.append("\n  accounts: ").append(d.accountCount);
      if (!d.accountTypes.isEmpty()) sb.append(" (types: ").append(Diag.join(d.accountTypes)).append(")");
    } else sb.append("\n  accounts: could not read");
    sb.append("\n  device owner: ").append(d.ownerLine);
    if (!d.accountByUser.isEmpty()) for (String a : d.accountByUser) sb.append("\n    in ").append(a);
    sb.append("\n  profile owner: ").append(d.profileOwner ? d.profileOwnerLine : "none");
    sb.append("\n  advanced protection: ").append(d.advancedProtection);
    sb.append("\n  admin receiver in this APK: ")
      .append(d.receiverPresent == null ? "could not read" : (d.receiverPresent ? "present" : "NOT FOUND"));
    sb.append("\n  device_provisioned=").append(d.provisioned).append("  user_setup_complete=").append(d.setup);
    sb.append("\n  wireless debugging=").append(d.adbWifi).append("  developer options=").append(d.devSettings);
    log(sb.toString());
  }

  /** Reads the last part of the system log and prints the device-policy lines about this attempt. */
  static void logLogcat(AdbManager m) {
    String out = sh(m, "logcat -d -t 600");
    if (out.startsWith("!")) { log("Could not read the system log: " + out.substring(1)); return; }
    LinkedHashSet<String> hits = new LinkedHashSet<>();
    for (String line : out.split("\n")) {
      String t = line.trim();
      if (t.isEmpty()) continue;
      String l = t.toLowerCase();
      if (l.contains("devicepolicy") || l.contains("device owner") || l.contains("deviceowner")
          || l.contains("factoryreset") || l.contains("setdeviceowner")) {
        if (t.length() > 240) t = t.substring(0, 240) + "...";
        hits.add(t);
      }
    }
    if (hits.isEmpty()) { log("The system log has no device-policy lines about this attempt."); return; }
    List<String> list = new ArrayList<>(hits);
    int from = Math.max(0, list.size() - 10);
    log("System log, last " + (list.size() - from) + " device-policy line(s):");
    for (int i = from; i < list.size(); i++) log("  " + list.get(i));
  }


  /**
   * Everything ACTIVATE can learn about the phone without adb, printed before anything is tried.
   * It exists so a refusal is never a mystery: the rules that block set-device-owner are all visible
   * here (accounts, extra users or profiles, an existing owner), even when adb fails.
   */
  static void logPreflight(Context c) {
    log("Phone check, read on the phone itself:");
    try {
      android.os.UserManager um = (android.os.UserManager) c.getSystemService(Context.USER_SERVICE);
      if (um != null) {
        // getUserProfiles() is the part of the user list an app is allowed to see: it covers this
        // user and any work profile or clone attached to it. The full user list comes from adb below.
        java.util.List<android.os.UserHandle> profiles = um.getUserProfiles();
        log("  profiles of this user: " + profiles.size()
          + (profiles.size() > 1 ? "  (a work profile or clone is present, which blocks device owner)" : ""));
      } else log("  profiles of this user: could not read");
    } catch (Throwable e) { log("  profiles of this user: could not read (" + e.getClass().getSimpleName() + ")"); }

    try {
      android.app.admin.DevicePolicyManager d = (android.app.admin.DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
      android.content.ComponentName admin = new android.content.ComponentName(c, AdminReceiver.class);
      log("  this app is device owner now: " + (d != null && d.isDeviceOwnerApp(c.getPackageName())));
      log("  this app's admin component is active: " + (d != null && d.isAdminActive(admin)));
    } catch (Throwable e) { log("  device owner state: could not read (" + e.getClass().getSimpleName() + ")"); }

    try {
      int prov = android.provider.Settings.Global.getInt(c.getContentResolver(), "device_provisioned", -1);
      int setup = android.provider.Settings.Secure.getInt(c.getContentResolver(), "user_setup_complete", -1);
      log("  device_provisioned=" + prov + "  user_setup_complete=" + setup);
    } catch (Throwable e) { log("  provisioned flags: could not read (" + e.getClass().getSimpleName() + ")"); }

    log("  developer options=" + Wireless.devOptions(c) + "  wireless debugging=" + Wireless.isOn(c)
      + "  this app can switch it on by itself=" + Wireless.canWrite(c));
    log("  accounts: read over adb below (Android does not let an app list them without a permission this one does not ask for)");
  }

  /**
   * PAIR only: links this app's key to the phone and stores that fact. Runs on a background thread.
   * Returns true when the phone accepted the pairing.
   */
  static boolean runPair(Context c, int port, String code) {
    final int STEPS = 4;
    log("");
    log("--- PAIR ---");
    if (port <= 0) {
      log("[1/" + STEPS + "] Pairing port: NOT FOUND");
      return fail("the app has not seen the pairing port",
        "Open Settings > Developer options > Wireless debugging, tap 'Pair device with pairing code', wait two seconds, then tap PAIR. You can also type the port shown in that popup.");
    }
    step(1, STEPS, "Pairing port", String.valueOf(port));
    if (code == null || code.trim().isEmpty()) {
      step(2, STEPS, "Pairing code", "NOT ENTERED");
      return fail("no pairing code was entered",
        "Type the 6-digit code shown in the pairing popup, in the notification or in the field on this screen, then tap PAIR.");
    }
    step(2, STEPS, "Pairing code", code.trim().length() + " digits entered");
    try {
      // Pairing must not share a live connection: drop it first, and keep the rest of the app out of
      // adb until pairing is done.
      Adb.suspend();
      AdbManager m = AdbManager.get(c);
      try { m.disconnect(); } catch (Throwable e) { Trace.swallow("Activator:486", e); }
      log("  pairing on 127.0.0.1:" + port + " ...");
      boolean ok = m.pair("127.0.0.1", port, code.trim());
      try { m.disconnect(); } catch (Throwable e) { Trace.swallow("Activator:489", e); }
      step(3, STEPS, "Pairing", ok ? "accepted by the phone" : "refused");
      if (!ok) {
        return fail("the phone refused the pairing",
          "Check that the code matches the popup and that the popup is still open, then tap PAIR again. The pairing port changes every time that popup is opened, so use the port it shows now.");
      }
      setPaired(c, true);
      stopPairingWatch();
      step(4, STEPS, "Saved on this phone", "yes. ACTIVATE reuses it, so the code is never needed again.");
      log("RESULT: paired. Next tap ACTIVATE.");
      return true;
    } catch (Throwable e) {
      step(3, STEPS, "Pairing", "error: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage()));
      return fail("the pairing step threw an error: " + e.getClass().getSimpleName(),
        "Tap PAIR again. If it repeats, tap Copy log and paste it here.");
    } finally {
      Adb.resume();
    }
  }

  /**
   * ACTIVATE: connect with the stored pairing, check the phone, run set-device-owner, and explain
   * any refusal. Safe to repeat. Runs on a background thread. Returns true when Device Owner was granted.
   */
  static boolean runActivate(Context c, int manualPort) {
    final int STEPS = 7;
    log("");
    log("--- ACTIVATE ---");
    // PAIR and ACTIVATE must not run at the same time: the pairing watcher holds its own mDNS
    // listener and the same adb manager, so it is stopped here and adb is taken over for this run.
    stopPairingWatch();
    needAccountsFix = false;
    Adb.suspend();
    try {
      AdbManager m = AdbManager.get(c);
      try { m.disconnect(); } catch (Throwable e) { Trace.swallow("Activator:524", e); }

      logPreflight(c);

      // 1. Wi-Fi
      int ws = Wireless.wifiState(c);
      if (ws == Wireless.WIFI_NO) {
        for (int i = 0; i < 4 && Wireless.wifiState(c) == Wireless.WIFI_NO; i++) sleep(1000);
        ws = Wireless.wifiState(c);
      }
      String ip = Wireless.ip(c);
      String wifiTxt = ws == Wireless.WIFI_YES ? ("connected" + (ip == null ? "" : " (" + ip + ")"))
        : ws == Wireless.WIFI_NO ? "NOT connected. Wireless debugging runs over Wi-Fi, so this may fail; trying anyway"
        : "could not be read. Trying anyway";
      step(1, STEPS, "Wi-Fi", wifiTxt);

      // 2. Developer options and Wireless debugging
      if (!Wireless.devOptions(c)) {
        log("  note: Developer options look off. Android only starts adb when they are on (About phone > Build number, seven taps).");
      }
      boolean canWrite = Wireless.canWrite(c);
      boolean wdOn = Wireless.isOn(c);
      if (!wdOn && canWrite) {
        log("  switching Wireless debugging on ...");
        Wireless.setOn(c, true);
        for (int i = 0; i < 24 && !Wireless.isOn(c); i++) sleep(250);
        wdOn = Wireless.isOn(c);
      }
      step(2, STEPS, "Wireless debugging", (wdOn ? "on" : "off")
        + (canWrite ? " (this app can switch it: yes)" : " (this app cannot switch it on yet)"));
      if (!wdOn && !canWrite) {
        return fail("Wireless debugging is off and this app has no permission to switch it on",
          "Turn it on by hand once: Settings > Developer options > Wireless debugging. Then tap ACTIVATE. From the first successful connection the app can switch it on by itself.");
      }
      if (!wdOn) {
        return fail("Wireless debugging did not stay on",
          "Turn it on in Settings > Developer options > Wireless debugging and tap ACTIVATE again. Android switches it off whenever Wi-Fi drops or the network changes.");
      }

      // 3. Connect port
      int port = manualPort;
      if (port > 0) {
        step(3, STEPS, "Connect port", port + " (typed by hand)");
      } else {
        port = discover(c, canWrite);
        step(3, STEPS, "Connect port", port > 0 ? port + " (found by mDNS)" : "NOT FOUND");
      }
      if (port <= 0) {
        return fail("the phone is not advertising its Wireless debugging port",
          "Open Settings > Developer options > Wireless debugging and read the port there (like 192.168.1.20:37123). Type the number after the colon in the field above and tap ACTIVATE. Turning that switch off and on again also gives a fresh port.");
      }
      connectPort = port;

      // 4. Connection
      boolean conn;
      try {
        conn = m.connect("127.0.0.1", port);
      } catch (io.github.muntashirakon.adb.AdbPairingRequiredException e) {
        setPaired(c, false);
        step(4, STEPS, "Connection", "refused: the phone does not trust this app any more");
        return fail("the phone asks for pairing again",
          "Tap PAIR and type the code from the pairing popup. Android forgets a pairing after 'Revoke USB debugging authorizations' or when Wireless debugging is reset.");
      }
      step(4, STEPS, "Connection", conn ? "connected to 127.0.0.1:" + port : "FAILED to 127.0.0.1:" + port);
      if (!conn) {
        return fail("the phone advertised port " + port + " but the connection was refused",
          "Wireless debugging may have restarted on a new port. Tap ACTIVATE again, or type the current port from the Wireless debugging screen.");
      }

      // 5. The permission that lets the app switch Wireless debugging on by itself
      if (!Wireless.canWrite(c)) {
        String g = sh(m, Wireless.GRANT).trim();
        for (int i = 0; i < 12 && !Wireless.canWrite(c); i++) sleep(250);
        step(5, STEPS, "WRITE_SECURE_SETTINGS", Wireless.canWrite(c) ? "granted"
          : "not granted" + (g.isEmpty() ? " (the shell said nothing)" : " (" + g.replace("\n", " ") + ")"));
      } else {
        step(5, STEPS, "WRITE_SECURE_SETTINGS", "already granted");
      }

      // 6. The phone check
      log("[6/" + STEPS + "] Phone check over adb:");
      Diag.Info d = diagnose(m, c, port);
      logDiag(d);
      List<String[]> early = Diag.blockers(d);
      needAccountsFix = false;
      for (String[] b : early) if (b[0].contains("account")) needAccountsFix = true;
      if (!early.isEmpty()) {
        log("  this will be refused until every one of these is cleared:");
        for (int i = 0; i < early.size(); i++) {
          log("    " + (i + 1) + ") " + early.get(i)[0]);
          log("       what to do: " + early.get(i)[1]);
        }
        log("  running the command anyway so the phone's own message is recorded below.");
      }

      // 7. The command
      log("[7/" + STEPS + "] Command: " + CMD);
      String out = sh(m, CMD).trim();
      log("  raw output: " + (out.isEmpty() ? "(nothing at all: the shell returned no text)" : out.replace("\n", "\n  ")));
      if (out.toLowerCase().contains("success")) return confirmOwner(c, m);

      log("  that form did not succeed. Trying the same command with --user 0:");
      log("  Command: " + CMD_USER0);
      String out2 = sh(m, CMD_USER0).trim();
      log("  raw output: " + (out2.isEmpty() ? "(nothing at all: the shell returned no text)" : out2.replace("\n", "\n  ")));
      if (out2.toLowerCase().contains("success")) return confirmOwner(c, m);

      log("  reading the system log for the phone's own reason ...");
      logLogcat(m);

      String[] v = Diag.afterFailure(d, out + " " + out2);
      if (v[0].contains("account")) needAccountsFix = true;
      String cause = v[0];
      String fix = v != null ? v[1] : null;
      if (fix == null) fix = friendly(out);
      if (fix == null) fix = friendly(out2);
      if (fix == null) {
        fix = "Tap Copy log and paste it here; it has the phone's own message. The same command from a PC over USB shows the full error: adb shell " + CMD;
      }
      return fail(cause, fix + " The pairing is kept, so you will not need the pairing code again.");
    } catch (Throwable e) {
      return fail("the app hit an unexpected error: " + e.getClass().getSimpleName()
          + (e.getMessage() == null ? "" : ": " + e.getMessage()),
        "Tap ACTIVATE again. If it happens again, tap Copy log and paste it here.");
    } finally {
      Adb.resume();
    }
  }

  /** Confirms with the phone that this app really is the device owner, then closes the session. */
  static boolean confirmOwner(Context c, AdbManager m) {
    log("  the command reported success. Confirming with the phone ...");
    String owners = sh(m, "dpm list-owners").trim();
    log("  dpm list-owners: " + (owners.isEmpty() ? "(no output)" : owners.replace("\n", " ")));
    boolean mine = false;
    try {
      android.app.admin.DevicePolicyManager dpm = (android.app.admin.DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
      mine = dpm != null && dpm.isDeviceOwnerApp(c.getPackageName());
    } catch (Throwable e) { Trace.swallow("Activator:662", e); }
    log("  this app reports device owner: " + mine);
    try { m.disconnect(); } catch (Throwable e) { Trace.swallow("Activator:664", e); }
    if (!mine) {
      return fail("the command said success but this app does not see itself as device owner",
        "Close the app completely and open it again. If it still says not active, tap Copy log and paste it here.");
    }
    log("RESULT: Device Owner is active on this phone.");
    log("Wireless debugging is still on; turn it off from this screen when you are done.");
    return true;
  }
}
