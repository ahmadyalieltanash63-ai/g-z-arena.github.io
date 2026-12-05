package com.tb.factoryreset;
import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;
public class AdminReceiver extends DeviceAdminReceiver {
  @Override public CharSequence onDisableRequested(Context c, Intent i) {
    try { return c.getString(R.string.admin_disable_warning); } catch (Throwable e) { return "Removing this will stop the tablet's restrictions."; }
  }
}
