package com.tb.factoryreset;

import android.content.Context;
import android.content.Intent;
import io.github.muntashirakon.adb.android.AdbMdns;
import java.util.HashMap;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Repair {
    private static final long BACKOFF_MS = 300000;
    private static final HashMap<String, Long> LAST = new HashMap<>();

    private Repair() {
    }

    private static synchronized boolean due(String str) {
        long jCurrentTimeMillis = System.currentTimeMillis();
        Long l = LAST.get(str);
        if (l != null && jCurrentTimeMillis - l.longValue() < BACKOFF_MS) {
            return false;
        }
        LAST.put(str, Long.valueOf(jCurrentTimeMillis));
        return true;
    }

    /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:11:0x002f -> B:92:0x0044). Please report as a decompilation issue!!! */
    static String run(Context context) {
        StringBuilder sb = new StringBuilder();
        StringBuilder sb2 = new StringBuilder();
        Context applicationContext = context.getApplicationContext();
        try {
            if (due(AdbMdns.SERVICE_TYPE_ADB)) {
                String strRepairStale = Adb.repairStale();
                if (strRepairStale.isEmpty()) {
                    sb2.append("adb session: nothing stale. ");
                } else {
                    sb.append(strRepairStale);
                }
            }
        } catch (Throwable th) {
            sb2.append("adb check failed: ").append(th.getClass().getSimpleName()).append(". ");
        }
        try {
            if (due("overlay") && Background.overlayWanted(applicationContext) && !FpsOverlayService.RUNNING) {
                applicationContext.startForegroundService(new Intent(applicationContext, (Class<?>) FpsOverlayService.class));
                sb.append("The drawer was wanted and not running, so it was started again. ");
            }
        } catch (Throwable th2) {
            sb2.append("drawer restart failed: ").append(th2.getClass().getSimpleName()).append(". ");
        }
        try {
            if (due("keepalive") && ((KeepAliveService.wantsBridge(applicationContext) || KeepAliveService.wantsPlugins(applicationContext)) && !KeepAliveService.RUNNING)) {
                applicationContext.startForegroundService(new Intent(applicationContext, (Class<?>) KeepAliveService.class));
                sb.append("The background service was wanted and not running, so it was started again. ");
            }
        } catch (Throwable th3) {
            sb2.append("background restart failed: ").append(th3.getClass().getSimpleName()).append(". ");
        }
        try {
            if (due("helper") && MappingBridge.running()) {
                String strPingLine = MappingBridge.pingLine();
                if (strPingLine.contains("PONG")) {
                    sb2.append("helper: ").append(strPingLine).append(' ');
                } else {
                    MappingBridge.stop();
                    String strStart = MappingBridge.start(applicationContext);
                    sb.append("The helper did not answer (").append(strPingLine).append(") so it was restarted: ").append(strStart.isEmpty() ? "no answer" : strStart.split("\n")[0]).append(". ");
                }
            }
        } catch (Throwable th4) {
            sb2.append("helper restart failed: ").append(th4.getClass().getSimpleName()).append(". ");
        }
        try {
            if (due("recorder")) {
                String strRecStateName = HudService.recStateName();
                long jRecAgeMs = HudService.recAgeMs();
                if (("starting".equals(strRecStateName) || "stopping".equals(strRecStateName)) && jRecAgeMs > 120000) {
                    HudService.recAbort("Self-repair cleared a recorder stuck in " + strRecStateName + " for " + (jRecAgeMs / 1000) + " s.");
                    sb.append("The recorder was stuck in ").append(strRecStateName).append(" for ").append(jRecAgeMs / 1000).append(" s and was reset. ");
                }
            }
        } catch (Throwable th5) {
            sb2.append("recorder check failed: ").append(th5.getClass().getSimpleName()).append(". ");
        }
        try {
            if (due("route") && !Injector.any(applicationContext)) {
                if (Shell.ready(Adb.get(applicationContext))) {
                    sb.append("No route could send a touch, so a session was opened: touches work again (").append(Injector.name(applicationContext)).append("). ");
                } else {
                    sb2.append("No route can send a touch: ").append(Adb.lastError.isEmpty() ? "no adb session and no Shizuku" : Adb.lastError).append(". ");
                }
            }
        } catch (Throwable th6) {
            sb2.append("route check failed: ").append(th6.getClass().getSimpleName()).append(". ");
        }
        String strTrim = sb.toString().trim();
        if (!strTrim.isEmpty()) {
            String str = "Self-repair: " + strTrim;
            Activator.log(str);
            return str;
        }
        String strTrim2 = sb2.toString().trim();
        String str2 = "Self-repair: nothing needed repair." + (strTrim2.isEmpty() ? BuildConfig.FLAVOR : " " + strTrim2);
        Activator.log(str2);
        return str2;
    }
}
