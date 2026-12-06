package com.tb.factoryreset;

import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.os.Build;
import android.os.Looper;
import io.github.muntashirakon.adb.PairingConnectionCtx;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class CrashLog {
    private static final String FILE = "last_crash.txt";
    private static volatile boolean installed = false;

    CrashLog() {
    }

    static File file(Context context) {
        return new File(context.getFilesDir(), FILE);
    }

    static void install(final Context context) {
        if (installed) {
            return;
        }
        installed = true;
        if (context.getApplicationContext() != null) {
            context = context.getApplicationContext();
        }
        final Thread.UncaughtExceptionHandler defaultUncaughtExceptionHandler = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() { // from class: com.tb.factoryreset.CrashLog$$ExternalSyntheticLambda0
            @Override // java.lang.Thread.UncaughtExceptionHandler
            public final void uncaughtException(Thread thread, Throwable th) {
                CrashLog.lambda$install$0(context, defaultUncaughtExceptionHandler, thread, th);
            }
        });
    }

    static /* synthetic */ void lambda$install$0(Context context, Thread.UncaughtExceptionHandler uncaughtExceptionHandler, Thread thread, Throwable th) {
        String name;
        String str;
        String name2 = "?";
        if (thread == null) {
            name = "?";
        } else {
            try {
                name = thread.getName();
            } catch (Throwable th2) {
            }
        }
        Trace.step("UNCAUGHT on " + name + ": " + String.valueOf(th));
        try {
            saveForNextStart(context, write(context, thread, th));
        } catch (Throwable th3) {
        }
        try {
            String name3 = th.getClass().getName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = " - " + th.getMessage();
            }
            if (thread != null) {
                name2 = thread.getName();
            }
            Activator.log("[CRASH] " + name3 + str + " on " + name2 + ". Details are in the line above.");
        } catch (Throwable th4) {
        }
        if ((thread != null && thread == Looper.getMainLooper().getThread()) || thread == null || !ours(thread)) {
            try {
                Background.scheduleRevival(context, 3000L, "after a crash");
            } catch (Throwable th5) {
            }
            if (uncaughtExceptionHandler != null) {
                uncaughtExceptionHandler.uncaughtException(thread, th);
            }
        }
    }

    private static boolean ours(Thread thread) {
        String name = thread.getName() == null ? BuildConfig.FLAVOR : thread.getName();
        return name.startsWith("keep-") || name.startsWith("fps-") || name.startsWith("bridge") || name.startsWith("bg-") || name.startsWith("drawer-") || name.startsWith("setup") || name.startsWith("mouse-") || name.startsWith("tap") || name.startsWith("swipe") || name.startsWith("drag") || name.startsWith("ev-") || name.startsWith("hz-") || name.startsWith("shizuku") || name.startsWith("Thread-") || name.startsWith("pool-") || name.startsWith("rec-");
    }

    static String write(Context context, Thread thread, Throwable th) {
        StringBuilder sb = new StringBuilder();
        sb.append("When: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date())).append('\n');
        sb.append("Version: ").append(version(context)).append('\n');
        sb.append("Android: ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("Device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n');
        sb.append("Thread: ").append(thread == null ? "?" : thread.getName()).append('\n');
        sb.append("Section: ").append(MainActivity.LAST_SECTION).append('\n');
        sb.append("Device owner: ").append(ownerFlag(context)).append('\n');
        sb.append("Last steps:\n").append(Trace.dump()).append('\n');
        sb.append('\n');
        StringWriter stringWriter = new StringWriter();
        th.printStackTrace(new PrintWriter(stringWriter));
        sb.append(stringWriter.toString());
        Log.add("crash", 'E', sb.toString());
        return sb.toString();
    }

    private static void saveForNextStart(Context context, String str) {
        FileOutputStream fileOutputStream = null;
        try {
            try {
                FileOutputStream fileOutputStream2 = new FileOutputStream(file(context));
                try {
                    fileOutputStream2.write(str.getBytes("UTF-8"));
                    fileOutputStream2.close();
                } catch (Throwable th) {
                    fileOutputStream = fileOutputStream2;
                    if (fileOutputStream == null) {
                    } else {
                        fileOutputStream.close();
                    }
                }
            } catch (Throwable th2) {
            }
        } catch (Throwable th3) {
        }
    }

    static void adopt(Context context) {
        try {
            String str = read(context);
            if (str != null) {
                Log.add("crash", 'E', "The app crashed last time. " + str);
                clear(context);
            }
        } catch (Throwable th) {
        }
    }

    static String read(Context context) {
        try {
            File file = file(context);
            if (!file.exists()) {
                return null;
            }
            FileInputStream fileInputStream = new FileInputStream(file);
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[PairingConnectionCtx.PeerInfo.MAX_PEER_INFO_SIZE];
            while (true) {
                int i = fileInputStream.read(bArr);
                if (i <= 0) {
                    break;
                }
                byteArrayOutputStream.write(bArr, 0, i);
            }
            fileInputStream.close();
            String strTrim = new String(byteArrayOutputStream.toByteArray(), "UTF-8").trim();
            if (strTrim.isEmpty()) {
                return null;
            }
            return strTrim;
        } catch (Throwable th) {
            return null;
        }
    }

    static void clear(Context context) {
        try {
            file(context).delete();
        } catch (Throwable th) {
            Trace.swallow("CrashLog:65", th);
        }
    }

    private static String version(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (Throwable th) {
            return "?";
        }
    }

    private static String ownerFlag(Context context) {
        try {
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService("device_policy");
            return String.valueOf(devicePolicyManager != null && devicePolicyManager.isDeviceOwnerApp(context.getPackageName()));
        } catch (Throwable th) {
            return "?";
        }
    }
}
