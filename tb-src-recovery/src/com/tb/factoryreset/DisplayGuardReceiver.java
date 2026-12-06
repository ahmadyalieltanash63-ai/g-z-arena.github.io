package com.tb.factoryreset;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/* JADX INFO: loaded from: classes.dex */
public class DisplayGuardReceiver extends BroadcastReceiver {
    static final String ACTION = "com.tb.factoryreset.GUARD_ALARM";

    @Override // android.content.BroadcastReceiver
    public void onReceive(final Context context, Intent intent) {
        if (DisplayTweaks.guardPending(context)) {
            DisplayTweaks.setGuard(context, false, 0L);
            final BroadcastReceiver.PendingResult pendingResultGoAsync = goAsync();
            new Thread(new Runnable() { // from class: com.tb.factoryreset.DisplayGuardReceiver$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    DisplayGuardReceiver.lambda$onReceive$0(context, pendingResultGoAsync);
                }
            }).start();
        }
    }

    static /* synthetic */ void lambda$onReceive$0(Context context, BroadcastReceiver.PendingResult pendingResult) {
        Throwable th = null;
        AdbManager adbManagerOpenSession;
        String str;
        String str2;
        String str3;
        String str4;
        StringBuilder sb = null;
        try {
            adbManagerOpenSession = Activator.openSession(context);
            try {
                DisplayTweaks.restoreResolution(adbManagerOpenSession, context, true);
                if (adbManagerOpenSession != null) {
                    try {
                        adbManagerOpenSession.disconnect();
                    } catch (Throwable thc) {
                        Trace.swallow("DisplayGuardReceiver:26", thc);
                    }
                }
                try {
                    str3 = DisplayTweaks.setColor(context, -1) + (DisplayTweaks.color(context) < 0 ? " (read back: off)" : " (read back: STILL ON)");
                } catch (Throwable th2) {
                    str3 = "failed: " + th2.getClass().getSimpleName();
                }
                try {
                    str4 = DisplayTweaks.setInvert(context, false) + (DisplayTweaks.invert(context) ? " (read back: STILL ON)" : " (read back: off)");
                } catch (Throwable th3) {
                    str4 = "failed: " + th3.getClass().getSimpleName();
                }
                sb = new StringBuilder();
            } catch (Throwable th4) {
                th = th4;
                try {
                    Activator.log("Display alarm: could not reach adb to restore the resolution (" + th.getMessage() + "). Open the app to finish it.");
                    if (adbManagerOpenSession != null) {
                        try {
                            adbManagerOpenSession.disconnect();
                        } catch (Throwable th5) {
                            Trace.swallow("DisplayGuardReceiver:26", th5);
                        }
                    }
                    try {
                        str3 = DisplayTweaks.setColor(context, -1) + (DisplayTweaks.color(context) < 0 ? " (read back: off)" : " (read back: STILL ON)");
                    } catch (Throwable th6) {
                        str3 = "failed: " + th6.getClass().getSimpleName();
                    }
                    try {
                        str4 = DisplayTweaks.setInvert(context, false) + (DisplayTweaks.invert(context) ? " (read back: STILL ON)" : " (read back: off)");
                    } catch (Throwable th7) {
                        str4 = "failed: " + th7.getClass().getSimpleName();
                    }
                    sb = new StringBuilder();
                } finally {
                    if (adbManagerOpenSession != null) {
                        try {
                            adbManagerOpenSession.disconnect();
                        } catch (Throwable th8) {
                            Trace.swallow("DisplayGuardReceiver:26", th8);
                        }
                    }
                    try {
                        str = DisplayTweaks.setColor(context, -1) + (DisplayTweaks.color(context) < 0 ? " (read back: off)" : " (read back: STILL ON)");
                    } catch (Throwable th9) {
                        str = "failed: " + th9.getClass().getSimpleName();
                    }
                    try {
                        str2 = DisplayTweaks.setInvert(context, false) + (DisplayTweaks.invert(context) ? " (read back: STILL ON)" : " (read back: off)");
                    } catch (Throwable th10) {
                        str2 = "failed: " + th10.getClass().getSimpleName();
                    }
                    Activator.log("Display alarm: the unconfirmed change was reverted. Colour: " + str + ". Inversion: " + str2 + ".");
                    pendingResult.finish();
                }
            }
        } catch (Throwable th11) {
            th = th11;
            adbManagerOpenSession = null;
        }
        StringBuilder sbAppend = sb.append("Display alarm: the unconfirmed change was reverted. Colour: ");
    }
}
