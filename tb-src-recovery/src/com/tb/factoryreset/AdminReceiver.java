package com.tb.factoryreset;

import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;

/* JADX INFO: loaded from: classes.dex */
public class AdminReceiver extends DeviceAdminReceiver {
    @Override // android.app.admin.DeviceAdminReceiver
    public CharSequence onDisableRequested(Context context, Intent intent) {
        try {
            return context.getString(R.string.admin_disable_warning);
        } catch (Throwable th) {
            return "Removing this will stop the tablet's restrictions.";
        }
    }
}
