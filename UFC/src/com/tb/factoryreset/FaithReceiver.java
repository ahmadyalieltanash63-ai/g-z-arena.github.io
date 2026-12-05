package com.tb.factoryreset;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import java.util.Locale;

/**
 * Fires for the spoken salawat every three hours and for each prayer time. It does nothing at all
 * unless the answer is Muslim, and it puts the next alarm back each time it runs.
 */
public class FaithReceiver extends BroadcastReceiver {
  static final String CHANNEL = "faith";
  /** Put a recording at assets/salawat.mp3 and it replaces the voice; no rebuild of the app is needed beyond dropping the file in. */
  static final String CLIP = "salawat.mp3";
  static final String SALAWAT = "Peace and blessings be upon the Prophet Muhammad";

  @Override public void onReceive(final Context c, Intent in) {
    try {
      if (in == null) return;
      if (!Faith.isMuslim(c)) { Reminder.cancelAll(c); return; }
      final String action = in.getAction();
      if (Reminder.ACTION_PRAYER.equals(action)) {
        int i = in.getIntExtra("prayer", 0);
        if (i < 0 || i > 4) i = 0;
        notify(c, 100 + i, "It is time for " + Prayer.NAMES[i], Prayer.NAMES[i] + " - the prayer time has come.");
        Reminder.reschedule(c);
      } else if (Reminder.ACTION_TICK.equals(action)) {
        speak(c);
        Reminder.reschedule(c);
      } else {
        // A reboot or an update: put the alarms back and say nothing.
        Reminder.reschedule(c);
      }
    } catch (Throwable e) {
      Log.w("FaithReceiver", "alarm failed: " + e);
    }
  }

  /** Plays the bundled clip when it is there, otherwise the phone's own Arabic voice. */
  static void speak(final Context c) {
    try {
      android.content.res.AssetManager am = c.getAssets();
      // A compressed asset cannot be opened as a file descriptor, so the clip is copied out first
      // and played from the copy. The same trap silenced the set-up audio.
      java.io.File copy = new java.io.File(c.getCacheDir(), "salawat.mp3");
      boolean hasClip = false;
      try { java.io.InputStream in = am.open(CLIP); in.close(); hasClip = true; } catch (Throwable ignored) { Trace.swallow("FaithReceiver:58", ignored); }
      if (hasClip) {
        if (!copy.isFile() || copy.length() == 0) {
          try (java.io.InputStream in = am.open(CLIP);
               java.io.OutputStream out = new java.io.FileOutputStream(copy)) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
          }
        }
        if (copy.isFile() && copy.length() > 0) {
          final MediaPlayer mp = new MediaPlayer();
          mp.setDataSource(copy.getAbsolutePath());
          mp.setOnCompletionListener(m -> { try { m.release(); } catch (Throwable ignored) { Trace.swallow("FaithReceiver:71", ignored); } });
          mp.prepare();
          mp.start();
          notify(c, 200, SALAWAT, "");
          return;
        }
      }
      final TextToSpeech[] tts = new TextToSpeech[1];
      final Handler h = new Handler(Looper.getMainLooper());
      tts[0] = new TextToSpeech(c, status -> {
        try {
          if (status != TextToSpeech.SUCCESS) { notify(c, 200, SALAWAT, ""); return; }
          tts[0].setLanguage(new Locale("ar"));
          tts[0].speak(SALAWAT, TextToSpeech.QUEUE_FLUSH, null, "salawat");
          h.postDelayed(() -> { try { tts[0].shutdown(); } catch (Throwable ignored) { Trace.swallow("FaithReceiver:85", ignored); } }, 15000);
        } catch (Throwable e) { notify(c, 200, SALAWAT, ""); }
      });
      notify(c, 200, SALAWAT, "");
    } catch (Throwable e) {
      notify(c, 200, SALAWAT, "");
    }
  }

  static void notify(Context c, int id, String title, String body) {
    try {
      NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
      if (nm == null) return;
      if (Build.VERSION.SDK_INT >= 26) {
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Prayer and salawat", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Prayer-time reminders and the salawat every three hours");
        nm.createNotificationChannel(ch);
      }
      Intent open = new Intent(c, MainActivity.class);
      open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
      PendingIntent pi = PendingIntent.getActivity(c, 900 + id, open,
          PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
      Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c);
      b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
          .setContentTitle(title)
          .setAutoCancel(true)
          .setContentIntent(pi);
      if (body != null && !body.isEmpty()) b.setContentText(body);
      nm.notify(id, b.build());
    } catch (Throwable e) {
      Log.w("FaithReceiver", "notification failed: " + e);
    }
  }
}
