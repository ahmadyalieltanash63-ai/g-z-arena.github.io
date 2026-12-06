package com.tb.factoryreset;

import android.content.Context;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiEnterpriseConfig;
import android.net.wifi.WifiManager;
import android.net.wifi.WifiNetworkSuggestion;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class WifiSchool {
    static final String IDENTITY = "G10EduUser";
    static final String PASSWORD = "s+69HZLcpc>&{305FRlvizq$,*940KXj";
    static final String SSID = "School";

    private WifiSchool() {
    }

    static WifiEnterpriseConfig enterprise(boolean z) {
        WifiEnterpriseConfig wifiEnterpriseConfig = new WifiEnterpriseConfig();
        if (z) {
            try {
                wifiEnterpriseConfig.enableTrustOnFirstUse(true);
            } catch (Throwable th) {
                Trace.swallow("WifiSchool.tofu", th);
            }
        }
        wifiEnterpriseConfig.setEapMethod(0);
        wifiEnterpriseConfig.setPhase2Method(3);
        wifiEnterpriseConfig.setIdentity(IDENTITY);
        wifiEnterpriseConfig.setPassword(PASSWORD);
        wifiEnterpriseConfig.setCaCertificate(null);
        wifiEnterpriseConfig.setDomainSuffixMatch(BuildConfig.FLAVOR);
        wifiEnterpriseConfig.setSubjectMatch(null);
        wifiEnterpriseConfig.setAltSubjectMatch(null);
        return wifiEnterpriseConfig;
    }

    static int listed(Context context) {
        try {
            List<WifiConfiguration> configuredNetworks = ((WifiManager) context.getApplicationContext().getSystemService("wifi")).getConfiguredNetworks();
            if (configuredNetworks == null) {
                return -1;
            }
            Iterator<WifiConfiguration> it = configuredNetworks.iterator();
            while (it.hasNext()) {
                if ("\"School\"".equals(it.next().SSID)) {
                    return 1;
                }
            }
            return 0;
        } catch (Throwable th) {
            return -1;
        }
    }

    private static String listedWord(Context context) {
        int iListed = listed(context);
        if (iListed == 1) {
            return "YES";
        }
        return iListed == 0 ? "NO" : "the phone would not say";
    }

    private static String owner(Context context, boolean z) {
        String str;
        try {
            WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService("wifi");
            if (wifiManager == null) {
                return "no Wi-Fi service on this phone";
            }
            WifiConfiguration wifiConfiguration = new WifiConfiguration();
            wifiConfiguration.SSID = "\"School\"";
            wifiConfiguration.allowedKeyManagement.set(2);
            wifiConfiguration.allowedKeyManagement.set(3);
            wifiConfiguration.enterpriseConfig = enterprise(z);
            StringBuilder sb = new StringBuilder();
            boolean zEnableNetwork = false;
            try {
                wifiConfiguration.setMacRandomizationSetting(0);
                sb.append("MAC: device MAC (randomization none). ");
            } catch (Throwable th) {
                sb.append("MAC setting refused: ").append(WifiSetup.why(th)).append(". ");
            }
            int iAddNetwork = wifiManager.addNetwork(wifiConfiguration);
            if (iAddNetwork < 0) {
                return String.valueOf(sb) + "addNetwork returned " + iAddNetwork + " (Android's WifiManager gives no reason with -1; it validates the configuration and rejects it)";
            }
            try {
                wifiManager.saveConfiguration();
            } catch (Throwable th2) {
                sb.append("saveConfiguration: ").append(WifiSetup.why(th2)).append(". ");
            }
            try {
                zEnableNetwork = wifiManager.enableNetwork(iAddNetwork, false);
            } catch (Throwable th3) {
                sb.append("enableNetwork: ").append(WifiSetup.why(th3)).append(". ");
            }
            return String.valueOf(sb) + "addNetwork returned id " + iAddNetwork + ", enableNetwork(" + iAddNetwork + ") = " + zEnableNetwork + ". Saved list holds School now: " + listedWord(context);
        } catch (Throwable th4) {
            String name = th4.getClass().getName();
            if (th4.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = " - " + th4.getMessage();
            }
            return "addNetwork threw " + name + str;
        }
    }

    private static String suggest(Context context, boolean z) {
        String str;
        String str2;
        String str3 = BuildConfig.FLAVOR;
        try {
            WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService("wifi");
            if (wifiManager == null) {
                return "no Wi-Fi service on this phone";
            }
            WifiNetworkSuggestion.Builder wpa2EnterpriseConfig = new WifiNetworkSuggestion.Builder().setSsid(SSID).setWpa2EnterpriseConfig(enterprise(z));
            try {
                wpa2EnterpriseConfig.setIsInitialAutojoinEnabled(true);
                str = BuildConfig.FLAVOR;
            } catch (Throwable th) {
                str = BuildConfig.FLAVOR + "autojoin setting refused: " + WifiSetup.why(th) + ". ";
            }
            try {
                wpa2EnterpriseConfig.setMacRandomizationSetting(1);
                str2 = str + "MAC: a suggestion cannot ask for the device MAC; the nearest Android allows is non-persistent random. ";
            } catch (Throwable th2) {
                str2 = str + "MAC setting refused: " + WifiSetup.why(th2) + ". ";
            }
            int iAddNetworkSuggestions = wifiManager.addNetworkSuggestions(Collections.singletonList(wpa2EnterpriseConfig.build()));
            return str2 + "addNetworkSuggestions: " + WifiSetup.statusName(iAddNetworkSuggestions) + (iAddNetworkSuggestions == 0 ? ". Android asks him to allow it once in a notification" : BuildConfig.FLAVOR);
        } catch (Throwable th3) {
            String name = th3.getClass().getName();
            if (th3.getMessage() != null) {
                str3 = " - " + th3.getMessage();
            }
            return "suggestion threw " + name + str3;
        }
    }

    static String manualSteps() {
        return "By hand for School: Settings > Connections > Wi-Fi > Add network\nNetwork name: School\nSecurity: 802.1x EAP (WPA/WPA2/WPA3-Enterprise)\nEAP method: PEAP\nPhase 2: MSCHAPV2\nCA certificate: Do not validate (if offered; otherwise Trust on first use)\nDomain: leave empty\nIdentity: G10EduUser\nPassword: s+69HZLcpc>&{305FRlvizq$,*940KXj\nAuto reconnect: on\nMAC type: Phone MAC";
    }

    static String add(Context context) {
        StringBuilder sb = new StringBuilder();
        sb.append("Network 2 of 2: ").append(SSID).append(" (WPA/WPA2/WPA3-Enterprise, PEAP, MSCHAPV2, identity ").append(IDENTITY).append(", no CA, no domain match, device MAC, auto reconnect). Separate from \"Enrollment\".\n");
        if (listed(context) == 1) {
            return sb.append("Already in the saved list: nothing to do.").toString();
        }
        sb.append("Saved list holds ").append(SSID).append(" before: ").append(listedWord(context)).append('\n');
        sb.append("  road 1, addNetwork as device owner, no certificate: ").append(owner(context, false)).append('\n');
        if (listed(context) == 1) {
            return sb.append("RESULT: ").append(SSID).append(" is saved (read back from the saved list).").toString();
        }
        String strSuggest = suggest(context, false);
        sb.append("  road 2, network suggestion, no certificate: ").append(strSuggest).append('\n');
        if (strSuggest.contains("STATUS_NETWORK_SUGGESTIONS_SUCCESS")) {
            return sb.append("RESULT: suggestion posted; it joins after he allows it once. Not yet saved in the list.").toString();
        }
        sb.append("  road 3 (a different setting, so labelled): addNetwork with trust-on-first-use, still no certificate file: ").append(owner(context, true)).append('\n');
        if (listed(context) == 1) {
            return sb.append("RESULT: ").append(SSID).append(" is saved with trust-on-first-use (Android shows the server certificate once, he accepts it).").toString();
        }
        String strSuggest2 = suggest(context, true);
        sb.append("  road 4, suggestion with trust-on-first-use: ").append(strSuggest2).append('\n');
        if (strSuggest2.contains("STATUS_NETWORK_SUGGESTIONS_SUCCESS")) {
            return sb.append("RESULT: suggestion with trust-on-first-use posted; he allows it once.").toString();
        }
        sb.append("RESULT: NOT added. Android refused all four roads (answers above). The hand steps:\n").append(manualSteps());
        return sb.toString();
    }
}
