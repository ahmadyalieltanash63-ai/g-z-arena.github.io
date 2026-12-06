package com.tb.factoryreset;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.provider.Settings;
import java.net.Inet4Address;
import java.util.Iterator;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Wireless {
    static final String ADB_WIFI = "adb_wifi_enabled";
    static final String GRANT = "pm grant com.tb.factoryreset android.permission.WRITE_SECURE_SETTINGS";
    static final int WIFI_NO = 0;
    static final int WIFI_UNKNOWN = -1;
    static final int WIFI_YES = 1;

    Wireless() {
    }

    static boolean canWrite(Context context) {
        try {
            return context.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == 0;
        } catch (Throwable th) {
            return false;
        }
    }

    static boolean isOn(Context context) {
        try {
            return Settings.Global.getInt(context.getContentResolver(), ADB_WIFI, 0) == 1;
        } catch (Throwable th) {
            return false;
        }
    }

    static boolean setOn(Context context, boolean z) {
        String str;
        try {
            return Settings.Global.putInt(context.getContentResolver(), ADB_WIFI, z ? 1 : 0);
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = ": " + th.getMessage();
            }
            Activator.log("Could not change Wireless debugging: " + simpleName + str);
            return false;
        }
    }

    static boolean devOptions(Context context) {
        try {
            return Settings.Global.getInt(context.getContentResolver(), "development_settings_enabled", 0) == 1;
        } catch (Throwable th) {
            return false;
        }
    }

    /* JADX WARN: Code duplicated, block: B:100:? A[LOOP:1: B:66:0x00b3->B:100:?, LOOP_END, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:105:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:40:0x0068 A[Catch: all -> 0x0083, TRY_LEAVE, TryCatch #0 {all -> 0x0083, blocks: (B:38:0x005a, B:40:0x0068), top: B:80:0x005a }] */
    /* JADX WARN: Code duplicated, block: B:44:0x0075 A[ADDED_TO_REGION, RETURN] */
    /* JADX WARN: Code duplicated, block: B:45:0x0076 A[Catch: all -> 0x007f, TRY_LEAVE, TryCatch #5 {all -> 0x007f, blocks: (B:42:0x006f, B:45:0x0076), top: B:90:0x006f }] */
    /* JADX WARN: Code duplicated, block: B:57:0x0093 A[Catch: all -> 0x00cc, TryCatch #3 {all -> 0x00cc, blocks: (B:55:0x008b, B:57:0x0093, B:60:0x009c, B:62:0x00a2, B:65:0x00ab, B:66:0x00b3, B:68:0x00b9), top: B:86:0x008b }] */
    /* JADX WARN: Code duplicated, block: B:59:0x009b A[ADDED_TO_REGION] */
    /* JADX WARN: Code duplicated, block: B:60:0x009c A[Catch: all -> 0x00cc, TryCatch #3 {all -> 0x00cc, blocks: (B:55:0x008b, B:57:0x0093, B:60:0x009c, B:62:0x00a2, B:65:0x00ab, B:66:0x00b3, B:68:0x00b9), top: B:86:0x008b }] */
    /* JADX WARN: Code duplicated, block: B:68:0x00b9 A[Catch: all -> 0x00cc, TRY_LEAVE, TryCatch #3 {all -> 0x00cc, blocks: (B:55:0x008b, B:57:0x0093, B:60:0x009c, B:62:0x00a2, B:65:0x00ab, B:66:0x00b3, B:68:0x00b9), top: B:86:0x008b }] */
    /* JADX WARN: Code duplicated, block: B:78:0x00d7  */
    /* JADX WARN: Code duplicated, block: B:86:0x008b A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:94:0x00c7 A[SYNTHETIC] */
    static int wifiState(Context context) {
        Throwable th = null;
        ConnectivityManager connectivityManager;
        boolean z;
        NetworkCapabilities networkCapabilities;
        int i;
        LinkProperties linkProperties;
        String interfaceName;
        Iterator<LinkAddress> it;
        WifiManager wifiManager;
        WifiInfo connectionInfo = null;
        try {
            connectivityManager = (ConnectivityManager) context.getSystemService("connectivity");
        } catch (Throwable thc) {
            Trace.swallow("Wireless:71", thc);
            connectivityManager = null;
        }
        if (connectivityManager == null) {
            z = false;
        } else {
            try {
                z = false;
                for (Network network : connectivityManager.getAllNetworks()) {
                    try {
                        NetworkCapabilities networkCapabilities2 = connectivityManager.getNetworkCapabilities(network);
                        if (networkCapabilities2 != null) {
                            try {
                                if (networkCapabilities2.hasTransport(1)) {
                                    return 1;
                                }
                                z = true;
                            } catch (Throwable th2) {
                                th = th2;
                                z = true;
                                Trace.swallow("Wireless:92", th);
                                wifiManager = (WifiManager) context.getApplicationContext().getSystemService("wifi");
                                if (wifiManager != null) {
                                    try {
                                        if (connectionInfo.getIpAddress() == 0) {
                                            return 1;
                                        }
                                        z = true;
                                    } catch (Throwable th3) {
                                        th = th3;
                                        z = true;
                                        Trace.swallow("Wireless:104", th);
                                    }
                                }
                                if (connectivityManager != null) {
                                    try {
                                        for (Network network2 : connectivityManager.getAllNetworks()) {
                                            linkProperties = connectivityManager.getLinkProperties(network2);
                                            if (linkProperties == null) {
                                                it = linkProperties.getLinkAddresses().iterator();
                                                while (it.hasNext()) {
                                                    if (it.next().getAddress() instanceof Inet4Address) {
                                                        return 1;
                                                    }
                                                }
                                            }
                                        }
                                    } catch (Throwable th4) {
                                        Trace.swallow("Wireless:118", th4);
                                    }
                                }
                                if (z) {
                                    return 0;
                                }
                                return WIFI_UNKNOWN;
                            }
                        }
                    } catch (Throwable th5) {
                        th = th5;
                        Trace.swallow("Wireless:92", th);
                        wifiManager = (WifiManager) context.getApplicationContext().getSystemService("wifi");
                        if (wifiManager != null) {
                            if (connectionInfo.getIpAddress() == 0) {
                                return 1;
                            }
                            z = true;
                        }
                        if (connectivityManager != null) {
                            for (Network network2 : connectivityManager.getAllNetworks()) {
                                    linkProperties = connectivityManager.getLinkProperties(network2);
                                    if (linkProperties == null) {
                                        it = linkProperties.getLinkAddresses().iterator();
                                        while (it.hasNext()) {
                                            if (it.next().getAddress() instanceof Inet4Address) {
                                                return 1;
                                            }
                                        }
                                    }
                            }
                        }
                        if (z) {
                            return 0;
                        }
                        return WIFI_UNKNOWN;
                    }
                }
                Network activeNetwork = connectivityManager.getActiveNetwork();
                if (activeNetwork != null && (networkCapabilities = connectivityManager.getNetworkCapabilities(activeNetwork)) != null) {
                    if (networkCapabilities.hasTransport(1)) {
                        return 1;
                    }
                    z = true;
                }
            } catch (Throwable th6) {
                th = th6;
                z = false;
            }
        }
        try {
            wifiManager = (WifiManager) context.getApplicationContext().getSystemService("wifi");
            if (wifiManager != null && (connectionInfo = wifiManager.getConnectionInfo()) != null) {
                if (connectionInfo.getIpAddress() == 0 || connectionInfo.getNetworkId() != WIFI_UNKNOWN) {
                    return 1;
                }
                z = true;
            }
        } catch (Throwable th7) {
            th = th7;
        }
        if (connectivityManager != null) {
            for (Network network2 : connectivityManager.getAllNetworks()) {
                    linkProperties = connectivityManager.getLinkProperties(network2);
                    if (linkProperties == null && (interfaceName = linkProperties.getInterfaceName()) != null && interfaceName.startsWith("wlan")) {
                        it = linkProperties.getLinkAddresses().iterator();
                        while (it.hasNext()) {
                            if (it.next().getAddress() instanceof Inet4Address) {
                                return 1;
                            }
                        }
                    }
            }
        }
        if (z) {
            return 0;
        }
        return WIFI_UNKNOWN;
    }

    static boolean wifiConnected(Context context) {
        return wifiState(context) == 1;
    }

    static String ip(Context context) {
        String strFirstV4;
        String strFirstV5;
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService("connectivity");
            if (connectivityManager == null) {
                return null;
            }
            try {
                for (Network network : connectivityManager.getAllNetworks()) {
                    NetworkCapabilities networkCapabilities = connectivityManager.getNetworkCapabilities(network);
                    LinkProperties linkProperties = connectivityManager.getLinkProperties(network);
                    if (networkCapabilities != null && linkProperties != null && networkCapabilities.hasTransport(1) && (strFirstV5 = firstV4(linkProperties)) != null) {
                        return strFirstV5;
                    }
                }
                Network activeNetwork = connectivityManager.getActiveNetwork();
                if (activeNetwork == null || (strFirstV4 = firstV4(connectivityManager.getLinkProperties(activeNetwork))) == null) {
                    return null;
                }
                return strFirstV4;
            } catch (Throwable th) {
                Trace.swallow("Wireless:144", th);
            }
        } catch (Throwable th2) {
            return null;
        }
        return null;
    }

    private static String firstV4(LinkProperties linkProperties) {
        String hostAddress;
        if (linkProperties == null) {
            return null;
        }
        for (LinkAddress linkAddress : linkProperties.getLinkAddresses()) {
            if ((linkAddress.getAddress() instanceof Inet4Address) && (hostAddress = linkAddress.getAddress().getHostAddress()) != null) {
                return hostAddress;
            }
        }
        return null;
    }
}
