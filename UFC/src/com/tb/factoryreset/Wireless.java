package com.tb.factoryreset;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.provider.Settings;
import java.net.Inet4Address;

/**
 * Wireless debugging and Wi-Fi state, plus the one permission that lets the app switch Wireless
 * debugging on by itself.
 *
 * WRITE_SECURE_SETTINGS is declared in the manifest but Android never grants it at install: its
 * protection level is signature|privileged|development, so only adb (pm grant) or Device Owner can
 * give it. The app runs that pm grant over its own wireless adb session, once, right after the
 * first successful connection; from then on it can turn the Wireless debugging switch on itself.
 *
 * Nothing here bypasses an Android check: the app writes the same setting the Developer options
 * screen writes, and the system decides what that does.
 */
final class Wireless {
  /** Settings.Global.ADB_WIFI_ENABLED, the switch behind Developer options > Wireless debugging. */
  static final String ADB_WIFI = "adb_wifi_enabled";
  static final String GRANT = "pm grant com.tb.factoryreset android.permission.WRITE_SECURE_SETTINGS";

  static final int WIFI_YES = 1, WIFI_NO = 0, WIFI_UNKNOWN = -1;

  /** True once adb has granted WRITE_SECURE_SETTINGS to this app. */
  static boolean canWrite(Context c) {
    try { return c.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED; }
    catch (Throwable e) { return false; }
  }

  /** The Wireless debugging switch as the system sees it. Readable by any app. */
  static boolean isOn(Context c) {
    try { return Settings.Global.getInt(c.getContentResolver(), ADB_WIFI, 0) == 1; }
    catch (Throwable e) { return false; }
  }

  /** Writes the same setting the Developer options switch writes. Needs WRITE_SECURE_SETTINGS. */
  static boolean setOn(Context c, boolean on) {
    try { return Settings.Global.putInt(c.getContentResolver(), ADB_WIFI, on ? 1 : 0); }
    catch (Throwable e) {
      Activator.log("Could not change Wireless debugging: " + e.getClass().getSimpleName()
        + (e.getMessage() == null ? "" : ": " + e.getMessage()));
      return false;
    }
  }

  /** Developer options must be on, or the system will not start adbd from the setting. */
  static boolean devOptions(Context c) {
    try { return Settings.Global.getInt(c.getContentResolver(), Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1; }
    catch (Throwable e) { return false; }
  }

  /**
   * Wi-Fi state, asked several ways so one unhelpful answer does not read as "disconnected":
   * any network with the Wi-Fi transport, a VPN running on top of Wi-Fi, the Wi-Fi stack's own
   * address, and a wlan interface with an IPv4 address. Returns WIFI_UNKNOWN when none of the
   * checks could run, which callers must treat as "try anyway", never as "no Wi-Fi".
   */
  static int wifiState(Context c) {
    ConnectivityManager cm = null;
    try { cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE); } catch (Throwable e) { Trace.swallow("Wireless:71", e); }
    boolean couldRead = false;
    try {
      if (cm != null) {
        for (Network n : cm.getAllNetworks()) {
          NetworkCapabilities nc = cm.getNetworkCapabilities(n);
          if (nc == null) continue;
          couldRead = true;
          if (nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return WIFI_YES;
        }
        Network act = cm.getActiveNetwork();
        if (act != null) {
          NetworkCapabilities nc = cm.getNetworkCapabilities(act);
          if (nc != null) {
            couldRead = true;
            if (nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return WIFI_YES;
            // A VPN on top of Wi-Fi: the physical Wi-Fi network is still in getAllNetworks above,
            // so this only has to avoid reporting "no Wi-Fi" for the VPN itself.
          }
        }
      }
    } catch (Throwable e) { Trace.swallow("Wireless:92", e); }

    try {
      WifiManager wm = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
      if (wm != null) {
        WifiInfo wi = wm.getConnectionInfo();
        if (wi != null) {
          couldRead = true;
          if (wi.getIpAddress() != 0) return WIFI_YES;
          if (wi.getNetworkId() != -1) return WIFI_YES;
        }
      }
    } catch (Throwable e) { Trace.swallow("Wireless:104", e); }

    try {
      if (cm != null) {
        for (Network n : cm.getAllNetworks()) {
          LinkProperties lp = cm.getLinkProperties(n);
          if (lp == null) continue;
          String ifc = lp.getInterfaceName();
          if (ifc == null || !ifc.startsWith("wlan")) continue;
          for (LinkAddress a : lp.getLinkAddresses()) {
            if (a.getAddress() instanceof Inet4Address) { couldRead = true; return WIFI_YES; }
          }
        }
      }
    } catch (Throwable e) { Trace.swallow("Wireless:118", e); }

    return couldRead ? WIFI_NO : WIFI_UNKNOWN;
  }

  static boolean wifiConnected(Context c) { return wifiState(c) == WIFI_YES; }

  /** This phone's own Wi-Fi address, or null. Shown only so the owner can match the port screen. */
  static String ip(Context c) {
    ConnectivityManager cm = null;
    try { cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE); } catch (Throwable e) { return null; }
    if (cm == null) return null;
    try {
      for (Network n : cm.getAllNetworks()) {
        NetworkCapabilities nc = cm.getNetworkCapabilities(n);
        LinkProperties lp = cm.getLinkProperties(n);
        if (nc == null || lp == null) continue;
        if (!nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue;
        String s = firstV4(lp);
        if (s != null) return s;
      }
      Network act = cm.getActiveNetwork();
      if (act != null) {
        String s = firstV4(cm.getLinkProperties(act));
        if (s != null) return s;
      }
    } catch (Throwable e) { Trace.swallow("Wireless:144", e); }
    return null;
  }

  private static String firstV4(LinkProperties lp) {
    if (lp == null) return null;
    for (LinkAddress a : lp.getLinkAddresses()) {
      if (a.getAddress() instanceof Inet4Address) {
        String s = a.getAddress().getHostAddress();
        if (s != null) return s;
      }
    }
    return null;
  }
}
