package com.tb.factoryreset;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Process;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Persistence {
    private static final String PREFS = "persistence";
    private static final String WITNESS = "launch.witness";

    Persistence() {
    }

    static SharedPreferences p(Context context) {
        return context.getSharedPreferences(PREFS, 0);
    }

    static String noteLaunch(Context context) {
        boolean zCommit;
        String str;
        int i = 0;
        int i2 = p(context).getInt("launches", 0) + 1;
        try {
            zCommit = p(context).edit().putInt("launches", i2).putLong("last_launch", System.currentTimeMillis()).commit();
        } catch (Throwable th) {
            zCommit = false;
        }
        try {
            File file = new File(context.getFilesDir(), WITNESS);
            boolean zExists = file.exists();
            str = BuildConfig.FLAVOR;
            if (zExists) {
                String strReplaceAll = read(file).replaceAll("[^0-9]", BuildConfig.FLAVOR);
                if (!strReplaceAll.isEmpty()) {
                    try {
                        i = Integer.parseInt(strReplaceAll);
                    } catch (Throwable th2) {
                        Trace.swallow("Persistence:37", th2);
                    }
                }
            }
            i++;
            FileOutputStream fileOutputStream = new FileOutputStream(file);
            try {
                fileOutputStream.write(String.valueOf(i).getBytes(StandardCharsets.UTF_8));
                fileOutputStream.close();
            } catch (Throwable th3) {
                fileOutputStream.close();
                throw th3;
            }
        } catch (Throwable th4) {
            str = "the plain file could not be written: " + th4.getClass().getSimpleName();
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Saved data at launch: the settings file says launch ").append(i2).append(", the app's own plain file says launch ").append(i).append('.');
        if (i2 == 1 && i > 1) {
            sb.append(" The settings file was empty while the plain file was not, so something cleared the saved settings.");
        } else if (i2 > 1 && i <= 1) {
            sb.append(" The plain file was missing while the settings file was not.");
        } else if (i2 == 1 && i == 1) {
            sb.append(" First launch with this data.");
        }
        if (!zCommit) {
            sb.append(" Writing the settings file FAILED.");
        }
        if (!str.isEmpty()) {
            sb.append(' ').append(str);
        }
        return sb.toString();
    }

    static String report(Context context) {
        String str;
        StringBuilder sb = new StringBuilder();
        try {
            sb.append("Data folder: ").append(context.getDataDir().getAbsolutePath()).append('\n');
        } catch (Throwable th) {
            Trace.swallow("Persistence:60", th);
        }
        try {
            sb.append("App user id: ").append(Process.myUid()).append('\n');
        } catch (Throwable th2) {
            Trace.swallow("Persistence:61", th2);
        }
        sb.append("Launches in the settings file: ").append(p(context).getInt("launches", 0)).append('\n');
        try {
            File file = new File(context.getFilesDir(), WITNESS);
            sb.append("Launches in the plain file: ").append(file.exists() ? read(file) : "file missing").append('\n');
        } catch (Throwable th3) {
            sb.append("Plain file: ").append(th3.getClass().getSimpleName()).append('\n');
        }
        try {
            str = context.getApplicationInfo().dataDir + "/shared_prefs/";
        } catch (Throwable th4) {
            str = null;
        }
        if (str != null) {
            String[] strArr = {"gameboost", "ui", "display", "activation", "catalog", PREFS};
            for (int i = 0; i < 6; i++) {
                String str2 = strArr[i];
                File file2 = new File(str + str2 + ".xml");
                sb.append(str2).append(".xml: ");
                if (file2.exists()) {
                    sb.append(file2.length()).append(" bytes, ").append(new SimpleDateFormat("d MMM HH:mm:ss", Locale.US).format(new Date(file2.lastModified())));
                } else {
                    sb.append("not created yet");
                }
                sb.append('\n');
            }
        }
        sb.append('\n');
        sb.append("Game chosen: ").append(GameBoost.game(context).isEmpty() ? "(none)" : GameBoost.game(context)).append('\n');
        sb.append("Gaming options: Wi-Fi ").append(GameBoost.opt(context, "wifi")).append(", Do Not Disturb ").append(GameBoost.opt(context, "dnd")).append(", animations ").append(GameBoost.opt(context, "anim")).append(", performance ").append(GameBoost.opt(context, "perf")).append(", lower resolution ").append(GameBoost.opt(context, "downscale")).append(", stop apps ").append(GameBoost.opt(context, "stop")).append('\n');
        sb.append("Resolution setting: ").append(GameBoost.dres(context)).append("%\n");
        sb.append("Animation speed on the phone: ").append(GameBoost.animLabel(context)).append('\n');
        sb.append("Theme: mode ").append(Theme.mode(context)).append(", accent ").append(Theme.accent(context)).append(", text size ").append(Theme.textScale(context)).append('\n');
        sb.append("Pairing saved: ").append(Activator.isPaired(context)).append('\n');
        return sb.toString();
    }

    private static String read(File file) {
        try {
            return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).trim();
        } catch (Throwable th) {
            return "?";
        }
    }

    static void markRelease(Context context, boolean z) {
        try {
            File file = new File(context.getFilesDir(), "release.flag");
            if (!z) {
                file.delete();
                return;
            }
            FileOutputStream fileOutputStream = new FileOutputStream(file);
            try {
                fileOutputStream.write("attempted".getBytes(StandardCharsets.UTF_8));
            } finally {
                fileOutputStream.close();
            }
        } catch (Throwable th) {
            Trace.swallow("Persistence:111", th);
        }
    }

    static boolean releaseAttempted(Context context) {
        try {
            return new File(context.getFilesDir(), "release.flag").exists();
        } catch (Throwable th) {
            return false;
        }
    }

    static String probe(Context context) {
        boolean zCommit;
        long jCurrentTimeMillis = System.currentTimeMillis();
        try {
            zCommit = p(context).edit().putLong("probe", jCurrentTimeMillis).commit();
        } catch (Throwable th) {
            zCommit = false;
        }
        long j = p(context).getLong("probe", -1L);
        if (!zCommit) {
            return "The phone refused the write to the settings file. Settings cannot be saved.";
        }
        if (j != jCurrentTimeMillis) {
            return "The write went through but the value did not come back. Settings cannot be saved.";
        }
        return "Saving works: wrote a value and read it back at " + new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(jCurrentTimeMillis)) + ".";
    }
}
