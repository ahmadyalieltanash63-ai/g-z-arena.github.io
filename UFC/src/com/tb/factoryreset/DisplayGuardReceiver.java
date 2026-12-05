package com.tb.factoryreset;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Fires when the 30-second window ran out while the app was not running. If the change was never
 * confirmed, it puts the display back.
 */
public class DisplayGuardReceiver extends BroadcastReceiver {
  static final String ACTION = "com.tb.factoryreset.GUARD_ALARM";

  @Override public void onReceive(Context c, Intent i) {
    if (!DisplayTweaks.guardPending(c)) return;
    DisplayTweaks.setGuard(c, false, 0);
    final PendingResult pr = goAsync();
    new Thread(() -> {
      AdbManager m = null;
      try {
        m = Activator.openSession(c);
        DisplayTweaks.restoreResolution(m, c, true);
      } catch (Throwable e) {
        Activator.log("Display alarm: could not reach adb to restore the resolution (" + e.getMessage() + "). Open the app to finish it.");
      } finally {
        if (m != null) { try { m.disconnect(); } catch (Throwable e) { Trace.swallow("DisplayGuardReceiver:26", e); } }
        DisplayTweaks.setColor(c, -1);
        DisplayTweaks.setInvert(c, false);
        Activator.log("Display alarm: the unconfirmed change was reverted.");
        pr.finish();
      }
    }).start();
  }
}
