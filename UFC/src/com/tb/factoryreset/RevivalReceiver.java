package com.tb.factoryreset;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** The alarm and the restart both land here: put back the background service and the overlay if they were wanted. */
public class RevivalReceiver extends BroadcastReceiver {
  static final String ACTION = "com.tb.factoryreset.REVIVE";
  @Override public void onReceive(Context c, Intent in) {
    try {
      Shell.init(c);
      String r = Background.revive(c);
      Activator.log("Background: " + (in == null ? "?" : in.getAction()) + " -> " + (r.isEmpty() ? "nothing needed restarting" : r));
    } catch (Throwable ignored) { Trace.swallow("RevivalReceiver:15", ignored); }
  }
}
