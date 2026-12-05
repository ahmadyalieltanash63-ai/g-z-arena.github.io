package com.tb.factoryreset;

import android.content.Context;
import android.content.pm.ProviderInfo;
import android.os.Bundle;
import android.util.Log;

/**
 * The Shizuku provider, with one difference: nothing it does can throw into the system.
 *
 * Android calls this provider on a binder thread the moment the app starts, before any screen is up,
 * so anything it throws takes the whole process with it. That is exactly what happened in 1.90: the
 * AIDL stub the provider needs was not in the dex and the app died at launch. The stubs are shipped
 * now, and on top of that every entry point answers instead of throwing: an empty bundle means
 * "nothing to hand over", which every caller already handles.
 */
public class GuardedShizukuProvider extends rikka.shizuku.ShizukuProvider {
  private static final String TAG = "ShizukuProvider";

  @Override public void attachInfo(Context c, ProviderInfo info) {
    try { super.attachInfo(c, info); }
    catch (Throwable e) { Log.w(TAG, "attachInfo did nothing: " + e.getClass().getName() + (e.getMessage() == null ? "" : ": " + e.getMessage())); }
  }

  @Override public boolean onCreate() {
    try { return super.onCreate(); }
    catch (Throwable e) { Log.w(TAG, "onCreate answered true instead of throwing: " + e.getClass().getName()); return true; }
  }

  @Override public Bundle call(String method, String arg, Bundle extras) {
    try {
      Bundle b = super.call(method, arg, extras);
      return b == null ? new Bundle() : b;
    } catch (Throwable e) {
      Log.w(TAG, "call(" + method + ") answered empty: " + e.getClass().getName() + (e.getMessage() == null ? "" : ": " + e.getMessage()));
      return new Bundle();
    }
  }
}
