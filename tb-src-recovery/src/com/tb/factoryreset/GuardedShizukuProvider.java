package com.tb.factoryreset;

import android.content.Context;
import android.content.pm.ProviderInfo;
import android.os.Bundle;
import org.conscrypt.BuildConfig;
import rikka.shizuku.ShizukuProvider;

/* JADX INFO: loaded from: classes.dex */
public class GuardedShizukuProvider extends ShizukuProvider {
    private static final String TAG = "ShizukuProvider";

    @Override // rikka.shizuku.ShizukuProvider, android.content.ContentProvider
    public void attachInfo(Context context, ProviderInfo providerInfo) {
        String str;
        try {
            super.attachInfo(context, providerInfo);
        } catch (Throwable th) {
            String name = th.getClass().getName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = ": " + th.getMessage();
            }
            android.util.Log.w(TAG, "attachInfo did nothing: " + name + str);
        }
    }

    @Override // rikka.shizuku.ShizukuProvider, android.content.ContentProvider
    public boolean onCreate() {
        try {
            return super.onCreate();
        } catch (Throwable th) {
            android.util.Log.w(TAG, "onCreate answered true instead of throwing: " + th.getClass().getName());
            return true;
        }
    }

    @Override // rikka.shizuku.ShizukuProvider, android.content.ContentProvider
    public Bundle call(String str, String str2, Bundle bundle) {
        String str3;
        try {
            Bundle bundleCall = super.call(str, str2, bundle);
            return bundleCall == null ? new Bundle() : bundleCall;
        } catch (Throwable th) {
            String name = th.getClass().getName();
            if (th.getMessage() == null) {
                str3 = BuildConfig.FLAVOR;
            } else {
                str3 = ": " + th.getMessage();
            }
            android.util.Log.w(TAG, "call(" + str + ") answered empty: " + name + str3);
            return new Bundle();
        }
    }
}
