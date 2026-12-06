package com.tb.factoryreset;

import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Gpu {
    private static final String CMD = "for f in /sys/class/kgsl/kgsl-3d0/gpubusy; do [ -r $f ] && echo \"K $(cat $f 2>/dev/null)\" && exit; done; for f in /sys/class/kgsl/kgsl-3d0/gpu_busy_percentage; do [ -r $f ] && echo \"P $(cat $f 2>/dev/null)\" && exit; done; for f in /sys/class/misc/mali0/device/utilisation /sys/kernel/gpu/gpu_busy /sys/devices/platform/mali/utilization /sys/module/ged/parameters/gpu_loading; do [ -r $f ] && echo \"P $(cat $f 2>/dev/null)\" && exit; done; for f in /sys/class/devfreq/*gpu*/load /sys/class/devfreq/*mali*/load /sys/class/devfreq/*kgsl*/load; do [ -r $f ] && echo \"D $(cat $f 2>/dev/null)\" && exit; done; echo NONE";
    static final String NOT_READABLE = "GPU usage not readable on this device";
    private static volatile int failures = 0;
    private static volatile long giveUpAt = 0;

    private Gpu() {
    }

    static double read(AdbManager adbManager) {
        try {
            if (!Shell.ready(adbManager)) {
                return -1.0d;
            }
            long jCurrentTimeMillis = System.currentTimeMillis();
            if (failures >= 3) {
                if (jCurrentTimeMillis - giveUpAt < 60000) {
                    return -1.0d;
                }
                failures = 0;
            }
            String strRun = Shell.run(adbManager, CMD, 2500L);
            double d = parse(strRun == null ? BuildConfig.FLAVOR : strRun.trim());
            if (d < 0.0d) {
                failures++;
                giveUpAt = jCurrentTimeMillis;
                if (failures == 3) {
                    Activator.log("GPU usage not readable on this device - no known /sys GPU file was readable through the shell. It is asked again once a minute.");
                }
            } else {
                failures = 0;
            }
            return d;
        } catch (Throwable th) {
            failures++;
            giveUpAt = System.currentTimeMillis();
            return -1.0d;
        }
    }

    static double parse(String str) {
        try {
            String[] strArrSplit = str.split("\\s+");
            if (strArrSplit.length < 2) {
                return -1.0d;
            }
            if (strArrSplit[0].equals("K")) {
                if (strArrSplit.length < 3) {
                    return -1.0d;
                }
                double d = Double.parseDouble(strArrSplit[1]);
                double d2 = Double.parseDouble(strArrSplit[2]);
                if (d2 <= 0.0d) {
                    return 0.0d;
                }
                return Math.max(0.0d, Math.min(100.0d, (d * 100.0d) / d2));
            }
            return Math.max(0.0d, Math.min(100.0d, Double.parseDouble(strArrSplit[1].split("@")[0].replace("%", BuildConfig.FLAVOR))));
        } catch (Throwable th) {
            return -1.0d;
        }
    }
}
