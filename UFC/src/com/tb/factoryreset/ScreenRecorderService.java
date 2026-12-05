package com.tb.factoryreset;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.MediaRecorder;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Screen recording with Android's own consent (MediaProjection). The user taps Start, Android shows
 * its "start recording" dialog, and only then does this service run. It runs as a foreground service
 * with a notification that has a Stop button, and the file is saved with MediaStore in Movies/TAB.
 * Nothing is reported as saved until the file was reopened and its size read back.
 * Video only: no microphone is used and the phone's game sound is not captured.
 */
public class ScreenRecorderService extends Service {
  static final String ACTION_START = "com.tb.factoryreset.REC_START";
  static final String ACTION_STOP = "com.tb.factoryreset.REC_STOP";
  static final String CHANNEL = "screen_rec";
  static final int NOTIF = 4107;

  static volatile boolean RECORDING = false;
  /** What happened last, in plain words. The app shows it in the recorder card. */
  static volatile String last = "Nothing recorded yet.";
  static volatile Uri lastUri = null;
  /** Result of the Android consent dialog, handed over by MainActivity. */
  static volatile Intent pendingData;
  static volatile int pendingCode;

  private MediaProjection projection;
  private MediaRecorder recorder;
  private VirtualDisplay display;
  private Uri outUri;
  private ParcelFileDescriptor outFd;
  private long startedAt;
  private String name = "";
  private final Handler main = new Handler(Looper.getMainLooper());

  @Override public IBinder onBind(Intent i) { return null; }

  @Override public int onStartCommand(Intent intent, int flags, int startId) {
    String act = intent == null ? null : intent.getAction();
    if (ACTION_STOP.equals(act)) { stopRecording("Stopped from the notification or the app."); return START_NOT_STICKY; }
    // Any start request promises a foreground notification within seconds, so it is posted before anything else is checked.
    startFg();
    if (!ACTION_START.equals(act)) { stopForegroundAndSelf(); return START_NOT_STICKY; }
    if (RECORDING) return START_NOT_STICKY;
    Intent data = pendingData;
    int code = pendingCode;
    pendingData = null;
    if (data == null) { fail("Android's recording dialog gave no permission data, so nothing was recorded."); return START_NOT_STICKY; }
    try {
      MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
      projection = mpm.getMediaProjection(code, data);
      if (projection == null) { fail("Android returned no projection for that permission."); return START_NOT_STICKY; }
      projection.registerCallback(new MediaProjection.Callback() {
        @Override public void onStop() { main.post(() -> { if (RECORDING) stopRecording("Android ended the recording (the system stopped the screen capture)."); }); }
      }, main);
      int[] sz = Wallpaper.screenSize(this);
      int w = sz[0] & ~1, h = sz[1] & ~1;
      int dpi = getResources().getDisplayMetrics().densityDpi;
      String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
      name = "TAB_REC_" + ts + ".mp4";
      ContentValues cv = new ContentValues();
      cv.put(MediaStore.Video.Media.DISPLAY_NAME, name);
      cv.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
      cv.put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/TAB");
      cv.put(MediaStore.Video.Media.IS_PENDING, 1);
      ContentResolver cr = getContentResolver();
      outUri = cr.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cv);
      if (outUri == null) { fail("MediaStore refused to create the file in Movies/TAB."); return START_NOT_STICKY; }
      outFd = cr.openFileDescriptor(outUri, "w");
      recorder = new MediaRecorder(this);
      recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
      recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
      recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
      recorder.setVideoSize(w, h);
      recorder.setVideoFrameRate(60);
      recorder.setVideoEncodingBitRate(16_000_000);
      recorder.setOutputFile(outFd.getFileDescriptor());
      recorder.prepare();
      display = projection.createVirtualDisplay("TAB-rec", w, h, dpi,
        DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, recorder.getSurface(), null, null);
      recorder.start();
      startedAt = System.currentTimeMillis();
      RECORDING = true;
      last = "Recording " + w + "x" + h + " at 60 fps to Movies/TAB/" + name + ". Stop it from the notification or the app.";
      Activator.log("Screen recording started: " + last);
    } catch (Throwable e) {
      fail("Could not start: " + e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage()));
    }
    return START_NOT_STICKY;
  }

  private void startFg() {
    NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
    nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Screen recording", NotificationManager.IMPORTANCE_LOW));
    PendingIntent stop = PendingIntent.getService(this, 21, new Intent(this, ScreenRecorderService.class).setAction(ACTION_STOP),
      PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    PendingIntent open = PendingIntent.getActivity(this, 22, new Intent(this, MainActivity.class),
      PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    Notification n = new Notification.Builder(this, CHANNEL)
      .setSmallIcon(android.R.drawable.ic_media_play)
      .setContentTitle("Recording the screen")
      .setContentText("Tap STOP to finish and save.")
      .setContentIntent(open)
      .setOngoing(true)
      .setUsesChronometer(true)
      .addAction(new Notification.Action.Builder(null, "STOP", stop).build())
      .build();
    try {
      if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIF, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
      else startForeground(NOTIF, n);
    } catch (Throwable e) { Activator.log("Recorder notification failed: " + e); }
  }

  private void fail(String why) {
    RECORDING = false;
    last = "Not recorded: " + why;
    Activator.log("Screen recording: " + last);
    cleanup(true);
    stopForegroundAndSelf();
  }

  private void stopRecording(String why) {
    if (!RECORDING) { stopForegroundAndSelf(); return; }
    RECORDING = false;
    long secs = (System.currentTimeMillis() - startedAt) / 1000;
    String problem = null;
    try { recorder.stop(); } catch (Throwable e) { problem = "the recorder refused to finish: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage()); }
    cleanup(false);
    if (outUri != null) {
      long size = -1;
      try {
        ContentValues cv = new ContentValues();
        cv.put(MediaStore.Video.Media.IS_PENDING, 0);
        getContentResolver().update(outUri, cv, null, null);
        try (ParcelFileDescriptor p = getContentResolver().openFileDescriptor(outUri, "r")) { size = p.getStatSize(); }
      } catch (Throwable e) { if (problem == null) problem = "could not publish the file: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage()); }
      if (problem == null && size > 0) {
        lastUri = outUri;
        last = "Saved: Movies/TAB/" + name + " (" + (size / 1024) + " KB, about " + secs + " s). " + why;
      } else {
        try { getContentResolver().delete(outUri, null, null); } catch (Throwable ignored) { Trace.swallow("ScreenRecorderService:165", ignored); }
        last = "NOT saved (" + (problem == null ? "the file was empty" : problem) + "). " + why;
      }
    }
    Activator.log("Screen recording: " + last);
    stopForegroundAndSelf();
  }

  private void cleanup(boolean deleteFile) {
    try { if (display != null) display.release(); } catch (Throwable ignored) { Trace.swallow("ScreenRecorderService:174", ignored); }
    try { if (recorder != null) recorder.release(); } catch (Throwable ignored) { Trace.swallow("ScreenRecorderService:175", ignored); }
    try { if (projection != null) projection.stop(); } catch (Throwable ignored) { Trace.swallow("ScreenRecorderService:176", ignored); }
    try { if (outFd != null) outFd.close(); } catch (Throwable ignored) { Trace.swallow("ScreenRecorderService:177", ignored); }
    if (deleteFile && outUri != null) { try { getContentResolver().delete(outUri, null, null); } catch (Throwable ignored) { Trace.swallow("ScreenRecorderService:178", ignored); } }
    display = null; recorder = null; projection = null; outFd = null;
  }

  private void stopForegroundAndSelf() {
    try { stopForeground(STOP_FOREGROUND_REMOVE); } catch (Throwable ignored) { Trace.swallow("ScreenRecorderService:183", ignored); }
    stopSelf();
  }

  @Override public void onDestroy() {
    if (RECORDING) stopRecording("The service was closed.");
    super.onDestroy();
  }
}
