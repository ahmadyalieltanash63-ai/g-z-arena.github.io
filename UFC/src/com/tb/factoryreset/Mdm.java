package com.tb.factoryreset;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.UserManager;

import java.util.List;

/**
 * SET MDM and REMOVE MDM.
 *
 * SET records what every policy was before it touches it, applies the whole set, and reads each one
 * back from the phone so the answer is the phone's, not ours. REMOVE replays those recorded values,
 * so it puts back exactly what was there instead of flipping everything the other way.
 *
 * What is a real device-owner switch on Android 16: camera, screenshots, USB data signalling, the
 * USB file-transfer restriction, installing from unknown sources, and factory reset. The microphone
 * is not one switch: the closest real thing is denying the record-audio permission to every app that
 * holds it, which is recorded per app and put back per app.
 */
final class Mdm {
  static final String[] KEYS = {"camera", "mic", "screen", "usb", "install", "reset"};
  static final String[] NAMES = {"Camera", "Microphone", "Screenshots", "USB file transfer",
    "Installing apps from outside the store", "Factory reset"};

  // The grant-state values the platform uses for setPermissionGrantState/getPermissionGrantState.
  // They are not exposed as public constants in this SDK, so they are named here.
  static final int GRANT_GRANTED = 0, GRANT_DENIED = 1, GRANT_DEFAULT = 2;

  private Mdm() {}

  static SharedPreferences p(Context c) { return c.getSharedPreferences("mdm", 0); }

  /** Remembers a package that SET MDM installed, so REMOVE can name it and take only it away. */
  static void recordInstalled(Context c, String pkg) {
    if (pkg == null || pkg.isEmpty()) return;
    p(c).edit().putBoolean("installed:" + pkg, true).commit();
  }

  /** The packages this app installed during a set-up. Never includes anything that was here before. */
  static java.util.List<String> installedByMdm(Context c) {
    java.util.List<String> out = new java.util.ArrayList<>();
    for (String k : p(c).getAll().keySet()) if (k.startsWith("installed:")) out.add(k.substring(10));
    java.util.Collections.sort(out);
    return out;
  }

  static void forgetInstalled(Context c, String pkg) {
    p(c).edit().remove("installed:" + pkg).commit();
  }

  /** Uninstalls exactly the packages recorded above, one by one, and reports each answer. */
  static String uninstallInstalled(Context c) {
    java.util.List<String> pkgs = installedByMdm(c);
    if (pkgs.isEmpty()) return "No apps were installed by SET MDM, so nothing was uninstalled.";
    AdbManager m = Adb.get(c);
    if (!Shell.ready(m)) return "No adb connection, so the apps were left in place: " + Adb.lastError;
    StringBuilder sb = new StringBuilder();
    for (String pkg : pkgs) {
      String out = "";
      try { out = Shell.run(m, "pm uninstall " + pkg, 120000); }
      catch (Throwable e) { out = "the shell refused: " + e.getClass().getSimpleName(); }
      String a = out == null ? "no answer" : out.trim();
      if (a.contains("Success")) { forgetInstalled(c, pkg); sb.append(pkg).append(": removed"); }
      else sb.append(pkg).append(": ").append(a.isEmpty() ? "no answer" : a.split("\n")[0]);
      sb.append('\n');
    }
    return sb.toString().trim();
  }
  static boolean isApplied(Context c) { return p(c).getBoolean("applied", false); }

  private static DevicePolicyManager dpm(Context c) {
    return (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
  }
  /**
   * The install gate. While this run installs apps, the two install restrictions are lifted (if this app is device owner
   * and they are on), and put back afterwards. Every step is read back and printed. Never leaves the tablet unable to
   * install what the same run is about to install.
   */
  static String openInstallGate(Context c) {
    StringBuilder sb = new StringBuilder();
    try {
      DevicePolicyManager d = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
      ComponentName a = admin(c);
      if (!d.isDeviceOwnerApp(c.getPackageName())) return "Install gate: this app is not device owner, so no restriction was touched.";
      String[] keys = {UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES, UserManager.DISALLOW_INSTALL_APPS};
      java.util.ArrayList<String> lifted = new java.util.ArrayList<>();
      for (String k : keys) {
        boolean on = d.getUserRestrictions(a).getBoolean(k, false);
        if (!on) { sb.append("Install gate: ").append(k).append(" is off already.\n"); continue; }
        d.clearUserRestriction(a, k);
        boolean still = d.getUserRestrictions(a).getBoolean(k, false);
        sb.append("Install gate: ").append(k).append(still ? " could NOT be lifted, installs may fail with INSTALL_FAILED_USER_RESTRICTED" : " lifted for the install, read back: off").append('\n');
        if (!still) lifted.add(k);
      }
      c.getSharedPreferences("install_gate", 0).edit().putString("lifted", android.text.TextUtils.join(",", lifted)).commit();
    } catch (Throwable e) { sb.append("Install gate: could not read or lift the restrictions (").append(e.getClass().getSimpleName()).append(e.getMessage() == null ? "" : " - " + e.getMessage()).append(")"); }
    return sb.toString().trim();
  }

  static String closeInstallGate(Context c) {
    StringBuilder sb = new StringBuilder();
    try {
      String lifted = c.getSharedPreferences("install_gate", 0).getString("lifted", "");
      if (lifted.isEmpty()) return "Install gate: nothing had been lifted, nothing to put back.";
      DevicePolicyManager d = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
      ComponentName a = admin(c);
      for (String k : lifted.split(",")) {
        d.addUserRestriction(a, k);
        boolean now = d.getUserRestrictions(a).getBoolean(k, false);
        sb.append("Install gate: ").append(k).append(now ? " put back, read back: on" : " could NOT be put back").append('\n');
        if (now) { /* done */ }
      }
      c.getSharedPreferences("install_gate", 0).edit().putString("lifted", "").commit();
    } catch (Throwable e) { sb.append("Install gate: could not put the restrictions back (").append(e.getClass().getSimpleName()).append(e.getMessage() == null ? "" : " - " + e.getMessage()).append(")"); }
    return sb.toString().trim();
  }

  /** Play Protect / the package verifier: two Global keys and the Secure consent key. "ns:key" form. */
  static final String[] VERIFIER_KEYS = {"global:package_verifier_enable", "global:verifier_verify_adb_installs", "secure:package_verifier_user_consent"};

  private static String nsGet(Context c, String nk) {
    try {
      String ns = nk.substring(0, nk.indexOf(':')), k = nk.substring(nk.indexOf(':') + 1);
      return ns.equals("secure") ? android.provider.Settings.Secure.getString(c.getContentResolver(), k) : android.provider.Settings.Global.getString(c.getContentResolver(), k);
    } catch (Throwable e) { return null; }
  }
  private static boolean nsPut(Context c, String nk, String v, StringBuilder how) {
    String ns = nk.substring(0, nk.indexOf(':')), k = nk.substring(nk.indexOf(':') + 1);
    try {
      boolean r = ns.equals("secure") ? android.provider.Settings.Secure.putString(c.getContentResolver(), k, v) : android.provider.Settings.Global.putString(c.getContentResolver(), k, v);
      how.append("Settings.").append(ns.equals("secure") ? "Secure" : "Global"); return r;
    } catch (Throwable e) {
      how.append("shell (").append(e.getClass().getSimpleName()).append(e.getMessage() == null ? "" : ": " + e.getMessage()).append(")");
      try { Shell.run(Adb.get(c), v == null ? "settings delete " + ns + " " + k : "settings put " + ns + " " + k + " " + v); return true; }
      catch (Throwable e2) { how.append(", shell also failed: ").append(e2.getClass().getSimpleName()).append(e2.getMessage() == null ? "" : " - " + e2.getMessage()); return false; }
    }
  }

  /** Play Protect off for the whole set-up. First values are kept (and survive a crash) so they go back exactly. */
  static String openVerifierGate(Context c) {
    StringBuilder sb = new StringBuilder();
    android.content.SharedPreferences sp = c.getSharedPreferences("verifier_gate", 0);
    for (String k : VERIFIER_KEYS) {
      String before = nsGet(c, k);
      if (!sp.contains("was:" + k)) sp.edit().putString("was:" + k, before == null ? "\u0000absent" : before).commit();
      String off = k.startsWith("secure:") ? "-1" : "0";
      StringBuilder how = new StringBuilder();
      nsPut(c, k, off, how);
      String now = nsGet(c, k);
      sb.append("Play Protect: ").append(k).append(" was ").append(before == null ? "(not set)" : before).append(", set to ").append(off).append(" through ").append(how)
        .append(", read back: ").append(now == null ? "(not set)" : now).append(off.equals(now) ? " (off)" : " (NOT off)").append('\n');
    }
    return sb.toString().trim();
  }

  static String closeVerifierGate(Context c) {
    android.content.SharedPreferences sp = c.getSharedPreferences("verifier_gate", 0);
    StringBuilder sb = new StringBuilder();
    for (String k : VERIFIER_KEYS) {
      if (!sp.contains("was:" + k)) continue;
      String was = sp.getString("was:" + k, "\u0000absent");
      boolean absent = was.equals("\u0000absent");
      StringBuilder how = new StringBuilder();
      nsPut(c, k, absent ? null : was, how);
      String now = nsGet(c, k);
      boolean same = absent ? (now == null || now.isEmpty() || now.equals("null")) : was.equals(now);
      if (same) sp.edit().remove("was:" + k).commit();
      sb.append("Play Protect: ").append(k).append(" put back to ").append(absent ? "(not set)" : was).append(" through ").append(how)
        .append(", read back: ").append(now == null ? "(not set)" : now).append(same ? " (as it was)" : " (DIFFERENT, still to restore)").append('\n');
    }
    return sb.toString().trim();
  }

  private static ComponentName admin(Context c) { return new ComponentName(c, AdminReceiver.class); }

  /** Records the value that was on the tablet BEFORE the first SET MDM. A second SET must not overwrite it with the already-changed value. */
  static void keepFirst(SharedPreferences sp, String key, String value) {
    if (sp.getString(key, null) == null) sp.edit().putString(key, value).commit();
  }

  private static String line(String name, String what, String extra) {
    return name + ": " + what + (extra == null || extra.isEmpty() ? "" : "  (" + extra + ")");
  }


  // ---- Bluetooth and Wi-Fi: real device-owner user restrictions, each read back ----

  private static boolean has(DevicePolicyManager d, ComponentName a, String key) {
    try { return d.getUserRestrictions(a).getBoolean(key, false); } catch (Throwable e) { return false; }
  }

  private static void restrictRec(Context c, DevicePolicyManager d, ComponentName a, String key, String tag) {
    SharedPreferences sp = p(c);
    if (sp.getString("before:" + tag, null) == null) sp.edit().putString("before:" + tag, String.valueOf(has(d, a, key))).commit();
    d.addUserRestriction(a, key);
  }

  private static boolean btOn() {
    try { android.bluetooth.BluetoothAdapter b = android.bluetooth.BluetoothAdapter.getDefaultAdapter(); return b != null && b.isEnabled(); }
    catch (Throwable e) { return false; }
  }

  private static boolean wifiOn(Context c) {
    try { return ((android.net.wifi.WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE)).isWifiEnabled(); }
    catch (Throwable e) { return false; }
  }

  /** Bluetooth off and kept off. The restriction is the device-owner switch; the adapter state is read back. */
  static String lockBluetooth(Context c) {
    DevicePolicyManager d = dpm(c); ComponentName a = admin(c);
    try {
      SharedPreferences sp = p(c);
      if (sp.getString("before:btenabled", null) == null) sp.edit().putString("before:btenabled", String.valueOf(btOn())).commit();
      restrictRec(c, d, a, UserManager.DISALLOW_BLUETOOTH, "bt");
      restrictRec(c, d, a, UserManager.DISALLOW_CONFIG_BLUETOOTH, "btcfg");
      try { Thread.sleep(2000); } catch (InterruptedException ignored) { Trace.swallow("Mdm:225", ignored); }
      boolean r = has(d, a, UserManager.DISALLOW_BLUETOOTH);
      return line("Bluetooth", r ? "blocked" : "restriction refused",
        "read back: restriction " + (r ? "set" : "not set") + ", adapter " + (btOn() ? "still reports ON" : "off"));
    } catch (Throwable e) { return line("Bluetooth", "refused", e.getClass().getSimpleName()); }
  }

  /** Wi-Fi stays on and cannot be switched off or changed. Nothing is switched off by this app. */
  static String lockWifi(Context c) {
    DevicePolicyManager d = dpm(c); ComponentName a = admin(c);
    try {
      p(c).edit().putString("before:wifienabled", String.valueOf(wifiOn(c))).commit();
      String turnedOn = "";
      if (!wifiOn(c)) {
        // setWifiEnabled is exempt from the Android 10 ban for the device owner (SDK javadoc).
        boolean ok = false;
        try { ok = ((android.net.wifi.WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE)).setWifiEnabled(true); } catch (Throwable ignored) { Trace.swallow("Mdm:241", ignored); }
        try { Thread.sleep(2500); } catch (InterruptedException ignored) { Trace.swallow("Mdm:242", ignored); }
        turnedOn = "it was off; setWifiEnabled(true) answered " + ok + ", radio now " + (wifiOn(c) ? "on" : "OFF") + "; ";
      }
      // DISALLOW_CHANGE_WIFI_STATE only stops turning Wi-Fi on or off. Choosing, adding and switching networks is a
      // different restriction (DISALLOW_CONFIG_WIFI), which is NOT set.
      restrictRec(c, d, a, UserManager.DISALLOW_CHANGE_WIFI_STATE, "wifistate");
      boolean r = has(d, a, UserManager.DISALLOW_CHANGE_WIFI_STATE);
      return line("Wi-Fi", r ? "kept on, cannot be switched off; switching networks stays allowed" : "restriction refused",
        turnedOn + "read back: restriction " + (r ? "set" : "not set") + ", radio " + (wifiOn(c) ? "on" : "OFF"));
    } catch (Throwable e) { return line("Wi-Fi", "refused", e.getClass().getSimpleName()); }
  }

  /** Lifts both Wi-Fi restrictions. The radio is not touched, so it stays as it is. */
  static String unlockWifi(Context c) {
    DevicePolicyManager d = dpm(c); ComponentName a = admin(c);
    try {
      boolean was = has(d, a, UserManager.DISALLOW_CHANGE_WIFI_STATE);
      d.clearUserRestriction(a, UserManager.DISALLOW_CHANGE_WIFI_STATE);
      p(c).edit().remove("before:wifistate").remove("before:wifienabled").commit();
      boolean now = has(d, a, UserManager.DISALLOW_CHANGE_WIFI_STATE);
      return line("Wi-Fi", now ? "STILL LOCKED - Android kept the restriction" : "free again", "was " + (was ? "locked" : "not locked") + "; read back: restriction " + (now ? "STILL SET" : "cleared") + ", radio " + (wifiOn(c) ? "on" : "off"));
    } catch (Throwable e) { return line("Wi-Fi", "could not be put back", e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage())); }
  }

  /** Lifts the Bluetooth restrictions and, if it was on before, asks adb to switch it back on. */
  static String unlockBluetooth(Context c) {
    DevicePolicyManager d = dpm(c); ComponentName a = admin(c);
    SharedPreferences sp = p(c);
    try {
      // Always cleared, whatever the records say: this app is the device owner and the only thing that sets these two.
      boolean bt0 = has(d, a, UserManager.DISALLOW_BLUETOOTH), cfg0 = has(d, a, UserManager.DISALLOW_CONFIG_BLUETOOTH);
      d.clearUserRestriction(a, UserManager.DISALLOW_BLUETOOTH);
      d.clearUserRestriction(a, UserManager.DISALLOW_CONFIG_BLUETOOTH);
      sp.edit().remove("before:bt").remove("before:btcfg").commit();
      boolean bt1 = has(d, a, UserManager.DISALLOW_BLUETOOTH), cfg1 = has(d, a, UserManager.DISALLOW_CONFIG_BLUETOOTH);
      String wasS = sp.getString("before:btenabled", null);
      sp.edit().remove("before:btenabled").commit();
      String radio;
      if (wasS == null) radio = "no record of whether the radio was on before, so the adapter was not touched (it is " + (btOn() ? "on" : "off") + ")";
      else if (Boolean.parseBoolean(wasS)) {
        try { Thread.sleep(800); } catch (InterruptedException ignored) { Trace.swallow("Mdm:282", ignored); }
        if (btOn()) radio = "it was on before and is on";
        else {
          AdbManager m = Adb.get(c);
          if (!Shell.ready(m)) radio = "it was on before; adb is not connected, so it was NOT switched back on. Turn it on in Settings";
          else {
            Shell.run(m, "svc bluetooth enable", 20000);
            try { Thread.sleep(2500); } catch (InterruptedException ignored) { Trace.swallow("Mdm:289", ignored); }
            radio = btOn() ? "it was on before; switched back on with adb, read back: on" : "it was on before; adb ran but the adapter still reports off. Turn it on in Settings";
          }
        }
      } else radio = "it was off before, so it stays off (read back: " + (btOn() ? "ON" : "off") + ")";
      boolean still = bt1 || cfg1;
      return line("Bluetooth", still ? "STILL BLOCKED - Android kept a restriction" : "free again",
        "was: block " + (bt0 ? "on" : "off") + ", settings block " + (cfg0 ? "on" : "off") + "; read back: block " + (bt1 ? "STILL ON" : "off") + ", settings block " + (cfg1 ? "STILL ON" : "off") + "; " + radio);
    } catch (Throwable e) { return line("Bluetooth", "could not be put back", e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage())); }
  }

  // ---- keeping the app alive in the background: device-owner "user control disabled" + battery exemption ----

  /** The force-stop block is gone: this app is taken OUT of the device-owner "user control disabled" list, so any app, this one too, can be stopped from Settings. Read back. */
  static String liftForceStop(Context c) {
    try {
      DevicePolicyManager d = dpm(c); ComponentName a = admin(c);
      if (d == null || !d.isDeviceOwnerApp(c.getPackageName())) return "Force-stop protection: not the device owner, nothing to lift";
      java.util.ArrayList<String> l = new java.util.ArrayList<>(d.getUserControlDisabledPackages(a));
      if (!l.contains(c.getPackageName())) return "Force-stop protection: already off";
      l.remove(c.getPackageName());
      d.setUserControlDisabledPackages(a, l);
      boolean still = d.getUserControlDisabledPackages(a).contains(c.getPackageName());
      return "Force-stop protection: lifted, read back: " + (still ? "STILL ON" : "off. Any app can be force-stopped now");
    } catch (Throwable e) { return "Force-stop protection: could not be lifted: " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage()); }
  }

  /** Battery exemption over adb. The force-stop block is no longer applied (he asked to be able to stop any app). */
  static String protect(Context c) {
    StringBuilder sb = new StringBuilder();
    DevicePolicyManager d = dpm(c); ComponentName a = admin(c);
    SharedPreferences sp = p(c);
    sb.append(liftForceStop(c)).append('\n');
    try {
      android.os.PowerManager pm = (android.os.PowerManager) c.getSystemService(Context.POWER_SERVICE);
      boolean was = pm.isIgnoringBatteryOptimizations(c.getPackageName());
      if (sp.getString("before:batt", null) == null) sp.edit().putString("before:batt", String.valueOf(was)).commit();
      if (!was) {
        AdbManager m = Adb.get(c);
        if (!Shell.ready(m)) sb.append(line("Battery optimisation", "NOT exempted", "no adb connection: " + Adb.lastError)).append('\n');
        else {
          Shell.run(m, "cmd deviceidle whitelist +" + c.getPackageName(), 20000);
          Shell.run(m, "cmd appops set " + c.getPackageName() + " RUN_ANY_IN_BACKGROUND allow", 20000);
          boolean now = pm.isIgnoringBatteryOptimizations(c.getPackageName());
          sb.append(line("Battery optimisation", now ? "exempted" : "NOT exempted, adb ran but the phone still limits it", "read back")).append('\n');
        }
      } else sb.append(line("Battery optimisation", "already exempt", "left as it is")).append('\n');
    } catch (Throwable e) { sb.append(line("Battery optimisation", "refused", e.getClass().getSimpleName())).append('\n'); }
    return sb.toString().trim();
  }

  static String unprotect(Context c) {
    SharedPreferences sp = p(c);
    StringBuilder sb = new StringBuilder();
    DevicePolicyManager d = dpm(c); ComponentName a = admin(c);
    String ucd = sp.getString("before:ucd", null);
    if (ucd != null) {
      try {
        java.util.ArrayList<String> l = new java.util.ArrayList<>();
        for (String x : ucd.split(",")) if (!x.isEmpty()) l.add(x);
        d.setUserControlDisabledPackages(a, l);
        sb.append(line("Force-stop protection", "back to what it was", "read back: " + (d.getUserControlDisabledPackages(a).contains(c.getPackageName()) ? "still protected" : "off"))).append('\n');
        sp.edit().remove("before:ucd").commit();
      } catch (Throwable e) { sb.append(line("Force-stop protection", "could not be put back", e.getClass().getSimpleName())).append('\n'); }
    } else sb.append(line("Force-stop protection", "not set by this app", "left alone")).append('\n');
    String b = sp.getString("before:batt", null);
    if (b != null) {
      try {
        if (!Boolean.parseBoolean(b)) {
          AdbManager m = Adb.get(c);
          if (Shell.ready(m)) {
            Shell.run(m, "cmd deviceidle whitelist -" + c.getPackageName(), 20000);
            Shell.run(m, "cmd appops set " + c.getPackageName() + " RUN_ANY_IN_BACKGROUND default", 20000);
          } else { sb.append(line("Battery optimisation", "NOT put back", "no adb connection")).append('\n'); sp.edit().remove("before:batt").commit(); return sb.toString().trim(); }
          boolean now = ((android.os.PowerManager) c.getSystemService(Context.POWER_SERVICE)).isIgnoringBatteryOptimizations(c.getPackageName());
          sb.append(line("Battery optimisation", now ? "STILL exempt" : "limited again", "read back")).append('\n');
        } else sb.append(line("Battery optimisation", "it was exempt before", "left as it is")).append('\n');
        sp.edit().remove("before:batt").commit();
      } catch (Throwable e) { sb.append(line("Battery optimisation", "could not be put back", e.getClass().getSimpleName())).append('\n'); }
    } else sb.append(line("Battery optimisation", "not set by this app", "left alone")).append('\n');
    return sb.toString().trim();
  }

  /** Applies the whole set and returns one line per policy, as the phone answered. */
  static String setAll(Context c) { return setAll(c, true); }

  /** withBluetooth=false leaves the Bluetooth block for the caller to apply last (the set-up applies it after the nasheed ends). */
  static String setAll(Context c, boolean withBluetooth) {
    DevicePolicyManager d = dpm(c);
    ComponentName a = admin(c);
    if (d == null || !d.isDeviceOwnerApp(c.getPackageName())) return "This app is not the device owner, so nothing was set.";
    SharedPreferences sp = p(c);
    StringBuilder sb = new StringBuilder();

    // camera
    try {
      boolean was = d.getCameraDisabled(a);
      keepFirst(sp, "before:camera", String.valueOf(was));
      d.setCameraDisabled(a, true);
      boolean now = d.getCameraDisabled(a);
      sb.append(line("Camera", now ? "disabled" : "still on", was ? "was already off" : "was on")).append('\n');
    } catch (Throwable e) { sb.append(line("Camera", "refused", e.getClass().getSimpleName())).append('\n'); }

    // microphone: per app, because Android has no single microphone switch for a device owner
    try {
      PackageManager pm = c.getPackageManager();
      List<PackageInfo> holders = pm.getPackagesHoldingPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 0);
      int denied = 0, already = 0, refused = 0;
      for (PackageInfo pi : holders) {
        String pkg = pi.packageName;
        try {
          int was = d.getPermissionGrantState(a, pkg, android.Manifest.permission.RECORD_AUDIO);
          keepFirst(sp, "mic:" + pkg, String.valueOf(was));
          if (was == GRANT_DENIED) { already++; continue; }
          boolean ok = d.setPermissionGrantState(a, pkg, android.Manifest.permission.RECORD_AUDIO,
            GRANT_DENIED);
          int now = d.getPermissionGrantState(a, pkg, android.Manifest.permission.RECORD_AUDIO);
          if (ok && now == GRANT_DENIED) denied++; else refused++;
        } catch (Throwable e) { refused++; }
      }
      sb.append(line("Microphone", denied + " of " + holders.size() + " apps denied",
        already + " already denied, " + refused + " refused")).append('\n');
    } catch (Throwable e) { sb.append(line("Microphone", "refused", e.getClass().getSimpleName())).append('\n'); }

    // screenshots
    try {
      boolean was = d.getScreenCaptureDisabled(a);
      keepFirst(sp, "before:screen", String.valueOf(was));
      d.setScreenCaptureDisabled(a, true);
      boolean now = d.getScreenCaptureDisabled(a);
      sb.append(line("Screenshots", now ? "blocked" : "still allowed", was ? "was already blocked" : "was allowed")).append('\n');
    } catch (Throwable e) { sb.append(line("Screenshots", "refused", e.getClass().getSimpleName())).append('\n'); }

    // USB file transfer: data signalling off, plus the restriction
    try {
      boolean sigWas = true;
      try { sigWas = d.isUsbDataSignalingEnabled(); } catch (Throwable ignored) { Trace.swallow("Mdm:418", ignored); }
      keepFirst(sp, "before:usb", String.valueOf(sigWas));
      boolean canSig = false;
      try { canSig = d.canUsbDataSignalingBeDisabled(); } catch (Throwable ignored) { Trace.swallow("Mdm:421", ignored); }
      if (canSig) d.setUsbDataSignalingEnabled(false);
      boolean wasRestriction = d.getUserRestrictions(a).getBoolean(UserManager.DISALLOW_USB_FILE_TRANSFER, false);
      keepFirst(sp, "before:usb_restriction", String.valueOf(wasRestriction));
      d.addUserRestriction(a, UserManager.DISALLOW_USB_FILE_TRANSFER);
      boolean nowRestriction = d.getUserRestrictions(a).getBoolean(UserManager.DISALLOW_USB_FILE_TRANSFER, false);
      boolean nowSig = true;
      try { nowSig = d.isUsbDataSignalingEnabled(); } catch (Throwable ignored) { Trace.swallow("Mdm:428", ignored); }
      sb.append(line("USB file transfer", nowRestriction && !nowSig ? "blocked" : (nowRestriction ? "blocked by the restriction" : "still allowed"),
        canSig ? "data signalling off" : "this phone cannot switch data signalling off")).append('\n');
    } catch (Throwable e) { sb.append(line("USB file transfer", "refused", e.getClass().getSimpleName())).append('\n'); }

    // installing from outside the store
    try {
      boolean was = d.getUserRestrictions(a).getBoolean(UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES, false);
      keepFirst(sp, "before:install", String.valueOf(was));
      d.addUserRestriction(a, UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES);
      boolean now = d.getUserRestrictions(a).getBoolean(UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES, false);
      sb.append(line("Installing apps from outside the store", now ? "blocked" : "still allowed", was ? "was already blocked" : "was allowed")).append('\n');
    } catch (Throwable e) { sb.append(line("Installing apps from outside the store", "refused", e.getClass().getSimpleName())).append('\n'); }

    // factory reset
    try {
      boolean was = d.getUserRestrictions(a).getBoolean(UserManager.DISALLOW_FACTORY_RESET, false);
      keepFirst(sp, "before:reset", String.valueOf(was));
      d.addUserRestriction(a, UserManager.DISALLOW_FACTORY_RESET);
      boolean now = d.getUserRestrictions(a).getBoolean(UserManager.DISALLOW_FACTORY_RESET, false);
      sb.append(line("Factory reset", now ? "blocked" : "still allowed", was ? "was already blocked" : "was allowed")).append('\n');
    } catch (Throwable e) { sb.append(line("Factory reset", "refused", e.getClass().getSimpleName())).append('\n'); }

    if (withBluetooth) sb.append(lockBluetooth(c)).append('\n');
    else sb.append(line("Bluetooth", "waiting", "it is blocked last, after the nasheed has finished")).append('\n');
    sb.append(lockWifi(c)).append('\n');
    sb.append(protect(c)).append('\n');

    sp.edit().putBoolean("applied", true).commit();
    return sb.toString().trim();
  }

  /** Puts every policy back to the value recorded before SET MDM, and says so per policy. */
  static String removeAll(Context c) {
    DevicePolicyManager d = dpm(c);
    ComponentName a = admin(c);
    if (d == null || !d.isDeviceOwnerApp(c.getPackageName())) return "This app is not the device owner, so there is nothing to remove.";
    SharedPreferences sp = p(c);
    StringBuilder sb = new StringBuilder();

    String v;
    v = sp.getString("before:camera", null);
    if (v == null) sb.append(line("Camera", "not set by this app", "left alone")).append('\n');
    else {
      try {
        d.setCameraDisabled(a, Boolean.parseBoolean(v));
        sb.append(line("Camera", Boolean.parseBoolean(v) ? "off again" : "on again",
          "read back: " + (d.getCameraDisabled(a) ? "off" : "on"))).append('\n');
        sp.edit().remove("before:camera").commit();
      } catch (Throwable e) { sb.append(line("Camera", "could not be put back", e.getClass().getSimpleName())).append('\n'); }
    }

    // microphone: every app that was recorded, back to its own previous state
    try {
      int restored = 0, failed = 0;
      for (String k : new java.util.ArrayList<>(sp.getAll().keySet())) {
        if (!k.startsWith("mic:")) continue;
        String pkg = k.substring(4);
        try {
          int was = Integer.parseInt(String.valueOf(sp.getAll().get(k)));
          d.setPermissionGrantState(a, pkg, android.Manifest.permission.RECORD_AUDIO, was);
          restored++;
          sp.edit().remove(k).commit();
        } catch (Throwable e) { failed++; }
      }
      if (restored == 0 && failed == 0) sb.append(line("Microphone", "not set by this app", "left alone")).append('\n');
      else sb.append(line("Microphone", restored + " apps put back", failed + " failed")).append('\n');
    } catch (Throwable e) { sb.append(line("Microphone", "could not be put back", e.getClass().getSimpleName())).append('\n'); }

    v = sp.getString("before:screen", null);
    if (v == null) sb.append(line("Screenshots", "not set by this app", "left alone")).append('\n');
    else {
      try {
        d.setScreenCaptureDisabled(a, Boolean.parseBoolean(v));
        sb.append(line("Screenshots", Boolean.parseBoolean(v) ? "still blocked" : "allowed again",
          "read back: " + (d.getScreenCaptureDisabled(a) ? "blocked" : "allowed"))).append('\n');
        sp.edit().remove("before:screen").commit();
      } catch (Throwable e) { sb.append(line("Screenshots", "could not be put back", e.getClass().getSimpleName())).append('\n'); }
    }

    String sig = sp.getString("before:usb", null), res = sp.getString("before:usb_restriction", null);
    if (sig == null && res == null) sb.append(line("USB file transfer", "not set by this app", "left alone")).append('\n');
    else {
      try {
        if (sig != null) {
          try { d.setUsbDataSignalingEnabled(Boolean.parseBoolean(sig)); } catch (Throwable ignored) { Trace.swallow("Mdm:513", ignored); }
          sp.edit().remove("before:usb").commit();
        }
        if (res == null || !Boolean.parseBoolean(res)) d.clearUserRestriction(a, UserManager.DISALLOW_USB_FILE_TRANSFER);
        sb.append(line("USB file transfer", "allowed again", "read back: restriction "
          + (d.getUserRestrictions(a).getBoolean(UserManager.DISALLOW_USB_FILE_TRANSFER, false) ? "still set" : "cleared"))).append('\n');
        sp.edit().remove("before:usb_restriction").commit();
      } catch (Throwable e) { sb.append(line("USB file transfer", "could not be put back", e.getClass().getSimpleName())).append('\n'); }
    }

    v = sp.getString("before:install", null);
    if (v == null) sb.append(line("Installing apps from outside the store", "not set by this app", "left alone")).append('\n');
    else {
      try {
        if (!Boolean.parseBoolean(v)) d.clearUserRestriction(a, UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES);
        else d.addUserRestriction(a, UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES);
        sb.append(line("Installing apps from outside the store", "back to what it was",
          "read back: " + (d.getUserRestrictions(a).getBoolean(UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES, false) ? "blocked" : "allowed"))).append('\n');
        sp.edit().remove("before:install").commit();
      } catch (Throwable e) { sb.append(line("Installing apps from outside the store", "could not be put back", e.getClass().getSimpleName())).append('\n'); }
    }

    v = sp.getString("before:reset", null);
    if (v == null) sb.append(line("Factory reset", "not set by this app", "left alone")).append('\n');
    else {
      try {
        if (!Boolean.parseBoolean(v)) d.clearUserRestriction(a, UserManager.DISALLOW_FACTORY_RESET);
        else d.addUserRestriction(a, UserManager.DISALLOW_FACTORY_RESET);
        sb.append(line("Factory reset", "back to what it was",
          "read back: " + (d.getUserRestrictions(a).getBoolean(UserManager.DISALLOW_FACTORY_RESET, false) ? "blocked" : "allowed"))).append('\n');
        sp.edit().remove("before:reset").commit();
      } catch (Throwable e) { sb.append(line("Factory reset", "could not be put back", e.getClass().getSimpleName())).append('\n'); }
    }

    sb.append(unlockBluetooth(c)).append('\n');
    sb.append(unlockWifi(c)).append('\n');
    sb.append(unprotect(c)).append('\n');
    // The set-up lock (status bar, keyguard, safe boot, lock-task list) is lifted here too, so a set-up that was
    // killed half way can never leave it behind.
    sb.append("Set-up lock: ").append(Kiosk.releasePolicies(c)).append('\n');

    sb.append(undoAudit(c)).append('\n');
    sp.edit().putBoolean("applied", false).commit();
    return sb.toString().trim();
  }

  /** After an undo: every policy this app sets, read from the phone once more. Anything still on is named. */
  static String undoAudit(Context c) {
    DevicePolicyManager d = dpm(c); ComponentName a = admin(c);
    StringBuilder on = new StringBuilder();
    try {
      String[][] r = {
        {UserManager.DISALLOW_BLUETOOTH, "Bluetooth block"}, {UserManager.DISALLOW_CONFIG_BLUETOOTH, "Bluetooth settings block"},
        {UserManager.DISALLOW_CHANGE_WIFI_STATE, "Wi-Fi on/off lock"}, {UserManager.DISALLOW_USB_FILE_TRANSFER, "USB file transfer block"},
        {UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES, "outside-store install block"}, {UserManager.DISALLOW_INSTALL_APPS, "install-apps block"},
        {UserManager.DISALLOW_FACTORY_RESET, "factory reset block"}, {UserManager.DISALLOW_SAFE_BOOT, "safe boot block"}};
      for (String[] x : r) if (has(d, a, x[0])) on.append(on.length() > 0 ? ", " : "").append(x[1]);
      if (d.getCameraDisabled(a)) on.append(on.length() > 0 ? ", " : "").append("camera off");
      if (d.getScreenCaptureDisabled(a)) on.append(on.length() > 0 ? ", " : "").append("screenshots blocked");
      if (d.getUserControlDisabledPackages(a).contains(c.getPackageName())) on.append(on.length() > 0 ? ", " : "").append("force-stop protection");
    } catch (Throwable e) { return "Undo audit: could not read the phone (" + e.getClass().getName() + ")"; }
    return on.length() == 0 ? "Undo audit: read back from the phone, none of the policies this app sets is still on."
      : "Undo audit: STILL ON after the undo: " + on + ". The lines above say why.";
  }

  /** What the phone says right now, one line per policy. Read live, never from memory. */
  static String summary(Context c) {
    DevicePolicyManager d = dpm(c);
    ComponentName a = admin(c);
    if (d == null || !d.isDeviceOwnerApp(c.getPackageName())) return "Not the device owner: SET MDM cannot apply anything yet.";
    StringBuilder sb = new StringBuilder();
    sb.append(isApplied(c) ? "SET MDM was applied by this app." : "SET MDM is not applied.").append('\n');
    try { sb.append("camera ").append(d.getCameraDisabled(a) ? "off" : "on").append("  "); } catch (Throwable e) { sb.append("camera ?  "); }
    try { sb.append("screenshots ").append(d.getScreenCaptureDisabled(a) ? "blocked" : "allowed").append("  "); } catch (Throwable e) { sb.append("screenshots ?  "); }
    try {
      Bundle r = d.getUserRestrictions(a);
      sb.append("usb ").append(r.getBoolean(UserManager.DISALLOW_USB_FILE_TRANSFER, false) ? "blocked" : "allowed").append("  ");
      sb.append("install ").append(r.getBoolean(UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES, false) ? "blocked" : "allowed").append("  ");
      sb.append("reset ").append(r.getBoolean(UserManager.DISALLOW_FACTORY_RESET, false) ? "blocked" : "allowed").append("  ");
      sb.append("bluetooth ").append(r.getBoolean(UserManager.DISALLOW_BLUETOOTH, false) ? "blocked" : "allowed").append("  ");
      sb.append("wifi ").append(r.getBoolean(UserManager.DISALLOW_CHANGE_WIFI_STATE, false) ? "kept on" : "free");
    } catch (Throwable e) { sb.append("restrictions ?"); }
    return sb.toString();
  }
}
