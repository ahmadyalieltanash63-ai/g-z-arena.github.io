package com.tb.factoryreset;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * The cleaning animation. While a cleaning button works, a rocket sits in the middle of the screen
 * and flies away when the work is done, the way an Infinix phone shows a clean-up.
 *
 * It is an overlay only: it never opens the app and never opens the drawer, and it never takes a
 * touch (FLAG_NOT_TOUCHABLE), so the game under it keeps every press. It removes itself when the
 * work ends, including when the work throws, and on its own after 45 seconds in case the caller
 * never comes back.
 */
public class Rocket {

  private static final Handler H = new Handler(Looper.getMainLooper());
  private static WindowManager wm;
  private static FrameLayout box;
  private static TextView label;
  private static Art art;
  private static boolean showing;

  private static final Runnable SAFETY = new Runnable() {
    @Override public void run() {
      Activator.log("Cleaning animation removed itself after 45 seconds without a result.");
      remove();
    }
  };

  private static final Runnable FLY = new Runnable() {
    @Override public void run() {
      if (box == null) return;
      box.animate().cancel();
      box.animate().translationY(-dp(260)).alpha(0f).setDuration(340).withEndAction(new Runnable() {
        @Override public void run() { remove(); }
      }).start();
    }
  };

  private Rocket() {}

  /** Shows the rocket with a short line under it. False when the phone does not allow drawing over other apps. */
  public static boolean show(Context ctx, String line) {
    Context c = ctx;
    try { Context a = ctx.getApplicationContext(); if (a != null) c = a; } catch (Throwable ignored) { Trace.swallow("Rocket.show", ignored); }
    final Context fc = c;
    boolean allowed;
    try { allowed = Settings.canDrawOverlays(fc); } catch (Throwable e) { allowed = false; }
    if (!allowed) {
      Activator.log("Cleaning animation not shown: the app may not draw over other apps.");
      return false;
    }
    final String t = line == null || line.trim().isEmpty() ? "Cleaning" : line.trim();
    H.post(new Runnable() {
      @Override public void run() {
        try { build(fc, t); }
        catch (Throwable e) { Activator.log("Cleaning animation failed: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage())); }
      }
    });
    return true;
  }

  /** The work is done. The line says what came back, the rocket waits a moment so it can be read, then flies away. */
  public static void finish(final String line) {
    H.post(new Runnable() {
      @Override public void run() {
        if (!showing) return;
        String t = line == null ? "" : line.trim();
        try { if (!t.isEmpty() && label != null) label.setText(t); } catch (Throwable ignored) { Trace.swallow("Rocket.finish", ignored); }
        H.removeCallbacks(FLY);
        H.postDelayed(FLY, t.isEmpty() ? 250 : 1600);
      }
    });
  }

  public static void finish() { finish(null); }

  public static boolean visible() { return showing; }

  private static void build(Context c, String t) {
    if (showing) { if (label != null) label.setText(t); return; }
    wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
    if (wm == null) return;
    int d = (int) c.getResources().getDisplayMetrics().density;
    int size = 170 * d;
    box = new FrameLayout(c);
    art = new Art(c);
    FrameLayout.LayoutParams ap = new FrameLayout.LayoutParams(size, size, Gravity.CENTER_HORIZONTAL | Gravity.TOP);
    box.addView(art, ap);
    label = new TextView(c);
    label.setText(t);
    label.setTextColor(0xFFFFFFFF);
    label.setTextSize(13);
    label.setTypeface(Typeface.DEFAULT_BOLD);
    label.setGravity(Gravity.CENTER);
    label.setMaxWidth(250 * d);
    GradientDrawable g = new GradientDrawable();
    g.setColor(0xF00B1220);
    g.setCornerRadius(14 * d);
    g.setStroke(Math.max(1, d), 0x6638BDF8);
    label.setBackground(g);
    label.setPadding(12 * d, 6 * d, 12 * d, 6 * d);
    FrameLayout.LayoutParams lp2 = new FrameLayout.LayoutParams(
      FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
      Gravity.CENTER_HORIZONTAL | Gravity.TOP);
    lp2.topMargin = size - 8 * d;
    box.addView(label, lp2);
    WindowManager.LayoutParams wlp = new WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
      Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
      PixelFormat.TRANSLUCENT);
    wlp.gravity = Gravity.CENTER;
    try {
      wm.addView(box, wlp);
    } catch (Throwable e) {
      Activator.log("Cleaning animation could not be added: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage()));
      box = null; label = null; art = null;
      return;
    }
    showing = true;
    H.removeCallbacks(SAFETY);
    H.postDelayed(SAFETY, 45000);
  }

  private static void remove() {
    H.removeCallbacks(SAFETY);
    H.removeCallbacks(FLY);
    try { if (box != null && box.getParent() != null && wm != null) wm.removeView(box); } catch (Throwable e) { Trace.swallow("Rocket.remove", e); }
    box = null; label = null; art = null; showing = false;
  }

  private static int dp(int v) {
    try { return (int) (v * android.content.res.Resources.getSystem().getDisplayMetrics().density); } catch (Throwable e) { return v; }
  }

  /** The rocket itself. Nothing here is a picture file: it is drawn, so the app carries no extra asset. */
  static final class Art extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private float phase;
    private final Runnable tick = new Runnable() {
      @Override public void run() { phase += 0.035f; if (phase > 900f) phase = 0f; invalidate(); postOnAnimation(this); }
    };

    Art(Context c) { super(c); }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); postOnAnimation(tick); }

    @Override protected void onDetachedFromWindow() { removeCallbacks(tick); super.onDetachedFromWindow(); }

    @Override protected void onDraw(Canvas cv) {
      int w = getWidth(), h = getHeight();
      float cx = w / 2f, cy = h / 2f;
      float R = Math.min(w, h) / 2f;
      p.setStyle(Paint.Style.FILL);
      p.setColor(0xE60B1220);
      cv.drawCircle(cx, cy, R, p);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(Math.max(2f, R * 0.03f));
      p.setColor(0x8038BDF8);
      cv.drawCircle(cx, cy, R - R * 0.02f, p);
      p.setStyle(Paint.Style.FILL);
      float bob = (float) Math.sin(phase * 3.1f) * R * 0.05f;
      cv.save();
      cv.translate(cx, cy + bob);
      float s = R / 85f;
      cv.scale(s, s);
      float flick = 1f + (float) Math.sin(phase * 9f) * 0.18f;
      p.setColor(0xFFFFB020);
      path.reset();
      path.moveTo(-13, 22); path.lineTo(13, 22); path.lineTo(0, 22 + 30 * flick); path.close();
      cv.drawPath(path, p);
      p.setColor(0xFFFFE066);
      path.reset();
      path.moveTo(-7, 22); path.lineTo(7, 22); path.lineTo(0, 22 + 17 * flick); path.close();
      cv.drawPath(path, p);
      p.setColor(0xFF3B82F6);
      path.reset(); path.moveTo(-16, -2); path.lineTo(-30, 24); path.lineTo(-16, 20); path.close(); cv.drawPath(path, p);
      path.reset(); path.moveTo(16, -2); path.lineTo(30, 24); path.lineTo(16, 20); path.close(); cv.drawPath(path, p);
      p.setColor(0xFFEAF2FF);
      path.reset();
      path.moveTo(0, -56);
      path.cubicTo(17, -34, 18, -12, 18, 22);
      path.lineTo(-18, 22);
      path.cubicTo(-18, -12, -17, -34, 0, -56);
      path.close();
      cv.drawPath(path, p);
      p.setColor(0xFF0B1220);
      cv.drawCircle(0, -14, 11, p);
      p.setColor(0xFF38BDF8);
      cv.drawCircle(0, -14, 8, p);
      p.setColor(0x66FFFFFF);
      cv.drawCircle(-3, -17, 3, p);
      p.setColor(0xCCFFD27F);
      for (int i = 0; i < 3; i++) {
        float t = (phase * 2.4f + i * 0.33f) % 1f;
        cv.drawCircle((i - 1) * 7, 24 + t * 40, 3.4f * (1f - t * 0.7f), p);
      }
      cv.restore();
    }
  }
}
