package com.tb.factoryreset;

import android.content.Context;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiEnterpriseConfig;
import android.net.wifi.WifiManager;
import android.net.wifi.WifiNetworkSuggestion;

import java.util.Collections;
import java.util.List;

/**
 * The second network, separate from "Enrollment": SSID School, WPA/WPA2/WPA3-Enterprise (built as WPA2-Enterprise), PEAP, MSCHAPV2,
 * identity G10EduUser, no CA certificate, no domain match, device MAC, auto reconnect.
 * Order: addNetwork as device owner, then a network suggestion, then (clearly labelled) trust-on-first-use, then the hand steps.
 * Every refusal is printed with the platform's own words. Nothing is skipped silently.
 */
final class WifiSchool {
  static final String SSID = "School";
  static final String IDENTITY = "G10EduUser";
  static final String PASSWORD = "s+69HZLcpc>&{305FRlvizq$,*940KXj";

  private WifiSchool() {}

  static WifiEnterpriseConfig enterprise(boolean tofu) {
    WifiEnterpriseConfig e = new WifiEnterpriseConfig();
    if (tofu) { try { e.enableTrustOnFirstUse(true); } catch (Throwable ex) { Trace.swallow("WifiSchool.tofu", ex); } }
    e.setEapMethod(WifiEnterpriseConfig.Eap.PEAP);
    e.setPhase2Method(WifiEnterpriseConfig.Phase2.MSCHAPV2);
    e.setIdentity(IDENTITY);
    e.setPassword(PASSWORD);
    e.setCaCertificate(null);
    e.setDomainSuffixMatch("");
    e.setSubjectMatch(null);
    e.setAltSubjectMatch(null);
    return e;
  }

  static int listed(Context c) {
    try {
      WifiManager wm = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
      List<WifiConfiguration> l = wm.getConfiguredNetworks();
      if (l == null) return -1;
      for (WifiConfiguration w : l) if (("\"" + SSID + "\"").equals(w.SSID)) return 1;
      return 0;
    } catch (Throwable e) { return -1; }
  }

  private static String listedWord(Context c) { int n = listed(c); return n == 1 ? "YES" : n == 0 ? "NO" : "the phone would not say"; }

  private static String owner(Context c, boolean tofu) {
    try {
      WifiManager wm = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
      if (wm == null) return "no Wi-Fi service on this phone";
      WifiConfiguration cfg = new WifiConfiguration();
      cfg.SSID = "\"" + SSID + "\"";
      cfg.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.WPA_EAP);
      cfg.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.IEEE8021X);
      cfg.enterpriseConfig = enterprise(tofu);
      StringBuilder note = new StringBuilder();
      try { cfg.setMacRandomizationSetting(WifiConfiguration.RANDOMIZATION_NONE); note.append("MAC: device MAC (randomization none). "); }
      catch (Throwable e) { note.append("MAC setting refused: ").append(WifiSetup.why(e)).append(". "); }
      int id = wm.addNetwork(cfg);
      if (id < 0) return note + "addNetwork returned " + id + " (Android's WifiManager gives no reason with -1; it validates the configuration and rejects it)";
      try { wm.saveConfiguration(); } catch (Throwable e) { note.append("saveConfiguration: ").append(WifiSetup.why(e)).append(". "); }
      boolean en = false;
      try { en = wm.enableNetwork(id, false); } catch (Throwable e) { note.append("enableNetwork: ").append(WifiSetup.why(e)).append(". "); }
      return note + "addNetwork returned id " + id + ", enableNetwork(" + id + ") = " + en + ". Saved list holds " + SSID + " now: " + listedWord(c);
    } catch (Throwable e) { return "addNetwork threw " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage()); }
  }

  private static String suggest(Context c, boolean tofu) {
    try {
      WifiManager wm = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
      if (wm == null) return "no Wi-Fi service on this phone";
      WifiNetworkSuggestion.Builder b = new WifiNetworkSuggestion.Builder().setSsid(SSID).setWpa2EnterpriseConfig(enterprise(tofu));
      String note = "";
      try { b.setIsInitialAutojoinEnabled(true); } catch (Throwable e) { note += "autojoin setting refused: " + WifiSetup.why(e) + ". "; }
      try { b.setMacRandomizationSetting(WifiNetworkSuggestion.RANDOMIZATION_NON_PERSISTENT); note += "MAC: a suggestion cannot ask for the device MAC; the nearest Android allows is non-persistent random. "; }
      catch (Throwable e) { note += "MAC setting refused: " + WifiSetup.why(e) + ". "; }
      int st = wm.addNetworkSuggestions(Collections.singletonList(b.build()));
      return note + "addNetworkSuggestions: " + WifiSetup.statusName(st) + (st == 0 ? ". Android asks him to allow it once in a notification" : "");
    } catch (Throwable e) { return "suggestion threw " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage()); }
  }

  static String manualSteps() {
    return "By hand for " + SSID + ": Settings > Connections > Wi-Fi > Add network\n"
      + "Network name: " + SSID + "\nSecurity: 802.1x EAP (WPA/WPA2/WPA3-Enterprise)\nEAP method: PEAP\nPhase 2: MSCHAPV2\n"
      + "CA certificate: Do not validate (if offered; otherwise Trust on first use)\nDomain: leave empty\nIdentity: " + IDENTITY
      + "\nPassword: " + PASSWORD + "\nAuto reconnect: on\nMAC type: Phone MAC";
  }

  /** Runs the three roads in order and returns the full account. */
  static String add(Context c) {
    StringBuilder sb = new StringBuilder();
    sb.append("Network 2 of 2: ").append(SSID).append(" (WPA/WPA2/WPA3-Enterprise, PEAP, MSCHAPV2, identity ").append(IDENTITY).append(", no CA, no domain match, device MAC, auto reconnect). Separate from \"Enrollment\".\n");
    if (listed(c) == 1) return sb.append("Already in the saved list: nothing to do.").toString();
    sb.append("Saved list holds ").append(SSID).append(" before: ").append(listedWord(c)).append('\n');
    String r1 = owner(c, false);
    sb.append("  road 1, addNetwork as device owner, no certificate: ").append(r1).append('\n');
    if (listed(c) == 1) return sb.append("RESULT: ").append(SSID).append(" is saved (read back from the saved list).").toString();
    String r2 = suggest(c, false);
    sb.append("  road 2, network suggestion, no certificate: ").append(r2).append('\n');
    if (r2.contains("STATUS_NETWORK_SUGGESTIONS_SUCCESS")) return sb.append("RESULT: suggestion posted; it joins after he allows it once. Not yet saved in the list.").toString();
    String r3 = owner(c, true);
    sb.append("  road 3 (a different setting, so labelled): addNetwork with trust-on-first-use, still no certificate file: ").append(r3).append('\n');
    if (listed(c) == 1) return sb.append("RESULT: ").append(SSID).append(" is saved with trust-on-first-use (Android shows the server certificate once, he accepts it).").toString();
    String r4 = suggest(c, true);
    sb.append("  road 4, suggestion with trust-on-first-use: ").append(r4).append('\n');
    if (r4.contains("STATUS_NETWORK_SUGGESTIONS_SUCCESS")) return sb.append("RESULT: suggestion with trust-on-first-use posted; he allows it once.").toString();
    sb.append("RESULT: NOT added. Android refused all four roads (answers above). The hand steps:\n").append(manualSteps());
    return sb.toString();
  }
}
