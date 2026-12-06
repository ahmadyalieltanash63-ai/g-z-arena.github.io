package com.tb.factoryreset;

import android.app.admin.DevicePolicyManager;
import android.bluetooth.BluetoothAdapter;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.TextUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Mdm {
    static final int GRANT_DEFAULT = 2;
    static final int GRANT_DENIED = 1;
    static final int GRANT_GRANTED = 0;
    static final String[] KEYS = {"camera", "mic", "screen", "usb", "install", "reset"};
    static final String[] NAMES = {"Camera", "Microphone", "Screenshots", "USB file transfer", "Installing apps from outside the store", "Factory reset"};
    static final String[] VERIFIER_KEYS = {"global:package_verifier_enable", "global:verifier_verify_adb_installs", "secure:package_verifier_user_consent"};

    private Mdm() {
    }

    static SharedPreferences p(Context context) {
        return context.getSharedPreferences("mdm", 0);
    }

    static void recordInstalled(Context context, String str) {
        if (str == null || str.isEmpty()) {
            return;
        }
        p(context).edit().putBoolean("installed:" + str, true).commit();
    }

    static List<String> installedByMdm(Context context) {
        ArrayList arrayList = new ArrayList();
        for (String str : p(context).getAll().keySet()) {
            if (str.startsWith("installed:")) {
                arrayList.add(str.substring(10));
            }
        }
        Collections.sort(arrayList);
        return arrayList;
    }

    static void forgetInstalled(Context context, String str) {
        p(context).edit().remove("installed:" + str).commit();
    }

    static String uninstallInstalled(Context context) {
        String strRun;
        List<String> listInstalledByMdm = installedByMdm(context);
        if (listInstalledByMdm.isEmpty()) {
            return "No apps were installed by SET MDM, so nothing was uninstalled.";
        }
        AdbManager adbManager = Adb.get(context);
        boolean zOwner = Do.owner(context);
        if (!Shell.ready(adbManager) && !zOwner) {
            return "No adb connection and this app is not device owner, so the apps were left in place: " + Adb.lastError;
        }
        StringBuilder sb = new StringBuilder();
        for (String str : listInstalledByMdm) {
            if (!Shell.ready(adbManager) && zOwner) {
                String strUninstall = Do.uninstall(context, str);
                StringBuilder sbAppend = sb.append(str).append(": ");
                if (strUninstall.isEmpty()) {
                    strUninstall = "not removed: device owner refused";
                }
                sbAppend.append(strUninstall).append('\n');
            } else {
                try {
                    strRun = Shell.run(adbManager, "pm uninstall " + str, 120000L);
                } catch (Throwable th) {
                    strRun = "the shell refused: " + th.getClass().getSimpleName();
                }
                String strTrim = strRun == null ? "no answer" : strRun.trim();
                if (strTrim.contains("Success")) {
                    forgetInstalled(context, str);
                    sb.append(str).append(": removed");
                } else {
                    sb.append(str).append(": ").append(strTrim.isEmpty() ? "no answer" : strTrim.split("\n")[0]);
                }
                sb.append('\n');
            }
        }
        return sb.toString().trim();
    }

    static boolean isApplied(Context context) {
        return p(context).getBoolean("applied", false);
    }

    private static DevicePolicyManager dpm(Context context) {
        return (DevicePolicyManager) context.getSystemService("device_policy");
    }

    static String openInstallGate(Context context) {
        StringBuilder sb = new StringBuilder();
        try {
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService("device_policy");
            ComponentName componentNameAdmin = admin(context);
            if (!devicePolicyManager.isDeviceOwnerApp(context.getPackageName())) {
                return "Install gate: this app is not device owner, so no restriction was touched.";
            }
            String[] strArr = {"no_install_unknown_sources", "no_install_apps"};
            ArrayList arrayList = new ArrayList();
            for (int i = 0; i < 2; i++) {
                String str = strArr[i];
                if (!devicePolicyManager.getUserRestrictions(componentNameAdmin).getBoolean(str, false)) {
                    sb.append("Install gate: ").append(str).append(" is off already.\n");
                } else {
                    devicePolicyManager.clearUserRestriction(componentNameAdmin, str);
                    boolean z = devicePolicyManager.getUserRestrictions(componentNameAdmin).getBoolean(str, false);
                    sb.append("Install gate: ").append(str).append(z ? " could NOT be lifted, installs may fail with INSTALL_FAILED_USER_RESTRICTED" : " lifted for the install, read back: off").append('\n');
                    if (!z) {
                        arrayList.add(str);
                    }
                }
            }
            context.getSharedPreferences("install_gate", 0).edit().putString("lifted", TextUtils.join(",", arrayList)).commit();
        } catch (Throwable th) {
            sb.append("Install gate: could not read or lift the restrictions (").append(th.getClass().getSimpleName()).append(th.getMessage() == null ? BuildConfig.FLAVOR : " - " + th.getMessage()).append(")");
        }
        return sb.toString().trim();
    }

    static String closeInstallGate(Context context) {
        String str = BuildConfig.FLAVOR;
        StringBuilder sb = new StringBuilder();
        try {
            String string = context.getSharedPreferences("install_gate", 0).getString("lifted", BuildConfig.FLAVOR);
            if (string.isEmpty()) {
                return "Install gate: nothing had been lifted, nothing to put back.";
            }
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService("device_policy");
            ComponentName componentNameAdmin = admin(context);
            for (String str2 : string.split(",")) {
                devicePolicyManager.addUserRestriction(componentNameAdmin, str2);
                sb.append("Install gate: ").append(str2).append(devicePolicyManager.getUserRestrictions(componentNameAdmin).getBoolean(str2, false) ? " put back, read back: on" : " could NOT be put back").append('\n');
            }
            context.getSharedPreferences("install_gate", 0).edit().putString("lifted", BuildConfig.FLAVOR).commit();
        } catch (Throwable th) {
            StringBuilder sbAppend = sb.append("Install gate: could not put the restrictions back (").append(th.getClass().getSimpleName());
            if (th.getMessage() != null) {
                str = " - " + th.getMessage();
            }
            sbAppend.append(str).append(")");
        }
        return sb.toString().trim();
    }

    private static String nsGet(Context context, String str) {
        try {
            String strSubstring = str.substring(0, str.indexOf(58));
            String strSubstring2 = str.substring(str.indexOf(58) + 1);
            return strSubstring.equals("secure") ? Settings.Secure.getString(context.getContentResolver(), strSubstring2) : Settings.Global.getString(context.getContentResolver(), strSubstring2);
        } catch (Throwable th) {
            return null;
        }
    }

    private static boolean nsPut(Context context, String str, String str2, StringBuilder sb) {
        String str3;
        String strSubstring = str.substring(0, str.indexOf(58));
        String strSubstring2 = str.substring(str.indexOf(58) + 1);
        try {
            boolean zPutString = strSubstring.equals("secure") ? Settings.Secure.putString(context.getContentResolver(), strSubstring2, str2) : Settings.Global.putString(context.getContentResolver(), strSubstring2, str2);
            sb.append("Settings.").append(strSubstring.equals("secure") ? "Secure" : "Global");
            return zPutString;
        } catch (Throwable th) {
            StringBuilder sbAppend = sb.append("shell (").append(th.getClass().getSimpleName());
            String message = th.getMessage();
            String str4 = BuildConfig.FLAVOR;
            if (message == null) {
                str3 = BuildConfig.FLAVOR;
            } else {
                str3 = ": " + th.getMessage();
            }
            sbAppend.append(str3).append(")");
            try {
                Shell.run(Adb.get(context), (str2 == null ? new StringBuilder().append("settings delete ").append(strSubstring).append(" ").append(strSubstring2) : new StringBuilder().append("settings put ").append(strSubstring).append(" ").append(strSubstring2).append(" ").append(str2)).toString());
                return true;
            } catch (Throwable th2) {
                StringBuilder sbAppend2 = sb.append(", shell also failed: ").append(th2.getClass().getSimpleName());
                if (th2.getMessage() != null) {
                    str4 = " - " + th2.getMessage();
                }
                sbAppend2.append(str4);
                return false;
            }
        }
    }

    static String openVerifierGate(Context context) {
        StringBuilder sb = new StringBuilder();
        SharedPreferences sharedPreferences = context.getSharedPreferences("verifier_gate", 0);
        for (String str : VERIFIER_KEYS) {
            String strNsGet = nsGet(context, str);
            if (!sharedPreferences.contains("was:" + str)) {
                sharedPreferences.edit().putString("was:" + str, strNsGet == null ? "\u0000absent" : strNsGet).commit();
            }
            String str2 = str.startsWith("secure:") ? "-1" : "0";
            StringBuilder sb2 = new StringBuilder();
            nsPut(context, str, str2, sb2);
            String strNsGet2 = nsGet(context, str);
            StringBuilder sbAppend = sb.append("Play Protect: ").append(str).append(" was ");
            if (strNsGet == null) {
                strNsGet = "(not set)";
            }
            sbAppend.append(strNsGet).append(", set to ").append(str2).append(" through ").append((CharSequence) sb2).append(", read back: ").append(strNsGet2 != null ? strNsGet2 : "(not set)").append(str2.equals(strNsGet2) ? " (off)" : " (NOT off)").append('\n');
        }
        return sb.toString().trim();
    }

    static String closeVerifierGate(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("verifier_gate", 0);
        StringBuilder sb = new StringBuilder();
        for (String str : VERIFIER_KEYS) {
            if (sharedPreferences.contains("was:" + str)) {
                String string = sharedPreferences.getString("was:" + str, "\u0000absent");
                boolean zEquals = string.equals("\u0000absent");
                StringBuilder sb2 = new StringBuilder();
                nsPut(context, str, zEquals ? null : string, sb2);
                String strNsGet = nsGet(context, str);
                boolean zEquals2 = zEquals ? strNsGet == null || strNsGet.isEmpty() || strNsGet.equals("null") : string.equals(strNsGet);
                if (zEquals2) {
                    sharedPreferences.edit().remove("was:" + str).commit();
                }
                StringBuilder sbAppend = sb.append("Play Protect: ").append(str).append(" put back to ");
                if (zEquals) {
                    string = "(not set)";
                }
                StringBuilder sbAppend2 = sbAppend.append(string).append(" through ").append((CharSequence) sb2).append(", read back: ");
                if (strNsGet == null) {
                    strNsGet = "(not set)";
                }
                sbAppend2.append(strNsGet).append(zEquals2 ? " (as it was)" : " (DIFFERENT, still to restore)").append('\n');
            }
        }
        return sb.toString().trim();
    }

    private static ComponentName admin(Context context) {
        return new ComponentName(context, (Class<?>) AdminReceiver.class);
    }

    static void keepFirst(SharedPreferences sharedPreferences, String str, String str2) {
        if (sharedPreferences.getString(str, null) == null) {
            sharedPreferences.edit().putString(str, str2).commit();
        }
    }

    private static String line(String str, String str2, String str3) {
        return str + ": " + str2 + ((str3 == null || str3.isEmpty()) ? BuildConfig.FLAVOR : "  (" + str3 + ")");
    }

    private static boolean has(DevicePolicyManager devicePolicyManager, ComponentName componentName, String str) {
        try {
            return devicePolicyManager.getUserRestrictions(componentName).getBoolean(str, false);
        } catch (Throwable th) {
            return false;
        }
    }

    private static void restrictRec(Context context, DevicePolicyManager devicePolicyManager, ComponentName componentName, String str, String str2) {
        SharedPreferences sharedPreferencesP = p(context);
        if (sharedPreferencesP.getString("before:" + str2, null) == null) {
            sharedPreferencesP.edit().putString("before:" + str2, String.valueOf(has(devicePolicyManager, componentName, str))).commit();
        }
        devicePolicyManager.addUserRestriction(componentName, str);
    }

    private static boolean btOn() {
        try {
            BluetoothAdapter defaultAdapter = BluetoothAdapter.getDefaultAdapter();
            return defaultAdapter != null && defaultAdapter.isEnabled();
        } catch (Throwable th) {
            return false;
        }
    }

    private static boolean wifiOn(Context context) {
        try {
            return ((WifiManager) context.getApplicationContext().getSystemService("wifi")).isWifiEnabled();
        } catch (Throwable th) {
            return false;
        }
    }

    static String lockBluetooth(Context context) {
        DevicePolicyManager devicePolicyManagerDpm = dpm(context);
        ComponentName componentNameAdmin = admin(context);
        try {
            SharedPreferences sharedPreferencesP = p(context);
            if (sharedPreferencesP.getString("before:btenabled", null) == null) {
                sharedPreferencesP.edit().putString("before:btenabled", String.valueOf(btOn())).commit();
            }
            restrictRec(context, devicePolicyManagerDpm, componentNameAdmin, "no_bluetooth", "bt");
            restrictRec(context, devicePolicyManagerDpm, componentNameAdmin, "no_config_bluetooth", "btcfg");
            try {
                Thread.sleep(2000L);
            } catch (InterruptedException e) {
                Trace.swallow("Mdm:225", e);
            }
            boolean zHas = has(devicePolicyManagerDpm, componentNameAdmin, "no_bluetooth");
            return line("Bluetooth", zHas ? "blocked" : "restriction refused", "read back: restriction " + (zHas ? "set" : "not set") + ", adapter " + (btOn() ? "still reports ON" : "off"));
        } catch (Throwable th) {
            return line("Bluetooth", "refused", th.getClass().getSimpleName());
        }
    }

    static String lockWifi(Context context) {
        boolean wifiEnabled;
        DevicePolicyManager devicePolicyManagerDpm = dpm(context);
        ComponentName componentNameAdmin = admin(context);
        try {
            p(context).edit().putString("before:wifienabled", String.valueOf(wifiOn(context))).commit();
            String str = BuildConfig.FLAVOR;
            String str2 = "on";
            if (!wifiOn(context)) {
                try {
                    wifiEnabled = ((WifiManager) context.getApplicationContext().getSystemService("wifi")).setWifiEnabled(true);
                } catch (Throwable th) {
                    Trace.swallow("Mdm:241", th);
                    wifiEnabled = false;
                }
                try {
                    Thread.sleep(2500L);
                } catch (InterruptedException e) {
                    Trace.swallow("Mdm:242", e);
                }
                str = "it was off; setWifiEnabled(true) answered " + wifiEnabled + ", radio now " + (wifiOn(context) ? "on" : "OFF") + "; ";
            }
            restrictRec(context, devicePolicyManagerDpm, componentNameAdmin, "no_change_wifi_state", "wifistate");
            boolean zHas = has(devicePolicyManagerDpm, componentNameAdmin, "no_change_wifi_state");
            String str3 = zHas ? "kept on, cannot be switched off; switching networks stays allowed" : "restriction refused";
            String str4 = zHas ? "set" : "not set";
            if (!wifiOn(context)) {
                str2 = "OFF";
            }
            return line("Wi-Fi", str3, str + "read back: restriction " + str4 + ", radio " + str2);
        } catch (Throwable th2) {
            return line("Wi-Fi", "refused", th2.getClass().getSimpleName());
        }
    }

    static String unlockWifi(Context context) {
        String str;
        DevicePolicyManager devicePolicyManagerDpm = dpm(context);
        ComponentName componentNameAdmin = admin(context);
        try {
            boolean zHas = has(devicePolicyManagerDpm, componentNameAdmin, "no_change_wifi_state");
            devicePolicyManagerDpm.clearUserRestriction(componentNameAdmin, "no_change_wifi_state");
            p(context).edit().remove("before:wifistate").remove("before:wifienabled").commit();
            boolean zHas2 = has(devicePolicyManagerDpm, componentNameAdmin, "no_change_wifi_state");
            return line("Wi-Fi", zHas2 ? "STILL LOCKED - Android kept the restriction" : "free again", "was " + (zHas ? "locked" : "not locked") + "; read back: restriction " + (zHas2 ? "STILL SET" : "cleared") + ", radio " + (wifiOn(context) ? "on" : "off"));
        } catch (Throwable th) {
            String name = th.getClass().getName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = " - " + th.getMessage();
            }
            return line("Wi-Fi", "could not be put back", name + str);
        }
    }

    static String unlockBluetooth(Context context) {
        String str;
        DevicePolicyManager devicePolicyManagerDpm = dpm(context);
        ComponentName componentNameAdmin = admin(context);
        SharedPreferences sharedPreferencesP = p(context);
        try {
            boolean zHas = has(devicePolicyManagerDpm, componentNameAdmin, "no_bluetooth");
            boolean zHas2 = has(devicePolicyManagerDpm, componentNameAdmin, "no_config_bluetooth");
            devicePolicyManagerDpm.clearUserRestriction(componentNameAdmin, "no_bluetooth");
            devicePolicyManagerDpm.clearUserRestriction(componentNameAdmin, "no_config_bluetooth");
            sharedPreferencesP.edit().remove("before:bt").remove("before:btcfg").commit();
            boolean zHas3 = has(devicePolicyManagerDpm, componentNameAdmin, "no_bluetooth");
            boolean zHas4 = has(devicePolicyManagerDpm, componentNameAdmin, "no_config_bluetooth");
            String string = sharedPreferencesP.getString("before:btenabled", null);
            sharedPreferencesP.edit().remove("before:btenabled").commit();
            if (string == null) {
                str = "no record of whether the radio was on before, so the adapter was not touched (it is " + (btOn() ? "on" : "off") + ")";
            } else if (!Boolean.parseBoolean(string)) {
                str = "it was off before, so it stays off (read back: " + (btOn() ? "ON" : "off") + ")";
            } else {
                try {
                    Thread.sleep(800L);
                } catch (InterruptedException e) {
                    Trace.swallow("Mdm:282", e);
                }
                if (btOn()) {
                    str = "it was on before and is on";
                } else {
                    AdbManager adbManager = Adb.get(context);
                    if (Shell.ready(adbManager)) {
                        Shell.run(adbManager, "svc bluetooth enable", 20000L);
                        try {
                            Thread.sleep(2500L);
                        } catch (InterruptedException e2) {
                            Trace.swallow("Mdm:289", e2);
                        }
                        str = btOn() ? "it was on before; switched back on with adb, read back: on" : "it was on before; adb ran but the adapter still reports off. Turn it on in Settings";
                    } else {
                        str = "it was on before; adb is not connected, so it was NOT switched back on. Turn it on in Settings";
                    }
                }
            }
            return line("Bluetooth", zHas3 || zHas4 ? "STILL BLOCKED - Android kept a restriction" : "free again", "was: block " + (zHas ? "on" : "off") + ", settings block " + (zHas2 ? "on" : "off") + "; read back: block " + (zHas3 ? "STILL ON" : "off") + ", settings block " + (zHas4 ? "STILL ON" : "off") + "; " + str);
        } catch (Throwable th) {
            return line("Bluetooth", "could not be put back", th.getClass().getName() + (th.getMessage() == null ? BuildConfig.FLAVOR : " - " + th.getMessage()));
        }
    }

    static String liftForceStop(Context context) {
        String str;
        try {
            DevicePolicyManager devicePolicyManagerDpm = dpm(context);
            ComponentName componentNameAdmin = admin(context);
            if (devicePolicyManagerDpm != null && devicePolicyManagerDpm.isDeviceOwnerApp(context.getPackageName())) {
                ArrayList arrayList = new ArrayList(devicePolicyManagerDpm.getUserControlDisabledPackages(componentNameAdmin));
                if (!arrayList.contains(context.getPackageName())) {
                    return "Force-stop protection: already off";
                }
                arrayList.remove(context.getPackageName());
                devicePolicyManagerDpm.setUserControlDisabledPackages(componentNameAdmin, arrayList);
                return "Force-stop protection: lifted, read back: " + (devicePolicyManagerDpm.getUserControlDisabledPackages(componentNameAdmin).contains(context.getPackageName()) ? "STILL ON" : "off. Any app can be force-stopped now");
            }
            return "Force-stop protection: not the device owner, nothing to lift";
        } catch (Throwable th) {
            String name = th.getClass().getName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = " - " + th.getMessage();
            }
            return "Force-stop protection: could not be lifted: " + name + str;
        }
    }

    static String protect(Context context) {
        StringBuilder sb = new StringBuilder();
        dpm(context);
        admin(context);
        SharedPreferences sharedPreferencesP = p(context);
        sb.append(liftForceStop(context)).append('\n');
        try {
            PowerManager powerManager = (PowerManager) context.getSystemService("power");
            boolean zIsIgnoringBatteryOptimizations = powerManager.isIgnoringBatteryOptimizations(context.getPackageName());
            if (sharedPreferencesP.getString("before:batt", null) == null) {
                sharedPreferencesP.edit().putString("before:batt", String.valueOf(zIsIgnoringBatteryOptimizations)).commit();
            }
            if (!zIsIgnoringBatteryOptimizations) {
                AdbManager adbManager = Adb.get(context);
                if (Shell.ready(adbManager)) {
                    Shell.run(adbManager, "cmd deviceidle whitelist +" + context.getPackageName(), 20000L);
                    Shell.run(adbManager, "cmd appops set " + context.getPackageName() + " RUN_ANY_IN_BACKGROUND allow", 20000L);
                    sb.append(line("Battery optimisation", powerManager.isIgnoringBatteryOptimizations(context.getPackageName()) ? "exempted" : "NOT exempted, adb ran but the phone still limits it", "read back")).append('\n');
                } else {
                    sb.append(line("Battery optimisation", "NOT exempted", "no adb connection: " + Adb.lastError)).append('\n');
                }
            } else {
                sb.append(line("Battery optimisation", "already exempt", "left as it is")).append('\n');
            }
        } catch (Throwable th) {
            sb.append(line("Battery optimisation", "refused", th.getClass().getSimpleName())).append('\n');
        }
        return sb.toString().trim();
    }

    static String unprotect(Context context) {
        SharedPreferences sharedPreferencesP = p(context);
        StringBuilder sb = new StringBuilder();
        DevicePolicyManager devicePolicyManagerDpm = dpm(context);
        ComponentName componentNameAdmin = admin(context);
        String string = sharedPreferencesP.getString("before:ucd", null);
        if (string != null) {
            try {
                ArrayList arrayList = new ArrayList();
                for (String str : string.split(",")) {
                    if (!str.isEmpty()) {
                        arrayList.add(str);
                    }
                }
                devicePolicyManagerDpm.setUserControlDisabledPackages(componentNameAdmin, arrayList);
                sb.append(line("Force-stop protection", "back to what it was", "read back: " + (devicePolicyManagerDpm.getUserControlDisabledPackages(componentNameAdmin).contains(context.getPackageName()) ? "still protected" : "off"))).append('\n');
                sharedPreferencesP.edit().remove("before:ucd").commit();
            } catch (Throwable th) {
                sb.append(line("Force-stop protection", "could not be put back", th.getClass().getSimpleName())).append('\n');
            }
        } else {
            sb.append(line("Force-stop protection", "not set by this app", "left alone")).append('\n');
        }
        String string2 = sharedPreferencesP.getString("before:batt", null);
        if (string2 != null) {
            try {
                if (Boolean.parseBoolean(string2)) {
                    sb.append(line("Battery optimisation", "it was exempt before", "left as it is")).append('\n');
                } else {
                    AdbManager adbManager = Adb.get(context);
                    if (Shell.ready(adbManager)) {
                        Shell.run(adbManager, "cmd deviceidle whitelist -" + context.getPackageName(), 20000L);
                        Shell.run(adbManager, "cmd appops set " + context.getPackageName() + " RUN_ANY_IN_BACKGROUND default", 20000L);
                        sb.append(line("Battery optimisation", ((PowerManager) context.getSystemService("power")).isIgnoringBatteryOptimizations(context.getPackageName()) ? "STILL exempt" : "limited again", "read back")).append('\n');
                    } else {
                        sb.append(line("Battery optimisation", "NOT put back", "no adb connection")).append('\n');
                        sharedPreferencesP.edit().remove("before:batt").commit();
                        return sb.toString().trim();
                    }
                }
                sharedPreferencesP.edit().remove("before:batt").commit();
            } catch (Throwable th2) {
                sb.append(line("Battery optimisation", "could not be put back", th2.getClass().getSimpleName())).append('\n');
            }
        } else {
            sb.append(line("Battery optimisation", "not set by this app", "left alone")).append('\n');
        }
        return sb.toString().trim();
    }

    static String setAll(Context context) {
        return setAll(context, true);
    }

    /* JADX WARN: Code duplicated, block: B:100:0x023e  */
    /* JADX WARN: Code duplicated, block: B:102:0x0242  */
    /* JADX WARN: Code duplicated, block: B:103:0x0245  */
    /* JADX WARN: Code duplicated, block: B:114:0x0293  */
    /* JADX WARN: Code duplicated, block: B:115:0x0296  */
    /* JADX WARN: Code duplicated, block: B:117:0x029a  */
    /* JADX WARN: Code duplicated, block: B:118:0x029d  */
    /* JADX WARN: Code duplicated, block: B:129:0x02eb  */
    /* JADX WARN: Code duplicated, block: B:130:0x02ee  */
    /* JADX WARN: Code duplicated, block: B:132:0x02f2  */
    /* JADX WARN: Code duplicated, block: B:133:0x02f5  */
    /* JADX WARN: Code duplicated, block: B:143:0x0325  */
    /* JADX WARN: Code duplicated, block: B:144:0x0331  */
    /* JADX WARN: Code duplicated, block: B:60:0x019b  */
    /* JADX WARN: Code duplicated, block: B:61:0x019e  */
    /* JADX WARN: Code duplicated, block: B:63:0x01a2  */
    /* JADX WARN: Code duplicated, block: B:64:0x01a5  */
    /* JADX WARN: Code duplicated, block: B:72:0x01d2 A[Catch: all -> 0x01d9, TRY_LEAVE, TryCatch #12 {all -> 0x01d9, blocks: (B:70:0x01ce, B:72:0x01d2), top: B:171:0x01ce, outer: #11 }] */
    /* JADX WARN: Code duplicated, block: B:74:0x01d7  */
    /* JADX WARN: Code duplicated, block: B:80:0x01ee A[Catch: all -> 0x01f6, TRY_LEAVE, TryCatch #8 {all -> 0x01f6, blocks: (B:78:0x01ea, B:80:0x01ee), top: B:165:0x01ea, outer: #11 }] */
    /* JADX WARN: Code duplicated, block: B:82:0x01f3  */
    /* JADX WARN: Code duplicated, block: B:98:0x0239 A[DONT_INVERT] */
    /* JADX WARN: Code duplicated, block: B:99:0x023b  */
    static String setAll(Context context, boolean z) {
        Throwable th = null;
        String str;
        String str2;
        String str3;
        String str4 = null;
        boolean zIsUsbDataSignalingEnabled;
        String str5;
        String str6;
        String str7;
        char c = '\0';
        String str8;
        boolean z2;
        String str9;
        String str10;
        String str11;
        boolean z3;
        String str12;
        String str13;
        boolean z4;
        boolean z5;
        boolean zIsUsbDataSignalingEnabled2;
        String str14;
        String str15;
        boolean zCanUsbDataSignalingBeDisabled;
        boolean screenCaptureDisabled;
        String str16;
        String str17;
        String str18;
        String str19;
        String str20 = "Installing apps from outside the store";
        String str21 = "USB file transfer";
        String str22 = "no_install_unknown_sources";
        DevicePolicyManager devicePolicyManagerDpm = dpm(context);
        ComponentName componentNameAdmin = admin(context);
        if (devicePolicyManagerDpm == null || !devicePolicyManagerDpm.isDeviceOwnerApp(context.getPackageName())) {
            return "This app is not the device owner, so nothing was set.";
        }
        SharedPreferences sharedPreferencesP = p(context);
        StringBuilder sb = new StringBuilder();
        try {
            boolean cameraDisabled = devicePolicyManagerDpm.getCameraDisabled(componentNameAdmin);
            keepFirst(sharedPreferencesP, "before:camera", String.valueOf(cameraDisabled));
            devicePolicyManagerDpm.setCameraDisabled(componentNameAdmin, true);
            sb.append(line("Camera", devicePolicyManagerDpm.getCameraDisabled(componentNameAdmin) ? "disabled" : "still on", cameraDisabled ? "was already off" : "was on")).append('\n');
        } catch (Throwable thc) {
            sb.append(line("Camera", "refused", thc.getClass().getSimpleName())).append('\n');
        }
        int i = 0;
        try {
            List<PackageInfo> packagesHoldingPermissions = context.getPackageManager().getPackagesHoldingPermissions(new String[]{"android.permission.RECORD_AUDIO"}, 0);
            Iterator<PackageInfo> it = packagesHoldingPermissions.iterator();
            str3 = "no_factory_reset";
            int i2 = 0;
            int i3 = 0;
            while (it.hasNext()) {
                try {
                    String str23 = it.next().packageName;
                    str20 = str20;
                    try {
                        int permissionGrantState = devicePolicyManagerDpm.getPermissionGrantState(componentNameAdmin, str23, "android.permission.RECORD_AUDIO");
                        str19 = str22;
                        try {
                            str18 = str21;
                            try {
                                keepFirst(sharedPreferencesP, "mic:" + str23, String.valueOf(permissionGrantState));
                                if (permissionGrantState == 1) {
                                    i2++;
                                    str22 = str19;
                                    str21 = str18;
                                } else {
                                    boolean permissionGrantState2 = devicePolicyManagerDpm.setPermissionGrantState(componentNameAdmin, str23, "android.permission.RECORD_AUDIO", 1);
                                    int permissionGrantState3 = devicePolicyManagerDpm.getPermissionGrantState(componentNameAdmin, str23, "android.permission.RECORD_AUDIO");
                                    if (permissionGrantState2 && permissionGrantState3 == 1) {
                                        i++;
                                    } else {
                                        i3++;
                                    }
                                    str22 = str19;
                                    str21 = str18;
                                }
                            } catch (Throwable th2) {
                                i3++;
                            }
                        } catch (Throwable th3) {
                            str18 = str21;
                        }
                    } catch (Throwable th4) {
                        str18 = str21;
                        str19 = str22;
                    }
                } catch (Throwable th5) {
                    th = th5;
                    str = str20;
                    str2 = str21;
                    str4 = str22;
                    sb.append(line("Microphone", "refused", th.getClass().getSimpleName())).append('\n');
                    screenCaptureDisabled = devicePolicyManagerDpm.getScreenCaptureDisabled(componentNameAdmin);
                    keepFirst(sharedPreferencesP, "before:screen", String.valueOf(screenCaptureDisabled));
                    devicePolicyManagerDpm.setScreenCaptureDisabled(componentNameAdmin, true);
                    if (devicePolicyManagerDpm.getScreenCaptureDisabled(componentNameAdmin)) {
                        str16 = "blocked";
                    } else {
                        str16 = "still allowed";
                    }
                    if (screenCaptureDisabled) {
                        str17 = "was already blocked";
                    } else {
                        str17 = "was allowed";
                    }
                    sb.append(line("Screenshots", str16, str17)).append('\n');
                    try {
                        if (Build.VERSION.SDK_INT >= 31) {
                            zIsUsbDataSignalingEnabled = devicePolicyManagerDpm.isUsbDataSignalingEnabled();
                        } else {
                            zIsUsbDataSignalingEnabled = true;
                        }
                    } catch (Throwable th6) {
                        Trace.swallow("Mdm:418", th6);
                        zIsUsbDataSignalingEnabled = true;
                    }
                    keepFirst(sharedPreferencesP, "before:usb", String.valueOf(zIsUsbDataSignalingEnabled));
                    try {
                        if (Build.VERSION.SDK_INT >= 31) {
                            zCanUsbDataSignalingBeDisabled = devicePolicyManagerDpm.canUsbDataSignalingBeDisabled();
                        } else {
                            zCanUsbDataSignalingBeDisabled = false;
                        }
                        z4 = zCanUsbDataSignalingBeDisabled;
                    } catch (Throwable th7) {
                        Trace.swallow("Mdm:421", th7);
                        z4 = false;
                    }
                    if (z4) {
                        devicePolicyManagerDpm.setUsbDataSignalingEnabled(false);
                    }
                    keepFirst(sharedPreferencesP, "before:usb_restriction", String.valueOf(devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean("no_usb_file_transfer", false)));
                    devicePolicyManagerDpm.addUserRestriction(componentNameAdmin, "no_usb_file_transfer");
                    z5 = devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean("no_usb_file_transfer", false);
                    try {
                        zIsUsbDataSignalingEnabled2 = devicePolicyManagerDpm.isUsbDataSignalingEnabled();
                    } catch (Throwable th8) {
                        Trace.swallow("Mdm:428", th8);
                        zIsUsbDataSignalingEnabled2 = true;
                    }
                    if (!z5) {
                        if (z5) {
                            str14 = "blocked by the restriction";
                        } else {
                            str14 = "still allowed";
                        }
                    } else if (z5) {
                        str14 = "blocked by the restriction";
                    } else {
                        str14 = "still allowed";
                    }
                    if (z4) {
                        str15 = "data signalling off";
                    } else {
                        str15 = "this phone cannot switch data signalling off";
                    }
                    str5 = str2;
                    try {
                        sb.append(line(str5, str14, str15)).append('\n');
                    } catch (Throwable th9) {
                        th = th9;
                        sb.append(line(str5, "refused", th.getClass().getSimpleName())).append('\n');
                    }
                    str11 = str4;
                    z3 = devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean(str11, false);
                    keepFirst(sharedPreferencesP, "before:install", String.valueOf(z3));
                    devicePolicyManagerDpm.addUserRestriction(componentNameAdmin, str11);
                    if (devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean(str11, false)) {
                        str12 = "blocked";
                    } else {
                        str12 = "still allowed";
                    }
                    if (z3) {
                        str13 = "was already blocked";
                    } else {
                        str13 = "was allowed";
                    }
                    str6 = str;
                    try {
                        sb.append(line(str6, str12, str13)).append('\n');
                    } catch (Throwable th10) {
                        th = th10;
                        sb.append(line(str6, "refused", th.getClass().getSimpleName())).append('\n');
                    }
                    str8 = str3;
                    z2 = devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean(str8, false);
                    keepFirst(sharedPreferencesP, "before:reset", String.valueOf(z2));
                    devicePolicyManagerDpm.addUserRestriction(componentNameAdmin, str8);
                    if (devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean(str8, false)) {
                        str9 = "blocked";
                    } else {
                        str9 = "still allowed";
                    }
                    if (z2) {
                        str10 = "was already blocked";
                    } else {
                        str10 = "was allowed";
                    }
                    str7 = "Factory reset";
                    try {
                        sb.append(line(str7, str9, str10)).append('\n');
                        c = '\n';
                    } catch (Throwable th11) {
                        th = th11;
                        c = '\n';
                        sb.append(line(str7, "refused", th.getClass().getSimpleName())).append('\n');
                    }
                    if (z) {
                        sb.append(lockBluetooth(context)).append(c);
                    } else {
                        sb.append(line("Bluetooth", "waiting", "it is blocked last, after the nasheed has finished")).append(c);
                    }
                    sb.append(lockWifi(context)).append(c);
                    sb.append(protect(context)).append(c);
                    sharedPreferencesP.edit().putBoolean("applied", true).commit();
                    return sb.toString().trim();
                }
            }
            str = str20;
            str2 = str21;
            str4 = str22;
            try {
                sb.append(line("Microphone", i + " of " + packagesHoldingPermissions.size() + " apps denied", i2 + " already denied, " + i3 + " refused")).append('\n');
            } catch (Throwable th12) {
                th = th12;
                sb.append(line("Microphone", "refused", th.getClass().getSimpleName())).append('\n');
            }
        } catch (Throwable th13) {
            th = th13;
            str = "Installing apps from outside the store";
            str2 = "USB file transfer";
            str3 = "no_factory_reset";
        }
        try {
            screenCaptureDisabled = devicePolicyManagerDpm.getScreenCaptureDisabled(componentNameAdmin);
            keepFirst(sharedPreferencesP, "before:screen", String.valueOf(screenCaptureDisabled));
            devicePolicyManagerDpm.setScreenCaptureDisabled(componentNameAdmin, true);
            if (devicePolicyManagerDpm.getScreenCaptureDisabled(componentNameAdmin)) {
                str16 = "blocked";
            } else {
                str16 = "still allowed";
            }
            if (screenCaptureDisabled) {
                str17 = "was already blocked";
            } else {
                str17 = "was allowed";
            }
            sb.append(line("Screenshots", str16, str17)).append('\n');
        } catch (Throwable th14) {
            sb.append(line("Screenshots", "refused", th14.getClass().getSimpleName())).append('\n');
        }
        try {
            try {
                try {
                    if (Build.VERSION.SDK_INT >= 31) {
                        zIsUsbDataSignalingEnabled = devicePolicyManagerDpm.isUsbDataSignalingEnabled();
                    } else {
                        zIsUsbDataSignalingEnabled = true;
                    }
                    keepFirst(sharedPreferencesP, "before:usb", String.valueOf(zIsUsbDataSignalingEnabled));
                    if (Build.VERSION.SDK_INT >= 31) {
                        zCanUsbDataSignalingBeDisabled = devicePolicyManagerDpm.canUsbDataSignalingBeDisabled();
                    } else {
                        zCanUsbDataSignalingBeDisabled = false;
                    }
                    z4 = zCanUsbDataSignalingBeDisabled;
                    if (z4 && Build.VERSION.SDK_INT >= 31) {
                        devicePolicyManagerDpm.setUsbDataSignalingEnabled(false);
                    }
                    keepFirst(sharedPreferencesP, "before:usb_restriction", String.valueOf(devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean("no_usb_file_transfer", false)));
                    devicePolicyManagerDpm.addUserRestriction(componentNameAdmin, "no_usb_file_transfer");
                    z5 = devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean("no_usb_file_transfer", false);
                    zIsUsbDataSignalingEnabled2 = devicePolicyManagerDpm.isUsbDataSignalingEnabled();
                    if (!z5 && !zIsUsbDataSignalingEnabled2) {
                        str14 = "blocked";
                    } else if (z5) {
                        str14 = "blocked by the restriction";
                    } else {
                        str14 = "still allowed";
                    }
                    if (z4) {
                        str15 = "data signalling off";
                    } else {
                        str15 = "this phone cannot switch data signalling off";
                    }
                    str5 = str2;
                    sb.append(line(str5, str14, str15)).append('\n');
                } catch (Throwable th15) {
                    th = th15;
                    str5 = str2;
                    sb.append(line(str5, "refused", th.getClass().getSimpleName())).append('\n');
                    str11 = str4;
                    z3 = devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean(str11, false);
                    keepFirst(sharedPreferencesP, "before:install", String.valueOf(z3));
                    devicePolicyManagerDpm.addUserRestriction(componentNameAdmin, str11);
                    if (devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean(str11, false)) {
                        str12 = "blocked";
                    } else {
                        str12 = "still allowed";
                    }
                    if (z3) {
                        str13 = "was already blocked";
                    } else {
                        str13 = "was allowed";
                    }
                    str6 = str;
                    sb.append(line(str6, str12, str13)).append('\n');
                    str8 = str3;
                    z2 = devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean(str8, false);
                    keepFirst(sharedPreferencesP, "before:reset", String.valueOf(z2));
                    devicePolicyManagerDpm.addUserRestriction(componentNameAdmin, str8);
                    if (devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean(str8, false)) {
                        str9 = "blocked";
                    } else {
                        str9 = "still allowed";
                    }
                    if (z2) {
                        str10 = "was already blocked";
                    } else {
                        str10 = "was allowed";
                    }
                    str7 = "Factory reset";
                    sb.append(line(str7, str9, str10)).append('\n');
                    c = '\n';
                    if (z) {
                        sb.append(lockBluetooth(context)).append(c);
                    } else {
                        sb.append(line("Bluetooth", "waiting", "it is blocked last, after the nasheed has finished")).append(c);
                    }
                    sb.append(lockWifi(context)).append(c);
                    sb.append(protect(context)).append(c);
                    sharedPreferencesP.edit().putBoolean("applied", true).commit();
                    return sb.toString().trim();
                }
                str11 = str4;
                z3 = devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean(str11, false);
                keepFirst(sharedPreferencesP, "before:install", String.valueOf(z3));
                devicePolicyManagerDpm.addUserRestriction(componentNameAdmin, str11);
                if (devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean(str11, false)) {
                    str12 = "blocked";
                } else {
                    str12 = "still allowed";
                }
                if (z3) {
                    str13 = "was already blocked";
                } else {
                    str13 = "was allowed";
                }
                str6 = str;
                sb.append(line(str6, str12, str13)).append('\n');
            } catch (Throwable th16) {
                th = th16;
                str6 = str;
            }
            str8 = str3;
            z2 = devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean(str8, false);
            keepFirst(sharedPreferencesP, "before:reset", String.valueOf(z2));
            devicePolicyManagerDpm.addUserRestriction(componentNameAdmin, str8);
            if (devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean(str8, false)) {
                str9 = "blocked";
            } else {
                str9 = "still allowed";
            }
            if (z2) {
                str10 = "was already blocked";
            } else {
                str10 = "was allowed";
            }
            str7 = "Factory reset";
            sb.append(line(str7, str9, str10)).append('\n');
            c = '\n';
        } catch (Throwable th17) {
            th = th17;
            str7 = "Factory reset";
        }
        if (z) {
            sb.append(lockBluetooth(context)).append(c);
        } else {
            sb.append(line("Bluetooth", "waiting", "it is blocked last, after the nasheed has finished")).append(c);
        }
        sb.append(lockWifi(context)).append(c);
        sb.append(protect(context)).append(c);
        sharedPreferencesP.edit().putBoolean("applied", true).commit();
        return sb.toString().trim();
    }

    static String removeAll(Context context) {
        char c;
        DevicePolicyManager devicePolicyManagerDpm = dpm(context);
        ComponentName componentNameAdmin = admin(context);
        if (devicePolicyManagerDpm == null || !devicePolicyManagerDpm.isDeviceOwnerApp(context.getPackageName())) {
            return "This app is not the device owner, so there is nothing to remove.";
        }
        SharedPreferences sharedPreferencesP = p(context);
        StringBuilder sb = new StringBuilder();
        String string = sharedPreferencesP.getString("before:camera", null);
        if (string == null) {
            sb.append(line("Camera", "not set by this app", "left alone")).append('\n');
        } else {
            try {
                devicePolicyManagerDpm.setCameraDisabled(componentNameAdmin, Boolean.parseBoolean(string));
                sb.append(line("Camera", Boolean.parseBoolean(string) ? "off again" : "on again", "read back: " + (devicePolicyManagerDpm.getCameraDisabled(componentNameAdmin) ? "off" : "on"))).append('\n');
                sharedPreferencesP.edit().remove("before:camera").commit();
            } catch (Throwable th) {
                sb.append(line("Camera", "could not be put back", th.getClass().getSimpleName())).append('\n');
            }
        }
        try {
            int i = 0;
            int i2 = 0;
            for (Object o : new ArrayList(sharedPreferencesP.getAll().keySet())) {
                String str = (String) o;
                if (str.startsWith("mic:")) {
                    try {
                        devicePolicyManagerDpm.setPermissionGrantState(componentNameAdmin, str.substring(4), "android.permission.RECORD_AUDIO", Integer.parseInt(String.valueOf(sharedPreferencesP.getAll().get(str))));
                        i++;
                        sharedPreferencesP.edit().remove(str).commit();
                    } catch (Throwable th2) {
                        i2++;
                    }
                }
            }
            if (i != 0 || i2 != 0) {
                sb.append(line("Microphone", i + " apps put back", i2 + " failed")).append('\n');
            } else {
                sb.append(line("Microphone", "not set by this app", "left alone")).append('\n');
            }
        } catch (Throwable th3) {
            sb.append(line("Microphone", "could not be put back", th3.getClass().getSimpleName())).append('\n');
        }
        String string2 = sharedPreferencesP.getString("before:screen", null);
        String str2 = "blocked";
        if (string2 == null) {
            sb.append(line("Screenshots", "not set by this app", "left alone")).append('\n');
        } else {
            try {
                devicePolicyManagerDpm.setScreenCaptureDisabled(componentNameAdmin, Boolean.parseBoolean(string2));
                sb.append(line("Screenshots", Boolean.parseBoolean(string2) ? "still blocked" : "allowed again", "read back: " + (devicePolicyManagerDpm.getScreenCaptureDisabled(componentNameAdmin) ? "blocked" : "allowed"))).append('\n');
                sharedPreferencesP.edit().remove("before:screen").commit();
            } catch (Throwable th4) {
                sb.append(line("Screenshots", "could not be put back", th4.getClass().getSimpleName())).append('\n');
            }
        }
        String string3 = sharedPreferencesP.getString("before:usb", null);
        String string4 = sharedPreferencesP.getString("before:usb_restriction", null);
        if (string3 == null && string4 == null) {
            c = '\n';
            sb.append(line("USB file transfer", "not set by this app", "left alone")).append('\n');
        } else {
            try {
                if (string3 != null) {
                    try {
                        if (Build.VERSION.SDK_INT >= 31) {
                            devicePolicyManagerDpm.setUsbDataSignalingEnabled(Boolean.parseBoolean(string3));
                        }
                    } catch (Throwable th5) {
                        Trace.swallow("Mdm:513", th5);
                    }
                    sharedPreferencesP.edit().remove("before:usb").commit();
                }
                if (string4 == null || !Boolean.parseBoolean(string4)) {
                    devicePolicyManagerDpm.clearUserRestriction(componentNameAdmin, "no_usb_file_transfer");
                }
                sb.append(line("USB file transfer", "allowed again", "read back: restriction " + (devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean("no_usb_file_transfer", false) ? "still set" : "cleared"))).append('\n');
                sharedPreferencesP.edit().remove("before:usb_restriction").commit();
                c = '\n';
            } catch (Throwable th6) {
                c = '\n';
                sb.append(line("USB file transfer", "could not be put back", th6.getClass().getSimpleName())).append('\n');
            }
        }
        String string5 = sharedPreferencesP.getString("before:install", null);
        if (string5 == null) {
            sb.append(line("Installing apps from outside the store", "not set by this app", "left alone")).append(c);
        } else {
            try {
                if (Boolean.parseBoolean(string5)) {
                    devicePolicyManagerDpm.addUserRestriction(componentNameAdmin, "no_install_unknown_sources");
                } else {
                    devicePolicyManagerDpm.clearUserRestriction(componentNameAdmin, "no_install_unknown_sources");
                }
                sb.append(line("Installing apps from outside the store", "back to what it was", "read back: " + (devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean("no_install_unknown_sources", false) ? "blocked" : "allowed"))).append('\n');
                sharedPreferencesP.edit().remove("before:install").commit();
                c = '\n';
            } catch (Throwable th7) {
                c = '\n';
                sb.append(line("Installing apps from outside the store", "could not be put back", th7.getClass().getSimpleName())).append('\n');
            }
        }
        String string6 = sharedPreferencesP.getString("before:reset", null);
        if (string6 == null) {
            sb.append(line("Factory reset", "not set by this app", "left alone")).append(c);
        } else {
            try {
                if (Boolean.parseBoolean(string6)) {
                    devicePolicyManagerDpm.addUserRestriction(componentNameAdmin, "no_factory_reset");
                } else {
                    devicePolicyManagerDpm.clearUserRestriction(componentNameAdmin, "no_factory_reset");
                }
                if (!devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean("no_factory_reset", false)) {
                    str2 = "allowed";
                }
                sb.append(line("Factory reset", "back to what it was", "read back: " + str2)).append('\n');
                sharedPreferencesP.edit().remove("before:reset").commit();
                c = '\n';
            } catch (Throwable th8) {
                c = '\n';
                sb.append(line("Factory reset", "could not be put back", th8.getClass().getSimpleName())).append('\n');
            }
        }
        sb.append(unlockBluetooth(context)).append(c);
        sb.append(unlockWifi(context)).append(c);
        sb.append(unprotect(context)).append(c);
        sb.append("Set-up lock: ").append(Kiosk.releasePolicies(context)).append(c);
        sb.append(undoAudit(context)).append(c);
        sharedPreferencesP.edit().putBoolean("applied", false).commit();
        return sb.toString().trim();
    }

    static String undoAudit(Context context) {
        String str;
        DevicePolicyManager devicePolicyManagerDpm = dpm(context);
        ComponentName componentNameAdmin = admin(context);
        StringBuilder sb = new StringBuilder();
        try {
            String[][] strArr = {new String[]{"no_bluetooth", "Bluetooth block"}, new String[]{"no_config_bluetooth", "Bluetooth settings block"}, new String[]{"no_change_wifi_state", "Wi-Fi on/off lock"}, new String[]{"no_usb_file_transfer", "USB file transfer block"}, new String[]{"no_install_unknown_sources", "outside-store install block"}, new String[]{"no_install_apps", "install-apps block"}, new String[]{"no_factory_reset", "factory reset block"}, new String[]{"no_safe_boot", "safe boot block"}};
            int i = 0;
            while (true) {
                str = ", ";
                if (i >= 8) {
                    break;
                }
                String[] strArr2 = strArr[i];
                if (has(devicePolicyManagerDpm, componentNameAdmin, strArr2[0])) {
                    if (sb.length() <= 0) {
                        str = BuildConfig.FLAVOR;
                    }
                    sb.append(str).append(strArr2[1]);
                }
                i++;
            }
            if (devicePolicyManagerDpm.getCameraDisabled(componentNameAdmin)) {
                sb.append(sb.length() > 0 ? ", " : BuildConfig.FLAVOR).append("camera off");
            }
            if (devicePolicyManagerDpm.getScreenCaptureDisabled(componentNameAdmin)) {
                sb.append(sb.length() > 0 ? ", " : BuildConfig.FLAVOR).append("screenshots blocked");
            }
            if (devicePolicyManagerDpm.getUserControlDisabledPackages(componentNameAdmin).contains(context.getPackageName())) {
                if (sb.length() <= 0) {
                    str = BuildConfig.FLAVOR;
                }
                sb.append(str).append("force-stop protection");
            }
            if (sb.length() == 0) {
                return "Undo audit: read back from the phone, none of the policies this app sets is still on.";
            }
            return "Undo audit: STILL ON after the undo: " + String.valueOf(sb) + ". The lines above say why.";
        } catch (Throwable th) {
            return "Undo audit: could not read the phone (" + th.getClass().getName() + ")";
        }
    }

    static String summary(Context context) {
        String str = "blocked";
        DevicePolicyManager devicePolicyManagerDpm = dpm(context);
        ComponentName componentNameAdmin = admin(context);
        if (devicePolicyManagerDpm == null || !devicePolicyManagerDpm.isDeviceOwnerApp(context.getPackageName())) {
            return "Not the device owner: SET MDM cannot apply anything yet.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(isApplied(context) ? "SET MDM was applied by this app." : "SET MDM is not applied.").append('\n');
        try {
            sb.append("camera ").append(devicePolicyManagerDpm.getCameraDisabled(componentNameAdmin) ? "off" : "on").append("  ");
        } catch (Throwable th) {
            sb.append("camera ?  ");
        }
        try {
            sb.append("screenshots ").append(devicePolicyManagerDpm.getScreenCaptureDisabled(componentNameAdmin) ? "blocked" : "allowed").append("  ");
        } catch (Throwable th2) {
            sb.append("screenshots ?  ");
        }
        try {
            Bundle userRestrictions = devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin);
            sb.append("usb ").append(userRestrictions.getBoolean("no_usb_file_transfer", false) ? "blocked" : "allowed").append("  ");
            sb.append("install ").append(userRestrictions.getBoolean("no_install_unknown_sources", false) ? "blocked" : "allowed").append("  ");
            sb.append("reset ").append(userRestrictions.getBoolean("no_factory_reset", false) ? "blocked" : "allowed").append("  ");
            StringBuilder sbAppend = sb.append("bluetooth ");
            if (!userRestrictions.getBoolean("no_bluetooth", false)) {
                str = "allowed";
            }
            sbAppend.append(str).append("  ");
            sb.append("wifi ").append(userRestrictions.getBoolean("no_change_wifi_state", false) ? "kept on" : "free");
        } catch (Throwable th3) {
            sb.append("restrictions ?");
        }
        return sb.toString();
    }
}
