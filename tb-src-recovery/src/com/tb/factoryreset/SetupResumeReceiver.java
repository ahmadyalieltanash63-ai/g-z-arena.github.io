package com.tb.factoryreset;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/* JADX INFO: loaded from: classes.dex */
public class SetupResumeReceiver extends BroadcastReceiver {
    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        try {
            if (SetupState.pending(context)) {
                SetupService.launch(context, true);
            }
        } catch (Throwable th) {
            Trace.swallow("SetupResumeReceiver:12", th);
        }
    }
}
