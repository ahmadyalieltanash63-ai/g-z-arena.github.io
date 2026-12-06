package com.tb.factoryreset;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.res.AssetManager;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Locale;
import org.bouncycastle.asn1.x509.DisplayText;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
public class FaithReceiver extends BroadcastReceiver {
    static final String CHANNEL = "faith";
    static final String CLIP = "salawat.mp3";
    static final String SALAWAT = "Peace and blessings be upon the Prophet Muhammad";

    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        try {
            if (!Faith.isMuslim(context)) {
                Reminder.cancelAll(context);
                return;
            }
            String action = intent.getAction();
            if (!"com.tb.factoryreset.FAITH_PRAYER".equals(action)) {
                if ("com.tb.factoryreset.FAITH_TICK".equals(action)) {
                    speak(context);
                    Reminder.reschedule(context);
                    return;
                } else {
                    Reminder.reschedule(context);
                    return;
                }
            }
            int i = 0;
            int intExtra = intent.getIntExtra("prayer", 0);
            if (intExtra >= 0 && intExtra <= 4) {
                i = intExtra;
            }
            notify(context, i + 100, "It is time for " + Prayer.NAMES[i], Prayer.NAMES[i] + " - the prayer time has come.");
            Reminder.reschedule(context);
        } catch (Throwable th) {
            android.util.Log.w("FaithReceiver", "alarm failed: " + String.valueOf(th));
        }
    }

    /* JADX WARN: Code duplicated, block: B:53:0x0092 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    static void speak(final Context context) {
        Throwable th = null;
        boolean z;
        try {
            AssetManager assets = context.getAssets();
            File file = new File(context.getCacheDir(), CLIP);
            try {
                assets.open(CLIP).close();
                z = true;
            } catch (Throwable thc) {
                Trace.swallow("FaithReceiver:58", thc);
                z = false;
            }
            if (z) {
                if (!file.isFile() || file.length() == 0) {
                    InputStream inputStreamOpen = assets.open(CLIP);
                    try {
                        FileOutputStream fileOutputStream = new FileOutputStream(file);
                        try {
                            byte[] bArr = new byte[65536];
                            while (true) {
                                int i = inputStreamOpen.read(bArr);
                                if (i <= 0) {
                                    break;
                                } else {
                                    fileOutputStream.write(bArr, 0, i);
                                }
                                if (inputStreamOpen != null) {
                                    try {
                                        inputStreamOpen.close();
                                    } catch (Throwable th2) {
                                        th.addSuppressed(th2);
                                    }
                                }
                                throw th;
                            }
                            fileOutputStream.close();
                            if (inputStreamOpen != null) {
                                inputStreamOpen.close();
                            }
                        } catch (Throwable th3) {
                            try {
                                fileOutputStream.close();
                            } catch (Throwable th4) {
                                th3.addSuppressed(th4);
                            }
                            throw th3;
                        }
                    } catch (Throwable th5) {
                        if (inputStreamOpen != null) {
                            inputStreamOpen.close();
                        }
                        throw th5;
                    }
                }
                if (file.isFile() && file.length() > 0) {
                    MediaPlayer mediaPlayer = new MediaPlayer();
                    mediaPlayer.setDataSource(file.getAbsolutePath());
                    mediaPlayer.setOnCompletionListener(new MediaPlayer.OnCompletionListener() { // from class: com.tb.factoryreset.FaithReceiver$$ExternalSyntheticLambda1
                        @Override // android.media.MediaPlayer.OnCompletionListener
                        public final void onCompletion(MediaPlayer mediaPlayer2) {
                            FaithReceiver.lambda$speak$0(mediaPlayer2);
                        }
                    });
                    mediaPlayer.prepare();
                    mediaPlayer.start();
                    notify(context, DisplayText.DISPLAY_TEXT_MAXIMUM_SIZE, SALAWAT, BuildConfig.FLAVOR);
                    return;
                }
            }
            final TextToSpeech[] textToSpeechArr = new TextToSpeech[1];
            final Handler handler = new Handler(Looper.getMainLooper());
            textToSpeechArr[0] = new TextToSpeech(context, new TextToSpeech.OnInitListener() { // from class: com.tb.factoryreset.FaithReceiver$$ExternalSyntheticLambda2
                @Override // android.speech.tts.TextToSpeech.OnInitListener
                public final void onInit(int i2) {
                    FaithReceiver.lambda$speak$2(context, textToSpeechArr, handler, i2);
                }
            });
            notify(context, DisplayText.DISPLAY_TEXT_MAXIMUM_SIZE, SALAWAT, BuildConfig.FLAVOR);
        } catch (Throwable th6) {
            notify(context, DisplayText.DISPLAY_TEXT_MAXIMUM_SIZE, SALAWAT, BuildConfig.FLAVOR);
        }
    }

    static /* synthetic */ void lambda$speak$0(MediaPlayer mediaPlayer) {
        try {
            mediaPlayer.release();
        } catch (Throwable th) {
            Trace.swallow("FaithReceiver:71", th);
        }
    }

    static /* synthetic */ void lambda$speak$2(Context context, final TextToSpeech[] textToSpeechArr, Handler handler, int i) {
        try {
            if (i != 0) {
                notify(context, DisplayText.DISPLAY_TEXT_MAXIMUM_SIZE, SALAWAT, BuildConfig.FLAVOR);
                return;
            }
            textToSpeechArr[0].setLanguage(new Locale("ar"));
            textToSpeechArr[0].speak(SALAWAT, 0, null, "salawat");
            handler.postDelayed(new Runnable() { // from class: com.tb.factoryreset.FaithReceiver$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    FaithReceiver.lambda$speak$1(textToSpeechArr);
                }
            }, 15000L);
        } catch (Throwable th) {
            notify(context, DisplayText.DISPLAY_TEXT_MAXIMUM_SIZE, SALAWAT, BuildConfig.FLAVOR);
        }
    }

    static /* synthetic */ void lambda$speak$1(TextToSpeech[] textToSpeechArr) {
        try {
            textToSpeechArr[0].shutdown();
        } catch (Throwable th) {
            Trace.swallow("FaithReceiver:85", th);
        }
    }

    static void notify(Context context, int i, String str, String str2) {
        try {
            NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
            if (notificationManager == null) {
                return;
            }
            NotificationChannel notificationChannel = new NotificationChannel(CHANNEL, "Prayer and salawat", 4);
            notificationChannel.setDescription("Prayer-time reminders and the salawat every three hours");
            notificationManager.createNotificationChannel(notificationChannel);
            Intent intent = new Intent(context, (Class<?>) MainActivity.class);
            intent.setFlags(335544320);
            PendingIntent activity = PendingIntent.getActivity(context, i + 900, intent, 201326592);
            Notification.Builder builder = new Notification.Builder(context, CHANNEL);
            builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle(str).setAutoCancel(true).setContentIntent(activity);
            if (str2 != null && !str2.isEmpty()) {
                builder.setContentText(str2);
            }
            notificationManager.notify(i, builder.build());
        } catch (Throwable th) {
            android.util.Log.w("FaithReceiver", "notification failed: " + String.valueOf(th));
        }
    }
}
