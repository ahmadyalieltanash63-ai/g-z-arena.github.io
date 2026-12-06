package com.tb.factoryreset;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Icon;
import android.hardware.display.DisplayManager;
import android.media.MediaMetadataRetriever;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.util.DisplayMetrics;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
public class HudService extends Service {
    static final String ACTION_START = "com.tb.factoryreset.HUD_START";
    static final String ACTION_STOP = "com.tb.factoryreset.HUD_STOP";
    static final String CHANNEL = "game_hud";
    private static volatile HudService LIVE = null;
    static final int NOTIF = 4102;
    static final long REC_CAP_MB = 1000;
    static final int REC_IDLE = 0;
    private static final String REC_LOG = "/data/local/tmp/tbrec.log";
    static final long REC_MIN_FREE_MB = 1500;
    static final int REC_ON = 2;
    static final int REC_STARTING = 1;
    static final int REC_STOPPING = 3;
    static volatile Runnable recUiHookA;
    static volatile Runnable recUiHookB;
    private static volatile Thread recWorker;
    private WindowManager.LayoutParams counterLp;
    private TextView counterText;
    private View counterView;
    private WindowManager.LayoutParams crossLp;
    private View crossView;
    private WindowManager.LayoutParams guidesLp;
    private View guidesView;
    private WindowManager.LayoutParams panelLp;
    private TextView panelText;
    private View panelView;
    private WindowManager wm;
    private Thread worker;
    static volatile boolean RUNNING = false;
    static volatile boolean RECORDING = false;
    static final int[] COLORS = {-16718218, -59580, -14059009, -1, -10752};
    static final String[] COLOR_NAMES = {"green", "red", "blue", "white", "yellow"};
    static final String[] STYLE_NAMES = {"dot", "cross", "circle", "T", "chevron"};
    static final int[] REC_BPS = {1000000, 2500000, 6000000};
    static final int[] REC_W = {854, 1280, 1920};
    static final int[] REC_H = {480, 720, 1080};
    static final String[] REC_NAMES = {"Small: 480p, 1 Mbit/s", "Balanced: 720p, 2.5 Mbit/s", "Sharp: 1080p, 6 Mbit/s"};
    static volatile String REC_LAST = BuildConfig.FLAVOR;
    private static final Object REC_LOCK = new Object();
    private static volatile int recState = 0;
    private static volatile boolean recStopAsked = false;
    private static volatile String recPid = BuildConfig.FLAVOR;
    private static volatile long recSince = 0;
    private static volatile long recBeat = 0;
    private static volatile String recPath = BuildConfig.FLAVOR;
    private static volatile long recBytes = 0;
    private static volatile long recStartedAt = 0;
    private static volatile boolean recWatchOn = false;

    static SharedPreferences p(Context context) {
        return context.getSharedPreferences("hud", 0);
    }

    static boolean crossFollow(Context context) {
        return p(context).getBoolean("cross_follow", true);
    }

    static boolean crossOn(Context context) {
        return false;
    }

    static void setCrossOn(Context context, boolean z) {
        p(context).edit().putBoolean("cross_on", false).commit();
    }

    static int crossStyle(Context context) {
        return p(context).getInt("cross_style", 1);
    }

    static int crossColor(Context context) {
        return p(context).getInt("cross_color", 0);
    }

    static int crossSize(Context context) {
        return p(context).getInt("cross_size", 14);
    }

    static void setCrossStyle(Context context, int i) {
        p(context).edit().putInt("cross_style", Math.max(0, i % STYLE_NAMES.length)).commit();
        reapply();
    }

    static void setCrossColor(Context context, int i) {
        p(context).edit().putInt("cross_color", Math.max(0, i % COLORS.length)).putBoolean("cross_follow", false).commit();
        reapply();
    }

    static void setCrossSize(Context context, int i) {
        p(context).edit().putInt("cross_size", Math.max(4, Math.min(60, i))).commit();
        reapply();
    }

    static void reapply() {
        final HudService hudService = LIVE;
        if (hudService == null) {
            return;
        }
        Handler handler = new Handler(Looper.getMainLooper());
        Objects.requireNonNull(hudService);
        handler.post(new Runnable() { // from class: com.tb.factoryreset.HudService$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                hudService.refresh();
            }
        });
    }

    static boolean guidesOn(Context context) {
        return p(context).getBoolean("guides_on", false);
    }

    static void setGuidesOn(Context context, boolean z) {
        p(context).edit().putBoolean("guides_on", z).commit();
        reapply();
    }

    static boolean counterOn(Context context) {
        return p(context).getBoolean("counter_on", false);
    }

    static void setCounterOn(Context context, boolean z) {
        p(context).edit().putBoolean("counter_on", z).commit();
        reapply();
    }

    static boolean panelOn(Context context) {
        return p(context).getBoolean("panel_on", false);
    }

    static int counterValue(Context context) {
        return p(context).getInt("count:" + GameBoost.game(context), 0);
    }

    static void addCounter(Context context, int i) {
        p(context).edit().putInt("count:" + GameBoost.game(context), Math.max(0, counterValue(context) + i)).commit();
    }

    static int posX(Context context, String str, int i) {
        return p(context).getInt(str + "_x", i);
    }

    static int posY(Context context, String str, int i) {
        return p(context).getInt(str + "_y", i);
    }

    static void setPos(Context context, String str, int i, int i2) {
        p(context).edit().putInt(str + "_x", i).putInt(str + "_y", i2).commit();
    }

    static String screenshot(Context context) {
        AdbManager adbManager = Adb.get(context);
        if (!Shell.ready(adbManager)) {
            return "No adb connection: " + Adb.lastError;
        }
        String str = "/sdcard/Pictures/Screenshots/TAB_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".png";
        String strRun = Shell.run(adbManager, "mkdir -p /sdcard/Pictures/Screenshots; screencap -p " + str + "; ls -l " + str);
        if (strRun == null || strRun.contains("No such file") || strRun.trim().isEmpty()) {
            return "The screenshot did not save.";
        }
        return "Saved: " + str;
    }

    static int recStep(Context context) {
        return Math.max(0, Math.min(REC_BPS.length - 1, p(context).getInt("rec_preset", 1)));
    }

    static void setRecStep(Context context, int i) {
        p(context).edit().putInt("rec_preset", Math.max(0, Math.min(REC_BPS.length - 1, i))).commit();
    }

    static String recLine(Context context) {
        int iRecStep = recStep(context);
        int i = REC_BPS[iRecStep];
        double d = (((((double) i) * 60.0d) / 8.0d) / 1024.0d) / 1024.0d;
        return REC_W[iRecStep] + "x" + REC_H[iRecStep] + " at " + (i / 1000) + " kbit/s: about " + String.format(Locale.US, "%.1f", Double.valueOf(d)) + " MB per minute, about " + Math.round(d * 60.0d) + " MB per hour. One recording stops by itself at 1000 MB.";
    }

    static long recAgeMs() {
        if (recSince <= 0) {
            return 0L;
        }
        return System.currentTimeMillis() - recSince;
    }

    static String recStateName() {
        if (recState == 0) {
            return "idle";
        }
        if (recState == 1) {
            return "starting";
        }
        return recState == 2 ? "recording" : "stopping";
    }

    private static void recSet(int i) {
        String str;
        Thread threadCurrentThread = Thread.currentThread();
        if ("screen-record".equals(threadCurrentThread.getName()) && threadCurrentThread != recWorker) {
            Activator.log("Recorder: a stale worker tried to set the state to " + i + " and was ignored.");
            return;
        }
        synchronized (REC_LOCK) {
            long jCurrentTimeMillis = System.currentTimeMillis();
            String strRecStateName = recStateName();
            recState = i;
            RECORDING = i != 0;
            String strRecStateName2 = recStateName();
            String str2 = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(jCurrentTimeMillis));
            if (recSince > 0) {
                str = " (was " + strRecStateName + " for " + ((jCurrentTimeMillis - recSince) / REC_CAP_MB) + " s)";
            } else {
                str = BuildConfig.FLAVOR;
            }
            Activator.log("Recorder: " + strRecStateName + " -> " + strRecStateName2 + " at " + str2 + str + ".");
            recSince = jCurrentTimeMillis;
            recBeat = jCurrentTimeMillis;
            if (i == 2) {
                recStartedAt = jCurrentTimeMillis;
            }
        }
        fireRecUi();
    }

    private static void fireRecUi() {
        try {
            Runnable runnable = recUiHookA;
            if (runnable != null) {
                runnable.run();
            }
        } catch (Throwable th) {
            Trace.swallow("rec.ui.a", th);
        }
        try {
            Runnable runnable2 = recUiHookB;
            if (runnable2 != null) {
                runnable2.run();
            }
        } catch (Throwable th2) {
            Trace.swallow("rec.ui.b", th2);
        }
    }

    static String recStatus() {
        String str = null;
        switch (recState) {
            case 1:
                return "Starting the recording ...";
            case 2:
                String str2 = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(recStartedAt));
                if (recBytes > 0) {
                    str = ", " + String.format(Locale.US, "%.1f", Double.valueOf(recBytes / 1048576.0d)) + " MB written";
                } else {
                    str = BuildConfig.FLAVOR;
                }
                return "Recording now since " + str2 + str + ".";
            case 3:
                return "Stopping: finishing the file ...";
            default:
                return (REC_LAST == null || REC_LAST.isEmpty()) ? "Not recording." : REC_LAST;
        }
    }

    static String recBtnText() {
        if (recState == 0) {
            return "Record the screen";
        }
        if (recState == 1) {
            return "Starting ... (tap to cancel)";
        }
        return recState == 3 ? "Stopping ..." : "Stop the screen recording";
    }

    private static void startWatchdog(final Context context) {
        if (recWatchOn) {
            return;
        }
        recWatchOn = true;
        Thread thread = new Thread(new Runnable() { // from class: com.tb.factoryreset.HudService$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                HudService.lambda$startWatchdog$1(context);
            }
        }, "rec-watch");
        thread.setDaemon(true);
        thread.start();
    }

    static /* synthetic */ void lambda$startWatchdog$1(final Context context) {
        long jCurrentTimeMillis = 0L;
        String str = null;
        String str2;
        do {
            try {
                try {
                    if (recState != 0) {
                        Thread.sleep(2000L);
                        int i = recState;
                        jCurrentTimeMillis = System.currentTimeMillis();
                        long j = jCurrentTimeMillis - recSince;
                        long j2 = jCurrentTimeMillis - recBeat;
                        if (i == 2) {
                            String str3 = recPath;
                            long jFileBytes = -1;
                            if (!str3.isEmpty()) {
                                try {
                                    AdbManager adbManager = Adb.get(context);
                                    if (adbManager != null) {
                                        jFileBytes = fileBytes(adbManager, str3);
                                    }
                                } catch (Throwable th) {
                                    Trace.swallow("rec.wd.size", th);
                                }
                            }
                            if (jFileBytes > recBytes) {
                                recBytes = jFileBytes;
                                recBeat = jCurrentTimeMillis;
                                j2 = 0;
                            }
                            if (j2 > 120000) {
                                str2 = "nothing was written to the file for " + (j2 / REC_CAP_MB) + " s";
                            } else {
                                str2 = null;
                            }
                            str = str2;
                        } else if (i == 1 && j > 120000) {
                            str = "stuck in starting for " + (j / REC_CAP_MB) + " s";
                        } else if (i != 3 || j <= 150000) {
                            str = null;
                        } else {
                            str = "stuck in stopping for " + (j / REC_CAP_MB) + " s";
                        }
                    } else {
                        recWatchOn = false;
                        return;
                    }
                } catch (InterruptedException e) {
                    Trace.swallow("rec.wd", e);
                }
            } catch (Throwable th2) {
                recWatchOn = false;
                throw th2;
            }
        } while (str == null);
        Activator.log("Recorder watchdog: " + str + ". Forcing the state back to idle.");
        Thread thread = recWorker;
        recWorker = null;
        final String str4 = recPid;
        if (thread != null) {
            try {
                thread.interrupt();
            } catch (Throwable th3) {
                Trace.swallow("rec.wd.int", th3);
            }
        }
        synchronized (REC_LOCK) {
            recState = 0;
            RECORDING = false;
            recSince = jCurrentTimeMillis;
        }
        REC_LAST = "Recording failed: " + str + ", so it was reset. Anything already written stays in Movies.";
        recBytes = 0L;
        Activator.log("Recorder: forced -> idle at " + new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(jCurrentTimeMillis)) + ".");
        new Thread(new Runnable() { // from class: com.tb.factoryreset.HudService$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                HudService.lambda$startWatchdog$0(context, str4);
            }
        }, "rec-kill").start();
        recWatchOn = false;
    }

    static /* synthetic */ void lambda$startWatchdog$0(Context context, String str) {
        try {
            AdbManager adbManager = Adb.get(context);
            if (str != null && str.matches("[0-9]+")) {
                Shell.run(adbManager, "kill -INT " + str + "; sleep 2; kill -TERM " + str + "; true", 12000L);
            }
        } catch (Throwable th) {
            Trace.swallow("rec.wd.kill", th);
        }
        recPid = BuildConfig.FLAVOR;
    }

    private static String sh(AdbManager adbManager, String str, long j) {
        try {
            String strRun = Shell.run(adbManager, str, j);
            return strRun == null ? BuildConfig.FLAVOR : strRun.trim();
        } catch (Throwable th) {
            Trace.swallow("rec.sh", th);
            return BuildConfig.FLAVOR;
        }
    }

    private static int[] realScreen(Context context) {
        try {
            DisplayManager displayManager = (DisplayManager) context.getSystemService("display");
            DisplayMetrics displayMetrics = new DisplayMetrics();
            int i = 0;
            displayManager.getDisplay(0).getRealMetrics(displayMetrics);
            int iMax = Math.max(displayMetrics.widthPixels, displayMetrics.heightPixels);
            int iMin = Math.min(displayMetrics.widthPixels, displayMetrics.heightPixels);
            if (displayMetrics.widthPixels >= displayMetrics.heightPixels) {
                i = 1;
            }
            return new int[]{iMax, iMin, i};
        } catch (Throwable th) {
            Trace.swallow("rec.screen", th);
            return new int[]{1920, 1080, 1};
        }
    }

    private static final class Cand {
        int bps;
        int h;
        String label;

        private Cand() {
        }
    }

    private static List<Cand> candidates(int i) {
        ArrayList arrayList = new ArrayList();
        while (true) {
            if (i < 0) {
                Cand cand = new Cand();
                cand.h = 0;
                cand.bps = REC_BPS[1];
                cand.label = "the phone's own size at " + (REC_BPS[1] / 1000) + " kbit/s";
                arrayList.add(cand);
                return arrayList;
            }
            Cand cand2 = new Cand();
            cand2.h = REC_H[i];
            cand2.bps = REC_BPS[i];
            cand2.label = REC_NAMES[i];
            arrayList.add(cand2);
            i--;
        }
    }

    private static String sizeArg(Context context, Cand cand) {
        if (cand.h <= 0) {
            return BuildConfig.FLAVOR;
        }
        int[] iArrRealScreen = realScreen(context);
        long jMin = Math.min(cand.h, iArrRealScreen[1]);
        long jMin2 = Math.min(Math.round((jMin * (((double) iArrRealScreen[0]) / ((double) iArrRealScreen[1]))) / 2.0d) * 2, iArrRealScreen[0]);
        return (iArrRealScreen[2] == 1 ? new StringBuilder().append(" --size ").append(jMin2).append("x").append(jMin) : new StringBuilder().append(" --size ").append(jMin).append("x").append(jMin2)).toString();
    }

    private static int pidState(AdbManager adbManager, String str) {
        if (str == null || !str.matches("[0-9]+")) {
            return 0;
        }
        String strSh = sh(adbManager, "[ -d /proc/" + str + " ] && echo up || echo down", 8000L);
        if (strSh.contains("down")) {
            return 0;
        }
        return strSh.contains("up") ? 1 : -1;
    }

    private static boolean pidAlive(AdbManager adbManager, String str) {
        return pidState(adbManager, str) != 0;
    }

    private static String launch(AdbManager adbManager, Context context, Cand cand, String str, int i) {
        sh(adbManager, "rm -f /data/local/tmp/tbrec.log; true", 8000L);
        String strSh = sh(adbManager, "screenrecord --bit-rate " + cand.bps + sizeArg(context, cand) + " --time-limit " + i + " " + str + " >/data/local/tmp/tbrec.log 2>&1 </dev/null & echo $!", 10000L);
        String str2 = strSh.replaceAll("[^0-9]", " ").trim().split(" ")[0];
        if (!str2.matches("[0-9]+")) {
            return "the shell did not start the recorder (" + strSh + ")";
        }
        try {
            Thread.sleep(1800L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (!pidAlive(adbManager, str2)) {
            String strReplace = sh(adbManager, "tail -c 300 /data/local/tmp/tbrec.log 2>/dev/null", 8000L).replace('\n', ' ');
            sh(adbManager, "[ -s " + str + " ] || rm -f " + str + "; true", 8000L);
            return "the recorder exited at once" + (strReplace.isEmpty() ? " with no message (another app may hold the video encoder)" : ": " + strReplace);
        }
        recPid = str2;
        recPath = str;
        recBytes = 0L;
        recBeat = System.currentTimeMillis();
        return null;
    }

    private static boolean finishSegment(AdbManager adbManager, String str) {
        long jFileBytes;
        if (str == null || str.isEmpty()) {
            return true;
        }
        sh(adbManager, "kill -INT " + str + "; true", 8000L);
        int i = 0;
        long j = -1;
        for (int i2 = 0; i2 < 50; i2++) {
            if (!pidAlive(adbManager, str)) {
                return true;
            }
            String str2 = recPath;
            if (!str2.isEmpty()) {
                jFileBytes = fileBytes(adbManager, str2);
            } else {
                jFileBytes = -1;
            }
            if (jFileBytes > j) {
                i = 0;
                j = jFileBytes;
            } else if (jFileBytes >= 0) {
                i++;
            }
            if (i >= 8) {
                break;
            }
            try {
                Thread.sleep(500L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        sh(adbManager, "kill -TERM " + str + "; true", 8000L);
        return false;
    }

    private static String verify(AdbManager adbManager, String str) {
        String strSh = sh(adbManager, "stat -c %s " + str + " 2>/dev/null", 8000L);
        long j = strSh.matches("[0-9]+") ? Long.parseLong(strSh) : -1L;
        if (j <= 0) {
            sh(adbManager, "rm -f " + str + "; true", 8000L);
            return "no file was written (removed " + str + ")";
        }
        boolean zEquals = sh(adbManager, "tail -c 262144 " + str + " 2>/dev/null | grep -c moov", 8000L).trim().equals("0");
        String str2 = "length not readable by the app";
        try {
            MediaMetadataRetriever mediaMetadataRetriever = new MediaMetadataRetriever();
            mediaMetadataRetriever.setDataSource(str);
            String strExtractMetadata = mediaMetadataRetriever.extractMetadata(9);
            mediaMetadataRetriever.release();
            if (strExtractMetadata != null) {
                str2 = String.format(Locale.US, "%.1f s", Double.valueOf(Long.parseLong(strExtractMetadata) / 1000.0d));
            }
        } catch (Throwable th) {
            Trace.swallow("rec.dur", th);
        }
        return str + ", " + String.format(Locale.US, "%.1f", Double.valueOf(j / 1048576.0d)) + " MB, " + str2 + (!zEquals ? BuildConfig.FLAVOR : ", WARNING: the end of the file was not written, so it may not play (the raw file is kept)");
    }

    static void recAbort(String str) {
        REC_LAST = str;
        recSet(0);
    }

    private static void recFail(String str) {
        REC_LAST = "Recording did not start: " + str;
        recSet(0);
    }

    static String startRecording(Context context) {
        final Context applicationContext = context.getApplicationContext();
        synchronized (REC_LOCK) {
            if (recState != 0) {
                return "Not now: the recorder is " + recStateName() + ".";
            }
            recSet(1);
            recStopAsked = false;
            REC_LAST = "Starting the recording ...";
            Thread thread = new Thread(new Runnable() { // from class: com.tb.factoryreset.HudService$$ExternalSyntheticLambda13
                @Override // java.lang.Runnable
                public final void run() {
                    HudService.runRecording(applicationContext);
                }
            }, "screen-record");
            recWorker = thread;
            thread.start();
            startWatchdog(applicationContext);
            return REC_LAST;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code duplicated, block: B:161:0x03b5  */
    /* JADX WARN: Code duplicated, block: B:171:0x03d3 A[Catch: all -> 0x0291, InterruptedException -> 0x0598, TryCatch #16 {all -> 0x0291, blocks: (B:82:0x01de, B:95:0x0253, B:114:0x02f7, B:139:0x034b, B:141:0x0351, B:150:0x0365, B:152:0x0371, B:156:0x0386, B:166:0x03c3, B:169:0x03ca, B:171:0x03d3, B:174:0x0403, B:189:0x044c, B:191:0x0473, B:205:0x04bd, B:157:0x03a4, B:85:0x01e6, B:89:0x021e), top: B:316:0x01de }] */
    /* JADX WARN: Code duplicated, block: B:205:0x04bd A[Catch: all -> 0x0291, InterruptedException -> 0x0598, TRY_ENTER, TRY_LEAVE, TryCatch #16 {all -> 0x0291, blocks: (B:82:0x01de, B:95:0x0253, B:114:0x02f7, B:139:0x034b, B:141:0x0351, B:150:0x0365, B:152:0x0371, B:156:0x0386, B:166:0x03c3, B:169:0x03ca, B:171:0x03d3, B:174:0x0403, B:189:0x044c, B:191:0x0473, B:205:0x04bd, B:157:0x03a4, B:85:0x01e6, B:89:0x021e), top: B:316:0x01de }] */
    /* JADX WARN: Code duplicated, block: B:207:0x04f3  */
    /* JADX WARN: Code duplicated, block: B:250:0x05bd  */
    /* JADX WARN: Code duplicated, block: B:251:0x05c0 A[Catch: all -> 0x0644, TryCatch #6 {all -> 0x0644, blocks: (B:248:0x05aa, B:252:0x05d7, B:251:0x05c0, B:266:0x0610), top: B:303:0x0025 }] */
    /* JADX WARN: Code duplicated, block: B:256:0x05f4 A[Catch: all -> 0x060a, TryCatch #11 {all -> 0x060a, blocks: (B:254:0x05f0, B:256:0x05f4, B:258:0x05fc, B:260:0x0604), top: B:308:0x05f0 }] */
    /* JADX WARN: Code duplicated, block: B:308:0x05f0 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:312:0x0497 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:319:0x061d A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:342:0x0473 A[SYNTHETIC] */
    /* JADX WARN: Not initialized variable reg: 22, insn: 0x0666: SPUT (r22 I:java.lang.String) (LINE:469) com.tb.factoryreset.HudService.recPid java.lang.String, block:B:293:0x0666 */
    /* JADX WARN: Type inference failed for: r10v0, types: [com.tb.factoryreset.AdbManager, java.util.Locale] */
    public static void runRecording(Context context) {
        Throwable th = null;
        String str = null;
        String str2;
        AdbManager adbManager = null;
        AdbManager adbManager2 = null;
        String str3 = null;
        String str4;
        int i = 0;
        String str5;
        String str6;
        int iIntValue;
        Cand cand;
        boolean z;
        boolean z2 = false;
        boolean z3;
        int[] iArr;
        int i2;
        String str7;
        String str8 = null;
        boolean z4;
        String str9;
        String str10;
        String strLaunch;
        String str11 = ".mp4";
        String str12 = "Recording stopped: ";
        String str13 = BuildConfig.FLAVOR;
        Locale r10 = Locale.US;
        String str14 = new SimpleDateFormat("yyyyMMdd_HHmmss", (Locale) r10).format(new Date());
        int i3 = 0;
        try {
            try {
                AdbManager adbManager3 = Adb.get(context);
                try {
                    if (!Shell.ready(adbManager3)) {
                        recFail("step adb: no connection (" + Adb.lastError + "). Open Connection and reconnect.");
                        if (adbManager3 != null) {
                            try {
                                if (recPid != null && !recPid.isEmpty() && pidAlive(adbManager3, recPid)) {
                                    finishSegment(adbManager3, recPid);
                                }
                            } catch (Throwable thc) {
                                Trace.swallow("rec.final", thc);
                            }
                        }
                        recPid = BuildConfig.FLAVOR;
                        recSet(0);
                        return;
                    }
                    String strSh = sh(adbManager3, "pidof screenrecord", 8000L);
                    if (strSh.matches("[0-9 ]+")) {
                        try {
                            String[] strArrSplit = strSh.split(" ");
                            int length = strArrSplit.length;
                            int i4 = 0;
                            while (i4 < length) {
                                int i5 = i3;
                                finishSegment(adbManager3, strArrSplit[i4]);
                                i4++;
                                i3 = i5;
                            }
                            i = i3;
                            Activator.log("Screen recording: a recorder from an earlier session was still running; it was finished and its file kept.");
                        } catch (InterruptedException e) {
                            str2 = BuildConfig.FLAVOR;
                            adbManager2 = adbManager3;
                            Thread.currentThread().interrupt();
                            REC_LAST = "Recording stopped: the worker was interrupted.";
                            if (adbManager2 != null) {
                                try {
                                    if (recPid != null) {
                                        finishSegment(adbManager2, recPid);
                                    }
                                } catch (Throwable th2) {
                                    th = th2;
                                    Trace.swallow("rec.final", th);
                                }
                            }
                            recPid = str2;
                            recSet(0);
                            return;
                        } catch (Throwable th3) {
                            th = th3;
                            str = "Recording stopped: ";
                            str2 = BuildConfig.FLAVOR;
                        }
                    } else {
                        i = 0;
                    }
                    sh(adbManager3, "mkdir -p /sdcard/Movies; true", 8000L);
                    long jFreeMb = freeMb(adbManager3);
                    if (jFreeMb >= 0 && jFreeMb < REC_MIN_FREE_MB) {
                        recFail("step storage: only " + jFreeMb + " MB free, 1500 MB are needed.");
                        if (adbManager3 != null) {
                            try {
                                if (recPid != null && !recPid.isEmpty() && pidAlive(adbManager3, recPid)) {
                                    finishSegment(adbManager3, recPid);
                                }
                            } catch (Throwable th4) {
                                Trace.swallow("rec.final", th4);
                            }
                        }
                        recPid = BuildConfig.FLAVOR;
                        recSet(i);
                        return;
                    }
                    int iRecStep = recStep(context);
                    List<Cand> listCandidates = candidates(iRecStep);
                    SharedPreferences sharedPreferencesP = p(context);
                    int i6 = i;
                    int iMax = Math.max(i6, Math.min(listCandidates.size() - 1, sharedPreferencesP.getInt("rec_ok_for_" + iRecStep, i6)));
                    ArrayList arrayList = new ArrayList();
                    arrayList.add(Integer.valueOf(iMax));
                    int i7 = 0;
                    while (true) {
                        str2 = str13;
                        try {
                            try {
                                if (i7 >= listCandidates.size()) {
                                    break;
                                }
                                if (i7 != iMax) {
                                    arrayList.add(Integer.valueOf(i7));
                                }
                                i7++;
                                str13 = str2;
                            } catch (Throwable th5) {
                                th = th5;
                                str = str12;
                            }
                        } catch (InterruptedException e2) {
                            adbManager2 = adbManager3;
                            Thread.currentThread().interrupt();
                            REC_LAST = "Recording stopped: the worker was interrupted.";
                            if (adbManager2 != null) {
                                if (recPid != null && !recPid.isEmpty() && pidAlive(adbManager2, recPid)) {
                                    finishSegment(adbManager2, recPid);
                                }
                            }
                            recPid = str2;
                            recSet(0);
                            return;
                        }
                        adbManager = adbManager3;
                        Trace.swallow("rec.run", th);
                        String simpleName = th.getClass().getSimpleName();
                        if (th.getMessage() == null) {
                            str4 = str2;
                        } else {
                            str4 = ": " + th.getMessage();
                        }
                        REC_LAST = str + simpleName + str4;
                        if (adbManager != null) {
                            try {
                                if (recPid != null && !recPid.isEmpty() && pidAlive(adbManager, recPid)) {
                                    finishSegment(adbManager, recPid);
                                }
                            } catch (Throwable th6) {
                                th = th6;
                                Trace.swallow("rec.final", th);
                            }
                        }
                        recPid = str2;
                        recSet(0);
                        return;
                    }
                    String str15 = "/sdcard/Movies/TAB_" + str14 + "_1.mp4";
                    Iterator it = arrayList.iterator();
                    String str16 = str2;
                    while (true) {
                        int i8 = iMax;
                        Iterator it2 = it;
                        if (!it.hasNext()) {
                            str5 = str11;
                            str6 = str12;
                            iIntValue = i8;
                            cand = null;
                            break;
                        }
                        try {
                            iIntValue = ((Integer) it2.next()).intValue();
                            if (recStopAsked) {
                                recSet(0);
                                REC_LAST = "Recording cancelled before it started.";
                                if (adbManager3 != null) {
                                    try {
                                        if (recPid != null && !recPid.isEmpty() && pidAlive(adbManager3, recPid)) {
                                            finishSegment(adbManager3, recPid);
                                        }
                                    } catch (Throwable th7) {
                                        Trace.swallow("rec.final", th7);
                                    }
                                }
                                recPid = str2;
                                recSet(0);
                                return;
                            }
                            List<Cand> list = listCandidates;
                            cand = listCandidates.get(iIntValue);
                            str5 = str11;
                            str6 = str12;
                            try {
                                String strLaunch2 = launch(adbManager3, context, cand, str15, 180);
                                if (strLaunch2 == null) {
                                    break;
                                }
                                str16 = strLaunch2 + " [" + cand.label + "]";
                                Activator.log("Screen recording: " + str16 + (iIntValue == ((Integer) arrayList.get(arrayList.size() + (-1))).intValue() ? str2 : " Trying the next setting."));
                                str12 = str6;
                                iMax = i8;
                                it = it2;
                                listCandidates = list;
                                str11 = str5;
                            } catch (Throwable th8) {
                                th = th8;
                                adbManager = adbManager3;
                                str = str6;
                                Trace.swallow("rec.run", th);
                                String simpleName2 = th.getClass().getSimpleName();
                                if (th.getMessage() == null) {
                                    str4 = str2;
                                } else {
                                    str4 = ": " + th.getMessage();
                                }
                                REC_LAST = str + simpleName2 + str4;
                                if (adbManager != null) {
                                    if (recPid != null) {
                                        finishSegment(adbManager, recPid);
                                    }
                                }
                                recPid = str2;
                                recSet(0);
                                return;
                            }
                        } catch (Throwable th9) {
                            th = th9;
                            str6 = str12;
                        }
                    }
                    if (cand == null) {
                        recFail("step encoder: every setting failed. Last: " + str16);
                        if (adbManager3 != null) {
                            try {
                                if (recPid != null && !recPid.isEmpty() && pidAlive(adbManager3, recPid)) {
                                    finishSegment(adbManager3, recPid);
                                }
                            } catch (Throwable th10) {
                                Trace.swallow("rec.final", th10);
                            }
                        }
                        recPid = str2;
                        recSet(0);
                        return;
                    }
                    try {
                        sharedPreferencesP.edit().putInt("rec_ok_for_" + iRecStep, iIntValue).commit();
                        recSet(2);
                        REC_LAST = "Recording (" + cand.label + "). " + recLine(context);
                        int[] iArrRealScreen = realScreen(context);
                        long jCurrentTimeMillis = System.currentTimeMillis();
                        long jCurrentTimeMillis2 = 0;
                        int i9 = 0;
                        int i10 = 1;
                        while (true) {
                            Thread.sleep(REC_CAP_MB);
                            recBeat = System.currentTimeMillis();
                            if (recWorker != Thread.currentThread()) {
                                REC_LAST = "Recording stopped: the watchdog had given up on it.";
                                if (adbManager3 != null) {
                                    try {
                                        if (recPid != null && !recPid.isEmpty() && pidAlive(adbManager3, recPid)) {
                                            finishSegment(adbManager3, recPid);
                                        }
                                    } catch (Throwable th11) {
                                        Trace.swallow("rec.final", th11);
                                    }
                                }
                                recPid = str2;
                                recSet(0);
                                return;
                            }
                            boolean z5 = recStopAsked;
                            int i11 = pidState(adbManager3, recPid) == 0 ? i9 + 1 : 0;
                            boolean z6 = i11 < 2;
                            int[] iArrRealScreen2 = realScreen(context);
                            if (iArrRealScreen2[2] == iArrRealScreen[2] && iArrRealScreen2[0] == iArrRealScreen[0]) {
                                z = true;
                                if (iArrRealScreen2[1] == iArrRealScreen[1]) {
                                    z2 = false;
                                }
                                if (z5 && z6 && System.currentTimeMillis() - jCurrentTimeMillis2 > 15000) {
                                    jCurrentTimeMillis2 = System.currentTimeMillis();
                                    int[] iArr2 = iArrRealScreen;
                                    i2 = i11;
                                    long jFreeMb2 = freeMb(adbManager3);
                                    if (jFreeMb2 < 0 || jFreeMb2 >= 300) {
                                        z3 = z2;
                                        iArr = iArr2;
                                        str7 = sessionMb(adbManager3, str14) >= REC_CAP_MB ? "the 1000 MB limit was reached" : null;
                                    } else {
                                        z3 = z2;
                                        iArr = iArr2;
                                        str7 = "storage is full (" + jFreeMb2 + " MB free)";
                                    }
                                } else {
                                    z3 = z2;
                                    iArr = iArrRealScreen;
                                    i2 = i11;
                                    str7 = null;
                                }
                                if (!z5 || str7 != null) {
                                    break;
                                }
                                z4 = !z6;
                                if (z3 && z6) {
                                    finishSegment(adbManager3, recPid);
                                    z4 = z;
                                }
                                if (z4) {
                                    String strVerify = verify(adbManager3, str15);
                                    Activator.log("Screen recording: segment " + i10 + " done: " + strVerify);
                                    if (System.currentTimeMillis() - jCurrentTimeMillis >= 8000 && !z3) {
                                        recSet(3);
                                        REC_LAST = "Recording stopped: the recorder did not stay running. " + strVerify;
                                        recSet(0);
                                        recPid = str2;
                                        if (adbManager3 != null) {
                                            try {
                                                if (recPid != null && !recPid.isEmpty() && pidAlive(adbManager3, recPid)) {
                                                    finishSegment(adbManager3, recPid);
                                                }
                                            } catch (Throwable th12) {
                                                Trace.swallow("rec.final", th12);
                                            }
                                        }
                                        recPid = str2;
                                        recSet(0);
                                        return;
                                    }
                                    i10++;
                                    str9 = str5;
                                    str10 = "/sdcard/Movies/TAB_" + str14 + "_" + i10 + str9;
                                    strLaunch = launch(adbManager3, context, cand, str10, 180);
                                    if (strLaunch != null) {
                                        REC_LAST = "Recording stopped: the next part would not start (" + strLaunch + "). Earlier parts are kept in Movies.";
                                        recSet(0);
                                        recPid = str2;
                                        if (adbManager3 != null) {
                                            try {
                                                if (recPid != null && !recPid.isEmpty() && pidAlive(adbManager3, recPid)) {
                                                    finishSegment(adbManager3, recPid);
                                                }
                                            } catch (Throwable th13) {
                                                Trace.swallow("rec.final", th13);
                                            }
                                        }
                                        recPid = str2;
                                        recSet(0);
                                        return;
                                    }
                                    iArrRealScreen = realScreen(context);
                                    jCurrentTimeMillis = System.currentTimeMillis();
                                    REC_LAST = "Recording, part " + i10 + " (" + cand.label + ").";
                                    str15 = str10;
                                    i2 = 0;
                                } else {
                                    str9 = str5;
                                    iArrRealScreen = iArr;
                                }
                                str5 = str9;
                                i9 = i2;
                            } else {
                                z = true;
                            }
                            z2 = z;
                            if (z5) {
                                z3 = z2;
                                iArr = iArrRealScreen;
                                i2 = i11;
                                str7 = null;
                            } else {
                                z3 = z2;
                                iArr = iArrRealScreen;
                                i2 = i11;
                                str7 = null;
                            }
                            if (!z5) {
                                break;
                            }
                            z4 = !z6;
                            if (z3) {
                                finishSegment(adbManager3, recPid);
                                z4 = z;
                            }
                            if (z4) {
                                String strVerify2 = verify(adbManager3, str15);
                                Activator.log("Screen recording: segment " + i10 + " done: " + strVerify2);
                                if (System.currentTimeMillis() - jCurrentTimeMillis >= 8000) {
                                }
                                i10++;
                                str9 = str5;
                                str10 = "/sdcard/Movies/TAB_" + str14 + "_" + i10 + str9;
                                strLaunch = launch(adbManager3, context, cand, str10, 180);
                                if (strLaunch != null) {
                                    REC_LAST = "Recording stopped: the next part would not start (" + strLaunch + "). Earlier parts are kept in Movies.";
                                    recSet(0);
                                    recPid = str2;
                                    if (adbManager3 != null) {
                                        if (recPid != null) {
                                            finishSegment(adbManager3, recPid);
                                        }
                                    }
                                    recPid = str2;
                                    recSet(0);
                                    return;
                                }
                                iArrRealScreen = realScreen(context);
                                jCurrentTimeMillis = System.currentTimeMillis();
                                REC_LAST = "Recording, part " + i10 + " (" + cand.label + ").";
                                str15 = str10;
                                i2 = 0;
                            } else {
                                str9 = str5;
                                iArrRealScreen = iArr;
                            }
                            str5 = str9;
                            i9 = i2;
                            adbManager = adbManager3;
                            Trace.swallow("rec.run", th);
                            String simpleName3 = th.getClass().getSimpleName();
                            if (th.getMessage() == null) {
                                str4 = str2;
                            } else {
                                str4 = ": " + th.getMessage();
                            }
                            REC_LAST = str + simpleName3 + str4;
                            if (adbManager != null) {
                                if (recPid != null) {
                                    finishSegment(adbManager, recPid);
                                }
                            }
                            recPid = str2;
                            recSet(0);
                            return;
                        }
                        recSet(3);
                        boolean zFinishSegment = finishSegment(adbManager3, recPid);
                        String strVerify3 = verify(adbManager3, str15);
                        if (str7 != null) {
                            str = str6;
                            try {
                                str8 = str + str7 + ". ";
                            } catch (Throwable th14) {
                                th = th14;
                            }
                        } else {
                            str = str6;
                            str8 = "Recording stopped. ";
                        }
                        REC_LAST = str8 + (zFinishSegment ? str2 : "The recorder did not finish by itself, so the end of the file may be missing (raw file kept). ") + strVerify3;
                        Activator.log("Screen recording: " + REC_LAST);
                        recSet(0);
                        recPid = str2;
                        if (adbManager3 != null) {
                            try {
                                if (recPid != null && !recPid.isEmpty() && pidAlive(adbManager3, recPid)) {
                                    finishSegment(adbManager3, recPid);
                                }
                            } catch (Throwable th15) {
                                Trace.swallow("rec.final", th15);
                            }
                        }
                        recPid = str2;
                        recSet(0);
                    } catch (Throwable th16) {
                        th = th16;
                        str = str6;
                    }
                } catch (InterruptedException e3) {
                } catch (Throwable th17) {
                    th = th17;
                }
            } catch (Throwable th18) {
                AdbManager adbEnd = adbManager2 != null ? adbManager2 : adbManager;
                if (adbEnd != null) {
                    try {
                        if (recPid != null && !recPid.isEmpty() && pidAlive(adbEnd, recPid)) {
                            finishSegment(adbEnd, recPid);
                        }
                    } catch (Throwable th19) {
                        Trace.swallow("rec.final", th19);
                    }
                }
                recPid = str3;
                recSet(0);
                throw th18;
            }
        } catch (InterruptedException e4) {
            str2 = BuildConfig.FLAVOR;
            adbManager2 = null;
        } catch (Throwable th20) {
            th = th20;
            str = "Recording stopped: ";
            str2 = BuildConfig.FLAVOR;
            adbManager = null;
        }
    }

    static long sessionMb(AdbManager adbManager, String str) {
        try {
            String strTrim = Shell.run(adbManager, "du -cm /sdcard/Movies/TAB_" + str + "_* 2>/dev/null | tail -1 | cut -f1").trim();
            if (strTrim.isEmpty()) {
                return 0L;
            }
            return Long.parseLong(strTrim);
        } catch (Throwable th) {
            Trace.swallow("rec.mb", th);
            return 0L;
        }
    }

    private static long fileBytes(AdbManager adbManager, String str) {
        try {
            String strTrim = Shell.run(adbManager, "stat -c %s " + str + " 2>/dev/null", 6000L).trim();
            if (strTrim.matches("[0-9]+")) {
                return Long.parseLong(strTrim);
            }
            return -1L;
        } catch (Throwable th) {
            return -1L;
        }
    }

    static long freeMb(AdbManager adbManager) {
        try {
            String strTrim = Shell.run(adbManager, "df -m /sdcard 2>/dev/null | tail -1 | awk '{print $4}'").trim();
            if (strTrim.isEmpty()) {
                return -1L;
            }
            return Long.parseLong(strTrim);
        } catch (Throwable th) {
            return -1L;
        }
    }

    static String stopRecording(Context context) {
        synchronized (REC_LOCK) {
            if (recState == 0) {
                return "Not recording. " + REC_LAST;
            }
            if (recState == 3) {
                return "Already stopping: finishing the file.";
            }
            recStopAsked = true;
            return "Stopping: the file is being finished and checked. The result shows here in a few seconds.";
        }
    }

    @Override // android.app.Service
    public void onCreate() {
        try {
            onCreate0();
        } catch (Throwable th) {
            Guard.failed(this, "HudService.onCreate", th);
            try {
                stopSelf();
            } catch (Throwable th2) {
                Trace.swallow("guard.stop", th2);
            }
        }
    }

    private void onCreate0() {
        super.onCreate();
        LIVE = this;
        this.wm = (WindowManager) getSystemService("window");
        RUNNING = true;
        startInForeground();
        refresh();
        this.worker = new Thread(new Runnable() { // from class: com.tb.factoryreset.HudService$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                HudService.this.loop();
            }
        }, "hud");
        this.worker.setDaemon(true);
        this.worker.start();
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        try {
            return onStartCommand0(intent, i, i2);
        } catch (Throwable th) {
            boolean zFailed = Guard.failed(this, "HudService.onStartCommand", th);
            if (!zFailed) {
                try {
                    stopSelf();
                } catch (Throwable th2) {
                    Trace.swallow("guard.stop", th2);
                }
            }
            return zFailed ? 1 : 2;
        }
    }

    private int onStartCommand0(Intent intent, int i, int i2) {
        if (intent == null || !ACTION_STOP.equals(intent.getAction())) {
            refresh();
            return 1;
        }
        stopSelf();
        return 2;
    }

    @Override // android.app.Service
    public void onDestroy() {
        RUNNING = false;
        LIVE = null;
        View[] viewArr = {this.crossView, this.guidesView, this.counterView, this.panelView};
        for (int i = 0; i < 4; i++) {
            View view = viewArr[i];
            if (view != null) {
                try {
                    this.wm.removeView(view);
                } catch (Throwable th) {
                    Trace.swallow("HudService:147", th);
                }
            }
        }
        this.panelView = null;
        this.counterView = null;
        this.guidesView = null;
        this.crossView = null;
        try {
            if (this.worker != null) {
                this.worker.interrupt();
            }
        } catch (Throwable th2) {
            Trace.swallow("HudService:150", th2);
        }
        super.onDestroy();
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void startInForeground() {
        ((NotificationManager) getSystemService("notification")).createNotificationChannel(new NotificationChannel(CHANNEL, "Game plugins", 2));
        Notification notificationBuild = new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.ic_menu_camera).setContentTitle("Game plugins running").setContentText("Guides, counter and the small panel.").setOngoing(true).addAction(new Notification.Action.Builder((Icon) null, "Stop", PendingIntent.getService(this, 7, new Intent(this, (Class<?>) HudService.class).setAction(ACTION_STOP), (Build.VERSION.SDK_INT >= 31 ? 67108864 : 0) | 134217728)).build()).build();
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF, notificationBuild, 1073741824);
            } else {
                startForeground(NOTIF, notificationBuild);
            }
        } catch (Throwable th) {
            Activator.log("Game plugins could not go to the foreground: " + th.getMessage());
        }
    }

    int dp(int i) {
        return (int) (i * getResources().getDisplayMetrics().density);
    }

    private WindowManager.LayoutParams params(boolean z, int i, int i2) {
        WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(-2, -2, 2038, !z ? 280 : 264, -3);
        layoutParams.gravity = 8388659;
        layoutParams.x = i;
        layoutParams.y = i2;
        return layoutParams;
    }

    void refresh() {
        if (this.wm == null) {
            return;
        }
        if (crossOn(this)) {
            if (this.crossView == null) {
                this.crossView = new Cross(this);
                this.crossLp = params(false, posX(this, "cross", 0), posY(this, "cross", 0));
                this.crossLp.width = dp(crossSize(this) * 3);
                this.crossLp.height = dp(crossSize(this) * 3);
                if (this.crossLp.x == 0) {
                    this.crossLp.x = (getResources().getDisplayMetrics().widthPixels - this.crossLp.width) / 2;
                }
                if (this.crossLp.y == 0) {
                    this.crossLp.y = (int) (getResources().getDisplayMetrics().heightPixels * 0.45f);
                }
                try {
                    this.wm.addView(this.crossView, this.crossLp);
                } catch (Throwable th) {
                    this.crossView = null;
                }
            } else {
                ((Cross) this.crossView).sync(this);
                this.crossLp.width = dp(crossSize(this) * 3);
                this.crossLp.height = dp(crossSize(this) * 3);
                try {
                    this.wm.updateViewLayout(this.crossView, this.crossLp);
                } catch (Throwable th2) {
                    Trace.swallow("HudService:209", th2);
                }
            }
        } else if (this.crossView != null) {
            try {
                this.wm.removeView(this.crossView);
            } catch (Throwable th3) {
                Trace.swallow("HudService:212", th3);
            }
            this.crossView = null;
        }
        if (guidesOn(this)) {
            if (this.guidesView == null) {
                this.guidesView = new Guides(this);
                this.guidesLp = params(false, 0, 0);
                this.guidesLp.width = -1;
                this.guidesLp.height = -1;
                try {
                    this.wm.addView(this.guidesView, this.guidesLp);
                } catch (Throwable th4) {
                    this.guidesView = null;
                }
            }
        } else if (this.guidesView != null) {
            try {
                this.wm.removeView(this.guidesView);
            } catch (Throwable th5) {
                Trace.swallow("HudService:225", th5);
            }
            this.guidesView = null;
        }
        if (counterOn(this)) {
            if (this.counterView == null) {
                this.counterText = new TextView(this);
                this.counterText.setTextColor(-1);
                this.counterText.setTextSize(16.0f);
                this.counterText.setPadding(dp(12), dp(6), dp(12), dp(6));
                this.counterText.setBackgroundColor(-1442840576);
                this.counterText.setText("0");
                this.counterView = this.counterText;
                this.counterLp = params(true, posX(this, "count", dp(16)), posY(this, "count", dp(220)));
                this.counterView.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.HudService$$ExternalSyntheticLambda2
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        HudService.this.lambda$refresh$3(view);
                    }
                });
                this.counterView.setOnLongClickListener(new View.OnLongClickListener() { // from class: com.tb.factoryreset.HudService$$ExternalSyntheticLambda3
                    @Override // android.view.View.OnLongClickListener
                    public final boolean onLongClick(View view) {
                        return HudService.this.lambda$refresh$4(view);
                    }
                });
                drag(this.counterView, this.counterLp, "count");
                try {
                    this.wm.addView(this.counterView, this.counterLp);
                } catch (Throwable th6) {
                    this.counterView = null;
                }
            }
            updateCounter();
        } else if (this.counterView != null) {
            try {
                this.wm.removeView(this.counterView);
            } catch (Throwable th7) {
                Trace.swallow("HudService:246", th7);
            }
            this.counterView = null;
        }
        if (panelOn(this)) {
            if (this.panelView == null) {
                buildPanel();
            }
        } else if (this.panelView != null) {
            try {
                this.wm.removeView(this.panelView);
            } catch (Throwable th8) {
                Trace.swallow("HudService:253", th8);
            }
            this.panelView = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refresh$3(View view) {
        addCounter(this, 1);
        updateCounter();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$refresh$4(View view) {
        addCounter(this, -counterValue(this));
        updateCounter();
        return true;
    }

    private void updateCounter() {
        if (this.counterText != null) {
            this.counterText.setText(String.valueOf(counterValue(this)));
        }
    }

    private void buildPanel() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(-872415232);
        linearLayout.setPadding(dp(10), dp(8), dp(10), dp(8));
        this.panelText = new TextView(this);
        this.panelText.setTextColor(-1);
        this.panelText.setTextSize(12.0f);
        this.panelText.setTypeface(Typeface.MONOSPACE);
        this.panelText.setText("FPS  --\n--°C\n-- free");
        linearLayout.addView(this.panelText);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.addView(mini("Shot", new View.OnClickListener() { // from class: com.tb.factoryreset.HudService$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                HudService.this.lambda$buildPanel$6(view);
            }
        }));
        linearLayout2.addView(mini("Rec", new View.OnClickListener() { // from class: com.tb.factoryreset.HudService$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                HudService.this.lambda$buildPanel$8(view);
            }
        }));
        linearLayout2.addView(mini("Hide", new View.OnClickListener() { // from class: com.tb.factoryreset.HudService$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                HudService.this.lambda$buildPanel$9(view);
            }
        }));
        linearLayout.addView(linearLayout2);
        this.panelView = linearLayout;
        this.panelLp = params(true, posX(this, "panel", dp(16)), posY(this, "panel", dp(120)));
        drag(this.panelView, this.panelLp, "panel");
        try {
            this.wm.addView(this.panelView, this.panelLp);
        } catch (Throwable th) {
            this.panelView = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$5() {
        toast(screenshot(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$6(View view) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.HudService$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() {
                HudService.this.lambda$buildPanel$5();
            }
        }, "hud-shot").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$7() {
        toast(RECORDING ? stopRecording(this) : startRecording(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$8(View view) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.HudService$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                HudService.this.lambda$buildPanel$7();
            }
        }, "hud-rec").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPanel$9(View view) {
        stopSelf();
    }

    private Button mini(String str, View.OnClickListener onClickListener) {
        Button button = new Button(this);
        button.setText(str);
        button.setAllCaps(false);
        button.setTextSize(10.0f);
        button.setPadding(dp(6), 0, dp(6), 0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setOnClickListener(onClickListener);
        return button;
    }

    private void drag(final View view, final WindowManager.LayoutParams layoutParams, final String str) {
        view.setOnTouchListener(new View.OnTouchListener() { // from class: com.tb.factoryreset.HudService.1
            int dx;
            int dy;

            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view2, MotionEvent motionEvent) {
                switch (motionEvent.getActionMasked()) {
                    case 0:
                        this.dx = ((int) motionEvent.getRawX()) - layoutParams.x;
                        this.dy = ((int) motionEvent.getRawY()) - layoutParams.y;
                        return false;
                    case 1:
                    default:
                        return false;
                    case 2:
                        layoutParams.x = ((int) motionEvent.getRawX()) - this.dx;
                        layoutParams.y = ((int) motionEvent.getRawY()) - this.dy;
                        try {
                            HudService.this.wm.updateViewLayout(view, layoutParams);
                            break;
                        } catch (Throwable th) {
                            Trace.swallow("HudService:312", th);
                        }
                        HudService.setPos(HudService.this, str, layoutParams.x, layoutParams.y);
                        return true;
                }
            }
        });
    }

    private void toast(final String str) {
        new Handler(getMainLooper()).post(new Runnable() { // from class: com.tb.factoryreset.HudService$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                HudService.this.lambda$toast$10(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$toast$10(String str) {
        Toast.makeText(this, str, 1).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code duplicated, block: B:34:0x005f  */
    public void loop() {
        String strValueOf;
        String strValueOf2;
        int intExtra;
        while (RUNNING) {
            try {
                PowerManager powerManager = (PowerManager) getSystemService("power");
                if (powerManager == null || powerManager.isInteractive()) {
                    if (this.panelView != null) {
                        String strGame = GameBoost.game(this);
                        AdbManager adbManager = Adb.get(this);
                        String str = FpsOverlayService.FRONT;
                        boolean z = str == null || str.equals(strGame);
                        boolean z2 = FpsOverlayService.RUNNING;
                        String str2 = "--";
                        if (z2 || adbManager == null || strGame == null || strGame.isEmpty() || !z) {
                            strValueOf = "--";
                        } else {
                            GameBoost.Fps fpsFpsNow = GameBoost.fpsNow(adbManager, strGame);
                            if (fpsFpsNow.ok()) {
                                strValueOf = String.valueOf(Math.round(fpsFpsNow.fps));
                            } else {
                                strValueOf = "--";
                            }
                        }
                        try {
                            Intent intentRegisterReceiver = registerReceiver(null, new IntentFilter("android.intent.action.BATTERY_CHANGED"));
                            strValueOf2 = (intentRegisterReceiver == null || (intExtra = intentRegisterReceiver.getIntExtra("temperature", -1)) <= 0) ? "--" : String.valueOf(Math.round(intExtra / 10.0f));
                        } catch (Throwable th) {
                            Trace.swallow("HudService:346", th);
                            strValueOf2 = "--";
                        }
                        try {
                            ActivityManager activityManager = (ActivityManager) getSystemService("activity");
                            ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
                            activityManager.getMemoryInfo(memoryInfo);
                            str2 = String.format(Locale.US, "%.1f GB free", Double.valueOf(memoryInfo.availMem / 1.073741824E9d));
                        } catch (Throwable th2) {
                            Trace.swallow("HudService:353", th2);
                        }
                        final String str3 = (z2 ? BuildConfig.FLAVOR : "FPS  " + strValueOf + "\n") + strValueOf2 + "°C\n" + str2;
                        final TextView textView = this.panelText;
                        if (textView != null) {
                            new Handler(getMainLooper()).post(new Runnable() { // from class: com.tb.factoryreset.HudService$$ExternalSyntheticLambda11
                                @Override // java.lang.Runnable
                                public final void run() {
                                    textView.setText(str3);
                                }
                            });
                        }
                    }
                    try {
                        Thread.sleep(this.panelView == null ? 5000L : 3000L);
                    } catch (InterruptedException e) {
                        return;
                    }
                } else {
                    try {
                        Thread.sleep(10000L);
                    } catch (InterruptedException e2) {
                        return;
                    }
                }
            } catch (Throwable th3) {
                Trace.swallow("HudService:358", th3);
            }
        }
    }

    static class Cross extends View {
        int cColor;
        float cR;
        int cStyle;
        private final Paint paint;

        Cross(Context context) {
            super(context);
            this.paint = new Paint(1);
            this.cStyle = 1;
            this.cColor = -16711936;
            this.cR = 20.0f;
            this.paint.setStyle(Paint.Style.STROKE);
            this.paint.setStrokeWidth(2.0f);
            sync(context);
        }

        void sync(Context context) {
            HudService hudService = (HudService) context;
            int iCrossStyle = HudService.crossStyle(hudService);
            int i = HudService.crossFollow(hudService) ? Theme.palette(hudService, true).acc : HudService.COLORS[HudService.crossColor(hudService)];
            float fDp = hudService.dp(HudService.crossSize(hudService));
            if (iCrossStyle != this.cStyle || i != this.cColor || fDp != this.cR) {
                this.cStyle = iCrossStyle;
                this.cColor = i;
                this.cR = fDp;
                invalidate();
            }
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            int i = this.cStyle;
            this.paint.setColor(this.cColor);
            float width = getWidth() / 2.0f;
            float height = getHeight() / 2.0f;
            float f = this.cR;
            this.paint.setStrokeWidth(Math.max(2.0f, f / 7.0f));
            if (i == 0) {
                this.paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(width, height, Math.max(3.0f, f / 3.0f), this.paint);
                return;
            }
            if (i == 1) {
                this.paint.setStyle(Paint.Style.STROKE);
                float f2 = f / 3.0f;
                canvas.drawLine(width - f, height, width - f2, height, this.paint);
                canvas.drawLine(width + f2, height, width + f, height, this.paint);
                canvas.drawLine(width, height - f, width, height - f2, this.paint);
                canvas.drawLine(width, height + f2, width, height + f, this.paint);
                return;
            }
            if (i == 2) {
                this.paint.setStyle(Paint.Style.STROKE);
                canvas.drawCircle(width, height, 0.75f * f, this.paint);
                float f3 = f / 3.0f;
                canvas.drawLine(width, height - f3, width, height + f3, this.paint);
                return;
            }
            if (i == 3) {
                this.paint.setStyle(Paint.Style.STROKE);
                float f4 = 0.7f * f;
                float f5 = width - f4;
                float f6 = height - f4;
                canvas.drawLine(f5, f6, width + f4, f6, this.paint);
                canvas.drawLine(width, f6, width, height + (f * 0.5f), this.paint);
                return;
            }
            this.paint.setStyle(Paint.Style.STROKE);
            float f7 = f * 0.8f;
            float f8 = height + (0.2f * f);
            float f9 = height - (0.7f * f);
            canvas.drawLine(width - f7, f8, width, f9, this.paint);
            canvas.drawLine(width, f9, width + f7, f8, this.paint);
            this.paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(width, (0.55f * f) + height, Math.max(2.0f, f / 6.0f), this.paint);
        }
    }

    static class Guides extends View {
        private final Paint paint;

        Guides(Context context) {
            super(context);
            this.paint = new Paint(1);
            this.paint.setColor(1090519039);
            this.paint.setStrokeWidth(2.0f);
            this.paint.setStyle(Paint.Style.STROKE);
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            int width = getWidth();
            float f = width;
            float f2 = f / 3.0f;
            float height = getHeight();
            canvas.drawLine(f2, 0.0f, f2, height, this.paint);
            float f3 = (width * 2) / 3.0f;
            canvas.drawLine(f3, 0.0f, f3, height, this.paint);
            float f4 = height / 2.0f;
            canvas.drawLine(0.0f, f4, f, f4, this.paint);
        }
    }
}
