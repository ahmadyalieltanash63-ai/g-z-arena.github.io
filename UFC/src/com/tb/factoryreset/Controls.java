package com.tb.factoryreset;

import android.content.Context;
import java.util.ArrayList;
import java.util.List;

/**
 * The controls one game gets: a movement pad, tap and hold buttons, a swipe, a drag and the recoil
 * circle. One list per game, saved as text, so it survives a restart, can be copied out and read
 * back by the bridge.
 *
 * Format: one control per ';', fields inside a control separated by '|'
 *   type|cx,cy|radius|key1,key2,key3,key4|p1,p2,p3,p4
 * type 0 pad, 1 tap, 2 hold, 3 swipe, 4 drag, 5 recoil
 * pad keys are up, down, left, right
 * swipe and drag: p1,p2 is the end point and p3 the time in milliseconds
 * recoil: p1 pull distance in px, p2 strength in px per second, p3 1 for "again and again while held",
 *         p4 the pull direction: 0 down, 1 up, 2 both (down then up, again while held)
 *
 * Nothing here reads or writes anything inside a game. Every control ends as an injected touch
 * through the same bridge as always.
 */
final class Controls {

  static final int PAD = 0, TAP = 1, HOLD = 2, SWIPE = 3, DRAG = 4, RECOIL = 5;
  /** The second group, added after the first five: same bridge, same injected touches. */
  static final int TAP2 = 6, INFINITE = 7, LONGPRESS = 8, SENSSWITCH = 9, COMBO = 10;
  static final String[] NAMES = {"Movement pad", "Tap", "Hold", "Swipe", "Drag", "Recoil circle",
    "Double click", "Infinite click", "Long press", "Sensitivity switch", "Aim and fire (one press, two controls)"};
  static final String[] SHORT = {"PAD", "TAP", "HOLD", "SWIPE", "DRAG", "RECOIL",
    "2X TAP", "INFINITE", "LONG", "SENS", "AIM+FIRE"};
  /** What the recoil circle's pull can do. 0 is the default, down, as it has always been. */
  static final String[] DIRS = {"down", "up", "both (down then up)"};
  /** What each type is, in one line, for the screens. */
  static final String[] WHAT = {
    "A pad your movement keys push: W A S D move one held finger inside the circle.",
    "One press sends one tap at the spot.",
    "The touch is held at the spot while the key is down, and lifted when you let go.",
    "One press sends one swipe along the line you drew.",
    "One press drags along the line and holds there until you let go.",
    "A press pulls the aim straight down inside the circle, at the strength you set.",
    "One press sends two taps 90 ms apart, for a control that wants a double tap.",
    "The spot is tapped again and again while the key is held, 60 ms apart, and stops the moment you let go.",
    "One press holds the spot for the time you set, then lifts, even if you keep the key down.",
    "One press switches the look sensitivity between two values you set, and the next press switches back.",
    "One press holds this spot and presses the second control at the same time, and lets go of both when you let go. One press, two controls; it does not aim for you.",
  };

  static final class C {
    int type;
    int cx, cy, r = 60;
    int[] keys = new int[4];
    int[] p = new int[4];

    C(int type) { this.type = type; }

    boolean isPad() { return type == PAD; }
    boolean isRecoil() { return type == RECOIL; }

    int keyCount() { return type == PAD ? 4 : 1; }
  }

  private Controls() {}

  // ---------------------------------------------------------------- saving

  static String prefsKey(String pkg) { return "ctrl:" + pkg; }

  /** Config pages: page 0 is the plain key, every further page gets "#n". One game can hold several. */
  static final int MAX_PAGES = 6;
  static String prefsKey(String pkg, int page) { return page <= 0 ? prefsKey(pkg) : prefsKey(pkg) + "#" + page; }

  static int pageCount(Context c, String pkg) {
    if (pkg == null || pkg.isEmpty()) return 1;
    int n = 1;
    for (int i = 0; i < MAX_PAGES; i++) {
      String v = GameBoost.p(c).getString(prefsKey(pkg, i), "");
      if (v != null && !v.trim().isEmpty()) n = Math.max(n, i + 1);
    }
    return n;
  }

  static int activePage(Context c, String pkg) {
    if (pkg == null || pkg.isEmpty()) return 0;
    int p = GameBoost.p(c).getInt("ctrlpage:" + pkg, 0);
    return Math.max(0, Math.min(MAX_PAGES - 1, p));
  }

  static void setActivePage(Context c, String pkg, int page) {
    if (pkg == null || pkg.isEmpty()) return;
    GameBoost.p(c).edit().putInt("ctrlpage:" + pkg, Math.max(0, Math.min(MAX_PAGES - 1, page))).commit();
  }

  /** This game's controls. An older game whose keys were saved the old way is converted once, in place. */
  static List<C> load(Context c, String pkg) { return load(c, pkg, activePage(c, pkg)); }

  static List<C> load(Context c, String pkg, int page) {
    if (pkg == null || pkg.isEmpty()) return new ArrayList<>();
    String v = GameBoost.p(c).getString(prefsKey(pkg, page), "");
    if (v == null || v.trim().isEmpty()) {
      List<C> old = migrate(GameBoost.p(c).getString("map:" + pkg, ""));
      if (!old.isEmpty()) save(c, pkg, old);
      return old;
    }
    return parse(v);
  }

  /**
   * Pulls every control for this game into the bottom-right of the screen, where one thumb reaches
   * without moving the hand. The shape of the layout is kept, only its place and spread change, and
   * the count is returned so the screen can say what moved.
   */
  static int reach(android.content.Context c, String pkg) {
    if (pkg == null || pkg.isEmpty() || c == null) return 0;
    int w = c.getResources().getDisplayMetrics().widthPixels;
    int h = c.getResources().getDisplayMetrics().heightPixels;
    List<C> list = load(c, pkg);
    for (C k : list) {
      int nx = (int) (w * 0.56 + (k.cx / (double) Math.max(1, w)) * (w * 0.36));
      int ny = (int) (h * 0.46 + (k.cy / (double) Math.max(1, h)) * (h * 0.46));
      if (k.type == SWIPE || k.type == DRAG) {
        int ex = (int) (w * 0.56 + (k.p[0] / (double) Math.max(1, w)) * (w * 0.36));
        int ey = (int) (h * 0.46 + (k.p[1] / (double) Math.max(1, h)) * (h * 0.46));
        k.p[0] = ex;
        k.p[1] = ey;
      }
      k.cx = nx;
      k.cy = ny;
    }
    save(c, pkg, list);
    return list.size();
  }

  static void save(Context c, String pkg, List<C> list) { save(c, pkg, activePage(c, pkg), list); }

  static void save(Context c, String pkg, int page, List<C> list) {
    if (pkg == null || pkg.isEmpty()) return;
    GameBoost.p(c).edit().putString(prefsKey(pkg, page), serialize(list)).commit();
  }

  /** The old "code,x,y,hold,type,x2,y2,ms" lines become controls, so a game set up before this keeps its keys. */
  static List<C> migrate(String old) {
    List<C> out = new ArrayList<>();
    if (old == null || old.trim().isEmpty()) return out;
    for (String part : old.split(";")) {
      String t = part.trim();
      if (t.isEmpty()) continue;
      String[] f = t.split(",");
      if (f.length < 4) continue;
      try {
        int code = Integer.parseInt(f[0].trim());
        int x = Integer.parseInt(f[1].trim()), y = Integer.parseInt(f[2].trim());
        int ty = f.length > 4 ? Integer.parseInt(f[4].trim()) : 0;
        C c;
        if (ty == 0) c = new C(HOLD);
        else if (ty == 1) c = new C(TAP);
        else if (ty == 2) c = new C(SWIPE);
        else if (ty == 3) c = new C(DRAG);
        else c = new C(RECOIL);
        c.cx = x; c.cy = y; c.r = 70;
        c.keys[0] = code;
        if (c.type == SWIPE || c.type == DRAG) {
          c.p[0] = f.length > 5 ? Integer.parseInt(f[5].trim()) : x;
          c.p[1] = f.length > 6 ? Integer.parseInt(f[6].trim()) : y;
          c.p[2] = f.length > 7 ? Integer.parseInt(f[7].trim()) : 250;
        } else if (c.type == RECOIL) {
          c.p[0] = f.length > 8 ? Integer.parseInt(f[8].trim()) : 300;
          c.p[1] = f.length > 9 ? Integer.parseInt(f[9].trim()) : 200;
          c.p[2] = f.length > 10 ? Integer.parseInt(f[10].trim()) : 0;
        }
        out.add(c);
      } catch (Throwable e) { Trace.swallow("Controls.migrate", e); }
    }
    return out;
  }

  // ---------------------------------------------------------------- text form

  static String serialize(List<C> list) {
    StringBuilder sb = new StringBuilder();
    for (C c : list) {
      if (sb.length() > 0) sb.append(';');
      sb.append(c.type).append('|').append(c.cx).append(',').append(c.cy).append('|').append(c.r).append('|');
      for (int i = 0; i < 4; i++) { if (i > 0) sb.append(','); sb.append(c.keys[i]); }
      sb.append('|');
      for (int i = 0; i < 4; i++) { if (i > 0) sb.append(','); sb.append(c.p[i]); }
    }
    return sb.toString();
  }

  /**
   * The same list as one code he can send to a friend: a short prefix, then the text form in
   * base64 so nothing in it can be broken by a chat app. No server and no account.
   */
  static String shareCode(List<C> list) {
    try {
      String body = serialize(list);
      return "TBF1:" + android.util.Base64.encodeToString(body.getBytes("UTF-8"), android.util.Base64.NO_WRAP);
    } catch (Throwable e) {
      return "";
    }
  }

  /** Reads a code back. An empty list means the code was not one of ours, never a silent half-import. */
  static List<C> readCode(String code) {
    if (code == null) return new ArrayList<>();
    String t = code.trim();
    int at = t.indexOf("TBF1:");
    if (at < 0) return new ArrayList<>();
    t = t.substring(at + 5).trim();
    int stop = t.indexOf(' ');
    if (stop > 0) t = t.substring(0, stop);
    try {
      String body = new String(android.util.Base64.decode(t, android.util.Base64.NO_WRAP), "UTF-8");
      return parse(body);
    } catch (Throwable e) {
      return new ArrayList<>();
    }
  }

  static List<C> parse(String s) {
    List<C> out = new ArrayList<>();
    if (s == null || s.trim().isEmpty()) return out;
    for (String part : s.split(";")) {
      String t = part.trim();
      if (t.isEmpty()) continue;
      String[] f = t.split("\\|");
      if (f.length < 5) continue;
      try {
        int type = Integer.parseInt(f[0].trim());
        if (type < 0 || type > SENSSWITCH) continue;
        C c = new C(type);
        String[] xy = f[1].split(",");
        c.cx = Integer.parseInt(xy[0].trim());
        c.cy = Integer.parseInt(xy[1].trim());
        c.r = Math.max(20, Integer.parseInt(f[2].trim()));
        String[] k = f[3].split(",");
        for (int i = 0; i < 4 && i < k.length; i++) c.keys[i] = Integer.parseInt(k[i].trim());
        String[] p = f[4].split(",");
        for (int i = 0; i < 4 && i < p.length; i++) c.p[i] = Integer.parseInt(p[i].trim());
        out.add(c);
      } catch (Throwable e) { Trace.swallow("Controls.parse", e); }
    }
    return out;
  }

  // ---------------------------------------------------------------- reading them back

  static String keysText(C c) {
    if (c.isPad()) {
      String[] d = {"up", "down", "left", "right"};
      StringBuilder sb = new StringBuilder();
      for (int i = 0; i < 4; i++) {
        if (sb.length() > 0) sb.append(' ');
        sb.append(c.keys[i] == 0 ? d[i] + "-" : Keys.label(c.keys[i]));
      }
      return sb.toString();
    }
    return c.keys[0] == 0 ? "no key yet" : Keys.label(c.keys[0]);
  }

  /** One readable line, for the drawer list and the app. */
  static String line(C c) {
    String where = "(" + c.cx + "," + c.cy + ")";
    switch (c.type) {
      case PAD: return "Movement pad at " + where + ", " + c.r + " px: " + keysText(c);
      case TAP: return "Tap at " + where + ": " + keysText(c);
      case HOLD: return "Hold at " + where + ": " + keysText(c);
      case SWIPE: return "Swipe at " + where + " to (" + c.p[0] + "," + c.p[1] + ") in " + c.p[2] + " ms: " + keysText(c);
      case DRAG: return "Drag at " + where + " to (" + c.p[0] + "," + c.p[1] + ") in " + c.p[2] + " ms: " + keysText(c);
      case TAP2: return "Double click at " + where + ": " + keysText(c) + ", two taps 90 ms apart";
      case INFINITE: return "Infinite click at " + where + ": " + keysText(c) + ", taps every 60 ms while held";
      case LONGPRESS: return "Long press at " + where + ": " + keysText(c) + ", holds " + c.p[0] + " ms then lifts";
      case SENSSWITCH: return "Sensitivity switch: " + keysText(c) + ", " + sensText(c);
      default: return "Recoil circle at " + where + ", " + c.r + " px: " + keysText(c) + ", pulls " + DIRS[Math.max(0, Math.min(2, c.p[3]))]
        + " " + c.p[0] + " px at " + c.p[1] + " px/s" + (c.p[2] == 1 ? ", again and again" : ", once per press");
    }
  }

  /** The two sensitivity values of a switch control, as the text the screens show. */
  static String sensText(C c) {
    int a = c.p[0] <= 0 ? 120 : c.p[0], b = c.p[1] <= 0 ? 60 : c.p[1];
    return String.format(java.util.Locale.US, "%.2fx, then %.2fx", a / 100f, b / 100f);
  }

  /** A new control of this type, in the middle of the screen, with sensible numbers. */
  static C fresh(int type, int screenW, int screenH) {
    C c = new C(type);
    c.cx = screenW / 2;
    c.cy = screenH / 2;
    if (type == PAD) { c.r = Math.max(90, Math.min(screenW, screenH) / 6); }
    else if (type == RECOIL) { c.r = Math.max(60, Math.min(screenW, screenH) / 8); c.p[0] = Math.min(c.r, 200); c.p[1] = 200; }
    else { c.r = Math.max(50, Math.min(screenW, screenH) / 12); }
    if (type == LONGPRESS) c.p[0] = 700;
    if (type == SENSSWITCH) { c.p[0] = 120; c.p[1] = 60; }
    if (type == SWIPE || type == DRAG) { c.p[0] = c.cx; c.p[1] = c.cy - c.r * 2; c.p[2] = 250; }
    return c;
  }
}
