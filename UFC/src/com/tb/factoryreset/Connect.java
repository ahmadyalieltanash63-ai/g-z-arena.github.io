package com.tb.factoryreset;

import android.content.Context;
import io.github.muntashirakon.adb.android.AdbMdns;
import java.net.InetAddress;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * The foundation everything else stands on: a shell identity on this tablet, with no computer.
 *
 * Every feature that touches the screen (snap points, macros, recoil, smoothing, the combined press,
 * the joystick) sends an injected touch, and Android only lets the shell user inject. So this is
 * step one, and it is the one step that needs him: turn Wireless debugging on, tap "Pair device with
 * pairing code", type the six digits once. After that the app talks to the tablet's own adbd over
 * localhost as an ordinary adb client, and the pairing is kept.
 *
 * Nothing here bypasses an Android check. When the tablet refuses, its own words are printed.
 */
final class Connect {

  private Connect() {}

  static final String PAIR_SERVICE = AdbMdns.SERVICE_TYPE_TLS_PAIRING;
  static final String CONNECT_SERVICE = AdbMdns.SERVICE_TYPE_TLS_CONNECT;

  /** Ports the tablet advertises, found over mDNS. Zero means not found yet. */
  static volatile int pairingPort = 0;
  static volatile int connectPort = 0;
  /** Typed by hand: the port from the Wireless debugging screen, or a PC that ran "adb tcpip". */
  static volatile String manualHost = "";
  static volatile int manualPort = 0;

  private static AdbMdns pmd, cmd;
  private static android.net.wifi.WifiManager.MulticastLock lock;

  private static final StringBuilder OUT = new StringBuilder();

  static String out() { synchronized (OUT) { return OUT.toString(); } }
  static void clearOut() { synchronized (OUT) { OUT.setLength(0); } }

  private static volatile java.io.File FILE;

  /** Where the report is written as it runs, so a long report never depends on pasting. */
  static java.io.File reportFile(Context c) { return new java.io.File(c.getFilesDir(), "self-test.txt"); }
  static String reportPath(Context c) { return reportFile(c).getAbsolutePath(); }

  /** Writes a report he already has on screen to the same file, so "Save report" works too. */
  static String writeReport(Context c, String text) {
    java.io.File f = reportFile(c);
    try (java.io.FileOutputStream o = new java.io.FileOutputStream(f, false)) {
      o.write((text == null ? "" : text).getBytes("UTF-8"));
      return f.getAbsolutePath() + " (" + f.length() + " bytes)";
    } catch (Throwable e) {
      return "could not be written: " + why(e);
    }
  }

  /**
   * One line to the screen's own box, to the activation log and to the report file. The file is
   * appended line by line while the test runs, so even a step that never answers leaves everything
   * before it on disk.
   */
  static void say(String s) {
    synchronized (OUT) {
      OUT.append(s).append('\n');
      if (OUT.length() > 200000) OUT.delete(0, OUT.length() - 150000);
    }
    Activator.log(s);
    java.io.File f = FILE;
    if (f != null) {
      try (java.io.FileOutputStream o = new java.io.FileOutputStream(f, true)) {
        o.write((s + "\n").getBytes("UTF-8"));
      } catch (Throwable e) {
        Trace.swallow("Connect:file", e);
      }
    }
  }

  /** One section of the report. */
  interface Body { void run() throws Throwable; }

  /**
   * Runs one section with its own time budget on its own thread. A section that throws prints the
   * exception class and message; a section that does not answer in time is named and the report moves
   * on, so nothing can cut the report short.
   */
  private static void step(String title, long budgetMs, final Body body) {
    say("");
    say(title);
    final Throwable[] err = new Throwable[1];
    final java.util.concurrent.atomic.AtomicBoolean done = new java.util.concurrent.atomic.AtomicBoolean(false);
    Thread t = new Thread(() -> {
      try { body.run(); } catch (Throwable e) { err[0] = e; }
      done.set(true);
    }, "selftest");
    t.setDaemon(true);
    t.start();
    long end = System.currentTimeMillis() + budgetMs;
    while (System.currentTimeMillis() < end && !done.get()) sleep(100);
    if (!done.get()) {
      say("   no answer within " + (budgetMs / 1000) + "s. This step is still running in the background; the report continues without it.");
    } else if (err[0] != null) {
      say("   this step threw " + why(err[0]));
    }
  }

  static String why(Throwable e) {
    if (e == null) return "unknown";
    String m = e.getMessage();
    return e.getClass().getSimpleName() + (m == null || m.trim().isEmpty() ? "" : ": " + m);
  }

  static void sleep(long ms) {
    try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
  }

  /**
   * Listens for both services at once: the pairing port (only there while the pairing popup is open)
   * and the connect port. The pairing port changes every time that popup is opened, which is why it is
   * discovered rather than remembered.
   */
  static synchronized void findPorts(Context c, long ms) {
    stopWatches();
    // Samsung and other OEM Wi-Fi power saving drop multicast frames, and mDNS is multicast. The lock
    // is held only while discovery runs and released when it stops.
    try {
      android.net.wifi.WifiManager wm = (android.net.wifi.WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
      if (wm != null) {
        lock = wm.createMulticastLock("tbfr-mdns");
        lock.setReferenceCounted(false);
        lock.acquire();
      }
    } catch (Throwable e) {
      say("The multicast lock could not be taken (" + why(e) + "), so discovery may come back empty on a Wi-Fi that drops multicast.");
    }
    pairingPort = 0;
    connectPort = 0;
    try {
      pmd = new AdbMdns(c.getApplicationContext(), PAIR_SERVICE, new AdbMdns.OnAdbDaemonDiscoveredListener() {
        @Override public void onPortChanged(InetAddress host, int port) { if (port > 0) pairingPort = port; }
      });
      pmd.start();
    } catch (Throwable e) {
      say("Looking for the pairing port could not start: " + why(e) + ". Type the port from the popup instead.");
      pmd = null;
    }
    try {
      cmd = new AdbMdns(c.getApplicationContext(), CONNECT_SERVICE, new AdbMdns.OnAdbDaemonDiscoveredListener() {
        @Override public void onPortChanged(InetAddress host, int port) { if (port > 0) connectPort = port; }
      });
      cmd.start();
    } catch (Throwable e) {
      say("Looking for the connect port could not start: " + why(e) + ". Type the port from Wireless debugging instead.");
      cmd = null;
    }
    long end = System.currentTimeMillis() + Math.max(1500, ms);
    while (System.currentTimeMillis() < end && (pairingPort <= 0 || connectPort <= 0)) sleep(200);
    say("Pairing port: " + (pairingPort > 0 ? String.valueOf(pairingPort) : "not advertised")
      + "   Connect port: " + (connectPort > 0 ? String.valueOf(connectPort) : "not advertised"));
  }

  /** Android 13 and newer need NEARBY_WIFI_DEVICES before NsdManager finds anything at all. */
  static boolean canDiscover(Context c) {
    try {
      if (android.os.Build.VERSION.SDK_INT < 33) return true;
      return c.checkSelfPermission("android.permission.NEARBY_WIFI_DEVICES") == android.content.pm.PackageManager.PERMISSION_GRANTED;
    } catch (Throwable e) {
      return false;
    }
  }

  /** One line for the screen and the self test: whether discovery is allowed, and what to do if not. */
  static String permissionLine(Context c) {
    if (canDiscover(c)) return "Nearby Wi-Fi devices permission: granted, so the tablet's ports can be read.";
    return "Nearby Wi-Fi devices permission: NOT granted. Android 13 and newer return nothing from port discovery without it, "
      + "so FIND PORTS may find nothing; the port fields below still work, and the tablet shows both ports on its Wireless debugging screen.";
  }

  static synchronized void stopWatches() {
    if (pmd != null) { try { pmd.stop(); } catch (Throwable e) { Trace.swallow("Connect:pmd", e); } pmd = null; }
    if (cmd != null) { try { cmd.stop(); } catch (Throwable e) { Trace.swallow("Connect:cmd", e); } cmd = null; }
    if (lock != null) { try { if (lock.isHeld()) lock.release(); } catch (Throwable e) { Trace.swallow("Connect:lock", e); } lock = null; }
  }

  static boolean watching() { return pmd != null || cmd != null; }

  /** The addresses to try, in order: what he typed, then localhost, then the tablet's own Wi-Fi address. */
  static List<String> hosts(Context c) {
    List<String> h = new ArrayList<>();
    String typed = manualHost == null ? "" : manualHost.trim();
    if (!typed.isEmpty()) h.add(typed);
    if (!h.contains("127.0.0.1")) h.add("127.0.0.1");
    String ip = Wireless.ip(c);
    if (ip != null && !ip.trim().isEmpty() && !h.contains(ip.trim())) h.add(ip.trim());
    return h;
  }

  /**
   * Pairs once with the six-digit code. Tries each address in turn and prints what each one said.
   * The pairing must not share a live session, so the app's adb is taken over for this run.
   */
  static boolean pair(Context c, int port, String code) {
    int p = port > 0 ? port : pairingPort;
    if (p <= 0) {
      say("Pairing: no port. Open Settings > Developer options > Wireless debugging, tap 'Pair device with pairing code', then press FIND PORTS (or type the port it shows).");
      return false;
    }
    if (code == null || code.trim().isEmpty()) {
      say("Pairing: no code typed. The six digits are in the pairing popup; they are only needed this once.");
      return false;
    }
    say("Pairing with the code, on port " + p + " ...");
    Adb.suspend();
    try {
      AdbManager m;
      try { m = AdbManager.get(c); } catch (Throwable e) { say("  the app's adb key could not be prepared: " + why(e)); return false; }
      try { m.disconnect(); } catch (Throwable e) { Trace.swallow("Connect:pair.disconnect", e); }
      for (String h : hosts(c)) {
        try {
          boolean ok = m.pair(h, p, code.trim());
          say("  pair " + h + ":" + p + " -> " + (ok ? "accepted by the tablet" : "refused"));
          if (ok) {
            Activator.setPaired(c, true);
            say("Paired. The tablet keeps this key, so the code is never needed again.");
            return true;
          }
        } catch (Throwable e) {
          say("  pair " + h + ":" + p + " -> " + why(e));
        }
      }
      say("Pairing did not go through. The usual reasons: the popup closed (the port changes when it reopens), a wrong digit, or the tablet is on another Wi-Fi network than the one it advertises on.");
      return false;
    } finally {
      Adb.resume();
    }
  }

  /** Connects with the stored pairing. Leaves the session open for the rest of the app. */
  static boolean connect(Context c, int port) {
    int p = port > 0 ? port : connectPort;
    if (p <= 0) p = manualPort;
    if (p <= 0) {
      say("Connect: no port. Wireless debugging shows one (like 192.168.1.20:37123); type the number after the colon.");
      return false;
    }
    manualPort = p;
    say("Connecting on port " + p + " ...");
    Adb.suspend();
    boolean done = false;
    try {
      AdbManager m;
      try { m = AdbManager.get(c); } catch (Throwable e) { say("  the app's adb key could not be prepared: " + why(e)); return false; }
      try { m.disconnect(); } catch (Throwable e) { Trace.swallow("Connect:connect.disconnect", e); }
      for (String h : hosts(c)) {
        try {
          boolean ok = m.connect(h, p);
          say("  connect " + h + ":" + p + " -> " + (ok ? "connected" : "refused"));
          if (ok) { Adb.adopt(m); done = true; break; }
        } catch (Throwable e) {
          say("  connect " + h + ":" + p + " -> " + why(e));
        }
      }
    } finally {
      Adb.resume();
    }
    if (!done) {
      say("No address answered. If the tablet has never paired with this app, pair first; if it has, Wireless debugging may have restarted on a new port.");
      return false;
    }
    say("Connected. This is the shell identity every touch feature needs.");
    return true;
  }

  private static String shOut(Context c, String cmd) {
    AdbManager m = Adb.get(c);
    if (!Shell.ready(m)) {
      return "(no shell: " + (Adb.lastError == null || Adb.lastError.isEmpty() ? "no adb session and no Shizuku" : Adb.lastError) + ")";
    }
    try {
      String r = Shell.run(m, cmd).trim();
      return r.isEmpty() ? "(no output)" : r.replace("\n", " | ");
    } catch (Throwable e) {
      return "(failed: " + why(e) + ")";
    }
  }

  static String version(Context c) {
    try {
      android.content.pm.PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
      return pi.versionName + " (" + pi.getLongVersionCode() + ")";
    } catch (Throwable e) {
      return "unknown";
    }
  }

  /**
   * RUN SELF TEST: every step of the foundation, in order, each with the tablet's own words, as one
   * text he can copy and send in a single message. Every step is wrapped, every step prints at least
   * one line, and the whole thing is written to a file as it runs, so no step can cut it short.
   */
  static String selfTest(Context c, int port, final String code) {
    clearOut();
    FILE = reportFile(c);
    try (java.io.FileOutputStream o = new java.io.FileOutputStream(FILE, false)) { o.write("".getBytes("UTF-8")); }
    catch (Throwable e) { say("The report file could not be opened (" + why(e) + "); the text below is still complete."); }

    say("TAB UNLOCKER MDM - SELF TEST");
    say("app " + c.getPackageName() + " " + version(c));
    say("tablet: " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL
      + ", Android " + android.os.Build.VERSION.RELEASE + " (API " + android.os.Build.VERSION.SDK_INT + ")");
    say("when: " + new SimpleDateFormat("d MMM yyyy, HH:mm:ss", Locale.US).format(new Date()));
    say("this report is written to " + FILE.getAbsolutePath() + " as it runs.");

    step("1. Wireless debugging", 20000, () -> {
      say("   developer options: " + (Wireless.devOptions(c) ? "on" : "off"));
      say("   wireless debugging: " + (Wireless.isOn(c) ? "on" : "off"));
      say("   this app may switch it on by itself: " + (Wireless.canWrite(c) ? "yes" : "no"));
      say("   wi-fi: " + (Wireless.wifiConnected(c) ? "connected" + (Wireless.ip(c) == null ? "" : " (" + Wireless.ip(c) + ")") : "not connected"));
    });

    step("2. Ports (mDNS)", 30000, () -> {
      say("   " + permissionLine(c));
      say("   looking for both services now ...");
      findPorts(c, 7000);
    });

    step("3. Pairing on record", 15000, () -> {
      say("   paired before: " + (Activator.isPaired(c) ? "yes, " + Activator.pairedWhen(c) : "no"));
    });

    step("4. Pair now", 90000, () -> {
      if (code == null || code.trim().isEmpty()) {
        say("   skipped: no code typed in the box. Type the six digits from the pairing popup to test pairing.");
        return;
      }
      pair(c, pairingPort, code);
    });

    step("5. Connect", 75000, () -> {
      connect(c, port);
    });

    step("6. The shell itself", 45000, () -> {
      say("   id: " + shOut(c, "id"));
      say("   getprop ro.product.model: " + shOut(c, "getprop ro.product.model"));
    });

    step("7. Touch gate (block_untrusted_touches)", 40000, () -> {
      say("   " + TouchGate.setOff(c));
      say("   " + TouchGate.info(c));
    });

    step("8. The helper (the process that injects)", 200000, () -> {
      say("   starting the helper now ...");
      String rep = MappingBridge.start(c);
      int lines = 0;
      for (String ln : rep.split("\n")) {
        if (ln.trim().isEmpty()) continue;
        say("   " + ln);
        lines++;
      }
      if (lines == 0) say("   the helper start returned no text at all.");
      AdbManager m = Adb.get(c);
      say("   pid: " + (Shell.ready(m) ? emptyTo(MappingBridge.pidOf(m), "no helper process found") : "cannot be read: " + Adb.lastError));
      say("   port: " + MappingBridge.PORT);
      say("   listening on that port: " + (Shell.ready(m) ? emptyTo(MappingBridge.listening(m), "nothing is listening on " + MappingBridge.PORT) : "cannot be read"));
      say("   ping: " + MappingBridge.pingLine());
      say("   state: " + MappingBridge.helperState(c));
      say("   what the helper itself wrote: " + emptyTo(MappingBridge.logTail(c, 8), "(nothing)"));
    });

    step("9. One tap at the centre of the screen", 40000, () -> {
      android.util.DisplayMetrics dm = c.getResources().getDisplayMetrics();
      int x = dm.widthPixels / 2, y = dm.heightPixels / 2;
      say("   screen: " + dm.widthPixels + " x " + dm.heightPixels + " pixels");
      say("   command: input tap " + x + " " + y);
      String r = shOut(c, "input tap " + x + " " + y + "; echo exit=$?");
      say("   the shell answered: " + r);
      say("   what that proves: the shell accepted the tap command. Whether the touch visibly landed can only be seen on the screen.");
    });

    step("10. Shizuku (the second road to the same shell)", 20000, () -> {
      String rep = ShizukuState.report(c);
      int n = 0;
      for (String ln : rep.split("\n")) { if (ln.trim().isEmpty()) continue; say("   " + ln); n++; }
      if (n == 0) say("   Shizuku reported nothing at all.");
    });

    step("11. Which route touches take", 25000, () -> {
      say("   " + Injector.name(c));
      say("   adb session now: " + (Adb.connected() ? "connected" : "not connected")
        + (Adb.lastError == null || Adb.lastError.isEmpty() ? "" : " (" + Adb.lastError + ")"));
    });

    say("");
    say("END OF SELF TEST");
    say("saved to " + FILE.getAbsolutePath());
    stopWatches();
    return out();
  }

  /** The shell identity in one line, or the reason there is none. */
  static String identity(Context c) {
    AdbManager m = Adb.get(c);
    if (!Shell.ready(m)) {
      return "id: no shell yet - " + (Adb.lastError == null || Adb.lastError.isEmpty() ? "no adb session and no Shizuku" : Adb.lastError);
    }
    return "id: " + emptyTo(shOut(c, "id"), "(the shell gave no output)");
  }

  /** Forgets the pairing on this app's side and drops the session. Android keeps its own copy of the key. */
  static String forget(Context c) {
    Activator.setPaired(c, false);
    Adb.drop();
    try {
      AdbManager m = AdbManager.get(c);
      try { m.disconnect(); } catch (Throwable e) { Trace.swallow("Connect:forget.disconnect", e); }
    } catch (Throwable e) {
      Trace.swallow("Connect:forget", e);
    }
    return "The pairing is forgotten in this app. Android still remembers the key it accepted until Wireless debugging is reset or its authorisations are revoked, so the next PAIR makes a fresh one.\n"
      + "The app's adb session was dropped too, so nothing is connected now.";
  }

  /** Stops the helper and reads the process list before and after, so the answer is the tablet's. */
  static String stopHelper(Context c) {
    try {
      AdbManager m = Adb.get(c);
      if (!Shell.ready(m)) return "The helper cannot be stopped: there is no shell (" + (Adb.lastError == null || Adb.lastError.isEmpty() ? "no adb session and no Shizuku" : Adb.lastError) + ").";
      String before = emptyTo(MappingBridge.pidOf(m), "no helper process found");
      Shell.run(m, "killall -9 tbfrhelper 2>/dev/null; true");
      sleep(500);
      String after = emptyTo(MappingBridge.pidOf(m), "no helper process found");
      return "pid before: " + before + "\npid after: " + after;
    } catch (Throwable e) {
      return "Stopping the helper threw " + why(e);
    }
  }

  /** One tap at the centre of the screen, its exit code, and what that proves. */
  static String touchTest(Context c) {
    StringBuilder sb = new StringBuilder();
    try {
      android.util.DisplayMetrics dm = c.getResources().getDisplayMetrics();
      int x = dm.widthPixels / 2, y = dm.heightPixels / 2;
      sb.append("screen: ").append(dm.widthPixels).append(" x ").append(dm.heightPixels).append(" pixels\n");
      sb.append("command: input tap ").append(x).append(' ').append(y).append('\n');
      sb.append("the shell answered: ").append(shOut(c, "input tap " + x + " " + y + "; echo exit=$?")).append('\n');
      sb.append("what that proves: the shell accepted the tap command. Whether the touch visibly landed can only be seen on the screen.\n");
      sb.append("route for touches now: ").append(Injector.name(c));
    } catch (Throwable e) {
      sb.append("the touch test threw ").append(why(e));
    }
    return sb.toString();
  }

  /** The five permissions this app needs, each read from the tablet now, never remembered. */
  static String permissions(Context c) {
    StringBuilder sb = new StringBuilder();
    sb.append("Nearby Wi-Fi devices (reading the tablet's ports): ").append(canDiscover(c) ? "granted" : "NOT granted").append('\n');
    boolean overlay;
    try { overlay = android.provider.Settings.canDrawOverlays(c); } catch (Throwable e) { overlay = false; }
    sb.append("Display over other apps (the panel, the crosshair, the snap handles): ").append(overlay ? "allowed" : "NOT allowed").append('\n');
    boolean notif;
    try {
      android.app.NotificationManager nm = (android.app.NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
      notif = nm != null && nm.areNotificationsEnabled();
    } catch (Throwable e) { notif = false; }
    sb.append("Notifications (the pairing prompt and the running notice): ").append(notif ? "allowed" : "NOT allowed").append('\n');
    boolean batt;
    try {
      android.os.PowerManager pm = (android.os.PowerManager) c.getSystemService(Context.POWER_SERVICE);
      batt = pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
    } catch (Throwable e) { batt = false; }
    sb.append("Battery exemption (Android will not freeze the app in the background): ").append(batt ? "granted" : "NOT granted").append('\n');
    sb.append("WRITE_SECURE_SETTINGS (the app may switch Wireless debugging on by itself): ").append(Wireless.canWrite(c) ? "granted" : "NOT granted");
    return sb.toString();
  }

  /** The address order CONNECT will try, in the tablet's own terms. */
  static String addressOrder(Context c) {
    StringBuilder sb = new StringBuilder();
    List<String> h = hosts(c);
    for (int i = 0; i < h.size(); i++) {
      sb.append(i + 1).append(". ").append(h.get(i));
      if (i == 0 && !manualHost.trim().isEmpty()) sb.append("  (typed by hand)");
      else if (h.get(i).equals("127.0.0.1")) sb.append("  (the tablet talking to itself)");
      else sb.append("  (the tablet's Wi-Fi address)");
      sb.append('\n');
    }
    return sb.toString().trim();
  }

  private static String emptyTo(String s, String fallback) {
    return s == null || s.trim().isEmpty() ? fallback : s.trim();
  }
}
