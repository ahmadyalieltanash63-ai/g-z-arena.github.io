package com.tb.factoryreset;

import android.app.RemoteInput;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.IBinder;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
public class ActivationService extends Service {
    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        try {
            return onStartCommand0(intent, i, i2);
        } catch (Throwable th) {
            boolean zFailed = Guard.failed(this, "ActivationService.onStartCommand", th);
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

    private int onStartCommand0(Intent intent, int i, final int i2) {
        Bundle resultsFromIntent = intent == null ? null : RemoteInput.getResultsFromIntent(intent);
        final int intExtra = intent == null ? 0 : intent.getIntExtra("port", 0);
        final CharSequence charSequence = resultsFromIntent != null ? resultsFromIntent.getCharSequence("code") : null;
        if (charSequence == null) {
            stopSelf(i2);
            return 2;
        }
        if (charSequence.toString().trim().matches("\\d{6}")) {
            Activator.post(this, "Pairing...", "Pairing this app with the phone.", false);
            new Thread(new Runnable() { // from class: com.tb.factoryreset.ActivationService$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    ActivationService.this.lambda$onStartCommand0$0(intExtra, charSequence, i2);
                }
            }).start();
            return 2;
        }
        Activator.post(this, "Invalid pairing code", "Enter the 6-digit code shown by Android.", true);
        stopSelf(i2);
        return 2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onStartCommand0$0(int i, CharSequence charSequence, int i2) {
        boolean zRunPair;
        String str = BuildConfig.FLAVOR;
        try {
            Context applicationContext = getApplicationContext();
            if (i <= 0) {
                i = Activator.pairingPort;
            }
            zRunPair = Activator.runPair(applicationContext, i, charSequence.toString());
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() != null) {
                str = ": " + th.getMessage();
            }
            str = simpleName + str;
            zRunPair = false;
        }
        try {
            Context applicationContext2 = getApplicationContext();
            String str2 = zRunPair ? "Paired" : "Pairing failed";
            if (zRunPair) {
                str = "Return to the app. It will connect if Wireless debugging is on.";
            } else if (str.isEmpty()) {
                str = "Open the app to see why.";
            }
            Activator.post(applicationContext2, str2, str, false);
        } catch (Throwable th2) {
            Trace.swallow("pair.post", th2);
        }
        try {
            stopSelf(i2);
        } catch (Throwable th3) {
            Trace.swallow("pair.stop", th3);
        }
    }
}
