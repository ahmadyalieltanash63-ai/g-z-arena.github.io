package com.tb.factoryreset;

import android.content.Context;

/** The SET MDM / REMOVE MDM body, shared by the screen buttons and the background set-up service. */
final class MdmRun {
  private MdmRun() {}

  /** Blocking: call off the UI thread. Every part prints what the phone answered; a failure names its reason. */
  static String run(Context c, boolean set, boolean uninstallApps) { return run(c, set, uninstallApps, true); }

  static String run(Context c, boolean set, boolean uninstallApps, boolean withBluetooth) {
    String r;
    String w;
    try {
      if (set) w = "Wallpapers before the change:\n" + Wallpaper.saveCurrent(c) + "\n" + Wallpaper.applyBundled(c, null, null);
      else w = "Wallpapers:\n" + Wallpaper.restoreSaved(c);
    } catch (Throwable e) { w = "Wallpapers failed: " + e.getClass().getSimpleName() + " - " + e.getMessage(); }
    String wifi;
    try { wifi = set ? "Wi-Fi:\n" + WifiSetup.add(c) : WifiSetup.keepLine(); }
    catch (Throwable e) { wifi = "Wi-Fi failed: " + e.getClass().getSimpleName() + " - " + e.getMessage(); }
    try { r = set ? Mdm.setAll(c, withBluetooth) : Mdm.removeAll(c); }
    catch (Throwable e) { r = "Failed: " + e.getClass().getSimpleName() + " - " + e.getMessage(); }
    r = r + "\n\n" + w + "\n\n" + wifi;
    if (!set && uninstallApps) {
      String u;
      try { u = Mdm.uninstallInstalled(c); } catch (Throwable e) { u = "Uninstall failed: " + e.getClass().getSimpleName(); }
      r = r + "\n\nApps installed by SET MDM:\n" + u;
    }
    return r;
  }
}
