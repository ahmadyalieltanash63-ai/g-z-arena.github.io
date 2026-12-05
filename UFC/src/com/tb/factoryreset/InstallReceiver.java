package com.tb.factoryreset;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;

/** Result of an install the user confirmed (or refused) in Android's own installer. */
public class InstallReceiver extends BroadcastReceiver {
  static final String ACTION = "com.tb.factoryreset.INSTALL_RESULT";

  @Override public void onReceive(Context c, Intent i) {
    // The system delivers this on a binder thread. A throw here would take the process down while
    // an install is finishing, so every failure is written to the log and the receiver returns.
    try {
      int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
      String msg = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
      if (status == PackageInstaller.STATUS_SUCCESS) {
        Activator.log("Install finished: the app is installed.");
        android.widget.Toast.makeText(c, "Installed", android.widget.Toast.LENGTH_SHORT).show();
      } else {
        Activator.log("Install did not finish: " + (msg == null ? "status " + status : msg));
        android.widget.Toast.makeText(c, "Install cancelled or failed", android.widget.Toast.LENGTH_LONG).show();
      }
    } catch (Throwable e) {
      Trace.swallow("InstallReceiver.onReceive", e);
    }
  }
}
