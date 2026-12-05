package com.tb.factoryreset;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;

/**
 * One tap that turns everything on, and then says what each thing got.
 *
 * Every capability the app needs is listed here once, with the phone's own check for it and the one
 * screen that grants it. ACTIVATE ALL walks the list in order: what can be done without a screen is
 * done at once, and what needs a screen opens that screen and waits for him. Nothing is assumed:
 * after the walk, each line is read back from the phone, so a refusal shows as a refusal in the
 * phone's own terms rather than as a silent failure.
 *
 * Device owner is not in this list on purpose: it is granted from Settings by hand and the app reads
 * it back, and it must never be re-requested from here.
 */
final class ActivateAll {

  private ActivateAll() {}

  /** One capability: its name, whether the phone says it is on, and how to ask for it. */
  static final class Step {
    final String name;
    final boolean on;
    final String state;
    final Intent ask;        // null when there is nothing to open
    final Runnable direct;   // null when it needs a screen

    Step(String name, boolean on, String state, Intent ask, Runnable direct) {
      this.name = name; this.on = on; this.state = state; this.ask = ask; this.direct = direct;
    }
  }

  static boolean isOwner(Context c) {
    android.app.admin.DevicePolicyManager d = (android.app.admin.DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
    try { return d != null && d.isDeviceOwnerApp(c.getPackageName()); } catch (Throwable e) { return false; }
  }

  static boolean canInstall(Context c) {
    try { return c.getPackageManager().canRequestPackageInstalls(); } catch (Throwable e) { return false; }
  }

  /** Every capability, read from the phone right now. */
  static java.util.List<Step> steps(final Activity a) {
    java.util.ArrayList<Step> out = new java.util.ArrayList<>();
    final String pkg = a.getPackageName();

    out.add(new Step("Device owner", isOwner(a),
      isOwner(a) ? "granted. Left alone: it comes from Settings, and this button never touches it." : "not device owner. That one is set from Settings by hand; this button does not ask for it.",
      null, null));

    out.add(new Step("Display over other apps", Settings.canDrawOverlays(a),
      Settings.canDrawOverlays(a) ? "granted. The drawer and the counter can draw over a game." : "not granted. Android's own screen opens to allow it.",
      new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + pkg)), null));

    out.add(new Step("Do Not Disturb access", GameBoost.dndAllowed(a),
      GameBoost.dndAllowed(a) ? "granted. Do Not Disturb can be switched before a game and put back after it." : "not granted. Android's own screen opens to allow it.",
      new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS), null));

    out.add(new Step("Install updates from this app", canInstall(a),
      canInstall(a) ? "granted. The updater can install what it downloads." : "not granted. Android's own screen opens to allow it.",
      new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + pkg)), null));

    boolean exempt = KeepAliveService.batteryFree(a);
    out.add(new Step("Battery: no restrictions", exempt,
      exempt ? "granted. Android will not put the app to sleep in the background." : "not granted. Android's own question opens to allow it.",
      new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + pkg)), null));

    boolean canWrite = Wireless.canWrite(a);
    out.add(new Step("Wireless debugging permission (one grant for everything)", canWrite,
      canWrite ? "granted once, and every feature reads this same grant: display, animation, the bridge and the updater. Nothing turns it off when another feature is switched on."
        : "not granted yet. It is given once by ACTIVATE (the pairing step) and then used by every feature; it is never asked for twice.",
      null, null));

    final boolean bridge = MappingBridge.running();
    out.add(new Step("Touch bridge (keys and touches into a game)", bridge,
      bridge ? "running. Keys, mouse and the recoil pull reach the game through it." : "not running. It is started here; it needs the wireless debugging session below.",
      null, () -> { if (!MappingBridge.running()) { String r = MappingBridge.start(a); for (String ln : r.split("\n")) Activator.log("ACTIVATE ALL, bridge: " + ln); } }));

    final boolean adb = Adb.connected();
    out.add(new Step("Wireless debugging session", adb,
      adb ? "connected. The app can read and set what Android hides from ordinary apps." : "not connected. It needs the one-time pairing: open Pair and activate, put the pairing code in, and this line turns green.",
      null, null));

    final boolean drawer = FpsOverlayService.RUNNING;
    out.add(new Step("Drawer and frame counter", drawer,
      drawer ? "running." : "not running. It is started here.",
      null, () -> {
        if (FpsOverlayService.RUNNING) return;
        Intent i = new Intent(a, FpsOverlayService.class);
        if (android.os.Build.VERSION.SDK_INT >= 26) a.startForegroundService(i); else a.startService(i);
      }));

    out.add(new Step("Keep alive in the background", KeepAliveService.on(a),
      KeepAliveService.on(a) ? "on. The app comes back after a restart of the phone." : "off. Switched on here.",
      null, () -> { if (!KeepAliveService.on(a)) KeepAliveService.setOn(a, true); }));

    return out;
  }

  /** The whole list as he reads it: one line each, on or not, with the reason. */
  static String report(Activity a) {
    StringBuilder sb = new StringBuilder();
    for (Step s : steps(a)) {
      sb.append(s.on ? "\u2713 " : "\u2717 ").append(s.name).append(": ").append(s.state).append('\n');
    }
    return sb.toString().trim();
  }

  /** The screens that must be granted in order, so the walk never stacks two of them. */
  static java.util.List<Intent> screens(Activity a) {
    java.util.ArrayList<Intent> out = new java.util.ArrayList<>();
    for (Step s : steps(a)) if (!s.on && s.ask != null) out.add(s.ask);
    return out;
  }

  /** Everything that needs no screen, done now. Returns what it did, one line each. */
  static String direct(Activity a) {
    StringBuilder sb = new StringBuilder();
    for (Step s : steps(a)) {
      if (s.on || s.direct == null) continue;
      try { s.direct.run(); sb.append("Did: ").append(s.name).append(".\n"); }
      catch (Throwable e) { sb.append("Failed: ").append(s.name).append(": ").append(e.getClass().getSimpleName()).append(e.getMessage() == null ? "" : " - " + e.getMessage()).append('\n'); }
    }
    return sb.toString().trim();
  }
}
