package com.tb.factoryreset;

import android.os.Process;
import android.os.SystemClock;
import android.view.MotionEvent;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.RandomAccessFile;
import java.lang.reflect.InvocationTargetException;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
public class ShellProbe {
    static String read(String str) {
        try {
            RandomAccessFile randomAccessFile = new RandomAccessFile(str, "r");
            byte[] bArr = new byte[(int) Math.min(200L, randomAccessFile.length())];
            int i = randomAccessFile.read(bArr);
            randomAccessFile.close();
            return new String(bArr, 0, Math.max(0, i)).trim();
        } catch (Throwable th) {
            return "unreadable(" + th.getClass().getSimpleName() + ")";
        }
    }

    static String devName(String str) {
        String str2 = read("/sys/class/input/" + str + "/device/name");
        return str2.isEmpty() ? "?" : str2;
    }

    static String caps(String str) {
        StringBuilder sb = new StringBuilder();
        try {
            File file = new File("/sys/class/input/" + str + "/device/capabilities/abs");
            if (!file.exists()) {
                return "no abs caps";
            }
            BufferedReader bufferedReader = new BufferedReader(new FileReader(file));
            String line = bufferedReader.readLine();
            bufferedReader.close();
            if (line == null) {
                return "no abs caps";
            }
            String[] strArrSplit = line.trim().split("\\s+");
            int length = strArrSplit.length;
            long[] jArr = new long[length];
            for (int i = 0; i < strArrSplit.length; i++) {
                jArr[i] = Long.parseUnsignedLong(strArrSplit[i], 16);
            }
            int i2 = length * 64;
            for (int i3 = 0; i3 < i2; i3++) {
                int i4 = (length - 1) - (i3 / 64);
                if (i4 >= 0 && ((jArr[i4] >>> (i3 % 64)) & 1) != 0) {
                    sb.append(i3).append(' ');
                }
            }
            return sb.toString().trim();
        } catch (Throwable th) {
            return "caps unreadable(" + th.getClass().getSimpleName() + ")";
        }
    }

    static boolean hasAbs(String str, int i) {
        if (str == null || str.isEmpty() || str.startsWith("no abs") || str.startsWith("caps unreadable")) {
            return false;
        }
        for (String str2 : str.split(" ")) {
            try {
                if (Integer.parseInt(str2) == i) {
                    return true;
                }
            } catch (Throwable th) {
                Trace.swallow("ShellProbe.abs", th);
            }
        }
        return false;
    }

    /* JADX WARN: Code duplicated, block: B:26:0x009f  */
    public static void main(String[] strArr) {
        String str;
        String str2;
        boolean z = false;
        String str3;
        String str4;
        StringBuilder sb = new StringBuilder();
        sb.append("SHELL PROBE\n");
        try {
            sb.append("uid: ").append(Process.myUid()).append('\n');
        } catch (Throwable th) {
            Trace.swallow("ShellProbe.uid", th);
        }
        sb.append("selinux: ").append(read("/proc/self/attr/current")).append('\n');
        sb.append("TOUCHSCREEN SCAN\n");
        File[] fileArrListFiles = new File("/dev/input").listFiles();
        String str5 = BuildConfig.FLAVOR;
        if (fileArrListFiles == null) {
            sb.append("  /dev/input cannot be listed at all\n");
            str = BuildConfig.FLAVOR;
            str2 = str;
        } else {
            int length = fileArrListFiles.length;
            str = BuildConfig.FLAVOR;
            int i = 0;
            while (i < length) {
                File file = fileArrListFiles[i];
                String name = file.getName();
                if (name.startsWith("event")) {
                    String strCaps = caps(name);
                    boolean z2 = hasAbs(strCaps, 53) && hasAbs(strCaps, 54);
                    if (hasAbs(strCaps, 0)) {
                        z = hasAbs(strCaps, 1);
                    }
                    try {
                        new FileInputStream(file).close();
                        str3 = "read-ok";
                    } catch (Throwable th2) {
                        str3 = "read-failed(" + th2.getClass().getSimpleName() + ")";
                    }
                    String str6 = str3;
                    try {
                        new FileOutputStream(file).close();
                        str4 = "write-ok";
                    } catch (Throwable th3) {
                        str4 = "write-failed(" + th3.getClass().getSimpleName() + ")";
                    }
                    sb.append("  ").append(name).append(" \"").append(devName(name)).append("\": ").append(str6).append(", ").append(str4).append(", multitouch=").append(z2).append(", single-touch=").append(z).append('\n');
                    if (z2 && str.isEmpty()) {
                        str = name;
                    }
                } else {
                    fileArrListFiles = fileArrListFiles;
                    str5 = str5;
                }
                i++;
                fileArrListFiles = fileArrListFiles;
                str5 = str5;
            }
            str2 = str5;
        }
        sb.append("touchscreen: ").append(str.isEmpty() ? "none advertises ABS_MT_POSITION_X and _Y" : "/dev/input/" + str).append('\n');
        sb.append("UINPUT\n");
        File file2 = new File("/dev/uinput");
        sb.append("  exists=").append(file2.exists());
        if (file2.exists()) {
            try {
                new FileOutputStream(file2).close();
                sb.append(", write-ok (opened and closed, nothing created)");
            } catch (Throwable th4) {
                sb.append(", write-failed(").append(th4.getClass().getSimpleName()).append(th4.getMessage() == null ? str2 : ": " + th4.getMessage()).append(')');
            }
        }
        sb.append('\n');
        sb.append("INJECTION\n");
        Routes.build();
        int i2 = 0;
        while (i2 < Routes.list.size()) {
            Routes.R r = Routes.list.get(i2);
            i2++;
            sb.append("  ").append(i2).append(". ").append(r.name).append(": ").append(r.state()).append('\n');
        }
        sb.append("  permission-denied=").append(Routes.permissionDenied).append(Routes.permissionWhy.isEmpty() ? str2 : " (" + Routes.permissionWhy + ")").append('\n');
        long jUptimeMillis = SystemClock.uptimeMillis();
        MotionEvent motionEventObtain = MotionEvent.obtain(jUptimeMillis, jUptimeMillis, 0, 5.0f, 5.0f, 0);
        for (int i3 = 0; i3 < Routes.list.size(); i3++) {
            Routes.R r2 = Routes.list.get(i3);
            if (r2.ok) {
                int[] iArr = {2, 0};
                for (int i4 = 0; i4 < 2; i4++) {
                    int i5 = iArr[i4];
                    try {
                        sb.append("  tried ").append(i3 + 1).append(" mode ").append(i5).append(": returned ").append(String.valueOf(r2.method.invoke(r2.target, motionEventObtain, Integer.valueOf(i5)))).append('\n');
                    } catch (InvocationTargetException e) {
                        Throwable cause = e.getCause();
                        InvocationTargetException cause2 = e;
                        if (cause != null) {
                            cause2 = (InvocationTargetException) e.getCause();
                        }
                        sb.append("  tried ").append(i3 + 1).append(" mode ").append(i5).append(": threw ").append(cause2.getClass().getName()).append(" - ").append(cause2.getMessage()).append('\n');
                        Throwable cause3 = cause2.getCause();
                        if (cause3 != null) {
                            sb.append("    and under it: ").append(cause3.getClass().getName()).append(" - ").append(cause3.getMessage()).append('\n');
                        }
                    } catch (Throwable th5) {
                        sb.append("  tried ").append(i3 + 1).append(" mode ").append(i5).append(": failed ").append(th5.getClass().getName()).append(" - ").append(th5.getMessage()).append('\n');
                    }
                }
            }
        }
        motionEventObtain.recycle();
        sb.append("END\n");
        System.out.println(sb);
        System.out.flush();
    }
}
