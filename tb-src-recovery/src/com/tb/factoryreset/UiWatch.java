package com.tb.factoryreset;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

/* JADX INFO: loaded from: classes.dex */
final class UiWatch {
    private static final long LIMIT_MS = 2000;
    private static volatile boolean started = false;
    private static volatile long lastBeat = SystemClock.uptimeMillis();
    private static volatile long stuckSince = 0;

    private UiWatch() {
    }

    static void start() {
        if (started) {
            return;
        }
        started = true;
        final Handler handler = new Handler(Looper.getMainLooper());
        final Runnable runnable = new Runnable() { // from class: com.tb.factoryreset.UiWatch$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                UiWatch.lastBeat = SystemClock.uptimeMillis();
            }
        };
        handler.post(runnable);
        Thread thread = new Thread(new Runnable() { // from class: com.tb.factoryreset.UiWatch$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                UiWatch.lambda$start$1(handler, runnable);
            }
        }, "ui-watch");
        thread.setDaemon(true);
        thread.start();
    }

    static /* synthetic */ void lambda$start$1(Handler handler, Runnable runnable) {
        while (true) {
            try {
                Thread.sleep(1000L);
                try {
                    long jUptimeMillis = SystemClock.uptimeMillis();
                    long j = jUptimeMillis - lastBeat;
                    if (j > LIMIT_MS) {
                        if (stuckSince == 0) {
                            stuckSince = jUptimeMillis;
                            note("The screen stopped answering for " + (j / 1000) + " s. What was running: " + where());
                        }
                    } else if (stuckSince != 0) {
                        note("The screen answered again after " + ((jUptimeMillis - stuckSince) / 1000) + " s.");
                        stuckSince = 0L;
                    }
                    handler.post(runnable);
                } catch (Throwable th) {
                    Trace.swallow("uiwatch", th);
                }
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    private static void note(final String str) {
        try {
            new Thread(new Runnable() { // from class: com.tb.factoryreset.UiWatch$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    Activator.log(str);
                }
            }, "ui-watch-log").start();
        } catch (Throwable th) {
        }
    }

    private static String where() {
        try {
            StackTraceElement[] stackTrace = Looper.getMainLooper().getThread().getStackTrace();
            StringBuilder sb = new StringBuilder();
            int i = 0;
            for (StackTraceElement stackTraceElement : stackTrace) {
                String className = stackTraceElement.getClassName();
                if (className.startsWith("com.tb.factoryreset") && !className.equals("com.tb.factoryreset.UiWatch")) {
                    if (i > 0) {
                        sb.append(" < ");
                    }
                    sb.append(stackTraceElement.getMethodName()).append(':').append(stackTraceElement.getLineNumber());
                    i++;
                    if (i >= 6) {
                        break;
                    }
                }
            }
            return sb.length() == 0 ? "(inside Android, no app frame)" : sb.toString();
        } catch (Throwable th) {
            return "(the stack could not be read)";
        }
    }
}
