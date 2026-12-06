package com.tb.factoryreset;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

/* JADX INFO: loaded from: classes.dex */
public class InstallReceiver extends BroadcastReceiver {
    static final String ACTION = "com.tb.factoryreset.INSTALL_RESULT";

    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        try {
            int intExtra = intent.getIntExtra("android.content.pm.extra.STATUS", 1);
            String stringExtra = intent.getStringExtra("android.content.pm.extra.STATUS_MESSAGE");
            if (intExtra == 0) {
                Activator.log("Install finished: the app is installed.");
                Toast.makeText(context, "Installed", 0).show();
            } else {
                if (stringExtra == null) {
                    stringExtra = "status " + intExtra;
                }
                Activator.log("Install did not finish: " + stringExtra);
                Toast.makeText(context, "Install cancelled or failed", 1).show();
            }
        } catch (Throwable th) {
            Trace.swallow("InstallReceiver.onReceive", th);
        }
    }
}
