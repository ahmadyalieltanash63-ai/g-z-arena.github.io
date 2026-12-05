package com.tb.factoryreset;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.UserManager;

/**
 * Keeps him inside the app for the length of the set-up: lock task mode, no status bar, no keyguard,
 * no safe boot. Engaged by the set-up only, and released the moment the run ends, whether it
 * finished, failed or was stopped. REMOVE MDM never touches it.
 *
 * What this cannot do, and does not pretend to: a long press of the power button is a hardware
 * reset. No app can block that.
 */
final class Kiosk {
  static volatile boolean ENGAGED = false;

  private Kiosk() {}

  static SharedPreferences p(Context c) { return c.getSharedPreferences("kiosk", 0); }

  static String pin(Context c) { return p(c).getString("pin", ""); }

  static boolean validPin(String s) { return s != null && s.matches("[0-9]{4}"); }

  static void setPin(Context c, String s) { p(c).edit().putString("pin", validPin(s) ? s : "").commit(); }

  static boolean pinMatches(Context c, String s) {
    String saved = pin(c);
    return !saved.isEmpty() && saved.equals(s);
  }

  private static DevicePolicyManager dpm(Context c) {
    return (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
  }

  private static ComponentName admin(Context c) { return new ComponentName(c, AdminReceiver.class); }

  /** Locks the tablet into this app and reports what the phone answered for each step. */
  static String engage(Context c) {
    StringBuilder sb = new StringBuilder();
    DevicePolicyManager d = dpm(c);
    if (d == null || !d.isDeviceOwnerApp(c.getPackageName())) {
      return "Not locked: the app is not the device owner, so Android will not enforce it.";
    }
    ComponentName a = admin(c);
    try { d.setLockTaskPackages(a, new String[]{c.getPackageName()}); sb.append("lock task packages: set to this app"); }
    catch (Throwable e) { sb.append("lock task packages: refused (").append(e.getClass().getSimpleName()).append(")"); }
    sb.append('\n');
    try { d.setLockTaskFeatures(a, 0); sb.append("home, recents, notifications, status bar: all off"); }
    catch (Throwable e) { sb.append("lock task features: refused (").append(e.getClass().getSimpleName()).append(")"); }
    sb.append('\n');
    try { d.setStatusBarDisabled(a, true); sb.append("status bar: disabled (the phone gives no answer back for this one)"); }
    catch (Throwable e) { sb.append("status bar: refused (").append(e.getClass().getSimpleName()).append(")"); }
    sb.append('\n');
    try { d.setKeyguardDisabled(a, true); sb.append("keyguard: disabled (no answer back for this one either)"); }
    catch (Throwable e) { sb.append("keyguard: refused (").append(e.getClass().getSimpleName()).append(")"); }
    sb.append('\n');
    try {
      d.addUserRestriction(a, UserManager.DISALLOW_SAFE_BOOT);
      sb.append("safe boot blocked: ").append(d.getUserRestrictions(a).getBoolean(UserManager.DISALLOW_SAFE_BOOT, false));
    } catch (Throwable e) { sb.append("safe boot: refused (").append(e.getClass().getSimpleName()).append(")"); }
    sb.append('\n');
    try {
      if (c instanceof Activity) { ((Activity) c).startLockTask(); sb.append("the app is locked on the screen"); }
      else sb.append("not in the app window, so it was not locked");
    } catch (Throwable e) {
      sb.append("locking the screen was refused (").append(e.getClass().getSimpleName()).append(")");
    }
    ENGAGED = true;
    return sb.toString();
  }

  /** Lifts the device-policy part of the lock without needing the screen: used by REMOVE MDM and UNDO EVERYTHING. */
  static String releasePolicies(Context c) {
    DevicePolicyManager d = dpm(c);
    if (d == null || !d.isDeviceOwnerApp(c.getPackageName())) return "not the device owner, nothing to lift";
    ComponentName a = admin(c);
    StringBuilder sb = new StringBuilder();
    try { d.setStatusBarDisabled(a, false); sb.append("status bar back"); } catch (Throwable e) { sb.append("status bar: refused ").append(e.getClass().getSimpleName()); }
    try { d.setKeyguardDisabled(a, false); sb.append(", keyguard back"); } catch (Throwable e) { sb.append(", keyguard: refused ").append(e.getClass().getSimpleName()); }
    try { d.clearUserRestriction(a, UserManager.DISALLOW_SAFE_BOOT); sb.append(", safe boot ").append(d.getUserRestrictions(a).getBoolean(UserManager.DISALLOW_SAFE_BOOT, false) ? "STILL blocked" : "allowed"); } catch (Throwable e) { sb.append(", safe boot: refused ").append(e.getClass().getSimpleName()); }
    try { d.setLockTaskPackages(a, new String[0]); sb.append(", lock-task list cleared"); } catch (Throwable e) { sb.append(", lock-task list: refused ").append(e.getClass().getSimpleName()); }
    ENGAGED = false;
    return sb.toString();
  }

  /** Releases everything the lock set, and reports it. Safe to call when nothing is locked. */
  static String release(Context c) {
    StringBuilder sb = new StringBuilder();
    try {
      if (c instanceof Activity) ((Activity) c).stopLockTask();
      sb.append("lock released");
    } catch (Throwable e) { sb.append("lock release refused (").append(e.getClass().getSimpleName()).append(")"); }
    DevicePolicyManager d = dpm(c);
    if (d != null && d.isDeviceOwnerApp(c.getPackageName())) {
      ComponentName a = admin(c);
      try { d.setStatusBarDisabled(a, false); } catch (Throwable ignored) { Trace.swallow("Kiosk:101", ignored); }
      try { d.setKeyguardDisabled(a, false); } catch (Throwable ignored) { Trace.swallow("Kiosk:102", ignored); }
      try { d.clearUserRestriction(a, UserManager.DISALLOW_SAFE_BOOT); } catch (Throwable ignored) { Trace.swallow("Kiosk:103", ignored); }
      try { d.setLockTaskPackages(a, new String[0]); } catch (Throwable ignored) { Trace.swallow("Kiosk:104", ignored); }
      sb.append(", status bar and keyguard back, safe boot allowed again");
    }
    ENGAGED = false;
    return sb.toString();
  }
}
