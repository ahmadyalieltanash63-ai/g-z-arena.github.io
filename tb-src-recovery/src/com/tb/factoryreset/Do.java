package com.tb.factoryreset;

import android.app.PendingIntent;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Build;
import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Do {
    private Do() {
    }

    static DevicePolicyManager dpm(Context context) {
        return (DevicePolicyManager) context.getSystemService("device_policy");
    }

    static ComponentName admin(Context context) {
        return new ComponentName(context, (Class<?>) AdminReceiver.class);
    }

    static boolean owner(Context context) {
        try {
            return dpm(context).isDeviceOwnerApp(context.getPackageName());
        } catch (Throwable th) {
            return false;
        }
    }

    static boolean canSuspend(Context context, String str) {
        return owner(context);
    }

    static boolean suspended(Context context, String str) {
        try {
            return dpm(context).isPackageSuspended(admin(context), str);
        } catch (Throwable th) {
            return false;
        }
    }

    static String freeze(Context context, String str) {
        boolean zSuspended;
        if (!owner(context)) {
            return BuildConfig.FLAVOR;
        }
        StringBuilder sb = new StringBuilder();
        boolean applicationHidden = false;
        try {
            if (canSuspend(context, str)) {
                dpm(context).setPackagesSuspended(admin(context), new String[]{str}, true);
                zSuspended = suspended(context, str);
            } else {
                zSuspended = false;
            }
        } catch (Throwable th) {
            sb.append("suspend refused (").append(th.getClass().getSimpleName()).append(") ");
            zSuspended = false;
        }
        try {
            applicationHidden = dpm(context).setApplicationHidden(admin(context), str, true);
        } catch (Throwable th2) {
            sb.append("hide refused (").append(th2.getClass().getSimpleName()).append(") ");
        }
        if (zSuspended && applicationHidden) {
            return "Frozen as device owner (suspended and hidden)";
        }
        if (zSuspended) {
            return "Frozen as device owner (suspended) " + sb.toString().trim();
        }
        if (!applicationHidden) {
            return BuildConfig.FLAVOR;
        }
        return "Frozen as device owner (hidden) " + sb.toString().trim();
    }

    static String unfreeze(Context context, String str) {
        boolean z;
        if (!owner(context)) {
            return BuildConfig.FLAVOR;
        }
        StringBuilder sb = new StringBuilder();
        boolean zIsApplicationHidden = true;
        try {
            if (suspended(context, str)) {
                dpm(context).setPackagesSuspended(admin(context), new String[]{str}, false);
            }
            z = !suspended(context, str);
        } catch (Throwable th) {
            sb.append("unsuspend refused (").append(th.getClass().getSimpleName()).append(") ");
            z = true;
        }
        try {
            dpm(context).setApplicationHidden(admin(context), str, false);
            zIsApplicationHidden = true ^ dpm(context).isApplicationHidden(admin(context), str);
        } catch (Throwable th2) {
            sb.append("unhide refused (").append(th2.getClass().getSimpleName()).append(") ");
        }
        if (z && zIsApplicationHidden) {
            return "Unfrozen as device owner";
        }
        return "Unfreeze did not fully apply as device owner " + sb.toString().trim();
    }

    static boolean frozen(Context context, String str) {
        try {
            if (suspended(context, str)) {
                return true;
            }
        } catch (Throwable th) {
        }
        try {
            if (owner(context) && dpm(context).isApplicationHidden(admin(context), str)) {
                return true;
            }
            return false;
        } catch (Throwable th2) {
            return false;
        }
    }

    static String uninstall(Context context, String str) {
        if (!owner(context)) {
            return BuildConfig.FLAVOR;
        }
        try {
            context.getPackageManager().getPackageInstaller().uninstall(str, PendingIntent.getBroadcast(context, str.hashCode(), new Intent(context, (Class<?>) InstallReceiver.class).putExtra("pkg", str).putExtra("what", "uninstall"), Build.VERSION.SDK_INT >= 31 ? 167772160 : 134217728).getIntentSender());
            return "Removal of " + str + " was given to Android as device owner; its answer follows in LOG.";
        } catch (Throwable th) {
            return BuildConfig.FLAVOR;
        }
    }

    /* JADX WARN: Code duplicated, block: B:59:0x00ae A[EXC_TOP_SPLITTER, SYNTHETIC] */
    static String install(Context context, File file) {
        Throwable th = null;
        if (!owner(context) || file == null || !file.isFile()) {
            return BuildConfig.FLAVOR;
        }
        PackageInstaller.Session session = null;
        try {
            PackageInstaller packageInstaller = context.getPackageManager().getPackageInstaller();
            PackageInstaller.Session sessionOpenSession = packageInstaller.openSession(packageInstaller.createSession(new PackageInstaller.SessionParams(1)));
            try {
                FileInputStream fileInputStream = new FileInputStream(file);
                try {
                    OutputStream outputStreamOpenWrite = sessionOpenSession.openWrite("base.apk", 0L, file.length());
                    try {
                        byte[] bArr = new byte[65536];
                        while (true) {
                            int i = fileInputStream.read(bArr);
                            if (i <= 0) {
                                break;
                            }
                            outputStreamOpenWrite.write(bArr, 0, i);
                            try {
                                fileInputStream.close();
                                throw th;
                            } catch (Throwable thc) {
                                thc.addSuppressed(thc);
                                throw th;
                            }
                        }
                        sessionOpenSession.fsync(outputStreamOpenWrite);
                        if (outputStreamOpenWrite != null) {
                            outputStreamOpenWrite.close();
                        }
                        fileInputStream.close();
                        sessionOpenSession.commit(PendingIntent.getBroadcast(context, file.getName().hashCode(), new Intent(context, (Class<?>) InstallReceiver.class).putExtra("what", "install"), Build.VERSION.SDK_INT >= 31 ? 167772160 : 134217728).getIntentSender());
                        if (sessionOpenSession != null) {
                            try {
                                sessionOpenSession.close();
                            } catch (Throwable th2) {
                            }
                        }
                        return "The APK was handed to Android as device owner; its answer follows in LOG.";
                    } catch (Throwable th3) {
                        if (outputStreamOpenWrite == null) {
                            throw th3;
                        }
                        try {
                            outputStreamOpenWrite.close();
                            throw th3;
                        } catch (Throwable th4) {
                            th3.addSuppressed(th4);
                            throw th3;
                        }
                        session = sessionOpenSession;
                        if (session != null) {
                            try {
                                session.close();
                            } catch (Throwable th5) {
                            }
                        }
                        return BuildConfig.FLAVOR;
                    }
                } catch (Throwable th6) {
                    fileInputStream.close();
                    throw th6;
                }
            } catch (Throwable th7) {
                session = sessionOpenSession;
                if (session != null) {
                    session.close();
                }
                return BuildConfig.FLAVOR;
            }
        } catch (Throwable th8) {
        }
        return BuildConfig.FLAVOR;
    }

    static String grant(Context context, String str, String str2, boolean z) {
        if (!owner(context)) {
            return BuildConfig.FLAVOR;
        }
        try {
            if (dpm(context).setPermissionGrantState(admin(context), str, str2, z ? 1 : 2)) {
                return z ? "granted as device owner" : "revoked as device owner";
            }
            return BuildConfig.FLAVOR;
        } catch (Throwable th) {
            return BuildConfig.FLAVOR;
        }
    }

    static boolean setGlobal(Context context, String str, String str2) {
        if (!owner(context)) {
            return false;
        }
        try {
            dpm(context).setGlobalSetting(admin(context), str, str2);
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    static boolean setSecure(Context context, String str, String str2) {
        if (!owner(context)) {
            return false;
        }
        try {
            dpm(context).setSecureSetting(admin(context), str, str2);
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    static String reboot(Context context) {
        if (!owner(context)) {
            return BuildConfig.FLAVOR;
        }
        try {
            dpm(context).reboot(admin(context));
            return "Reboot asked of Android as device owner.";
        } catch (Throwable th) {
            return BuildConfig.FLAVOR;
        }
    }

    static String lock(Context context) {
        if (!owner(context)) {
            return BuildConfig.FLAVOR;
        }
        try {
            dpm(context).lockNow();
            return "Screen locked as device owner.";
        } catch (Throwable th) {
            return BuildConfig.FLAVOR;
        }
    }

    static String line(Context context) {
        return !owner(context) ? "Device owner: no. Everything below goes over adb or Shizuku." : "Device owner: yes. Freeze, hide, uninstall, install and permission changes go through it with no adb. Touches, resolution, density and raw settings have no device-owner call, so those still need adb or Shizuku.";
    }
}
