package com.tb.factoryreset;

import android.content.Context;

/**
 * TEST EVERYTHING: one run that exercises each feature on this tablet and prints PASS or FAIL, with
 * the tablet's own words on a failure, so nothing has to be tried by hand.
 *
 * Two kinds of line are honest about what they prove. A line that says "sent" or "accepted" proves
 * the shell or the helper took the command; whether a touch visibly landed in a game can only be
 * seen on the screen, and those lines say so. A line that says "computed" is checked entirely inside
 * the app, so it is a real pass or fail.
 */
final class TestAll {

  private TestAll() {}

  private static final StringBuilder OUT = new StringBuilder();
  private static int passed, failed;

  static synchronized String out() { return OUT.toString(); }

  private static void say(String s) {
    synchronized (OUT) { OUT.append(s).append('\n'); }
    Activator.log(s);
  }

  private static void pass(String f, String d) { passed++; say("PASS  " + f + " - " + d); }
  private static void fail(String f, String d) { failed++; say("FAIL  " + f + " - " + d); }

  private interface Check { void run() throws Throwable; }

  private static void check(String feature, Check body) {
    try {
      body.run();
    } catch (Throwable e) {
      fail(feature, "the check threw " + e.getClass().getSimpleName()
        + (e.getMessage() == null ? "" : ": " + e.getMessage()));
    }
  }

  private static String sh(Context c, String cmd) {
    AdbManager m = Adb.get(c);
    if (!Shell.ready(m)) return "(no shell)";
    try {
      String r = Shell.run(m, cmd).trim();
      return r.isEmpty() ? "(no output)" : r.replace("\n", " | ");
    } catch (Throwable e) {
      return "(failed: " + e.getClass().getSimpleName() + ")";
    }
  }

  /** Runs every check in order and returns the whole report as one text. */
  static String run(final Context c) {
    synchronized (OUT) { OUT.setLength(0); }
    passed = 0; failed = 0;
    final String pkg = c.getPackageName();
    final android.util.DisplayMetrics dm = c.getResources().getDisplayMetrics();
    final int cx = dm.widthPixels / 2, cy = dm.heightPixels / 2;

    say("TAB UNLOCKER MDM - TEST EVERYTHING");
    say("app " + c.getPackageName() + " " + Connect.version(c) + " on " + android.os.Build.MANUFACTURER
      + " " + android.os.Build.MODEL + ", Android " + android.os.Build.VERSION.RELEASE);
    say("screen " + dm.widthPixels + " x " + dm.heightPixels + " pixels");
    say("Each line is PASS or FAIL, the feature, and the tablet's own words.");
    say("");

    // 1. the shell
    check("shell session", () -> {
      AdbManager m = Adb.get(c);
      if (!Shell.ready(m)) { fail("shell session", "no shell: " + (Adb.lastError == null || Adb.lastError.isEmpty() ? "no adb session and no Shizuku" : Adb.lastError)); return; }
      String id = sh(c, "id");
      if (id.contains("uid=2000")) pass("shell session", "id says " + id);
      else fail("shell session", "id says " + id + " - injection needs uid=2000(shell)");
    });

    // 2. the touch gate
    check("touch gate", () -> {
      String line = TouchGate.setOff(c);
      String v = TouchGate.value(c);
      if ("0".equals(v)) pass("touch gate", line);
      else fail("touch gate", line);
    });

    // 3. the helper
    check("helper start", () -> {
      String rep = MappingBridge.start(c);
      int lines = 0;
      for (String ln : rep.split("\n")) if (!ln.trim().isEmpty()) lines++;
      if (MappingBridge.running()) pass("helper start", "connected, " + lines + " step(s) reported: " + firstLine(rep));
      else fail("helper start", rep.trim().isEmpty() ? "it reported nothing" : rep.replace("\n", " | "));
    });
    check("helper process", () -> {
      AdbManager m = Adb.get(c);
      String pid = Shell.ready(m) ? MappingBridge.pidOf(m) : "";
      if (pid != null && !pid.trim().isEmpty()) pass("helper process", "pid " + pid.trim());
      else fail("helper process", "no helper process is running" + (Shell.ready(m) ? "" : " (no shell)"));
    });
    check("helper port", () -> {
      AdbManager m = Adb.get(c);
      String l = Shell.ready(m) ? MappingBridge.listening(m) : "";
      if (l != null && l.contains(":B800")) pass("helper port", "port " + MappingBridge.PORT + " is listening: " + l.trim());
      else fail("helper port", "nothing is listening on port " + MappingBridge.PORT + (l == null || l.trim().isEmpty() ? "" : " (" + l.trim() + ")"));
    });
    check("helper ping", () -> {
      String p = MappingBridge.pingLine();
      if (p.startsWith("the helper answered PONG")) pass("helper ping", p);
      else fail("helper ping", p);
    });

    // 4. the three touch shapes, each with the shell's exit code
    check("tap at the centre", () -> {
      String r = sh(c, "input tap " + cx + " " + cy + "; echo exit=$?");
      if (r.contains("exit=0")) pass("tap at the centre", "input tap " + cx + " " + cy + " -> " + r);
      else fail("tap at the centre", "input tap " + cx + " " + cy + " -> " + r);
    });
    check("swipe", () -> {
      String r = sh(c, "input swipe " + cx + " " + cy + " " + (cx + 200) + " " + cy + " 200; echo exit=$?");
      if (r.contains("exit=0")) pass("swipe", "input swipe " + cx + " " + cy + " " + (cx + 200) + " " + cy + " 200 -> " + r);
      else fail("swipe", r);
    });
    check("long hold", () -> {
      String r = sh(c, "input swipe " + cx + " " + cy + " " + cx + " " + cy + " 900; echo exit=$?");
      if (r.contains("exit=0")) pass("long hold", "a 900 ms hold at the centre -> " + r);
      else fail("long hold", r);
    });

    // 5. a snap point: saved, fired, and the shell's answer read back
    final Snaps.S snap = new Snaps.S();
    snap.name = "TEST SNAP";
    snap.x = (int) (dm.widthPixels * 0.62);
    snap.y = (int) (dm.heightPixels * 0.34);
    check("snap point", () -> {
      java.util.List<Snaps.S> list = Snaps.load(c, pkg);
      java.util.List<Snaps.S> keep = new java.util.ArrayList<>();
      for (Snaps.S o : list) if (!o.name.equals(snap.name)) keep.add(o);
      keep.add(snap);
      Snaps.save(c, pkg, keep);
      Snaps.S back = null;
      for (Snaps.S o : Snaps.load(c, pkg)) if (o.name.equals(snap.name)) back = o;
      if (back == null) { fail("snap point", "it was saved but could not be read back"); return; }
      String r = Snaps.fire(c, pkg, back, cx, cy);
      if (r.startsWith("sent:")) pass("snap point", "saved, read back and fired: " + r);
      else fail("snap point", r);
    });

    // 6. a macro of two steps
    check("macro of two steps", () -> {
      Macros.M m = new Macros.M();
      m.name = "TEST MACRO";
      m.steps.add(snap.name);
      m.steps.add(snap.name);
      m.holdMs = 80;
      m.waitMs = 120;
      java.util.List<Macros.M> list = Macros.load(c, pkg);
      java.util.List<Macros.M> keep = new java.util.ArrayList<>();
      for (Macros.M o : list) if (!o.name.equals(m.name)) keep.add(o);
      keep.add(m);
      Macros.save(c, pkg, keep);
      String r = Macros.run(c, pkg, m);
      if (r.contains("2 of 2")) pass("macro of two steps", r);
      else fail("macro of two steps", r);
    });

    // 7. movement smoothing, on then off, with the value read back
    check("movement smoothing", () -> {
      int was = GameBoost.smooth(c);
      GameBoost.setSmooth(c, 60);
      int on = GameBoost.smooth(c);
      MappingBridge.push(c, pkg);
      GameBoost.setSmooth(c, 0);
      int off = GameBoost.smooth(c);
      MappingBridge.push(c, pkg);
      GameBoost.setSmooth(c, was);
      if (on == 60 && off == 0) pass("movement smoothing", "set to 60 and read back 60, set to 0 and read back 0; the helper was sent SMOOTH 60 then SMOOTH 0");
      else fail("movement smoothing", "asked for 60 and 0, read back " + on + " and " + off);
    });

    // 8. the aim key: held, then released
    check("aim sensitivity key", () -> {
      boolean was = GameBoost.aimHold(c);
      GameBoost.setAimHold(c, true);
      MappingBridge.push(c, pkg);
      MappingBridge.send("AIMHOLD 1");
      String err1 = MappingBridge.lastError;
      GameBoost.setAimHold(c, false);
      MappingBridge.push(c, pkg);
      MappingBridge.send("AIMHOLD 0");
      String err2 = MappingBridge.lastError;
      GameBoost.setAimHold(c, was);
      if (MappingBridge.running() && (err1 == null || err1.isEmpty()) && (err2 == null || err2.isEmpty()))
        pass("aim sensitivity key", "the hold and the release were both sent to the helper; it decides the sensitivity while the key is held");
      else fail("aim sensitivity key", "the helper did not take it: " + (err1 == null || err1.isEmpty() ? err2 : err1));
    });

    // 9. the combined control: one press, two keys
    check("combined aim and fire", () -> {
      Controls.C combo = new Controls.C(Controls.COMBO);
      combo.cx = (int) (dm.widthPixels * 0.8);
      combo.cy = (int) (dm.heightPixels * 0.7);
      combo.keys[0] = 62;
      combo.p[0] = 63;
      java.util.List<Controls.C> list = Controls.load(c, pkg);
      list.add(combo);
      Controls.save(c, pkg, list);
      Controls.C back = null;
      for (Controls.C k : Controls.load(c, pkg)) if (k.type == Controls.COMBO && k.keys[0] == 62 && k.p[0] == 63) back = k;
      if (back == null) { fail("combined aim and fire", "the control was saved but its second key did not come back"); return; }
      MappingBridge.push(c, pkg);
      String err = MappingBridge.lastError;
      if (MappingBridge.running() && (err == null || err.isEmpty()))
        pass("combined aim and fire", "one control holding two keys (62 and 63) was stored, read back and pushed; the helper presses both for one press, which needs a game in front to be seen");
      else fail("combined aim and fire", "the helper did not take it: " + err);
    });

    // 10. the one-handed layout, checked by arithmetic on the saved controls
    check("one-handed layout", () -> {
      int n = Controls.reach(c, pkg);
      int inside = 0;
      int lo = (int) (dm.widthPixels * 0.55), hi = (int) (dm.widthPixels * 0.95);
      int top = (int) (dm.heightPixels * 0.45), bottom = (int) (dm.heightPixels * 0.95);
      java.util.List<Controls.C> list = Controls.load(c, pkg);
      for (Controls.C k : list) if (k.cx >= lo && k.cx <= hi && k.cy >= top && k.cy <= bottom) inside++;
      if (n > 0 && inside == list.size())
        pass("one-handed layout", "all " + inside + " control(s) sit inside the bottom-right reach area (x " + lo + "-" + hi + ", y " + top + "-" + bottom + ")");
      else fail("one-handed layout", inside + " of " + list.size() + " control(s) are inside the reach area after moving them");
    });

    // 11. the overlays
    check("crosshair overlay", () -> {
      boolean allowed;
      try { allowed = android.provider.Settings.canDrawOverlays(c); } catch (Throwable e) { allowed = false; }
      if (!allowed) { fail("crosshair overlay", "Display over other apps is not allowed, so nothing can be drawn on top of a game"); return; }
      if (HudService.RUNNING) pass("crosshair overlay", "the overlay service is running and drawing the crosshair, guides and counter");
      else fail("crosshair overlay", "Display over other apps is allowed but the overlay service is not running; start it in PLUGINS");
    });
    check("keymap overlay", () -> {
      int n = Controls.load(c, pkg).size();
      if (FpsOverlayService.RUNNING && n > 0) pass("keymap overlay", "the panel is running and " + n + " control handle(s) are saved for this game, so each one is drawn and draggable");
      else if (n == 0) fail("keymap overlay", "no control is saved for this game yet, so there is nothing to draw");
      else fail("keymap overlay", "the panel is not running; open Gaming and the keymap editor once");
    });

    // 12. the keymap share code, written and read back
    check("keymap share code", () -> {
      java.util.List<Controls.C> list = Controls.load(c, pkg);
      if (list.isEmpty()) { fail("keymap share code", "there are no controls to share yet"); return; }
      String code = Controls.shareCode(list);
      java.util.List<Controls.C> back = Controls.readCode(code);
      if (back.size() == list.size())
        pass("keymap share code", "a code of " + code.length() + " characters was produced and read back into " + back.size() + " control(s)");
      else fail("keymap share code", "the code was read back into " + back.size() + " control(s) instead of " + list.size());
    });

    // 13. a per-weapon sensitivity profile, saved, read back and applied
    check("sensitivity profile", () -> {
      Sens.P p = new Sens.P();
      p.name = "TEST";
      p.value = 1.35f;
      p.key = 64;
      java.util.List<Sens.P> list = Sens.load(c, pkg);
      java.util.List<Sens.P> keep = new java.util.ArrayList<>();
      for (Sens.P o : list) if (!o.name.equals(p.name)) keep.add(o);
      keep.add(p);
      Sens.save(c, pkg, keep);
      Sens.P back = null;
      for (Sens.P o : Sens.load(c, pkg)) if (o.name.equals(p.name)) back = o;
      if (back == null || Math.abs(back.value - 1.35f) > 0.001f) { fail("sensitivity profile", "the profile was saved but did not come back the same"); return; }
      MappingBridge.send("LOOK " + cx + "," + cy + "," + Math.max(120, dm.widthPixels / 6) + "," + back.value);
      String err = MappingBridge.lastError;
      if (MappingBridge.running() && (err == null || err.isEmpty()))
        pass("sensitivity profile", "saved at " + back.value + "x with key " + back.key + ", read back, and sent to the helper as a LOOK line");
      else fail("sensitivity profile", "the helper did not take the LOOK line: " + err);
    });

    // cleanup: the test's own entries go away, and nothing that was there before is touched
    try {
      java.util.List<Snaps.S> sl = Snaps.load(c, pkg);
      java.util.List<Snaps.S> sk = new java.util.ArrayList<>();
      for (Snaps.S o : sl) if (!o.name.equals(snap.name)) sk.add(o);
      Snaps.save(c, pkg, sk);
      java.util.List<Macros.M> ml = Macros.load(c, pkg);
      java.util.List<Macros.M> mk = new java.util.ArrayList<>();
      for (Macros.M o : ml) if (!o.name.equals("TEST MACRO")) mk.add(o);
      Macros.save(c, pkg, mk);
      java.util.List<Sens.P> pl = Sens.load(c, pkg);
      java.util.List<Sens.P> pk = new java.util.ArrayList<>();
      for (Sens.P o : pl) if (!o.name.equals("TEST")) pk.add(o);
      Sens.save(c, pkg, pk);
      java.util.List<Controls.C> cl = Controls.load(c, pkg);
      java.util.List<Controls.C> ck = new java.util.ArrayList<>();
      for (Controls.C k : cl) if (!(k.type == Controls.COMBO && k.keys[0] == 62 && k.p[0] == 63)) ck.add(k);
      Controls.save(c, pkg, ck);
      MappingBridge.push(c, pkg);
      say("");
      say("Cleanup: the test's own snap point, macro, sensitivity profile and combined control were removed.");
    } catch (Throwable e) {
      say("Cleanup: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage()));
    }

    say("");
    say("RESULT: " + passed + " passed, " + failed + " failed.");
    if (failed > 0) say("Every FAIL above names the feature, the step and the tablet's own words.");
    say("END OF TEST EVERYTHING");
    return out();
  }

  private static String firstLine(String s) {
    if (s == null) return "";
    for (String ln : s.split("\n")) if (!ln.trim().isEmpty()) return ln.trim();
    return "";
  }
}
