package com.tb.factoryreset;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/* JADX INFO: loaded from: classes.dex */
public class RevivalReceiver extends BroadcastReceiver {
    static final String ACTION = "com.tb.factoryreset.REVIVE";

    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        try {
            Shell.init(context);
            String strRevive = Background.revive(context);
            String action = intent == null ? "?" : intent.getAction();
            if (strRevive.isEmpty()) {
                strRevive = "nothing needed restarting";
            }
            Activator.log("Background: " + action + " -> " + strRevive);
        } catch (Throwable th) {
            Trace.swallow("RevivalReceiver:15", th);
        }
    }
}
