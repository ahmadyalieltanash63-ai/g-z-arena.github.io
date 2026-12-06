package com.tb.factoryreset;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
public class Rocket {
    private static Art art;
    private static FrameLayout box;
    private static TextView label;
    private static boolean showing;
    private static WindowManager wm;
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static final Runnable SAFETY = new Runnable() { // from class: com.tb.factoryreset.Rocket.1
        @Override // java.lang.Runnable
        public void run() {
            Activator.log("Cleaning animation removed itself after 45 seconds without a result.");
            Rocket.remove();
        }
    };
    private static final Runnable FLY = new Runnable() { // from class: com.tb.factoryreset.Rocket.2
        @Override // java.lang.Runnable
        public void run() {
            if (Rocket.box == null) {
                return;
            }
            Rocket.box.animate().cancel();
            Rocket.box.animate().translationY(-Rocket.dp(260)).alpha(0.0f).setDuration(340L).withEndAction(new Runnable() { // from class: com.tb.factoryreset.Rocket.2.1
                @Override // java.lang.Runnable
                public void run() {
                    Rocket.remove();
                }
            }).start();
        }
    };

    private Rocket() {
    }

    public static boolean show(final Context context, String str) {
        boolean zCanDrawOverlays;
        try {
            Context applicationContext = context.getApplicationContext();
            if (applicationContext != null) {
                context = applicationContext;
            }
        } catch (Throwable th) {
            Trace.swallow("Rocket.show", th);
        }
        try {
            zCanDrawOverlays = Settings.canDrawOverlays(context);
        } catch (Throwable th2) {
            zCanDrawOverlays = false;
        }
        if (!zCanDrawOverlays) {
            Activator.log("Cleaning animation not shown: the app may not draw over other apps.");
            return false;
        }
        final String strTrim = (str == null || str.trim().isEmpty()) ? "Cleaning" : str.trim();
        H.post(new Runnable() { // from class: com.tb.factoryreset.Rocket.3
            @Override // java.lang.Runnable
            public void run() {
                String str2;
                try {
                    Rocket.build(context, strTrim);
                } catch (Throwable th3) {
                    String simpleName = th3.getClass().getSimpleName();
                    if (th3.getMessage() == null) {
                        str2 = BuildConfig.FLAVOR;
                    } else {
                        str2 = " - " + th3.getMessage();
                    }
                    Activator.log("Cleaning animation failed: " + simpleName + str2);
                }
            }
        });
        return true;
    }

    public static void finish(final String str) {
        H.post(new Runnable() { // from class: com.tb.factoryreset.Rocket.4
            @Override // java.lang.Runnable
            public void run() {
                if (Rocket.showing) {
                    String strTrim = str == null ? BuildConfig.FLAVOR : str.trim();
                    try {
                        if (!strTrim.isEmpty() && Rocket.label != null) {
                            Rocket.label.setText(strTrim);
                        }
                    } catch (Throwable th) {
                        Trace.swallow("Rocket.finish", th);
                    }
                    Rocket.H.removeCallbacks(Rocket.FLY);
                    Rocket.H.postDelayed(Rocket.FLY, strTrim.isEmpty() ? 250L : 1600L);
                }
            }
        });
    }

    public static void finish() {
        finish(null);
    }

    public static boolean visible() {
        return showing;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void build(Context context, String str) {
        String str2;
        if (showing) {
            if (label != null) {
                label.setText(str);
                return;
            }
            return;
        }
        wm = (WindowManager) context.getSystemService("window");
        if (wm == null) {
            return;
        }
        int i = (int) context.getResources().getDisplayMetrics().density;
        int i2 = i * 170;
        box = new FrameLayout(context);
        art = new Art(context);
        box.addView(art, new FrameLayout.LayoutParams(i2, i2, 49));
        label = new TextView(context);
        label.setText(str);
        label.setTextColor(-1);
        label.setTextSize(13.0f);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setGravity(17);
        label.setMaxWidth(i * 250);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(-267709920);
        gradientDrawable.setCornerRadius(i * 14);
        gradientDrawable.setStroke(Math.max(1, i), 1714994680);
        label.setBackground(gradientDrawable);
        int i3 = i * 12;
        int i4 = i * 6;
        label.setPadding(i3, i4, i3, i4);
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2, 49);
        layoutParams.topMargin = i2 - (i * 8);
        box.addView(label, layoutParams);
        WindowManager.LayoutParams layoutParams2 = new WindowManager.LayoutParams(-2, -2, 2038, 792, -3);
        layoutParams2.gravity = 17;
        try {
            wm.addView(box, layoutParams2);
            showing = true;
            H.removeCallbacks(SAFETY);
            H.postDelayed(SAFETY, 45000L);
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str2 = BuildConfig.FLAVOR;
            } else {
                str2 = " - " + th.getMessage();
            }
            Activator.log("Cleaning animation could not be added: " + simpleName + str2);
            box = null;
            label = null;
            art = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void remove() {
        H.removeCallbacks(SAFETY);
        H.removeCallbacks(FLY);
        try {
            if (box != null && box.getParent() != null && wm != null) {
                wm.removeView(box);
            }
        } catch (Throwable th) {
            Trace.swallow("Rocket.remove", th);
        }
        box = null;
        label = null;
        art = null;
        showing = false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int dp(int i) {
        try {
            return (int) (i * Resources.getSystem().getDisplayMetrics().density);
        } catch (Throwable th) {
            return i;
        }
    }

    static final class Art extends View {
        private final Paint p;
        private final Path path;
        private float phase;
        private final Runnable tick;

        Art(Context context) {
            super(context);
            this.p = new Paint(1);
            this.path = new Path();
            this.tick = new Runnable() { // from class: com.tb.factoryreset.Rocket.Art.1
                @Override // java.lang.Runnable
                public void run() {
                    Art.this.phase += 0.035f;
                    if (Art.this.phase > 900.0f) {
                        Art.this.phase = 0.0f;
                    }
                    Art.this.invalidate();
                    Art.this.postOnAnimation(this);
                }
            };
        }

        @Override // android.view.View
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            postOnAnimation(this.tick);
        }

        @Override // android.view.View
        protected void onDetachedFromWindow() {
            removeCallbacks(this.tick);
            super.onDetachedFromWindow();
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            int width = getWidth();
            int height = getHeight();
            float f = width / 2.0f;
            float f2 = height / 2.0f;
            float fMin = Math.min(width, height) / 2.0f;
            this.p.setStyle(Paint.Style.FILL);
            this.p.setColor(-435482080);
            canvas.drawCircle(f, f2, fMin, this.p);
            this.p.setStyle(Paint.Style.STROKE);
            this.p.setStrokeWidth(Math.max(2.0f, 0.03f * fMin));
            this.p.setColor(-2143765000);
            canvas.drawCircle(f, f2, fMin - (0.02f * fMin), this.p);
            this.p.setStyle(Paint.Style.FILL);
            float fSin = ((float) Math.sin(this.phase * 3.1f)) * fMin * 0.05f;
            canvas.save();
            canvas.translate(f, f2 + fSin);
            float f3 = fMin / 85.0f;
            canvas.scale(f3, f3);
            float fSin2 = (((float) Math.sin(this.phase * 9.0f)) * 0.18f) + 1.0f;
            this.p.setColor(-20448);
            this.path.reset();
            this.path.moveTo(-13.0f, 22.0f);
            this.path.lineTo(13.0f, 22.0f);
            this.path.lineTo(0.0f, (fSin2 * 30.0f) + 22.0f);
            this.path.close();
            canvas.drawPath(this.path, this.p);
            this.p.setColor(-8090);
            this.path.reset();
            this.path.moveTo(-7.0f, 22.0f);
            this.path.lineTo(7.0f, 22.0f);
            this.path.lineTo(0.0f, (fSin2 * 17.0f) + 22.0f);
            this.path.close();
            canvas.drawPath(this.path, this.p);
            this.p.setColor(-12877066);
            this.path.reset();
            this.path.moveTo(-16.0f, -2.0f);
            this.path.lineTo(-30.0f, 24.0f);
            this.path.lineTo(-16.0f, 20.0f);
            this.path.close();
            canvas.drawPath(this.path, this.p);
            this.path.reset();
            this.path.moveTo(16.0f, -2.0f);
            this.path.lineTo(30.0f, 24.0f);
            this.path.lineTo(16.0f, 20.0f);
            this.path.close();
            canvas.drawPath(this.path, this.p);
            this.p.setColor(-1379585);
            this.path.reset();
            this.path.moveTo(0.0f, -56.0f);
            this.path.cubicTo(17.0f, -34.0f, 18.0f, -12.0f, 18.0f, 22.0f);
            this.path.lineTo(-18.0f, 22.0f);
            this.path.cubicTo(-18.0f, -12.0f, -17.0f, -34.0f, 0.0f, -56.0f);
            this.path.close();
            canvas.drawPath(this.path, this.p);
            this.p.setColor(-16051680);
            canvas.drawCircle(0.0f, -14.0f, 11.0f, this.p);
            this.p.setColor(-13058568);
            canvas.drawCircle(0.0f, -14.0f, 8.0f, this.p);
            this.p.setColor(1728053247);
            canvas.drawCircle(-3.0f, -17.0f, 3.0f, this.p);
            this.p.setColor(-855649665);
            for (int i = 0; i < 3; i++) {
                float f4 = ((this.phase * 2.4f) + (i * 0.33f)) % 1.0f;
                canvas.drawCircle((i - 1) * 7, (40.0f * f4) + 24.0f, (1.0f - (f4 * 0.7f)) * 3.4f, this.p);
            }
            canvas.restore();
        }
    }
}
