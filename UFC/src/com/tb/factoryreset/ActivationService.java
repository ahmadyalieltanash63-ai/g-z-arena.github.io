package com.tb.factoryreset;

import android.app.RemoteInput;
import android.app.Service;
import android.content.Intent;
import android.os.Bundle;
import android.os.IBinder;

/** Receives the pairing code typed in the notification and pairs only. Activation is a separate button. */
public class ActivationService extends Service {
  @Override public IBinder onBind(Intent i) { return null; }

  @Override public int onStartCommand(Intent intent, int flags, final int startId) {
    final Bundle in = intent == null ? null : RemoteInput.getResultsFromIntent(intent);
    final int port = intent == null ? 0 : intent.getIntExtra("port", 0);
    final CharSequence code = in == null ? null : in.getCharSequence("code");
    if (code == null) { stopSelf(startId); return START_NOT_STICKY; }
    Activator.post(this, "Pairing...", "Pairing this app with the phone.", false);
    new Thread(() -> {
      boolean ok = Activator.runPair(getApplicationContext(), port > 0 ? port : Activator.pairingPort, code.toString());
      Activator.post(getApplicationContext(), ok ? "Paired" : "Pairing failed",
        ok ? "Open TAB UNLOCKER MDM and tap ACTIVATE." : "Open TAB UNLOCKER MDM to see why.", false);
      stopSelf(startId);
    }).start();
    return START_NOT_STICKY;
  }
}
