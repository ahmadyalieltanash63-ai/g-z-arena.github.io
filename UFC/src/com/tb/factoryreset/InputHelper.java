package com.tb.factoryreset;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The keyboard and mouse bridge. This class is NOT started as an app: the app starts it as the shell
 * user through "app_process", which is the only way a non-root app can inject input into another app
 * (the shell user holds INJECT_EVENTS). See ShellProbe for the checks that must pass first.
 *
 * Two directions:
 *   - input in: raw events read straight from /dev/input/event*, the same nodes "getevent" reads.
 *     No accessibility service is involved, and mouse movement is visible, which accessibility never
 *     gives.
 *   - touches out: MotionEvents injected with InputManager.injectInputEvent, so the game sees them as
 *     real screen touches.
 *
 * The app talks to it over a loopback socket, one command per line:
 *   CTRL <controls>                        this game's controls (see Controls.java for the format)
 *   MAP  code,x,y,hold,type,x2,y2,ms       the old single-line form, still accepted and converted
 *   LOOK cx,cy,radius,sensitivity          the area the mouse turns the camera in
 *   MODE play|edit                         edit forwards key presses to the app and injects nothing
 *   STOP
 * and it answers with READY, KEY <code> down|up (edit mode), or ERR <text>.
 *
 * It injects nothing by itself and it never touches the game's files, memory or settings.
 */
public class InputHelper {

  // ---- controls ------------------------------------------------------------------------------
  static volatile List<Controls.C> ctrls = new ArrayList<>();
  static final Map<Integer, int[]> keyMap = new HashMap<>();          // key code -> {control index, slot}
  static final Map<Integer, int[]> padState = new HashMap<>();        // control index -> {pointer id, direction mask}
  static volatile float lookX = -1, lookY = -1, lookR = 0, lookSens = 1.2f;
  /** What the sensitivity-switch control multiplies the look by: 1, or the switched value. */
  static volatile float sensMul = 1f;
  /** Hand-tremor damping the owner set: 0 is raw, and the deltas are filtered before they move. */
  static volatile int smoothPct = 0;
  static float smoothFx = 0, smoothFy = 0;
  /** True: the aim key drops the look while it is held. False: it switches on each press. */
  static volatile boolean aimHold = true;
  /** How often the mouse loop wakes: 8 ms is 125 Hz, 1 ms is 1000 Hz. */
  static volatile int rateMs = 8;
  /** The touch-gate line the helper itself saw at start, kept for the DIAG answer. */
  static volatile String gateLast = "";
  static volatile boolean editMode = true;
  static PrintWriter out;

  // ---- injected touches ---------------------------------------------------------------------
  static final class Touch {
    final int id; float x, y;
    Touch(int id, float x, float y) { this.id = id; this.x = x; this.y = y; }
  }
  static final List<Touch> active = new ArrayList<>();
  static final Map<Integer, Integer> keyPointer = new HashMap<>();     // key code -> pointer id
  static int nextId = 1;
  static Object inputManager;
  static java.lang.reflect.Method injectEvent;
  /** The downTime of the gesture in progress: it must stay the same from DOWN to UP, or the phone
   *  reads each move as a new gesture. */
  static long gestureDown = 0;
  /** 0 untried, 1 the InputManager reflection, 2 the input service binder, 3 none worked. */
  static int injector = 0;
  static String injectWhy = "";
  /**
   * How the event is handed to the system. 2 is INJECT_INPUT_EVENT_MODE_WAIT_FOR_FINISH, which
   * returns only after the system has taken the event, so a refusal can be seen and reported.
   * 0 is INJECT_INPUT_EVENT_MODE_ASYNC, which returns at once and can hide a refusal. 2 is the
   * default; 0 stays available because it is the cheaper call and the one every earlier build used.
   */
  static volatile int injectMode = 2;
  static volatile int injTried = 0, injOk = 0, injRefused = 0, injThrew = 0;
  /** Which of the four routes is in use, as an index into Routes.list. -1 means none chosen yet. */
  static volatile int routeIdx = -1;
  static volatile String lastInject = "";

  /**
   * Android 12 and newer drop an injected touch that lands in another app unless this global is 0.
   * The helper sets it as soon as it starts, from its own shell identity, and prints the value before
   * and after, so a drop can never be blamed on the injector.
   */
  static String gate() {
    String before = sh("settings get global block_untrusted_touches");
    sh("settings put global block_untrusted_touches 0");
    String after = sh("settings get global block_untrusted_touches");
    return "block_untrusted_touches " + (before == null || before.trim().isEmpty() ? "unknown" : before.trim())
      + " -> " + (after == null || after.trim().isEmpty() ? "unknown" : after.trim());
  }

  /** One shell command, its output and error together, or null when it could not be run. */
  static String sh(String cmd) {
    try {
      Process p = Runtime.getRuntime().exec(new String[]{"sh", "-c", cmd});
      java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
      try (java.io.InputStream in = p.getInputStream()) {
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
      }
      p.waitFor();
      return bo.toString("UTF-8");
    } catch (Throwable e) {
      return null;
    }
  }

  public static void main(String[] args) {
    int port = 47120;
    try { if (args != null && args.length > 0) port = Integer.parseInt(args[0].trim()); } catch (Throwable ignored) { Trace.swallow("InputHelper.port", ignored); }
    // The socket comes first, and nothing here exits because of the injector. The helper's first job is
    // to be there and to answer: a process that dies at once looks exactly like a helper that was never
    // started, which is what made this fault so hard to read. If the injector cannot be reached it is
    // one line in the answer, and the keys are still read and sent.
    ServerSocket server;
    try {
      server = new ServerSocket(port, 4, InetAddress.getByName("127.0.0.1"));
      server.setReuseAddress(true);
    } catch (Throwable e) {
      System.out.println("ERR socket " + e);
      System.out.flush();
      return;
    }
    System.out.println("HELPER listening on 127.0.0.1:" + port);
    System.out.flush();
    try {
      inputManager = Class.forName("android.hardware.input.InputManager").getMethod("getInstance").invoke(null);
      injectEvent = Class.forName("android.hardware.input.InputManager")
        .getMethod("injectInputEvent", android.view.InputEvent.class, int.class);
      System.out.println("HELPER injector: InputManager.injectInputEvent was found");
    } catch (Throwable e) {
      injectWhy = e.getClass().getName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
      System.out.println("ERR no-inputmanager " + injectWhy);
      System.out.println("HELPER injector: unavailable, but the keys are still read and sent");
    }
    String gate = gate();
    gateLast = gate;
    System.out.println("HELPER touch gate: " + gate);
    System.out.flush();
    int devices = -1;
    while (true) {
      Socket sock;
      try {
        // No accept timeout: the helper waits for the app instead of giving up after half a minute,
        // which is what made the port look dead when he came back to it later.
        sock = server.accept();
      } catch (Throwable e) {
        System.out.println("ERR accept " + e);
        continue;
      }
      try {
        if (devices < 0) devices = startDevices();
        out = new PrintWriter(sock.getOutputStream(), true);
        out.println("READY devices=" + devices + " injector=" + (routeIdx < 0 ? "untried" : routeName()) + " gate=" + gate + " mode=" + injectMode
          + " smooth=" + smoothPct + " aimhold=" + (aimHold ? "hold" : "switch"));
        System.out.println("HELPER app connected, " + devices + " input device(s) open");
        System.out.flush();
        BufferedReader in = new BufferedReader(new InputStreamReader(sock.getInputStream()));
        String line;
        while ((line = in.readLine()) != null) {
          if (!command(line)) break;
        }
      } catch (Throwable e) {
        System.out.println("ERR session " + e);
      }
      releaseAll();
      System.out.println("HELPER app disconnected; still listening");
      System.out.flush();
      // Never exit here: the app reconnects on its own, and a dead helper is what looked like the
      // whole feature being broken.
    }
  }

  /** Returns how many /dev/input nodes it could open. */
  static int startDevices() {
    File dir = new File("/dev/input");
    File[] files = dir.listFiles();
    int opened = 0;
    if (files == null) return 0;
    for (final File f : files) {
      if (!f.getName().startsWith("event")) continue;
      FileInputStream s;
      try { s = new FileInputStream(f); } catch (Throwable e) { continue; }
      opened++;
      final FileInputStream in = s;
      Thread t = new Thread(() -> readLoop(in), "ev-" + f.getName());
      t.setDaemon(true);
      t.start();
    }
    return opened;
  }

  /** One /dev/input/event* node. struct input_event: two time longs, type u16, code u16, value s32. */
  static void readLoop(FileInputStream in) {
    java.nio.ByteBuffer buf = java.nio.ByteBuffer.allocate(24).order(java.nio.ByteOrder.LITTLE_ENDIAN);
    byte[] raw = new byte[24];
    while (true) {
      try {
        int got = 0;
        while (got < 24) {
          int n = in.read(raw, got, 24 - got);
          if (n < 0) return;
          got += n;
        }
        buf.clear();
        buf.put(raw);
        buf.flip();
        buf.getLong(); buf.getLong();          // timeval
        int type = buf.getShort() & 0xFFFF;
        int code = buf.getShort() & 0xFFFF;
        int value = buf.getInt();
        handle(type, code, value);
      } catch (Throwable e) {
        return;
      }
    }
  }

  static void handle(int type, int code, int value) {
    if (type == 1) {              // EV_KEY
      if (value == 2) return;     // autorepeat: the key is already held
      if (editMode) {
        if (out != null) out.println("KEY " + code + " " + (value == 1 ? "down" : "up"));
        return;
      }
      if (value == 1) pressed.add(code); else pressed.remove(code);
      onKey(code, value == 1);
    } else if (type == 2) {       // EV_REL: mouse movement
      if (editMode) return;
      if (code == 0) pendingX += value; else if (code == 1) pendingY += value;
    }
  }

  // ---- keys ---------------------------------------------------------------------------------

  static final java.util.Set<Integer> gestureBusy = java.util.Collections.synchronizedSet(new java.util.HashSet<Integer>());
  /** Every key or mouse button that is down right now, so a repeat can stop the moment it is let go. */
  static final java.util.Set<Integer> pressed = java.util.Collections.synchronizedSet(new java.util.HashSet<Integer>());
  static final java.util.Set<Integer> dragCancel = java.util.Collections.synchronizedSet(new java.util.HashSet<Integer>());

  /** Rebuilds the key lookup from the control list. Called once per CTRL line. */
  static synchronized void index() {
    Map<Integer, int[]> m = new HashMap<>();
    List<Controls.C> list = ctrls;
    for (int i = 0; i < list.size(); i++) {
      Controls.C c = list.get(i);
      if (c.isPad()) {
        for (int s = 0; s < 4; s++) if (c.keys[s] != 0) m.put(c.keys[s], new int[]{i, s});
      } else if (c.keys[0] != 0) {
        m.put(c.keys[0], new int[]{i, 0});
      }
    }
    keyMap.clear();
    keyMap.putAll(m);
    padState.clear();
  }

  /** One press = one gesture, except the pad, which is held like a stick. A press never repeats by itself. */
  static void onKey(final int code, boolean down) {
    int[] hit;
    synchronized (InputHelper.class) { hit = keyMap.get(code); }
    if (hit == null || hit[0] >= ctrls.size()) return;
    final Controls.C c = ctrls.get(hit[0]);
    final int slot = hit[1];
    switch (c.type) {
      case Controls.PAD: padKey(hit[0], c, slot, down); return;
      case Controls.TAP: tapKey(code, c, down); return;
      case Controls.HOLD: holdKey(code, c, down); return;
      case Controls.SWIPE: swipeKey(code, c, down); return;
      case Controls.DRAG: dragKey(code, c, down); return;
      case Controls.TAP2: doubleKey(code, c, down); return;
      case Controls.INFINITE: infiniteKey(code, c, down); return;
      case Controls.LONGPRESS: longPressKey(code, c, down); return;
      case Controls.SENSSWITCH: sensKey(code, c, down); return;
      case Controls.COMBO: comboKey(code, c, down); return;
      default: recoilKey(code, c, down); return;
    }
  }

  /** The pad: one held finger, pushed from the middle towards whichever direction keys are down. */
  static void padKey(int index, Controls.C c, int slot, boolean down) {
    int[] st;
    int mask;
    synchronized (InputHelper.class) {
      st = padState.get(index);
      mask = st == null ? 0 : st[1];
    }
    if (down) mask |= (1 << slot); else mask &= ~(1 << slot);
    float dx = 0, dy = 0;
    if ((mask & 1) != 0) dy -= 1;   // up
    if ((mask & 2) != 0) dy += 1;   // down
    if ((mask & 4) != 0) dx -= 1;   // left
    if ((mask & 8) != 0) dx += 1;   // right
    float len = (float) Math.hypot(dx, dy);
    int pid = st == null ? -1 : st[0];
    if (len == 0f) {
      if (pid >= 0) { move(pid, c.cx, c.cy); up(pid); pid = -1; }
    } else {
      float tx = c.cx + dx / len * c.r, ty = c.cy + dy / len * c.r;
      if (pid < 0) { pid = nextId++; down(pid, c.cx, c.cy); }
      move(pid, tx, ty);
    }
    synchronized (InputHelper.class) { padState.put(index, new int[]{pid, mask}); }
  }

  static void tapKey(final int code, final Controls.C c, boolean down) {
    if (!down || !gestureBusy.add(code)) return;
    final int pid = nextId++;
    new Thread(() -> {
      try { down(pid, c.cx, c.cy); Thread.sleep(45); } catch (Throwable ignored) { Trace.swallow("tap", ignored); }
      up(pid);
      gestureBusy.remove(code);
    }, "tap").start();
  }

  static void holdKey(int code, Controls.C c, boolean down) {
    Integer id;
    synchronized (InputHelper.class) { id = keyPointer.get(code); }
    if (down) {
      if (id != null) return;
      int pid = nextId++;
      synchronized (InputHelper.class) { keyPointer.put(code, pid); }
      down(pid, c.cx, c.cy);
    } else {
      if (id == null) return;
      synchronized (InputHelper.class) { keyPointer.remove(code); }
      up(id);
    }
  }

  static void swipeKey(final int code, final Controls.C c, boolean down) {
    if (!down || !gestureBusy.add(code)) return;
    final int pid = nextId++;
    new Thread(() -> {
      int ms = Math.max(30, Math.min(3000, c.p[2]));
      try {
        down(pid, c.cx, c.cy);
        int steps = Math.max(2, ms / 16);
        for (int i = 1; i <= steps; i++) {
          Thread.sleep(ms / steps);
          move(pid, c.cx + (c.p[0] - c.cx) * i / steps, c.cy + (c.p[1] - c.cy) * i / steps);
        }
      } catch (Throwable ignored) { Trace.swallow("swipe", ignored); }
      up(pid);
      gestureBusy.remove(code);
    }, "swipe").start();
  }

  static void dragKey(final int code, final Controls.C c, boolean down) {
    Integer id;
    synchronized (InputHelper.class) { id = keyPointer.get(code); }
    if (down) {
      if (id != null || !gestureBusy.add(code)) return;
      final int pid = nextId++;
      synchronized (InputHelper.class) { keyPointer.put(code, pid); }
      dragCancel.remove(code);
      new Thread(() -> {
        int ms = Math.max(30, Math.min(3000, c.p[2]));
        try {
          down(pid, c.cx, c.cy);
          int steps = Math.max(2, ms / 16);
          for (int i = 1; i <= steps && !dragCancel.contains(code); i++) {
            Thread.sleep(ms / steps);
            move(pid, c.cx + (c.p[0] - c.cx) * i / steps, c.cy + (c.p[1] - c.cy) * i / steps);
          }
        } catch (Throwable ignored) { Trace.swallow("drag", ignored); }
        gestureBusy.remove(code);
      }, "drag").start();
    } else {
      if (id == null) return;
      dragCancel.add(code);
      synchronized (InputHelper.class) { keyPointer.remove(code); }
      up(id);
    }
  }

  /** Two taps 90 ms apart: one press of the key, one double click on the spot. */
  static void doubleKey(final int code, final Controls.C c, boolean down) {
    if (!down || !gestureBusy.add(code)) return;
    final int pid = nextId++;
    new Thread(() -> {
      try {
        down(pid, c.cx, c.cy); Thread.sleep(40); up(pid);
        Thread.sleep(90);
        down(pid, c.cx, c.cy); Thread.sleep(40); up(pid);
      } catch (Throwable ignored) { Trace.swallow("tap2", ignored); }
      gestureBusy.remove(code);
    }, "tap2").start();
  }

  /** A tap every 60 ms for as long as the key is held, and it stops on the release, not later. */
  static void infiniteKey(final int code, final Controls.C c, boolean down) {
    if (down) {
      if (!gestureBusy.add(code)) return;
      new Thread(() -> {
        final int pid = nextId++;
        try {
          while (pressed.contains(code)) {
            down(pid, c.cx, c.cy);
            Thread.sleep(35);
            up(pid);
            Thread.sleep(25);
          }
        } catch (Throwable ignored) { Trace.swallow("infinite", ignored); }
        gestureBusy.remove(code);
      }, "infinite").start();
    }
  }

  /** Holds the spot for the time the control carries, then lifts, even if the key is still down. */
  static void longPressKey(final int code, final Controls.C c, boolean down) {
    if (!down || !gestureBusy.add(code)) return;
    final int ms = Math.max(80, Math.min(5000, c.p[0] <= 0 ? 700 : c.p[0]));
    final int pid = nextId++;
    new Thread(() -> {
      try { down(pid, c.cx, c.cy); Thread.sleep(ms); } catch (Throwable ignored) { Trace.swallow("longpress", ignored); }
      up(pid);
      gestureBusy.remove(code);
    }, "longpress").start();
  }

  /**
   * Switches the look sensitivity between the control's two values, and back on the next press.
   * The values are hundredths (120 is 1.20x), and the switch only multiplies what the app set, so
   * changing the slider in the drawer keeps working.
   */
  /**
   * One press, two controls: this spot is held, and the control whose key he chose as the second one
   * is pressed with it. Both are let go together. Nothing here aims for anyone and nothing repeats.
   */
  static void comboKey(final int code, final Controls.C c, boolean down) {
    holdKey(code, c, down);
    final int second = c.p[0];
    if (second <= 0) return;
    int[] hit;
    synchronized (InputHelper.class) { hit = keyMap.get(second); }
    if (hit == null || hit[0] >= ctrls.size()) {
      if (down && out != null) out.println("ERR combo second key " + second + " has no control");
      return;
    }
    Controls.C o = ctrls.get(hit[0]);
    if (o.type == Controls.HOLD) holdKey(second, o, down);
    else if (o.type == Controls.LONGPRESS) longPressKey(second, o, down);
    else if (o.type == Controls.INFINITE) infiniteKey(second, o, down);
    else tapKey(second, o, down);
  }

  static void sensKey(int code, Controls.C c, boolean down) {
    float a = (c.p[0] <= 0 ? 120 : c.p[0]) / 100f;
    float b = (c.p[1] <= 0 ? 60 : c.p[1]) / 100f;
    if (a <= 0f) a = 1f;
    if (aimHold) {
      // While the key is held the look drops to the second value; letting go puts it back. This is
      // the aiming case: the same two numbers, driven by holding the key rather than by pressing it.
      sensMul = down ? b / a : 1f;
      if (out != null) out.println("OK sens " + String.format(java.util.Locale.US, "%.2f", lookSens * sensMul)
        + (down ? " (held)" : " (released)"));
      return;
    }
    if (!down) return;
    sensMul = sensMul == 1f ? b / a : 1f;
    if (out != null) out.println("OK sens " + String.format(java.util.Locale.US, "%.2f", lookSens * sensMul));
  }

  /**
   * The recoil circle: a finger goes down in the middle of the circle and travels straight by the
   * distance he set, at the strength he set, and stays there until he lets go. The direction is his:
   * down (the default), up, or both, which pulls down and then up again inside the same circle while
   * the key stays down. The pull never leaves the circle: the distance is capped at its radius.
   */
  static void recoilKey(final int code, final Controls.C c, boolean down) {
    Integer id;
    synchronized (InputHelper.class) { id = keyPointer.get(code); }
    final int dist = Math.max(10, Math.min(c.r, c.p[0] > 0 ? c.p[0] : c.r));
    final int strength = Math.max(20, c.p[1] > 0 ? c.p[1] : 200);
    final int dirMode = c.p[3];
    final boolean again = c.p[2] == 1 || dirMode == 2;
    if (down) {
      if (id != null || !gestureBusy.add(code)) return;
      final int pid = nextId++;
      synchronized (InputHelper.class) { keyPointer.put(code, pid); }
      new Thread(() -> {
        try {
          down(pid, c.cx, c.cy);
          final long legMs = Math.max(80L, (long) dist * 1000L / strength);
          int leg = 0;
          while (held(code)) {
            // Down, up, or alternating inside the same circle. Nothing here reads the game.
            int sign = dirMode == 1 ? -1 : dirMode == 2 ? (leg % 2 == 0 ? 1 : -1) : 1;
            long t0 = System.currentTimeMillis();
            while (held(code)) {
              long el = System.currentTimeMillis() - t0;
              if (el >= legMs) break;
              move(pid, c.cx, c.cy + (float) sign * dist * el / legMs);
              Thread.sleep(8);
            }
            if (!held(code)) break;
            move(pid, c.cx, c.cy + (float) sign * dist);
            leg++;
            if (!again) break;
            move(pid, c.cx, c.cy);
            Thread.sleep(16);
          }
        } catch (Throwable ignored) { Trace.swallow("recoil", ignored); }
        gestureBusy.remove(code);
      }, "recoil").start();
    } else {
      if (id == null) return;
      synchronized (InputHelper.class) { keyPointer.remove(code); }
      up(id);
    }
  }

  static boolean held(int code) {
    synchronized (InputHelper.class) { return keyPointer.get(code) != null; }
  }

  // ---- mouse look ---------------------------------------------------------------------------

  static volatile int pendingX = 0, pendingY = 0;
  static volatile long lastMove = 0;
  static int lookPointer = -1;
  static float lookCurX = 0, lookCurY = 0;

  static void startMouseLoop() {
    Thread t = new Thread(() -> {
      while (true) {
        try { Thread.sleep(Math.max(1, Math.min(40, rateMs))); } catch (InterruptedException e) { return; }
        int dx = pendingX, dy = pendingY;
        if (dx == 0 && dy == 0) {
          if (lookPointer >= 0 && System.currentTimeMillis() - lastMove > 60) { up(lookPointer); lookPointer = -1; }
          continue;
        }
        pendingX -= dx; pendingY -= dy;
        if (smoothPct > 0) {
          // A low pass over the deltas: a tremor is a fast small move and is damped, a deliberate turn
          // is a steady move and survives. The fraction that is left over is carried, so slow movement
          // is never lost, and 0 on the setting is the raw value with nothing applied at all.
          float f = Math.min(0.95f, smoothPct / 100f);
          smoothFx = smoothFx * f + dx * (1f - f);
          smoothFy = smoothFy * f + dy * (1f - f);
          int ox = Math.round(smoothFx), oy = Math.round(smoothFy);
          smoothFx -= ox; smoothFy -= oy;
          dx = ox; dy = oy;
          if (dx == 0 && dy == 0) continue;
        }
        if (lookX < 0) continue;
        if (lookPointer < 0) {
          lookPointer = nextId++;
          lookCurX = lookX; lookCurY = lookY;
          down(lookPointer, lookCurX, lookCurY);
        }
        lookCurX += dx * lookSens * sensMul;
        lookCurY += dy * lookSens * sensMul;
        float dxc = lookCurX - lookX, dyc = lookCurY - lookY;
        float d = (float) Math.hypot(dxc, dyc);
        if (d > lookR && d > 0) {
          lookCurX = lookX + dxc * lookR / d;
          lookCurY = lookY + dyc * lookR / d;
        }
        move(lookPointer, lookCurX, lookCurY);
        lastMove = System.currentTimeMillis();
      }
    }, "mouse-look");
    t.setDaemon(true);
    t.start();
  }

  // ---- injection ----------------------------------------------------------------------------

  static synchronized void send(int action, int index) {
    try {
      int n = active.size();
      if (n == 0) return;
      android.view.MotionEvent.PointerProperties[] pp = new android.view.MotionEvent.PointerProperties[n];
      android.view.MotionEvent.PointerCoords[] pc = new android.view.MotionEvent.PointerCoords[n];
      for (int i = 0; i < n; i++) {
        Touch t = active.get(i);
        pp[i] = new android.view.MotionEvent.PointerProperties();
        pp[i].id = t.id;
        pp[i].toolType = android.view.MotionEvent.TOOL_TYPE_FINGER;
        pc[i] = new android.view.MotionEvent.PointerCoords();
        pc[i].x = t.x; pc[i].y = t.y;
        pc[i].pressure = 1f; pc[i].size = 1f;
      }
      int act = action;
      if (action == android.view.MotionEvent.ACTION_POINTER_DOWN || action == android.view.MotionEvent.ACTION_POINTER_UP)
        act = action | (index << android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT);
      long now = android.os.SystemClock.uptimeMillis();
      if (gestureDown == 0) gestureDown = now;
      android.view.MotionEvent e = android.view.MotionEvent.obtain(gestureDown, now, act, n, pp, pc,
        0, 0, 1f, 1f, 0, 0, android.view.InputDevice.SOURCE_TOUCHSCREEN, 0);
      injectOnce(e);
      e.recycle();
    } catch (Throwable t) { injectWhy = "building the event failed: " + t.getClass().getName() + " - " + t.getMessage(); }
  }

  /**
   * One event into the phone. Route 1 is InputManager.injectInputEvent through reflection, which is what
   * scrcpy does; route 2 is the input service binder directly, which is what survives a null or
   * unhelpful InputManager instance. The real cause of every failure is kept, not swallowed.
   */
  static synchronized boolean injectOnce(android.view.MotionEvent e) {
    Routes.build();
    if (routeIdx < 0) {
      routeIdx = firstBuilt();
      if (routeIdx < 0) {
        injector = 3;
        injectWhy = "none of the four routes could even be built: " + Routes.report().replace('\n', ' ');
        return false;
      }
      injector = routeIdx + 1;
    }
    Routes.R r = Routes.list.get(routeIdx);
    if (injectWith(injectMode, r, e, true)) return true;
    // The route in use failed on this event. The next one that built is tried on the same event,
    // so one build can walk every route and say which one landed.
    for (int i = routeIdx + 1; i < Routes.list.size(); i++) {
      Routes.R n = Routes.list.get(i);
      if (!n.ok) continue;
      if (injectWith(injectMode, n, e, true)) {
        routeIdx = i;
        injector = i + 1;
        lastInject = "route " + (i + 1) + " (" + n.name + ") took the event after " + r.name + " failed: " + r.why;
        injectWhy = "";
        return true;
      }
    }
    injector = 3;
    return false;
  }

  /** The first route that built, or -1. */
  static int firstBuilt() {
    for (int i = 0; i < Routes.list.size(); i++) if (Routes.list.get(i).ok) return i;
    return -1;
  }

  /** The name of the route in use, for the lines the app reads. */
  static String routeName() {
    Routes.build();
    if (routeIdx < 0 || routeIdx >= Routes.list.size()) return "none";
    return Routes.list.get(routeIdx).name;
  }

  /**
   * One injection call at one mode through one route. A refusal is recorded with the whole cause
   * chain, and when the waiting mode is refused the same event is offered once more as ASYNC before
   * the route is given up on, so a mode problem never looks like a dead route.
   */
  static synchronized boolean injectWith(int mode, Routes.R r, android.view.MotionEvent e, boolean allowFallback) {
    injTried++;
    try {
      Object res = r.method.invoke(r.target, e, mode);
      boolean taken = !(res instanceof Boolean) || (Boolean) res;
      if (taken) {
        injOk++;
        lastInject = "route " + (Routes.list.indexOf(r) + 1) + " (" + r.name + "), mode " + mode + ": taken";
        return true;
      }
      injRefused++;
      lastInject = "route " + (Routes.list.indexOf(r) + 1) + " (" + r.name + "), mode " + mode
        + ": the system returned false, so it did not take the event";
      injectWhy = lastInject;
      return false;
    } catch (java.lang.reflect.InvocationTargetException ite) {
      Throwable cause = ite.getCause() == null ? ite : ite.getCause();
      injThrew++;
      lastInject = "route " + (Routes.list.indexOf(r) + 1) + " (" + r.name + "), mode " + mode + ": threw " + chain(cause);
      injectWhy = lastInject;
      Routes.describe(cause);
      if (allowFallback && mode != 0) {
        boolean again = injectWith(0, r, e, false);
        lastInject = lastInject + (again ? " | the same event as ASYNC was taken" : " | the same event as ASYNC was refused too");
        injectWhy = lastInject;
        return again;
      }
      return false;
    } catch (Throwable t) {
      injThrew++;
      lastInject = "route " + (Routes.list.indexOf(r) + 1) + " (" + r.name + "), mode " + mode + ": could not be called, " + chain(t);
      injectWhy = lastInject;
      return false;
    }
  }

  static String chain(Throwable t) {
    StringBuilder sb = new StringBuilder();
    int n = 0;
    while (t != null && n < 4) {
      if (n > 0) sb.append(" -> ");
      sb.append(t.getClass().getName()).append(": ").append(t.getMessage());
      t = t.getCause();
      n++;
    }
    return sb.toString();
  }

  static synchronized void down(int id, float x, float y) {
    active.add(new Touch(id, x, y));
    if (active.size() == 1) send(android.view.MotionEvent.ACTION_DOWN, 0);
    else send(android.view.MotionEvent.ACTION_POINTER_DOWN, active.size() - 1);
  }

  static synchronized void move(int id, float x, float y) {
    boolean found = false;
    for (Touch t : active) if (t.id == id) { t.x = x; t.y = y; found = true; }
    if (found) send(android.view.MotionEvent.ACTION_MOVE, 0);
  }

  static synchronized void up(int id) {
    if (active.size() <= 1) gestureDown = 0;
    int idx = -1;
    for (int i = 0; i < active.size(); i++) if (active.get(i).id == id) { idx = i; break; }
    if (idx < 0) return;
    if (active.size() == 1) { send(android.view.MotionEvent.ACTION_UP, 0); active.clear(); }
    else { send(android.view.MotionEvent.ACTION_POINTER_UP, idx); active.remove(idx); }
  }

  /** Lifts every finger this helper holds down. Called when the app goes away, so no touch is ever left stuck on the screen. */
  static synchronized void releaseAll() {
    try {
      while (!active.isEmpty()) {
        int id = active.get(active.size() - 1).id;
        up(id);
      }
      keyPointer.clear();
      padState.clear();
      pressed.clear();
      lookPointer = -1;
    } catch (Throwable e) { System.out.println("ERR release " + e); }
  }

  // ---- commands from the app ----------------------------------------------------------------

  static boolean command(String line) {
    try {
      String t = line.trim();
      if (t.isEmpty()) return true;
      if (t.equals("STOP")) { releaseAll(); return false; }
      if (t.equals("PING")) { if (out != null) out.println("PONG injector=" + routeName() + (injectWhy.isEmpty() ? "" : " why=" + injectWhy) + " mode=" + injectMode); return true; }
      if (t.startsWith("TEST ")) {
        // One real touch: a short tap at the point given, through whichever injector is live.
        String[] f = t.substring(5).trim().split(",");
        float x = Float.parseFloat(f[0].trim()), y = Float.parseFloat(f[1].trim());
        gestureDown = 0;
        down(9001, x, y);
        move(9001, x + 1, y + 1);
        up(9001);
        if (out != null) out.println("TESTED injector=" + (injector == 1 ? "inputmanager" : injector == 2 ? "input-service" : "none")
          + (injectWhy.isEmpty() ? "" : " why=" + injectWhy));
        return true;
      }
      if (t.startsWith("CTRL ")) {
        List<Controls.C> list = Controls.parse(t.substring(5).trim());
        synchronized (InputHelper.class) { ctrls = list; }
        index();
        if (out != null) out.println("OK ctrl " + list.size());
        return true;
      }
      if (t.startsWith("LOOK ")) {
        String[] f = t.substring(5).trim().split(",");
        if (f.length >= 4) {
          lookX = Float.parseFloat(f[0].trim());
          lookY = Float.parseFloat(f[1].trim());
          lookR = Float.parseFloat(f[2].trim());
          lookSens = Float.parseFloat(f[3].trim());
          if (lookSens <= 0) lookSens = 1f;
        }
        if (out != null) out.println("OK look");
        return true;
      }
      if (t.startsWith("RECOIL ")) {
        // A finger on the circle instead of a key: the same pull, started by touch. The code is
        // outside every real key range, so it can never collide with a keyboard.
        String[] f = t.substring(7).trim().split(" ");
        int idx = Integer.parseInt(f[0].trim());
        boolean down = f.length < 2 || f[1].trim().equalsIgnoreCase("down");
        List<Controls.C> list = ctrls;
        if (idx >= 0 && idx < list.size() && list.get(idx).isRecoil()) {
          recoilKey(900000 + idx, list.get(idx), down);
          if (out != null) out.println("OK recoil " + idx + " " + (down ? "down" : "up"));
        } else if (out != null) out.println("ERR no recoil circle at " + idx);
        return true;
      }
      if (t.equals("DIAG")) {
        // Everything the helper knows about its own injection, in one line, so a failure is named.
        if (out != null) out.println("DIAG mode=" + injectMode
          + " injector=" + (routeIdx < 0 ? "untried" : routeName())
          + " tried=" + injTried + " taken=" + injOk + " refused=" + injRefused + " threw=" + injThrew
          + " last=" + (lastInject.isEmpty() ? "nothing yet" : lastInject)
          + " why=" + (injectWhy.isEmpty() ? "none" : injectWhy)
          + " gate=" + gateLast
          + (Routes.permissionDenied ? " PERMISSION_DENIED " + Routes.permissionWhy : "")
          + " routes=[" + Routes.report().replace('\n', ' ') + "]");
        return true;
      }
      if (t.startsWith("SMOOTH ")) {
        try { smoothPct = Math.max(0, Math.min(90, Integer.parseInt(t.substring(7).trim()))); } catch (Throwable e) { Trace.swallow("helper.smooth", e); }
        if (out != null) out.println("OK smooth " + smoothPct + (smoothPct == 0 ? " (raw)" : "%"));
        return true;
      }
      if (t.startsWith("AIMHOLD ")) {
        aimHold = !"0".equals(t.substring(8).trim());
        sensMul = 1f;
        if (out != null) out.println("OK aimhold " + (aimHold ? "hold" : "switch"));
        return true;
      }
      if (t.startsWith("INJMODE ")) {
        int m;
        try { m = Integer.parseInt(t.substring(8).trim()); } catch (Throwable e) { m = 2; }
        injectMode = m == 0 ? 0 : 2;
        if (out != null) out.println("OK injmode " + injectMode);
        return true;
      }
      if (t.startsWith("RATE ")) {
        // The polling rate of the mouse loop. 1000 Hz wakes every millisecond; it is a setting
        // because it costs battery, not because it changes what is injected.
        int hz;
        try { hz = Integer.parseInt(t.substring(5).trim()); } catch (Throwable e) { hz = 125; }
        hz = Math.max(50, Math.min(1000, hz));
        rateMs = Math.max(1, Math.round(1000f / hz));
        if (out != null) out.println("OK rate " + hz);
        return true;
      }
      if (t.startsWith("MODE ")) {
        editMode = t.substring(5).trim().equalsIgnoreCase("edit");
        if (editMode) {
          for (Integer k : new ArrayList<>(keyPointer.keySet())) up(keyPointer.get(k));
          keyPointer.clear();
        }
        if (out != null) out.println("OK mode " + (editMode ? "edit" : "play"));
        return true;
      }
      return true;
    } catch (Throwable e) {
      if (out != null) out.println("ERR " + e.getClass().getSimpleName());
      return true;
    }
  }

  static { startMouseLoop(); }
}
