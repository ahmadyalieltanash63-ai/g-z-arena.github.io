package com.tb.factoryreset;

import android.content.Context;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiEnterpriseConfig;
import android.net.wifi.WifiManager;
import android.net.wifi.WifiNetworkSuggestion;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class WifiSetup {
    static final String ANON_IDENTITY = "U";
    static final String IDENTITY = "U";
    static final String PASSWORD = "Welcome@22";
    static final String SSID = "Enrollment";
    static volatile int LAST_STATUS = -1;
    static volatile boolean LAST_NEEDS_APPROVAL = false;

    private WifiSetup() {
    }

    static WifiEnterpriseConfig enterprise() {
        return enterprise(false);
    }

    static WifiEnterpriseConfig enterprise(boolean z) {
        WifiEnterpriseConfig wifiEnterpriseConfig = new WifiEnterpriseConfig();
        if (z) {
            try {
                wifiEnterpriseConfig.enableTrustOnFirstUse(true);
            } catch (Throwable th) {
                Trace.swallow("WifiSetup:42", th);
            }
        }
        wifiEnterpriseConfig.setEapMethod(0);
        wifiEnterpriseConfig.setPhase2Method(3);
        wifiEnterpriseConfig.setIdentity("U");
        wifiEnterpriseConfig.setAnonymousIdentity("U");
        wifiEnterpriseConfig.setPassword(PASSWORD);
        wifiEnterpriseConfig.setCaCertificate(null);
        wifiEnterpriseConfig.setSubjectMatch(null);
        wifiEnterpriseConfig.setAltSubjectMatch(null);
        return wifiEnterpriseConfig;
    }

    static int addAsOwner(Context context) {
        return addAsOwner(context, false);
    }

    static int addAsOwner(Context context, boolean z) {
        WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService("wifi");
        if (wifiManager == null) {
            return -1;
        }
        WifiConfiguration wifiConfiguration = new WifiConfiguration();
        wifiConfiguration.SSID = "\"Enrollment\"";
        wifiConfiguration.allowedKeyManagement.set(2);
        wifiConfiguration.allowedKeyManagement.set(3);
        wifiConfiguration.enterpriseConfig = enterprise(z);
        try {
            wifiConfiguration.setMacRandomizationSetting(0);
        } catch (Throwable th) {
            Trace.swallow("WifiSetup:65", th);
        }
        int iAddNetwork = wifiManager.addNetwork(wifiConfiguration);
        try {
            wifiManager.saveConfiguration();
        } catch (Throwable th2) {
            Trace.swallow("WifiSetup:67", th2);
        }
        return iAddNetwork;
    }

    static String statusName(int i) {
        switch (i) {
            case 0:
                return "STATUS_NETWORK_SUGGESTIONS_SUCCESS (0)";
            case 1:
                return "ERROR_INTERNAL (1): Android failed inside its Wi-Fi service";
            case 2:
                return "ERROR_APP_DISALLOWED (2): this app is not allowed to suggest networks";
            case 3:
                return "ERROR_ADD_DUPLICATE (3): the same network is already suggested";
            case 4:
                return "ERROR_ADD_EXCEEDS_MAX_PER_APP (4): the app already has the most suggestions Android allows";
            case 5:
                return "ERROR_REMOVE_INVALID (5)";
            case 6:
                return "ERROR_ADD_NOT_ALLOWED (6): suggestions are not allowed right now";
            case 7:
                return "ERROR_ADD_INVALID (7): Android rejected the network settings as invalid";
            case 8:
                return "ERROR_RESTRICTED_BY_ADMIN (8): a device policy restricts it";
            default:
                return "status " + i;
        }
    }

    static String why(Throwable th) {
        String str;
        String simpleName = th.getClass().getSimpleName();
        if (th.getMessage() == null) {
            str = BuildConfig.FLAVOR;
        } else {
            str = " - " + th.getMessage();
        }
        return simpleName + str;
    }

    static String suggest(Context context) {
        return suggest(context, false);
    }

    static String suggest(Context context, boolean z) {
        LAST_STATUS = -1;
        WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService("wifi");
        if (wifiManager == null) {
            return "refused: the phone has no Wi-Fi service";
        }
        try {
            WifiNetworkSuggestion.Builder wpa2EnterpriseConfig = new WifiNetworkSuggestion.Builder().setSsid(SSID).setWpa2EnterpriseConfig(enterprise(z));
            try {
                wpa2EnterpriseConfig.setMacRandomizationSetting(1);
            } catch (Throwable th) {
                Trace.swallow("WifiSetup:105", th);
            }
            int iAddNetworkSuggestions = wifiManager.addNetworkSuggestions(Collections.singletonList(wpa2EnterpriseConfig.build()));
            LAST_STATUS = iAddNetworkSuggestions;
            if (iAddNetworkSuggestions == 0) {
                return "posted, " + statusName(iAddNetworkSuggestions) + ". It is not saved until you approve it on screen";
            }
            if (iAddNetworkSuggestions == 3) {
                return "already posted, " + statusName(iAddNetworkSuggestions);
            }
            return "REFUSED by Android: " + statusName(iAddNetworkSuggestions);
        } catch (Throwable th2) {
            return "REFUSED by Android with an exception: " + why(th2);
        }
    }

    static int listed(Context context) {
        try {
            List<WifiConfiguration> configuredNetworks = ((WifiManager) context.getApplicationContext().getSystemService("wifi")).getConfiguredNetworks();
            if (configuredNetworks == null) {
                return -1;
            }
            Iterator<WifiConfiguration> it = configuredNetworks.iterator();
            while (it.hasNext()) {
                if ("\"Enrollment\"".equals(it.next().SSID)) {
                    return 1;
                }
            }
            return 0;
        } catch (Throwable th) {
            return -1;
        }
    }

    static String listedLine(Context context) {
        String str;
        int iListed = listed(context);
        if (iListed == 1) {
            str = "yes";
        } else {
            str = iListed == 0 ? "NO" : "the phone would not say";
        }
        return "saved networks list holds Enrollment: " + str;
    }

    static String add(Context context) {
        String strAddEnrollment;
        String str;
        String strAdd;
        try {
            strAddEnrollment = addEnrollment(context);
        } catch (Throwable th) {
            strAddEnrollment = "Enrollment step threw " + th.getClass().getName() + " - " + th.getMessage();
        }
        try {
            strAdd = WifiSchool.add(context);
        } catch (Throwable th2) {
            String name = th2.getClass().getName();
            if (th2.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = " - " + th2.getMessage();
            }
            strAdd = "School step threw " + name + str + "\n" + WifiSchool.manualSteps();
        }
        return "Network 1 of 2: " + strAddEnrollment + "\n\n" + strAdd;
    }

    static String addEnrollment(Context context) {
        String str;
        LAST_NEEDS_APPROVAL = false;
        StringBuilder sb = new StringBuilder();
        sb.append("Network: ").append(SSID).append(" (WPA2-Enterprise, PEAP, MSCHAPV2)\n");
        int iListed = listed(context);
        StringBuilder sbAppend = sb.append("Saved networks list holds ").append(SSID).append(": ");
        if (iListed == 1) {
            str = "YES";
        } else {
            str = iListed == 0 ? "NO" : "the phone would not say";
        }
        sbAppend.append(str).append('\n');
        if (iListed == 1) {
            sb.append("Nothing to do: it is already saved.");
            return sb.toString();
        }
        sb.append("NOT added by the app, on purpose. On this Android version the platform itself rejects a WPA2-Enterprise network with no CA certificate to validate the server: ").append("addNetwork answered -1 or a saved list without it, and network suggestions were refused with IllegalArgumentException (enterprise configuration mandates a server certificate while validation is not enabled). ").append("This is Android's rule, not a fault in the app, so the app does not keep trying.\n").append("Two ways to get it saved:\n").append("  A. By hand in Settings (below). Whether this tablet's Settings still offers \"Do not validate\" is not known from here; if it only offers system certificates or \"Trust on first use\", choose that.\n").append("  B. Give the app the server's CA certificate file and its domain; then it can install the certificate and add the network with validation on.\n\n").append(manualSteps());
        return sb.toString();
    }

    static ArrayList<WifiNetworkSuggestion> screenList() {
        return screenList(false);
    }

    static ArrayList<WifiNetworkSuggestion> screenList(boolean z) {
        ArrayList<WifiNetworkSuggestion> arrayList = new ArrayList<>();
        arrayList.add(new WifiNetworkSuggestion.Builder().setSsid(SSID).setWpa2EnterpriseConfig(enterprise(z)).build());
        return arrayList;
    }

    static String manualSteps() {
        return "Settings > Connections > Wi-Fi > Add network\nNetwork name: Enrollment\nSecurity: 802.1x EAP (WPA2-Enterprise)\nEAP method: PEAP\nPhase 2: MSCHAPV2\nCA certificate: Do not validate (if your Settings does not offer it: Trust on first use, or the nearest option it gives)\nIdentity: U\nAnonymous identity: U\nPassword: Welcome@22\nMAC type: Phone MAC";
    }

    static String remove(Context context) {
        StringBuilder sb = new StringBuilder();
        try {
            WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService("wifi");
            List<WifiConfiguration> configuredNetworks = wifiManager.getConfiguredNetworks();
            int i = 0;
            if (configuredNetworks != null) {
                for (WifiConfiguration wifiConfiguration : configuredNetworks) {
                    if ("\"Enrollment\"".equals(wifiConfiguration.SSID)) {
                        i++;
                        sb.append("removeNetwork ").append(wifiConfiguration.networkId).append(": ").append(wifiManager.removeNetwork(wifiConfiguration.networkId)).append('\n');
                    }
                }
            }
            if (configuredNetworks != null) {
                for (WifiConfiguration wifiConfiguration2 : configuredNetworks) {
                    if ("\"School\"".equals(wifiConfiguration2.SSID)) {
                        sb.append("School: removeNetwork ").append(wifiConfiguration2.networkId).append(": ").append(wifiManager.removeNetwork(wifiConfiguration2.networkId)).append('\n');
                        i++;
                    }
                }
            }
            if (i == 0) {
                sb.append("No saved Enrollment or School network was visible to remove.\n");
            }
            List<WifiNetworkSuggestion> networkSuggestions = wifiManager.getNetworkSuggestions();
            if (networkSuggestions == null || networkSuggestions.isEmpty()) {
                sb.append("This app has no suggestion posted.\n");
            } else {
                sb.append("Suggestions removed, status ").append(wifiManager.removeNetworkSuggestions(networkSuggestions)).append('\n');
            }
            sb.append("A network you approved on the Android screen stays in Settings > Wi-Fi; forget it there if it is still listed.");
        } catch (Throwable th) {
            sb.append("Wi-Fi removal failed: ").append(th.getClass().getSimpleName());
        }
        return sb.toString().trim();
    }

    static String keepLine() {
        return "Wi-Fi: the Enrollment and School networks are left in place, as you asked.";
    }
}
