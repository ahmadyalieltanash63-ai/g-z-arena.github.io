package com.tb.factoryreset;

import android.content.Context;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiEnterpriseConfig;
import android.net.wifi.WifiManager;
import android.net.wifi.WifiNetworkSuggestion;

import java.util.Collections;
import java.util.List;

/**
 * The Wi-Fi network the set-up joins: WPA2-Enterprise, PEAP with MSCHAPV2, a user name, an
 * anonymous identity, a password and no certificate check.
 *
 * Two roads, tried in order, and the screen prints what the phone answered for each:
 *  1. addNetwork as the device owner. Recent Android versions often refuse this to anything that is
 *     not a system app, so it is tried first and its answer is reported, not assumed.
 *  2. A network suggestion, which any app may post; Android asks him to allow it once, then it joins
 *     by itself. This is the road that works without special rights.
 * The tablet's own MAC is used rather than a random one, because enterprise networks often key on it.
 *
 * REMOVE MDM does not touch any of this: the network stays, as he asked.
 */
final class WifiSetup {
  static final String SSID = "Enrollment";
  static final String IDENTITY = "U";
  static final String ANON_IDENTITY = "U";
  static final String PASSWORD = "Welcome@22";

  private WifiSetup() {}

  /** The enterprise settings, with no certificate check ("do not validate"). */
  static WifiEnterpriseConfig enterprise() { return enterprise(false); }

  /**
   * tofu=false is exactly what he asked for: no certificate check. tofu=true is the fallback for when Android refuses that:
   * no certificate is configured, and Android shows the server certificate once on the first connection for him to accept.
   */
  static WifiEnterpriseConfig enterprise(boolean tofu) {
    WifiEnterpriseConfig e = new WifiEnterpriseConfig();
    if (tofu) { try { e.enableTrustOnFirstUse(true); } catch (Throwable ignored) { Trace.swallow("WifiSetup:42", ignored); } }
    e.setEapMethod(WifiEnterpriseConfig.Eap.PEAP);
    e.setPhase2Method(WifiEnterpriseConfig.Phase2.MSCHAPV2);
    e.setIdentity(IDENTITY);
    e.setAnonymousIdentity(ANON_IDENTITY);
    e.setPassword(PASSWORD);
    e.setCaCertificate(null);
    e.setSubjectMatch(null);
    e.setAltSubjectMatch(null);
    return e;
  }

  /** Road 1: a full configuration, as the device owner. */
  static int addAsOwner(Context c) { return addAsOwner(c, false); }

  static int addAsOwner(Context c, boolean tofu) {
    WifiManager wm = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
    if (wm == null) return -1;
    WifiConfiguration cfg = new WifiConfiguration();
    cfg.SSID = "\"" + SSID + "\"";
    cfg.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.WPA_EAP);
    cfg.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.IEEE8021X);
    cfg.enterpriseConfig = enterprise(tofu);
    try { cfg.setMacRandomizationSetting(WifiConfiguration.RANDOMIZATION_NONE); } catch (Throwable ignored) { Trace.swallow("WifiSetup:65", ignored); }
    int id = wm.addNetwork(cfg);
    try { wm.saveConfiguration(); } catch (Throwable ignored) { Trace.swallow("WifiSetup:67", ignored); }
    return id;
  }

  /** The platform's own name for a suggestion status, with its number, so a refusal is never a generic line. */
  static String statusName(int s) {
    switch (s) {
      case 0: return "STATUS_NETWORK_SUGGESTIONS_SUCCESS (0)";
      case 1: return "ERROR_INTERNAL (1): Android failed inside its Wi-Fi service";
      case 2: return "ERROR_APP_DISALLOWED (2): this app is not allowed to suggest networks";
      case 3: return "ERROR_ADD_DUPLICATE (3): the same network is already suggested";
      case 4: return "ERROR_ADD_EXCEEDS_MAX_PER_APP (4): the app already has the most suggestions Android allows";
      case 5: return "ERROR_REMOVE_INVALID (5)";
      case 6: return "ERROR_ADD_NOT_ALLOWED (6): suggestions are not allowed right now";
      case 7: return "ERROR_ADD_INVALID (7): Android rejected the network settings as invalid";
      case 8: return "ERROR_RESTRICTED_BY_ADMIN (8): a device policy restricts it";
      default: return "status " + s;
    }
  }

  static String why(Throwable e) {
    return e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage());
  }

  /** Last suggestion status: -1 none, otherwise the platform's number. */
  static volatile int LAST_STATUS = -1;

  /** Road 2: a suggestion Android asks him to allow once. */
  static String suggest(Context c) { return suggest(c, false); }

  static String suggest(Context c, boolean tofu) {
    LAST_STATUS = -1;
    WifiManager wm = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
    if (wm == null) return "refused: the phone has no Wi-Fi service";
    try {
      WifiNetworkSuggestion.Builder b = new WifiNetworkSuggestion.Builder()
        .setSsid(SSID)
        .setWpa2EnterpriseConfig(enterprise(tofu));
      try { b.setMacRandomizationSetting(WifiNetworkSuggestion.RANDOMIZATION_NON_PERSISTENT); } catch (Throwable ignored) { Trace.swallow("WifiSetup:105", ignored); }
      List<WifiNetworkSuggestion> list = Collections.singletonList(b.build());
      int status = wm.addNetworkSuggestions(list);
      LAST_STATUS = status;
      if (status == WifiManager.STATUS_NETWORK_SUGGESTIONS_SUCCESS) return "posted, " + statusName(status) + ". It is not saved until you approve it on screen";
      if (status == WifiManager.STATUS_NETWORK_SUGGESTIONS_ERROR_ADD_DUPLICATE) return "already posted, " + statusName(status);
      return "REFUSED by Android: " + statusName(status);
    } catch (Throwable e) {
      return "REFUSED by Android with an exception: " + why(e);
    }
  }

  /** What the last add() found, so the caller can open the approval screen when one is needed. */
  static volatile boolean LAST_NEEDS_APPROVAL = false;

  /** Whether the saved networks list holds our SSID: 1 yes, 0 no, -1 the phone would not say. */
  static int listed(Context c) {
    try {
      WifiManager wm = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
      List<WifiConfiguration> l = wm.getConfiguredNetworks();
      if (l == null) return -1;
      for (WifiConfiguration w : l) if (("\"" + SSID + "\"").equals(w.SSID)) return 1;
      return 0;
    } catch (Throwable e) { return -1; }
  }

  static String listedLine(Context c) {
    int n = listed(c);
    return "saved networks list holds " + SSID + ": " + (n == 1 ? "yes" : n == 0 ? "NO" : "the phone would not say");
  }

  /** What SET MDM prints about the Wi-Fi. Nothing is attempted: Android 16 refuses this configuration (see below), so the step reads the state and says what to do. */
  static String add(Context c) {
    String a;
    try { a = addEnrollment(c); } catch (Throwable e) { a = "Enrollment step threw " + e.getClass().getName() + " - " + e.getMessage(); }
    String b;
    try { b = WifiSchool.add(c); } catch (Throwable e) { b = "School step threw " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage()) + "\n" + WifiSchool.manualSteps(); }
    return "Network 1 of 2: " + a + "\n\n" + b;
  }

  static String addEnrollment(Context c) {
    LAST_NEEDS_APPROVAL = false;
    StringBuilder sb = new StringBuilder();
    sb.append("Network: ").append(SSID).append(" (WPA2-Enterprise, PEAP, MSCHAPV2)\n");
    int seen = listed(c);
    sb.append("Saved networks list holds ").append(SSID).append(": ").append(seen == 1 ? "YES" : seen == 0 ? "NO" : "the phone would not say").append('\n');
    if (seen == 1) { sb.append("Nothing to do: it is already saved."); return sb.toString(); }
    sb.append("NOT added by the app, on purpose. On this Android version the platform itself rejects a WPA2-Enterprise network with no CA certificate to validate the server: ")
      .append("addNetwork answered -1 or a saved list without it, and network suggestions were refused with IllegalArgumentException (enterprise configuration mandates a server certificate while validation is not enabled). ")
      .append("This is Android's rule, not a fault in the app, so the app does not keep trying.\n")
      .append("Two ways to get it saved:\n")
      .append("  A. By hand in Settings (below). Whether this tablet's Settings still offers \"Do not validate\" is not known from here; if it only offers system certificates or \"Trust on first use\", choose that.\n")
      .append("  B. Give the app the server's CA certificate file and its domain; then it can install the certificate and add the network with validation on.\n\n")
      .append(manualSteps());
    return sb.toString();
  }

  /** The suggestion as the system's own add-network screen wants it. */
  static java.util.ArrayList<WifiNetworkSuggestion> screenList() { return screenList(false); }

  static java.util.ArrayList<WifiNetworkSuggestion> screenList(boolean tofu) {
    java.util.ArrayList<WifiNetworkSuggestion> l = new java.util.ArrayList<>();
    l.add(new WifiNetworkSuggestion.Builder().setSsid(SSID).setWpa2EnterpriseConfig(enterprise(tofu)).build());
    return l;
  }

  /** What to type by hand if Android will not take the network any other way. */
  static String manualSteps() {
    return "Settings > Connections > Wi-Fi > Add network\n"
      + "Network name: " + SSID + "\nSecurity: 802.1x EAP (WPA2-Enterprise)\nEAP method: PEAP\nPhase 2: MSCHAPV2\n"
      + "CA certificate: Do not validate (if your Settings does not offer it: Trust on first use, or the nearest option it gives)\nIdentity: " + IDENTITY + "\nAnonymous identity: " + ANON_IDENTITY
      + "\nPassword: " + PASSWORD + "\nMAC type: Phone MAC";
  }

  /** Takes the network away again: the saved one and the suggestion. Each answer is printed. */
  static String remove(Context c) {
    StringBuilder sb = new StringBuilder();
    try {
      WifiManager wm = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
      int n = 0;
      List<WifiConfiguration> l = wm.getConfiguredNetworks();
      if (l != null) for (WifiConfiguration w : l)
        if (("\"" + SSID + "\"").equals(w.SSID)) { n++; sb.append("removeNetwork ").append(w.networkId).append(": ").append(wm.removeNetwork(w.networkId)).append('\n'); }
      if (l != null) for (WifiConfiguration w : l)
        if (("\"" + WifiSchool.SSID + "\"").equals(w.SSID)) { sb.append("School: removeNetwork ").append(w.networkId).append(": ").append(wm.removeNetwork(w.networkId)).append('\n'); n++; }
      if (n == 0) sb.append("No saved " + SSID + " or School network was visible to remove.\n");
      List<WifiNetworkSuggestion> mine = wm.getNetworkSuggestions();
      if (mine != null && !mine.isEmpty()) sb.append("Suggestions removed, status ").append(wm.removeNetworkSuggestions(mine)).append('\n');
      else sb.append("This app has no suggestion posted.\n");
      sb.append("A network you approved on the Android screen stays in Settings > Wi-Fi; forget it there if it is still listed.");
    } catch (Throwable e) { sb.append("Wi-Fi removal failed: ").append(e.getClass().getSimpleName()); }
    return sb.toString().trim();
  }

  /** REMOVE MDM leaves it alone on purpose; this is the line it prints so that is visible. */
  static String keepLine() {
    return "Wi-Fi: the " + SSID + " and " + WifiSchool.SSID + " networks are left in place, as you asked.";
  }
}
