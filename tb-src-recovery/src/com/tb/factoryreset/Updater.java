package com.tb.factoryreset;

import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import java.io.File;
import java.nio.file.Files;
import java.util.Locale;
import org.conscrypt.BuildConfig;
import org.json.JSONObject;

/* JADX INFO: loaded from: classes.dex */
final class Updater {
    static final String MANIFEST_URL = "https://raw.githubusercontent.com/ahmadyalieltanash63-ai/g-z-arena.github.io/main/tab-unlocker-mdm/update.json";
    static final long MIN_GAP_MS = 21600000;
    static volatile boolean BUSY = false;
    static volatile String lastLine = BuildConfig.FLAVOR;

    private Updater() {
    }

    static SharedPreferences p(Context context) {
        return context.getSharedPreferences("updater", 0);
    }

    static long installedCode(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).getLongVersionCode();
        } catch (Throwable th) {
            return -1L;
        }
    }

    static String installedName(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (Throwable th) {
            return "?";
        }
    }

    static void afterLaunch(Context context, SetupFlow.Sink sink) {
        try {
            SharedPreferences sharedPreferencesP = p(context);
            long j = sharedPreferencesP.getLong("expect_code", -1L);
            if (j < 0) {
                return;
            }
            long jInstalledCode = installedCode(context);
            sharedPreferencesP.edit().remove("expect_code").commit();
            if (jInstalledCode == j) {
                lastLine = "Updated to " + installedName(context) + ".";
                sink.say("Update read back: installed " + installedName(context) + " (versionCode " + jInstalledCode + ") is the version that was downloaded. The update TOOK.");
            } else {
                sink.say("Update read back: the installer was asked for versionCode " + j + " but the installed one is " + jInstalledCode + ". The update did NOT take.");
            }
        } catch (Throwable th) {
            sink.say("Update read-back failed: " + th.getClass().getName() + " - " + th.getMessage());
        }
    }

    static void auto(Context context, boolean z) {
        try {
            Context applicationContext = context.getApplicationContext();
            long jCurrentTimeMillis = System.currentTimeMillis();
            if ((z || jCurrentTimeMillis - p(applicationContext).getLong("last_check", 0L) >= MIN_GAP_MS) && !BUSY) {
                run(applicationContext);
            }
        } catch (Throwable th) {
            Trace.swallow("Updater.auto", th);
        }
    }

    private static void say(String str) {
        lastLine = str;
        try {
            Activator.log("Update: " + str);
        } catch (Throwable th) {
            Trace.swallow("Updater.log", th);
        }
    }

    private static void run(final Context context) {
        BUSY = true;
        new Thread(new Runnable() { // from class: com.tb.factoryreset.Updater$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                Updater.lambda$run$3(context);
            }
        }, "updater").start();
    }

    /* JADX WARN: Code duplicated, block: B:217:0x04d0 A[Catch: all -> 0x04d4, TRY_LEAVE, TryCatch #18 {all -> 0x04d4, blocks: (B:154:0x03d9, B:156:0x03e1, B:215:0x04c8, B:217:0x04d0), top: B:267:0x0019 }] */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r2v0, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r2v1 */
    /* JADX WARN: Type inference failed for: r2v5, types: [long] */
    /* JADX WARN: Type inference failed for: r2v6 */
    static /* synthetic */ void lambda$run$3(Context context) {
        Throwable th = null;
        File file = null;
        boolean z = false;
        boolean zIsDeviceOwnerApp;
        String strOptLong = "Update failed: ";
        long jSize = -1L;
        String lowerCase = BuildConfig.FLAVOR;
        File file2 = new File(context.getCacheDir(), "update");
        try {
            try {
                try {
                    long jInstalledCode = installedCode(context);
                    deleteTree(file2);
                    file2.mkdirs();
                    try {
                        File file3 = new File(file2, "version.json");
                        SetupFlow.download(MANIFEST_URL, file3, null, null, new SetupFlow.Sink() { // from class: com.tb.factoryreset.Updater$$ExternalSyntheticLambda0
                            @Override // com.tb.factoryreset.SetupFlow.Sink
                            public final void say(String str) {
                                Updater.lambda$run$0(str);
                            }
                        });
                        JSONObject jSONObject = new JSONObject(new String(Files.readAllBytes(file3.toPath()), "UTF-8").trim());
                        long j = jSONObject.getLong("versionCode");
                        String strOptString = jSONObject.optString("versionName", "?");
                        z = false;
                        try {
                            String lowerCase2 = jSONObject.optString("sha256", BuildConfig.FLAVOR).trim().toLowerCase(Locale.US);
                            try {
                                jSize = jSONObject.optLong("size", -1L);
                                String strTrim = jSONObject.optString("apkUrl", BuildConfig.FLAVOR).trim();
                                try {
                                    p(context).edit().putLong("last_check", System.currentTimeMillis()).commit();
                                    if (j <= jInstalledCode) {
                                        say("Checked: up to date (" + installedName(context) + ").");
                                        BUSY = false;
                                        try {
                                            if (lastLine.contains("waiting for your")) {
                                                return;
                                            }
                                            deleteTree(file2);
                                            return;
                                        } catch (Throwable thc) {
                                            Trace.swallow("Updater.clean", thc);
                                            return;
                                        }
                                    }
                                    if (lowerCase2.length() != 64 || jSize <= 0 || !strTrim.toLowerCase(Locale.US).startsWith("https://")) {
                                        say("Update refused: the manifest is incomplete (it needs sha256, size and an https apkUrl).");
                                        BUSY = false;
                                        try {
                                            if (lastLine.contains("waiting for your")) {
                                                return;
                                            }
                                            deleteTree(file2);
                                            return;
                                        } catch (Throwable th2) {
                                            Trace.swallow("Updater.clean", th2);
                                            return;
                                        }
                                    }
                                    if (j == p(context).getLong("failed_code", -1L)) {
                                        say("Update " + strOptString + " failed before; not retrying until a newer one is published.");
                                        BUSY = false;
                                        try {
                                            if (lastLine.contains("waiting for your")) {
                                                return;
                                            }
                                            deleteTree(file2);
                                            return;
                                        } catch (Throwable th3) {
                                            Trace.swallow("Updater.clean", th3);
                                            return;
                                        }
                                    }
                                    say("Update available: " + strOptString + ". Downloading.");
                                    File file4 = new File(file2, "update.apk");
                                    try {
                                        long jDownloadFrom = SetupFlow.downloadFrom(context, strTrim, file4, new SetupFlow.Sink() { // from class: com.tb.factoryreset.Updater$$ExternalSyntheticLambda1
                                            @Override // com.tb.factoryreset.SetupFlow.Sink
                                            public final void say(String str) {
                                                Updater.lambda$run$1(str);
                                            }
                                        });
                                        file = file2;
                                        try {
                                            if (jDownloadFrom != jSize) {
                                                say("Update refused: size " + jDownloadFrom + " is not the manifest's " + jSize + ".");
                                                BUSY = false;
                                                try {
                                                    if (lastLine.contains("waiting for your")) {
                                                        return;
                                                    }
                                                    deleteTree(file);
                                                    return;
                                                } catch (Throwable th4) {
                                                    Trace.swallow("Updater.clean", th4);
                                                    return;
                                                }
                                            }
                                            String strSha256 = SetupFlow.sha256(file4);
                                            if (strSha256 != null) {
                                                lowerCase = strSha256.toLowerCase(Locale.US);
                                            }
                                            if (!lowerCase2.equals(lowerCase)) {
                                                say("Update refused: sha256 does not match the manifest.");
                                                BUSY = false;
                                                try {
                                                    if (lastLine.contains("waiting for your")) {
                                                        return;
                                                    }
                                                    deleteTree(file);
                                                    return;
                                                } catch (Throwable th5) {
                                                    Trace.swallow("Updater.clean", th5);
                                                    return;
                                                }
                                            }
                                            if (!SetupFlow.isApkItself(file4)) {
                                                say("Update refused: the file is not an APK.");
                                                BUSY = false;
                                                try {
                                                    if (lastLine.contains("waiting for your")) {
                                                        return;
                                                    }
                                                    deleteTree(file);
                                                    return;
                                                } catch (Throwable th6) {
                                                    Trace.swallow("Updater.clean", th6);
                                                    return;
                                                }
                                            }
                                            PackageManager packageManager = context.getPackageManager();
                                            PackageInfo packageArchiveInfo = packageManager.getPackageArchiveInfo(file4.getAbsolutePath(), 134217728);
                                            if (packageArchiveInfo == null) {
                                                say("Update refused: Android could not read the file as an app.");
                                                BUSY = false;
                                                try {
                                                    if (lastLine.contains("waiting for your")) {
                                                        return;
                                                    }
                                                    deleteTree(file);
                                                    return;
                                                } catch (Throwable th7) {
                                                    Trace.swallow("Updater.clean", th7);
                                                    return;
                                                }
                                            }
                                            if (!context.getPackageName().equals(packageArchiveInfo.packageName)) {
                                                say("Update refused: the file is another app (" + packageArchiveInfo.packageName + ").");
                                                BUSY = false;
                                                try {
                                                    if (lastLine.contains("waiting for your")) {
                                                        return;
                                                    }
                                                    deleteTree(file);
                                                    return;
                                                } catch (Throwable th8) {
                                                    Trace.swallow("Updater.clean", th8);
                                                    return;
                                                }
                                            }
                                            long longVersionCode = packageArchiveInfo.getLongVersionCode();
                                            if (longVersionCode != j) {
                                                say("Update refused: the file's versionCode " + longVersionCode + " differs from the manifest's " + j + ".");
                                                BUSY = false;
                                                try {
                                                    if (lastLine.contains("waiting for your")) {
                                                        return;
                                                    }
                                                    deleteTree(file);
                                                    return;
                                                } catch (Throwable th9) {
                                                    Trace.swallow("Updater.clean", th9);
                                                    return;
                                                }
                                            }
                                            if (longVersionCode <= jInstalledCode) {
                                                say("Checked: up to date (" + installedName(context) + ").");
                                                BUSY = false;
                                                try {
                                                    if (lastLine.contains("waiting for your")) {
                                                        return;
                                                    }
                                                    deleteTree(file);
                                                    return;
                                                } catch (Throwable th10) {
                                                    Trace.swallow("Updater.clean", th10);
                                                    return;
                                                }
                                            }
                                            String strSig = SetupFlow.sig(packageArchiveInfo);
                                            String strSig2 = SetupFlow.sig(packageManager.getPackageInfo(context.getPackageName(), 134217728));
                                            if (strSig.startsWith("unreadable") || !strSig.equals(strSig2)) {
                                                say("Update refused: the signing certificate is not this app's.");
                                                BUSY = false;
                                                try {
                                                    if (lastLine.contains("waiting for your")) {
                                                        return;
                                                    }
                                                    deleteTree(file);
                                                    return;
                                                } catch (Throwable th11) {
                                                    Trace.swallow("Updater.clean", th11);
                                                    return;
                                                }
                                            }
                                            try {
                                                zIsDeviceOwnerApp = ((DevicePolicyManager) context.getSystemService("device_policy")).isDeviceOwnerApp(context.getPackageName());
                                            } catch (Throwable th12) {
                                                Trace.swallow("Updater.owner", th12);
                                                zIsDeviceOwnerApp = false;
                                            }
                                            say("Installing " + strOptString + (zIsDeviceOwnerApp ? " silently." : " (Android will ask you to confirm)."));
                                            p(context).edit().putLong("expect_code", longVersionCode).commit();
                                            String strSessionInstall = SetupFlow.sessionInstall(context, file4, context.getPackageName(), new SetupFlow.Sink() { // from class: com.tb.factoryreset.Updater$$ExternalSyntheticLambda2
                                                @Override // com.tb.factoryreset.SetupFlow.Sink
                                                public final void say(String str) {
                                                    Updater.lambda$run$2(str);
                                                }
                                            }, !zIsDeviceOwnerApp);
                                            long jInstalledCode2 = installedCode(context);
                                            if (strSessionInstall.startsWith("Success") || jInstalledCode2 == longVersionCode) {
                                                p(context).edit().remove("expect_code").remove("failed_code").commit();
                                                say("Updated to " + installedName(context) + ".");
                                            } else if (strSessionInstall.startsWith("Prompt shown")) {
                                                say("Update " + strOptString + " is waiting for your confirmation.");
                                            } else {
                                                p(context).edit().remove("expect_code").putLong("failed_code", longVersionCode).commit();
                                                say("Update failed: " + strSessionInstall);
                                            }
                                            BUSY = false;
                                            if (!lastLine.contains("waiting for your")) {
                                                deleteTree(file);
                                            }
                                        } catch (Throwable th13) {
                                            th = th13;
                                            strOptLong = "Update failed: ";
                                            try {
                                                say(strOptLong + th.getClass().getSimpleName());
                                                Trace.swallow("Updater.run", th);
                                                BUSY = z;
                                                if (!lastLine.contains("waiting for your")) {
                                                    deleteTree(file);
                                                }
                                            } catch (Throwable th14) {
                                                BUSY = z;
                                                try {
                                                    if (lastLine.contains("waiting for your")) {
                                                        throw th14;
                                                    }
                                                    deleteTree(file);
                                                    throw th14;
                                                } catch (Throwable th15) {
                                                    Trace.swallow("Updater.clean", th15);
                                                    throw th14;
                                                }
                                            }
                                        }
                                    } catch (Throwable th16) {
                                        say("Update failed: download error (" + th16.getClass().getSimpleName() + ").");
                                        BUSY = false;
                                        try {
                                            if (lastLine.contains("waiting for your")) {
                                                return;
                                            }
                                            deleteTree(file2);
                                        } catch (Throwable th17) {
                                            Trace.swallow("Updater.clean", th17);
                                        }
                                    }
                                } catch (Throwable th18) {
                                    th = th18;
                                    file = file2;
                                }
                            } catch (Throwable th19) {
                                th = th19;
                                say("No update source: " + th.getClass().getSimpleName());
                                BUSY = z;
                                try {
                                    if (lastLine.contains("waiting for your")) {
                                        return;
                                    }
                                    deleteTree(file2);
                                } catch (Throwable th20) {
                                    Trace.swallow("Updater.clean", th20);
                                }
                            }
                        } catch (Throwable th21) {
                            th = th21;
                        }
                    } catch (Throwable th22) {
                        th = th22;
                        z = false;
                    }
                } catch (Throwable th23) {
                    th = th23;
                    file = file2;
                    z = false;
                }
            } catch (Throwable th24) {
                th = th24;
                say(strOptLong + th.getClass().getSimpleName());
                Trace.swallow("Updater.run", th);
                BUSY = z;
                if (!lastLine.contains("waiting for your")) {
                    deleteTree(file);
                }
            }
        } catch (Throwable th25) {
            Trace.swallow("Updater.clean", th25);
        }
    }

    static /* synthetic */ void lambda$run$0(String str) {
    }

    static /* synthetic */ void lambda$run$1(String str) {
    }

    static /* synthetic */ void lambda$run$2(String str) {
    }

    private static void deleteTree(File file) {
        File[] fileArrListFiles = file.listFiles();
        if (fileArrListFiles != null) {
            for (File file2 : fileArrListFiles) {
                deleteTree(file2);
            }
        }
        file.delete();
    }
}
