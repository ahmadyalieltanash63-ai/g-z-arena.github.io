package com.tb.factoryreset;

import android.content.Context;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * The app's end of the keyboard and mouse bridge. It starts InputHelper as the shell user over the
 * app's own wireless-debugging session, connects to it on loopback, and keeps that connection open so
 * every key press and mouse move is a socket line, not a new adb command.
 */
final class MappingBridge {
  static final int PORT = 47120;
  static final String HELPER_LOG = "/data/local/tmp/tbfr_helper.log";
  private static volatile Socket sock;
  private static volatile PrintWriter out;
  private static volatile boolean running;
  static volatile String lastError = "";
  /** Called on the reader thread for every key event the helper forwards in edit mode. */
  static volatile KeySink keySink;

  interface KeySink { void onKey(int code, boolean down); }

  private MappingBridge() {}

  static boolean running() { return running && out != null; }

  /**
   * Starts the helper and connects, one visible step at a time. Every step prints what it found in the
   * phone's own words, so a failure says where it stopped instead of only "it did not answer".
   */
  /** The last step-by-step report, kept so a screen can show it again. */
  static volatile String lastReport = "";
  /** The helper's last answer to PING or TEST, kept so a screen can show it. */
  static volatile String lastAck = "";
  private static final StringBuilder LIVE = new StringBuilder();

  /** The report as it is being written, so a screen can show each step while it happens. */
  static String liveReport() {
    try { return LIVE.toString(); } catch (Throwable e) { Trace.swallow("bridge.live", e); return ""; }
  }

  static String start(Context c) {
    String r = startSteps(c);
    lastReport = r;
    for (String ln : r.split("\n")) Trace.step("bridge: " + ln);
    return r;
  }

  private static String startSteps(Context c) {
    if (running()) return "The bridge is already connected.";
    stop();
    StringBuilder sb = LIVE;
    sb.setLength(0);

    AdbManager m = Adb.get(c);
    if (!Shell.ready(m)) {
      sb.append("1. adb session: none (").append(Adb.lastError).append(")\n");
      sb.append("   Opening one ...\n");
      m = Activator.openSession(c);
      if (m == null) {
        sb.append("   Could not open one: ").append(Adb.lastError).append("\n");
        sb.append("   Nothing else can run without it. Press ACTIVATE ALL, then try again.\n");
        lastError = "no adb session";
        return sb.toString();
      }
      sb.append("   adb session opened.\n");
    } else {
      sb.append("1. adb session: connected.\n");
    }

    sb.append("2. Wireless debugging: ").append(Wireless.isOn(c) ? "on" : "off")
      .append(", this app may switch it on by itself: ").append(Wireless.canWrite(c) ? "yes" : "no").append(".\n");

    String apk = Shell.run(m, "pm path " + c.getPackageName()).trim();
    int i = apk.indexOf(':');
    String path = i >= 0 ? apk.substring(i + 1).trim() : "";
    if (path.isEmpty()) {
      sb.append("3. The app's own apk: not found (pm path said ").append(apk.replace('\n', ' ')).append(").\n");
      lastError = "apk path not found";
      return sb.toString();
    }
    String apkInfo = Shell.run(m, "ls -l " + path + " 2>&1").trim().replace('\n', ' ');
    String apkHead = Shell.run(m, "head -c 4 " + path + " 2>/dev/null | od -c | head -1").trim();
    sb.append("3. The app's own apk: ").append(path).append("\n   ").append(apkInfo)
      .append(apkHead.isEmpty() ? "" : "\n   first bytes: " + apkHead).append("\n");

    String old = pidOf(m);
    // pkill -f used to be the way this was done, and the pattern matched the shell running the pkill
    // itself, so the command could kill its own parent and never reach the start line. The scan below
    // reads /proc directly and cannot match its own command line.
    Shell.run(m, "killall -9 tbfrhelper 2>/dev/null; true");
    Shell.run(m, SCAN_PIDS + " | while read p; do kill -9 $p 2>/dev/null; done; true");
    sleepQuiet(400);
    sb.append("4. Old helper: ").append(old.isEmpty() ? "none was running" : "pid " + old + ", stopped now").append(".\n");

    // Android 12 and newer drop an injected touch that lands in another app unless this global is 0.
    // It is set here, at the moment the helper starts, and the value is read back, so a silent drop
    // can never be mistaken for a broken injector.
    sb.append("4.1 Touch gate: ").append(TouchGate.setOff(c)).append("\n");

    // The dex taken out of our own apk and left in /data/local/tmp is tried first: that is the form
    // that is known to work on this device class, and it removes two questions at once, whether an
    // installed apk may be a classpath and whether a compressed classes.dex inside it can be read.
    String dexLine = HelperDex.prepare(m, path);
    boolean hasDex = dexLine.startsWith("written from the apk:");
    sb.append("4.2 The helper's dex: ").append(dexLine).append("\n");

    boolean hasSetsid = !Shell.run(m, "command -v setsid 2>/dev/null").trim().isEmpty();
    String klass = "com.tb.factoryreset.InputHelper";
    final String TMPAPK = "/data/local/tmp/tbfr_helper.apk";
    java.util.List<String> ways = new java.util.ArrayList<>();
    java.util.List<String> labels = new java.util.ArrayList<>();
    java.util.List<String> classpaths = new java.util.ArrayList<>();
    String detach = hasSetsid ? "setsid nohup " : "nohup ";
    if (hasDex) {
      ways.add(detach + "app_process -Djava.class.path=" + HelperDex.DEX + " --nice-name=tbfrhelper /data/local/tmp " + klass + " " + PORT);
      labels.add("app_process against the dex taken out of our apk, named tbfrhelper" + (hasSetsid ? ", detached with setsid" : ""));
      classpaths.add(HelperDex.DEX);
      ways.add(detach + "app_process -Djava.class.path=" + HelperDex.DEX + " /data/local/tmp " + klass + " " + PORT);
      labels.add("app_process against the dex taken out of our apk, unnamed");
      classpaths.add(HelperDex.DEX);
    }
    ways.add(detach + "app_process -Djava.class.path=" + path + " --nice-name=tbfrhelper /data/local/tmp " + klass + " " + PORT);
    labels.add("app_process, the installed apk as its classpath, named tbfrhelper");
    classpaths.add(path);
    ways.add(detach + "app_process -Djava.class.path=" + path + " /system/bin " + klass + " " + PORT);
    labels.add("app_process, the installed apk as its classpath");
    classpaths.add(path);
    ways.add(detach + "app_process /system/bin " + klass + " " + PORT);
    labels.add("app_process with CLASSPATH in the environment");
    classpaths.add(path);
    // The same apk copied to /data/local/tmp, which the shell user always has read access to, even
    // after an update moved the installed path.
    String copied = Shell.run(m, "cp -f " + path + " " + TMPAPK + " 2>&1; ls -l " + TMPAPK + " 2>&1").trim().replace('\n', ' ');
    boolean hasCopy = copied.contains(TMPAPK) && !copied.contains("No such file");
    if (hasCopy) {
      ways.add(detach + "app_process -Djava.class.path=" + TMPAPK + " --nice-name=tbfrhelper /data/local/tmp " + klass + " " + PORT);
      labels.add("app_process, a copy of the apk in /data/local/tmp");
      classpaths.add(TMPAPK);
    } else {
      sb.append("4.3 A copy of the apk in /data/local/tmp could not be made: ").append(copied).append("\n");
    }
    String pid = "";
    for (int w = 0; w < ways.size(); w++) {
      // The exact string this way runs. It is printed before anything else, so the report says what
      // was run rather than what was meant to be run.
      String full = "CLASSPATH=" + classpaths.get(w) + " " + ways.get(w);
      sb.append("5.").append(w + 1).append(" Starting it: ").append(labels.get(w)).append(".\n");
      sb.append("     Command: ").append(full).append("\n");
      // One foreground run of the same command: its exit code and its own first lines are the whole
      // point. 124 means the three seconds ran out while it was still up, which is what a listening
      // helper looks like; 0 means it exited by itself; anything else is a real failure.
      String fg = "";
      try {
        fg = Shell.run(m, "timeout 3 " + full + " 2>&1; echo rc=$?", 14000).trim();
      } catch (Throwable e) {
        fg = "the shell call itself failed: " + e.getClass().getSimpleName();
      }
      String rc = "";
      int ri = fg.lastIndexOf("rc=");
      if (ri >= 0) { rc = fg.substring(ri + 3).trim(); fg = fg.substring(0, ri).trim(); }
      sb.append("     3-second run, exit code ").append(rc.isEmpty() ? "not reported" : rc)
        .append(rc.equals("124") ? " (still running when the 3 seconds ran out, which is what a helper that is listening looks like)"
          : rc.equals("0") ? " (it exited by itself straight away, so it never stayed up)"
          : rc.isEmpty() ? " (the shell did not report one)"
          : " (it failed)").append(":\n");
      if (fg.isEmpty()) sb.append("       it printed nothing.\n");
      else for (String ln : head(fg, 8)) sb.append("       | ").append(ln).append("\n");
      // Then the detached start the app actually uses, and what the shell said when it launched it.
      String cmd = "rm -f " + HELPER_LOG + "; " + full + " >" + HELPER_LOG + " 2>&1 &";
      String said = "";
      try {
        said = Shell.run(m, cmd + " echo detached-rc=$?", 14000).trim().replace('\n', ' ');
      } catch (Throwable e) {
        said = "the shell call itself failed: " + e.getClass().getSimpleName();
      }
      sb.append("     Started detached; the shell said: ").append(said.isEmpty() ? "nothing" : said).append("\n");
      for (int k = 0; k < 10 && pid.isEmpty(); k++) { sleepQuiet(250); pid = pidOf(m); }
      String lg = logTail(c, 8);
      sb.append("     After 2.5 s: process ").append(pid.isEmpty() ? "not running" : "pid " + pid)
        .append(", port ").append(listening(m).isEmpty() ? "nothing listening" : "listening").append(".\n");
      sb.append("     It wrote: ").append(lg.isEmpty() ? "nothing, so it never ran" : lg).append("\n");
      if (!pid.isEmpty() || !lg.isEmpty()) break;
    }

    if (pid.isEmpty() && logTail(c, 2).isEmpty()) {
      // One direct run, heard in the phone's own words: if this prints the listening line the
      // invocation is fine and only the detaching is wrong; if it prints an error, that is the fault.
      sb.append("5.4 One direct run, to hear it (three seconds):\n");
      String direct = Shell.run(m, "timeout 3 app_process -Djava.class.path=" + classpaths.get(0)
        + " /data/local/tmp " + klass + " " + PORT + " 2>&1", 9000);
      sb.append("     ").append(direct.trim().replace('\n', ' ')).append("\n");
    }

    String listen = listening(m);
    sb.append("6. Port ").append(PORT).append(": ").append(listen.isEmpty() ? "nothing is listening" : "listening").append(".\n");
    // A separate line, so "the process started" and "the helper answered" are never the same claim.
    sb.append("6.1 Ping: ").append(pingLine()).append("\n");
    String log = logTail(c, 6);
    if (!log.isEmpty()) sb.append("7. It wrote: ").append(log).append("\n");

    for (int attempt = 0; attempt < 12; attempt++) {
      try {
        Socket so = new Socket();
        so.connect(new InetSocketAddress("127.0.0.1", PORT), 600);
        sock = so;
        out = new PrintWriter(so.getOutputStream(), true);
        final BufferedReader in = new BufferedReader(new InputStreamReader(so.getInputStream()));
        String ready = in.readLine();
        running = true;
        Thread t = new Thread(() -> {
          try {
            String line;
            while ((line = in.readLine()) != null) {
              if (line.startsWith("KEY ")) {
                String[] f = line.split(" ");
                if (f.length >= 3 && keySink != null) {
                  try { keySink.onKey(Integer.parseInt(f[1]), f[2].equals("down")); } catch (Throwable ignored) { Trace.swallow("MappingBridge:key", ignored); }
                }
              } else if (line.startsWith("ERR ")) {
                lastError = line.substring(4);
              } else if (line.startsWith("TESTED") || line.startsWith("PONG") || line.startsWith("DIAG") || line.startsWith("OK ")) {
                lastAck = line;
              }
            }
          } catch (Throwable ignored) { Trace.swallow("MappingBridge.reader", ignored); }
          running = false;
          Trace.step("bridge: the helper connection ended");
        }, "bridge-read");
        t.setDaemon(true);
        t.start();
        sb.append("8. Connect: connected. ").append(ready == null ? "The helper said nothing." : ready).append("\n");
        sb.append("8.1 Ping: ").append(pingLine()).append("\n");
        lastError = "";
        return sb.toString();
      } catch (Throwable e) {
        lastError = e.getClass().getSimpleName();
        sleepQuiet(300);
      }
    }
    sb.append("8. Connect: ").append(lastError).append(" on 127.0.0.1:").append(PORT).append(".\n");
    String log2 = logTail(c, 10);
    if (!log2.isEmpty()) sb.append("   It wrote: ").append(log2).append("\n");
    sb.append("   Process now: ").append(pidOf(m).isEmpty() ? "gone" : "still running").append(".\n");
    return sb.toString();
  }

  /**
   * Every process whose command line carries the helper's class name, read from /proc. The pattern is
   * written with a bracket so this scan never matches the shell that is running it, and it does not
   * depend on the process name being pidof-friendly (app_process is what the kernel calls it).
   */
  static final String SCAN_PIDS =
    "for d in /proc/[0-9]*; do tr '\\0' ' ' < $d/cmdline 2>/dev/null | grep -q '[c]om.tb.factoryreset.InputHelper' && echo ${d#/proc/}; done";

  /** The first n lines of a block of output, each on its own line. */
  private static java.util.List<String> head(String text, int n) {
    java.util.ArrayList<String> out = new java.util.ArrayList<>();
    for (String ln : text.split("\n")) {
      if (out.size() >= n) break;
      String t = ln.trim();
      if (!t.isEmpty()) out.add(t);
    }
    return out;
  }

  /**
   * Did the helper answer a ping? Asked on a fresh connection with a short timeout, so the answer
   * comes from the helper itself and not from the socket the app already holds.
   */
  static String pingLine() {
    long t0 = System.currentTimeMillis();
    Socket so = new Socket();
    try {
      so.connect(new InetSocketAddress("127.0.0.1", PORT), 800);
      so.setSoTimeout(1500);
      java.io.PrintWriter w = new java.io.PrintWriter(so.getOutputStream(), true);
      java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(so.getInputStream()));
      String first = r.readLine();
      w.println("PING");
      String answer = r.readLine();
      long ms = System.currentTimeMillis() - t0;
      if (answer != null && answer.startsWith("PONG")) {
        return "the helper answered PONG in " + ms + " ms" + (first == null ? "" : " (it said \"" + first + "\" when it connected)") + ".";
      }
      if (answer != null) return "the helper answered \"" + answer + "\" instead of PONG, in " + ms + " ms.";
      return "the connection opened but the helper closed it without answering, in " + ms + " ms.";
    } catch (java.net.ConnectException e) {
      return "no answer: nothing is listening on " + PORT + " (ConnectException).";
    } catch (java.net.SocketTimeoutException e) {
      return "no answer within " + (System.currentTimeMillis() - t0) + " ms: the connection opened but nothing was said (SocketTimeoutException).";
    } catch (Throwable e) {
      return "no answer in " + (System.currentTimeMillis() - t0) + " ms: " + e.getClass().getSimpleName()
        + (e.getMessage() == null ? "" : " - " + e.getMessage());
    } finally {
      try { so.close(); } catch (Throwable ignored) { Trace.swallow("bridge.ping", ignored); }
    }
  }

  static String pidOf(AdbManager m) {
    try {
      return Shell.run(m, SCAN_PIDS + " 2>/dev/null").trim().replace('\n', ' ');
    } catch (Throwable e) { Trace.swallow("bridge.pid", e); return ""; }
  }

  /** Whether anything is listening on the port, read from the phone's own table (port 47120 is 0xB800). */
  static String listening(AdbManager m) {
    try {
      return Shell.run(m, "cat /proc/net/tcp /proc/net/tcp6 2>/dev/null | grep -i ':B800 '").trim();
    } catch (Throwable e) { Trace.swallow("bridge.listen", e); return ""; }
  }

  private static void sleepQuiet(long ms) {
    try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
  }

  /** Whether the helper process is alive and what it last wrote, in the phone's own words. */
  static String helperState(Context c) {
    AdbManager m = Adb.get(c);
    if (!Shell.ready(m)) return "No adb connection, so the helper cannot be checked: " + Adb.lastError;
    String pid = pidOf(m);
    String log = logTail(c, 6);
    String who = pid.isEmpty() ? "The helper process is not running." : "The helper process is running (pid " + pid + ").";
    return who + (log.isEmpty() ? " It wrote nothing to " + HELPER_LOG + "." : " It wrote: " + log);
  }

  /** The last lines the helper printed, or an empty string when it printed nothing. */
  static String logTail(Context c, int lines) {
    AdbManager m = Adb.get(c);
    if (!Shell.ready(m)) return "";
    try {
      String t = Shell.run(m, "tail -n " + Math.max(1, lines) + " " + HELPER_LOG + " 2>/dev/null").trim();
      return t.replace('\n', ' ').replace("\r", " ");
    } catch (Throwable e) { Trace.swallow("helper.log", e); return ""; }
  }

  static void send(String line) {
    try {
      if (out == null) { lastError = "bridge not connected, so \"" + (line.length() > 20 ? line.substring(0, 20) : line) + "\" was not sent"; Trace.step(lastError); return; }
      out.println(line);
      if (out.checkError()) { lastError = "the helper's connection broke while sending; the background service restarts the bridge"; Trace.step(lastError); running = false; }
    } catch (Throwable ignored) { Trace.swallow("MappingBridge.send", ignored); }
  }

  /** Sends the current game's controls and look area to the helper. */
  static void push(Context c, String pkg) {
    if (!running()) return;
    send("CTRL " + Controls.serialize(Controls.load(c, pkg)));
    send("LOOK " + GameBoost.mapLook(c, pkg));
    send("RATE " + GameBoost.pollHz(c));
    send("INJMODE " + GameBoost.injMode(c));
    send("SMOOTH " + GameBoost.smooth(c));
    send("AIMHOLD " + (GameBoost.aimHold(c) ? 1 : 0));
  }

  static void mode(boolean edit) { send("MODE " + (edit ? "edit" : "play")); }

  /** The injection mode the helper should use: 2 waits for the system, 0 is the old cheap call. */
  static void injMode(int m) { send("INJMODE " + (m == 0 ? 0 : 2)); }

  /**
   * Asks the helper for its own view of the injection: the mode, which injector it built, how many
   * events it offered, how many were taken, refused or threw, the last failure with its cause chain,
   * and the touch gate it read. The answer arrives on the reader thread into lastAck.
   */
  static void askDiag() { send("DIAG"); }

  /** A finger on the recoil circle, not a key press: the same pull, started by touch. */
  static void recoil(int index, boolean down) { send("RECOIL " + index + " " + (down ? "down" : "up")); }

  static void stop() {
    try { if (out != null) out.println("STOP"); } catch (Throwable ignored) { Trace.swallow("MappingBridge:96", ignored); }
    running = false;
    try { if (sock != null) sock.close(); } catch (Throwable ignored) { Trace.swallow("MappingBridge:98", ignored); }
    sock = null;
    out = null;
  }
}
