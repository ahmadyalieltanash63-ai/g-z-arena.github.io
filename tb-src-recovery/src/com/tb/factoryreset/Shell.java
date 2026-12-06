package com.tb.factoryreset;

import android.content.Context;
import android.content.Intent;
import android.os.Looper;
import io.github.muntashirakon.adb.PairingConnectionCtx;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import org.conscrypt.BuildConfig;
import rikka.shizuku.Shizuku;
import rikka.shizuku.ShizukuRemoteProcess;

/* JADX INFO: loaded from: classes.dex */
final class Shell {
    private static Context APP = null;
    static final String SHIZUKU_PKG = "moe.shizuku.manager";
    private static boolean listening;
    private static volatile boolean warnedMain = false;
    private static volatile String shizukuNote = BuildConfig.FLAVOR;

    private Shell() {
    }

    static void init(Context context) {
        if (context != null) {
            try {
                if (APP == null) {
                    APP = context.getApplicationContext();
                }
            } catch (Throwable th) {
                Trace.swallow("Shell:30", th);
            }
        }
    }

    static Context app() {
        return APP;
    }

    static boolean ready(AdbManager adbManager) {
        return adbManager != null || shizukuReady();
    }

    static String run(AdbManager adbManager, String str) {
        return run(adbManager, str, 20000L);
    }

    static String run(AdbManager adbManager, String str, long j) {
        try {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                if (j > 2500) {
                    j = 2500;
                }
                if (!warnedMain) {
                    warnedMain = true;
                    Activator.log("A shell command ran on the main thread and was cut to 2.5 s: " + (str.length() > 60 ? str.substring(0, 60) : str));
                }
            }
        } catch (Throwable th) {
            Trace.swallow("shell.main", th);
        }
        if (shizukuReady()) {
            String strShizuku = shizuku(str, j);
            if (!strShizuku.isEmpty() || adbManager == null) {
                return strShizuku;
            }
        }
        return adbManager != null ? Activator.sh(adbManager, str, j) : BuildConfig.FLAVOR;
    }

    static String route() {
        if (shizukuReady()) {
            return "Shizuku";
        }
        return Adb.connected() ? "wireless adb" : "none";
    }

    static synchronized void listen(Context context) {
        if (listening) {
            return;
        }
        try {
            Shizuku.addBinderReceivedListenerSticky(new Shizuku.OnBinderReceivedListener() { // from class: com.tb.factoryreset.Shell$$ExternalSyntheticLambda2
                @Override // rikka.shizuku.Shizuku.OnBinderReceivedListener
                public final void onBinderReceived() {
                    Shell.lambda$listen$0();
                }
            });
            Shizuku.addBinderDeadListener(new Shizuku.OnBinderDeadListener() { // from class: com.tb.factoryreset.Shell$$ExternalSyntheticLambda3
                @Override // rikka.shizuku.Shizuku.OnBinderDeadListener
                public final void onBinderDead() {
                    Shell.lambda$listen$1();
                }
            });
            Shizuku.addRequestPermissionResultListener(new Shizuku.OnRequestPermissionResultListener() { // from class: com.tb.factoryreset.Shell$$ExternalSyntheticLambda4
                @Override // rikka.shizuku.Shizuku.OnRequestPermissionResultListener
                public final void onRequestPermissionResult(int i, int i2) {
                    Shell.lambda$listen$2(i, i2);
                }
            });
            listening = true;
        } catch (Throwable th) {
            Trace.swallow("Shell.listen", th);
        }
    }

    static /* synthetic */ void lambda$listen$0() {
        shizukuNote = "Shizuku started.";
        Trace.step("Shizuku binder received");
    }

    static /* synthetic */ void lambda$listen$1() {
        shizukuNote = "Shizuku stopped; commands use wireless adb.";
        Trace.step("Shizuku binder died; falling back to adb");
    }

    static /* synthetic */ void lambda$listen$2(int i, int i2) {
        shizukuNote = i2 == 0 ? "Shizuku allowed this app." : "Shizuku permission was denied; commands use wireless adb.";
        Trace.step(shizukuNote);
    }

    static String note() {
        return shizukuNote;
    }

    static boolean shizukuInstalled() {
        Context context = APP;
        if (context == null) {
            return false;
        }
        try {
            context.getPackageManager().getPackageInfo(SHIZUKU_PKG, 0);
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    static boolean shizukuRunning() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable th) {
            return false;
        }
    }

    static boolean shizukuAllowed() {
        try {
            return Shizuku.checkSelfPermission() == 0;
        } catch (Throwable th) {
            return false;
        }
    }

    static boolean shizukuReady() {
        return shizukuRunning() && shizukuAllowed();
    }

    static int shizukuUid() {
        try {
            return Shizuku.getUid();
        } catch (Throwable th) {
            return -1;
        }
    }

    static int shizukuVersion() {
        try {
            return Shizuku.getVersion();
        } catch (Throwable th) {
            return -1;
        }
    }

    static String shizuku(String str, long j) {
        if (!shizukuReady()) {
            return BuildConfig.FLAVOR;
        }
        ShizukuRemoteProcess shizukuRemoteProcessNewProcess = null;
        try {
            shizukuRemoteProcessNewProcess = Shizuku.newProcess(new String[]{"sh", "-c", str}, null, null);
            final ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            final ShizukuRemoteProcess shizukuRemoteProcessNewProcessFF = shizukuRemoteProcessNewProcess;
            Thread thread = new Thread(new Runnable() { // from class: com.tb.factoryreset.Shell$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    Shell.lambda$shizuku$3(shizukuRemoteProcessNewProcessFF, byteArrayOutputStream);
                }
            }, "shizuku-err");
            thread.setDaemon(true);
            thread.start();
            final ByteArrayOutputStream byteArrayOutputStream2 = new ByteArrayOutputStream();
            final ShizukuRemoteProcess shizukuRemoteProcessNewProcessF = shizukuRemoteProcessNewProcess;
            Thread thread2 = new Thread(new Runnable() { // from class: com.tb.factoryreset.Shell$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    Shell.lambda$shizuku$4(shizukuRemoteProcessNewProcessF, byteArrayOutputStream2);
                }
            }, "shizuku-out");
            thread2.setDaemon(true);
            thread2.start();
            thread2.join(j);
            if (thread2.isAlive()) {
                Activator.log("Shizuku command timed out after " + j + " ms and was stopped: " + str);
                try {
                    shizukuRemoteProcessNewProcess.destroy();
                } catch (Throwable th) {
                    Trace.swallow("Shell:90", th);
                }
            }
            thread.join(500L);
            String string = byteArrayOutputStream2.toString("UTF-8");
            String string2 = byteArrayOutputStream.toString("UTF-8");
            if (string.isEmpty()) {
                string = string2;
            } else if (!string2.isEmpty()) {
                string = string + "\n" + string2;
            }
            if (shizukuRemoteProcessNewProcess != null) {
                try {
                    shizukuRemoteProcessNewProcess.destroy();
                } catch (Throwable th2) {
                    Trace.swallow("Shell:101", th2);
                }
            }
            return string;
        } catch (Throwable th3) {
            try {
                Activator.log("Shizuku command gave nothing: " + str + " (" + th3.getClass().getSimpleName() + ")");
                return BuildConfig.FLAVOR;
            } finally {
                if (shizukuRemoteProcessNewProcess != null) {
                    try {
                        shizukuRemoteProcessNewProcess.destroy();
                    } catch (Throwable th4) {
                        Trace.swallow("Shell:101", th4);
                    }
                }
            }
        }
    }

    static /* synthetic */ void lambda$shizuku$3(Process process, ByteArrayOutputStream byteArrayOutputStream) {
        try {
            InputStream errorStream = process.getErrorStream();
            try {
                copy(errorStream, byteArrayOutputStream);
                if (errorStream != null) {
                    errorStream.close();
                }
            } catch (Throwable th) {
                if (errorStream != null) {
                    try {
                        errorStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                }
                throw th;
            }
        } catch (Throwable th3) {
            Trace.swallow("Shell:83", th3);
        }
    }

    static /* synthetic */ void lambda$shizuku$4(Process process, ByteArrayOutputStream byteArrayOutputStream) {
        try {
            InputStream inputStream = process.getInputStream();
            try {
                copy(inputStream, byteArrayOutputStream);
                if (inputStream != null) {
                    inputStream.close();
                }
            } catch (Throwable th) {
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                }
                throw th;
            }
        } catch (Throwable th3) {
            Trace.swallow("shizuku.out", th3);
        }
    }

    private static void copy(InputStream inputStream, OutputStream outputStream) throws Exception {
        byte[] bArr = new byte[16384];
        while (true) {
            int i = inputStream.read(bArr);
            if (i <= 0) {
                return;
            } else {
                outputStream.write(bArr, 0, i);
            }
        }
    }

    static String askPermission() {
        String str;
        try {
            if (!shizukuRunning()) {
                return "Shizuku is not running, so there is nothing to ask yet.";
            }
            if (Shizuku.isPreV11()) {
                return "This Shizuku is too old to ask. Update it.";
            }
            if (Shizuku.shouldShowRequestPermissionRationale()) {
                return "You chose to deny this app in Shizuku. Allow it in Shizuku's app list.";
            }
            Shizuku.requestPermission(0);
            return "Asked Shizuku. Answer its prompt on the screen.";
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = " - " + th.getMessage();
            }
            return "Shizuku could not be asked: " + simpleName + str;
        }
    }

    static String openManager(Context context) {
        try {
            Intent launchIntentForPackage = context.getPackageManager().getLaunchIntentForPackage(SHIZUKU_PKG);
            if (launchIntentForPackage == null) {
                return "Shizuku is not installed on this tablet.";
            }
            launchIntentForPackage.addFlags(268435456);
            context.startActivity(launchIntentForPackage);
            return "Opened Shizuku.";
        } catch (Throwable th) {
            return "Shizuku could not be opened: " + th.getClass().getSimpleName();
        }
    }

    static String status() {
        String str;
        String str2;
        String str3;
        StringBuilder sb = new StringBuilder();
        sb.append("adb session: ").append(Adb.connected() ? "connected" : "not connected");
        if (!Adb.connected() && Adb.lastError != null && !Adb.lastError.isEmpty()) {
            sb.append(" (").append(Adb.lastError).append(')');
        }
        sb.append('\n');
        sb.append("Shizuku installed: ").append(shizukuInstalled() ? "yes" : "no");
        sb.append('\n');
        StringBuilder sbAppend = sb.append("Shizuku running: ");
        if (shizukuRunning()) {
            str = "yes (API " + shizukuVersion() + ")";
        } else {
            str = "no";
        }
        sbAppend.append(str);
        sb.append('\n');
        sb.append("Shizuku allowed for this app: ").append(shizukuAllowed() ? "yes" : "no");
        if (shizukuReady()) {
            StringBuilder sbAppend2 = sb.append("\nShizuku runs as uid: ").append(shizukuUid());
            if (shizukuUid() == 2000) {
                str3 = " (the shell user, same as adb)";
            } else {
                str3 = shizukuUid() == 0 ? " (root)" : BuildConfig.FLAVOR;
            }
            sbAppend2.append(str3);
        }
        sb.append('\n');
        StringBuilder sbAppend3 = sb.append("Commands go through: ");
        if (shizukuReady()) {
            str2 = "Shizuku";
        } else {
            str2 = Adb.connected() ? "the adb session" : "nowhere yet";
        }
        sbAppend3.append(str2);
        return sb.toString();
    }
}
