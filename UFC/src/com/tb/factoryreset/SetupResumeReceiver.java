package com.tb.factoryreset;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** After a restart or an app update: if a set-up was unfinished, carry it on in the background. */
public class SetupResumeReceiver extends BroadcastReceiver {
  @Override public void onReceive(Context c, Intent in) {
    try {
      if (SetupState.pending(c)) SetupService.launch(c, true);
    } catch (Throwable ignored) { Trace.swallow("SetupResumeReceiver:12", ignored); }
  }
}
