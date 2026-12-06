package com.tb.factoryreset;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.VideoView;

/* JADX INFO: loaded from: classes.dex */
public class WelcomeActivity extends Activity {
    private static final String K_SHOWN = "shown";
    private static final String PREFS = "welcome";
    private boolean closed;

    static boolean claim(Context context) {
        try {
            SharedPreferences sharedPreferences = context.getSharedPreferences(PREFS, 0);
            if (sharedPreferences.getBoolean(K_SHOWN, false)) {
                return false;
            }
            return sharedPreferences.edit().putBoolean(K_SHOWN, true).commit();
        } catch (Throwable th) {
            return false;
        }
    }

    static void maybeShow(Activity activity) {
        try {
            if (claim(activity)) {
                activity.startActivity(new Intent(activity, (Class<?>) WelcomeActivity.class));
                Activator.log("Welcome video: first launch, playing it once.");
            }
        } catch (Throwable th) {
            try {
                Activator.log("Welcome video could not start: " + th.getClass().getSimpleName());
            } catch (Throwable th2) {
                Trace.swallow("welcome.log", th2);
            }
        }
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        try {
            getWindow().addFlags(128);
            getWindow().setBackgroundDrawable(new ColorDrawable(-16777216));
            getWindow().setStatusBarColor(-16777216);
            getWindow().setNavigationBarColor(-16777216);
            FrameLayout frameLayout = new FrameLayout(this);
            frameLayout.setBackgroundColor(-16777216);
            VideoView videoView = new VideoView(this);
            FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-1, -1);
            layoutParams.gravity = 17;
            frameLayout.addView(videoView, layoutParams);
            final TextView textView = new TextView(this);
            textView.setText("Tap to skip");
            textView.setTextColor(-855638017);
            textView.setTextSize(13.0f);
            textView.setPadding(0, 0, 0, (int) (getResources().getDisplayMetrics().density * 36.0f));
            FrameLayout.LayoutParams layoutParams2 = new FrameLayout.LayoutParams(-2, -2);
            layoutParams2.gravity = 81;
            frameLayout.addView(textView, layoutParams2);
            textView.postDelayed(new Runnable() { // from class: com.tb.factoryreset.WelcomeActivity$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    textView.animate().alpha(0.0f).setDuration(400L).start();
                }
            }, 4000L);
            frameLayout.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.WelcomeActivity$$ExternalSyntheticLambda1
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    WelcomeActivity.this.lambda$onCreate$1(view);
                }
            });
            videoView.setOnClickListener(new View.OnClickListener() { // from class: com.tb.factoryreset.WelcomeActivity$$ExternalSyntheticLambda2
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    WelcomeActivity.this.lambda$onCreate$2(view);
                }
            });
            setContentView(frameLayout);
            try {
                WindowInsetsController insetsController = getWindow().getInsetsController();
                if (insetsController != null) {
                    insetsController.hide(WindowInsets.Type.systemBars());
                    insetsController.setSystemBarsBehavior(2);
                }
            } catch (Throwable th) {
                Trace.swallow("welcome.bars", th);
            }
            videoView.setOnPreparedListener(new MediaPlayer.OnPreparedListener() { // from class: com.tb.factoryreset.WelcomeActivity$$ExternalSyntheticLambda3
                @Override // android.media.MediaPlayer.OnPreparedListener
                public final void onPrepared(MediaPlayer mediaPlayer) {
                    WelcomeActivity.this.lambda$onCreate$3(mediaPlayer);
                }
            });
            videoView.setOnCompletionListener(new MediaPlayer.OnCompletionListener() { // from class: com.tb.factoryreset.WelcomeActivity$$ExternalSyntheticLambda4
                @Override // android.media.MediaPlayer.OnCompletionListener
                public final void onCompletion(MediaPlayer mediaPlayer) {
                    WelcomeActivity.this.lambda$onCreate$4(mediaPlayer);
                }
            });
            videoView.setOnErrorListener(new MediaPlayer.OnErrorListener() { // from class: com.tb.factoryreset.WelcomeActivity$$ExternalSyntheticLambda5
                @Override // android.media.MediaPlayer.OnErrorListener
                public final boolean onError(MediaPlayer mediaPlayer, int i, int i2) {
                    return WelcomeActivity.this.lambda$onCreate$5(mediaPlayer, i, i2);
                }
            });
            videoView.setVideoURI(Uri.parse("android.resource://" + getPackageName() + "/2130968576"));
        } catch (Throwable th2) {
            close();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        close();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        close();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(MediaPlayer mediaPlayer) {
        try {
            mediaPlayer.setLooping(false);
            mediaPlayer.start();
        } catch (Throwable th) {
            close();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(MediaPlayer mediaPlayer) {
        close();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$onCreate$5(MediaPlayer mediaPlayer, int i, int i2) {
        close();
        return true;
    }

    private void close() {
        if (this.closed) {
            return;
        }
        this.closed = true;
        try {
            finish();
        } catch (Throwable th) {
            Trace.swallow("welcome.finish", th);
        }
    }

    @Override // android.app.Activity
    protected void onStop() {
        super.onStop();
        close();
    }
}
