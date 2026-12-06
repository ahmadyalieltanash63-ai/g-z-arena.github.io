package com.tb.factoryreset;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Kiosk {
    static volatile boolean ENGAGED = false;

    private Kiosk() {
    }

    static SharedPreferences p(Context context) {
        return context.getSharedPreferences("kiosk", 0);
    }

    static String pin(Context context) {
        return p(context).getString("pin", BuildConfig.FLAVOR);
    }

    static boolean validPin(String str) {
        return str != null && str.matches("[0-9]{4}");
    }

    static void setPin(Context context, String str) {
        SharedPreferences.Editor editorEdit = p(context).edit();
        if (!validPin(str)) {
            str = BuildConfig.FLAVOR;
        }
        editorEdit.putString("pin", str).commit();
    }

    static boolean pinMatches(Context context, String str) {
        String strPin = pin(context);
        return !strPin.isEmpty() && strPin.equals(str);
    }

    private static DevicePolicyManager dpm(Context context) {
        return (DevicePolicyManager) context.getSystemService("device_policy");
    }

    private static ComponentName admin(Context context) {
        return new ComponentName(context, (Class<?>) AdminReceiver.class);
    }

    static String engage(Context context) {
        StringBuilder sb = new StringBuilder();
        DevicePolicyManager devicePolicyManagerDpm = dpm(context);
        if (devicePolicyManagerDpm == null || !devicePolicyManagerDpm.isDeviceOwnerApp(context.getPackageName())) {
            return "Not locked: the app is not the device owner, so Android will not enforce it.";
        }
        ComponentName componentNameAdmin = admin(context);
        try {
            devicePolicyManagerDpm.setLockTaskPackages(componentNameAdmin, new String[]{context.getPackageName()});
            sb.append("lock task packages: set to this app");
        } catch (Throwable th) {
            sb.append("lock task packages: refused (").append(th.getClass().getSimpleName()).append(")");
        }
        sb.append('\n');
        try {
            devicePolicyManagerDpm.setLockTaskFeatures(componentNameAdmin, 0);
            sb.append("home, recents, notifications, status bar: all off");
        } catch (Throwable th2) {
            sb.append("lock task features: refused (").append(th2.getClass().getSimpleName()).append(")");
        }
        sb.append('\n');
        try {
            devicePolicyManagerDpm.setStatusBarDisabled(componentNameAdmin, true);
            sb.append("status bar: disabled (the phone gives no answer back for this one)");
        } catch (Throwable th3) {
            sb.append("status bar: refused (").append(th3.getClass().getSimpleName()).append(")");
        }
        sb.append('\n');
        try {
            devicePolicyManagerDpm.setKeyguardDisabled(componentNameAdmin, true);
            sb.append("keyguard: disabled (no answer back for this one either)");
        } catch (Throwable th4) {
            sb.append("keyguard: refused (").append(th4.getClass().getSimpleName()).append(")");
        }
        sb.append('\n');
        try {
            devicePolicyManagerDpm.addUserRestriction(componentNameAdmin, "no_safe_boot");
            sb.append("safe boot blocked: ").append(devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean("no_safe_boot", false));
        } catch (Throwable th5) {
            sb.append("safe boot: refused (").append(th5.getClass().getSimpleName()).append(")");
        }
        sb.append('\n');
        try {
            if (context instanceof Activity) {
                ((Activity) context).startLockTask();
                sb.append("the app is locked on the screen");
            } else {
                sb.append("not in the app window, so it was not locked");
            }
        } catch (Throwable th6) {
            sb.append("locking the screen was refused (").append(th6.getClass().getSimpleName()).append(")");
        }
        ENGAGED = true;
        return sb.toString();
    }

    static String releasePolicies(Context context) {
        DevicePolicyManager devicePolicyManagerDpm = dpm(context);
        if (devicePolicyManagerDpm == null || !devicePolicyManagerDpm.isDeviceOwnerApp(context.getPackageName())) {
            return "not the device owner, nothing to lift";
        }
        ComponentName componentNameAdmin = admin(context);
        StringBuilder sb = new StringBuilder();
        try {
            devicePolicyManagerDpm.setStatusBarDisabled(componentNameAdmin, false);
            sb.append("status bar back");
        } catch (Throwable th) {
            sb.append("status bar: refused ").append(th.getClass().getSimpleName());
        }
        try {
            devicePolicyManagerDpm.setKeyguardDisabled(componentNameAdmin, false);
            sb.append(", keyguard back");
        } catch (Throwable th2) {
            sb.append(", keyguard: refused ").append(th2.getClass().getSimpleName());
        }
        try {
            devicePolicyManagerDpm.clearUserRestriction(componentNameAdmin, "no_safe_boot");
            sb.append(", safe boot ").append(devicePolicyManagerDpm.getUserRestrictions(componentNameAdmin).getBoolean("no_safe_boot", false) ? "STILL blocked" : "allowed");
        } catch (Throwable th3) {
            sb.append(", safe boot: refused ").append(th3.getClass().getSimpleName());
        }
        try {
            devicePolicyManagerDpm.setLockTaskPackages(componentNameAdmin, new String[0]);
            sb.append(", lock-task list cleared");
        } catch (Throwable th4) {
            sb.append(", lock-task list: refused ").append(th4.getClass().getSimpleName());
        }
        ENGAGED = false;
        return sb.toString();
    }

    static String release(Context context) {
        StringBuilder sb = new StringBuilder();
        try {
            if (context instanceof Activity) {
                ((Activity) context).stopLockTask();
            }
            sb.append("lock released");
        } catch (Throwable th) {
            sb.append("lock release refused (").append(th.getClass().getSimpleName()).append(")");
        }
        DevicePolicyManager devicePolicyManagerDpm = dpm(context);
        if (devicePolicyManagerDpm != null && devicePolicyManagerDpm.isDeviceOwnerApp(context.getPackageName())) {
            ComponentName componentNameAdmin = admin(context);
            try {
                devicePolicyManagerDpm.setStatusBarDisabled(componentNameAdmin, false);
            } catch (Throwable th2) {
                Trace.swallow("Kiosk:101", th2);
            }
            try {
                devicePolicyManagerDpm.setKeyguardDisabled(componentNameAdmin, false);
            } catch (Throwable th3) {
                Trace.swallow("Kiosk:102", th3);
            }
            try {
                devicePolicyManagerDpm.clearUserRestriction(componentNameAdmin, "no_safe_boot");
            } catch (Throwable th4) {
                Trace.swallow("Kiosk:103", th4);
            }
            try {
                devicePolicyManagerDpm.setLockTaskPackages(componentNameAdmin, new String[0]);
            } catch (Throwable th5) {
                Trace.swallow("Kiosk:104", th5);
            }
            sb.append(", status bar and keyguard back, safe boot allowed again");
        }
        ENGAGED = false;
        return sb.toString();
    }
}
