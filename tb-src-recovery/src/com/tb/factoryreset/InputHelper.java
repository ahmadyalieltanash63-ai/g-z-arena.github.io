package com.tb.factoryreset;

import android.os.SystemClock;
import android.view.InputEvent;
import android.view.MotionEvent;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bouncycastle.asn1.x509.DisplayText;
import org.bouncycastle.crypto.hpke.HPKE;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
public class InputHelper {
    static volatile int fireH;
    static volatile int fireR;
    static volatile int fireRot;
    static volatile int fireW;
    static volatile int fireX;
    static volatile int fireY;
    static Method injectEvent;
    static Object inputManager;
    static PrintWriter out;
    static volatile List<Controls.C> ctrls = new ArrayList();
    static final Map<Integer, int[]> keyMap = new HashMap();
    static final Map<Integer, int[]> padState = new HashMap();
    static volatile float lookX = -1.0f;
    static volatile float lookY = -1.0f;
    static volatile float lookR = 0.0f;
    static volatile float lookSens = 1.2f;
    static volatile float sensMul = 1.0f;
    static volatile int smoothPct = 0;
    static float smoothFx = 0.0f;
    static float smoothFy = 0.0f;
    static volatile boolean aimHold = true;
    static volatile int rateMs = 8;
    static volatile String gateLast = BuildConfig.FLAVOR;
    static volatile boolean editMode = true;
    static final List<Touch> active = new ArrayList();
    static final Map<Integer, Integer> keyPointer = new HashMap();
    static int nextId = 1;
    static long gestureDown = 0;
    static int injector = 0;
    static String injectWhy = BuildConfig.FLAVOR;
    static volatile int injectMode = 2;
    static volatile int injTried = 0;
    static volatile int injOk = 0;
    static volatile int injRefused = 0;
    static volatile int injThrew = 0;
    static volatile int routeIdx = -1;
    static volatile String lastInject = BuildConfig.FLAVOR;
    static volatile boolean fireOn = false;
    static volatile int fireIdx = -1;
    static volatile String touchNote = BuildConfig.FLAVOR;
    private static final Map<String, int[]> touchRange = new HashMap();
    private static boolean rangesRead = false;
    private static long rangesAt = 0;
    static volatile String rangesSource = BuildConfig.FLAVOR;
    private static final Object RANGES = new Object();
    static volatile long testUntil = 0;
    static volatile long touchFrames = 0;
    private static long lastSayAt = 0;
    private static int sayCount = 0;
    static final Set<Integer> gestureBusy = Collections.synchronizedSet(new HashSet());
    static final Set<Integer> pressed = Collections.synchronizedSet(new HashSet());
    static final Set<Integer> dragCancel = Collections.synchronizedSet(new HashSet());
    static volatile int pendingX = 0;
    static volatile int pendingY = 0;
    static volatile long lastMove = 0;
    static int lookPointer = -1;
    static float lookCurX = 0.0f;
    static float lookCurY = 0.0f;
    private static final Object MOUSE_LOCK = new Object();

    static {
        startMouseLoop();
    }

    static final class Touch {
        final int id;
        float x;
        float y;

        Touch(int i, float f, float f2) {
            this.id = i;
            this.x = f;
            this.y = f2;
        }
    }

    static String gate() {
        String strSh = sh("settings get global block_untrusted_touches");
        sh("settings put global block_untrusted_touches 0");
        String strSh2 = sh("settings get global block_untrusted_touches");
        String strTrim = "unknown";
        String strTrim2 = (strSh == null || strSh.trim().isEmpty()) ? "unknown" : strSh.trim();
        if (strSh2 != null && !strSh2.trim().isEmpty()) {
            strTrim = strSh2.trim();
        }
        return "block_untrusted_touches " + strTrim2 + " -> " + strTrim;
    }

    static String sh(String str) {
        try {
            Process processExec = Runtime.getRuntime().exec(new String[]{"sh", "-c", str});
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            InputStream inputStream = processExec.getInputStream();
            try {
                byte[] bArr = new byte[4096];
                while (true) {
                    int i = inputStream.read(bArr);
                    if (i <= 0) {
                        break;
                    }
                    byteArrayOutputStream.write(bArr, 0, i);
                    return null;
                }
                if (inputStream != null) {
                    inputStream.close();
                }
                processExec.waitFor();
                return byteArrayOutputStream.toString("UTF-8");
            } catch (Throwable th) {
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                }
                throw th;
            }
        } catch (Throwable th3) {
            return null;
        }
    }

    /* JADX INFO: Infinite loop detected, blocks: 43, insns: 0 */
    /* JADX WARN: Code duplicated, block: B:26:0x0119  */
    /* JADX WARN: Code duplicated, block: B:27:0x011c A[Catch: all -> 0x01b3, TryCatch #2 {all -> 0x01b3, blocks: (B:23:0x0104, B:24:0x0108, B:28:0x0120, B:32:0x012d, B:33:0x01a6, B:35:0x01ac, B:27:0x011c), top: B:50:0x0104 }] */
    /* JADX WARN: Code duplicated, block: B:30:0x0128  */
    /* JADX WARN: Code duplicated, block: B:31:0x012b  */
    /* JADX WARN: Code duplicated, block: B:35:0x01ac A[Catch: all -> 0x01b3, TRY_LEAVE, TryCatch #2 {all -> 0x01b3, blocks: (B:23:0x0104, B:24:0x0108, B:28:0x0120, B:32:0x012d, B:33:0x01a6, B:35:0x01ac, B:27:0x011c), top: B:50:0x0104 }] */
    /* JADX WARN: Code duplicated, block: B:60:0x01d0 A[EDGE_INSN: B:60:0x01d0->B:40:0x01d0 BREAK  A[LOOP:1: B:33:0x01a6->B:62:?], SYNTHETIC] */
    public static void main(String[] strArr) {
        String str;
        String strGate = null;
        int iStartDevices = 0;
        String strRouteName;
        String str2;
        BufferedReader bufferedReader;
        String line;
        int i = 47120;
        if (strArr != null) {
            try {
                if (strArr.length > 0) {
                    i = Integer.parseInt(strArr[0].trim());
                }
            } catch (Throwable th) {
                Trace.swallow("InputHelper.port", th);
            }
        }
        try {
            ServerSocket serverSocket = new ServerSocket(i, 4, InetAddress.getByName("127.0.0.1"));
            serverSocket.setReuseAddress(true);
            System.out.println("HELPER listening on 127.0.0.1:" + i);
            System.out.flush();
            try {
                inputManager = Class.forName("android.hardware.input.InputManager").getMethod("getInstance", new Class[0]).invoke(null, new Object[0]);
                injectEvent = Class.forName("android.hardware.input.InputManager").getMethod("injectInputEvent", InputEvent.class, Integer.TYPE);
                System.out.println("HELPER injector: InputManager.injectInputEvent was found");
                while (true) {
                    try {
                        Socket socketAccept = serverSocket.accept();
                        if (iStartDevices < 0) {
                            try {
                                iStartDevices = startDevices();
                                out = new PrintWriter(socketAccept.getOutputStream(), true);
                                PrintWriter printWriter = out;
                                if (routeIdx < 0) {
                                    strRouteName = "untried";
                                } else {
                                    strRouteName = routeName();
                                }
                                int i2 = injectMode;
                                int i3 = smoothPct;
                                if (aimHold) {
                                    str2 = "hold";
                                } else {
                                    str2 = "switch";
                                }
                                printWriter.println("READY devices=" + iStartDevices + " injector=" + strRouteName + " gate=" + strGate + " mode=" + i2 + " smooth=" + i3 + " aimhold=" + str2);
                                System.out.println("HELPER app connected, " + iStartDevices + " input device(s) open");
                                System.out.flush();
                                bufferedReader = new BufferedReader(new InputStreamReader(socketAccept.getInputStream()));
                                do {
                                    line = bufferedReader.readLine();
                                    if (line != null) {
                                        break;
                                    }
                                } while (command(line));
                            } catch (Throwable th2) {
                                System.out.println("ERR session " + String.valueOf(th2));
                            }
                        } else {
                            out = new PrintWriter(socketAccept.getOutputStream(), true);
                            PrintWriter printWriter2 = out;
                            if (routeIdx < 0) {
                                strRouteName = "untried";
                            } else {
                                strRouteName = routeName();
                            }
                            int i4 = injectMode;
                            int i5 = smoothPct;
                            if (aimHold) {
                                str2 = "hold";
                            } else {
                                str2 = "switch";
                            }
                            printWriter2.println("READY devices=" + iStartDevices + " injector=" + strRouteName + " gate=" + strGate + " mode=" + i4 + " smooth=" + i5 + " aimhold=" + str2);
                            System.out.println("HELPER app connected, " + iStartDevices + " input device(s) open");
                            System.out.flush();
                            bufferedReader = new BufferedReader(new InputStreamReader(socketAccept.getInputStream()));
                            do {
                                line = bufferedReader.readLine();
                                if (line != null) {
                                    break;
                                }
                            } while (command(line));
                        }
                        releaseAll();
                        System.out.println("HELPER app disconnected; still listening");
                        System.out.flush();
                    } catch (Throwable th3) {
                        System.out.println("ERR accept " + String.valueOf(th3));
                    }
                }
            } catch (Throwable th4) {
                String name = th4.getClass().getName();
                if (th4.getMessage() == null) {
                    str = BuildConfig.FLAVOR;
                } else {
                    str = ": " + th4.getMessage();
                }
                injectWhy = name + str;
                System.out.println("ERR no-inputmanager " + injectWhy);
                System.out.println("HELPER injector: unavailable, but the keys are still read and sent");
            }
            strGate = gate();
            gateLast = strGate;
            System.out.println("HELPER touch gate: " + strGate);
            System.out.flush();
            iStartDevices = -1;
        } catch (Throwable th5) {
            System.out.println("ERR socket " + String.valueOf(th5));
            System.out.flush();
        }
    }

    static int startDevices() {
        File[] fileArrListFiles = new File("/dev/input").listFiles();
        if (fileArrListFiles == null) {
            return 0;
        }
        int i = 0;
        for (File file : fileArrListFiles) {
            if (file.getName().startsWith("event")) {
                try {
                    final FileInputStream fileInputStream = new FileInputStream(file);
                    i++;
                    final String absolutePath = file.getAbsolutePath();
                    Thread thread = new Thread(new Runnable() { // from class: com.tb.factoryreset.InputHelper$$ExternalSyntheticLambda6
                        @Override // java.lang.Runnable
                        public final void run() {
                            InputHelper.readLoop(fileInputStream, absolutePath);
                        }
                    }, "ev-" + file.getName());
                    thread.setDaemon(true);
                    thread.start();
                } catch (Throwable th) {
                }
            }
        }
        return i;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void readLoop(FileInputStream fileInputStream, String str) {
        TouchDev touchDev = touchDev(str);
        ByteBuffer byteBufferOrder = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN);
        byte[] bArr = new byte[24];
        while (true) {
            int i = 0;
            while (i < 24) {
                try {
                    int i2 = fileInputStream.read(bArr, i, 24 - i);
                    if (i2 < 0) {
                        return;
                    } else {
                        i += i2;
                    }
                } catch (Throwable th) {
                    return;
                }
            }
            byteBufferOrder.clear();
            byteBufferOrder.put(bArr);
            byteBufferOrder.flip();
            byteBufferOrder.getLong();
            byteBufferOrder.getLong();
            int i3 = byteBufferOrder.getShort() & HPKE.aead_EXPORT_ONLY;
            int i4 = 65535 & byteBufferOrder.getShort();
            int i5 = byteBufferOrder.getInt();
            if (touchDev == null || !(i3 == 3 || i3 == 0)) {
                handle(i3, i4, i5);
            } else {
                touchDev.event(i3, i4, i5);
            }
        }
    }

    static void readRanges() {
        synchronized (RANGES) {
            readRangesNow();
        }
    }

    private static void readRangesNow() {
        if (!touchRange.isEmpty()) {
            return;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (rangesRead && jCurrentTimeMillis - rangesAt < 5000) {
            return;
        }
        rangesRead = true;
        rangesAt = jCurrentTimeMillis;
        String[][] strArr = {new String[]{"getevent", "-l", "-p"}, new String[]{"getevent", "-p"}};
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (true) {
            int i2 = 2;
            if (i < 2) {
                String[] strArr2 = strArr[i];
                try {
                    Process processExec = Runtime.getRuntime().exec(strArr2);
                    BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(processExec.getInputStream()));
                    Pattern patternCompile = Pattern.compile("(?:ABS_MT_POSITION_([XY])|^\\s*003([56])\\b).*?max\\s+(\\d+)");
                    String strTrim = null;
                    int i3 = 0;
                    while (true) {
                        String line = bufferedReader.readLine();
                        if (line == null) {
                            break;
                        }
                        i3++;
                        if (line.startsWith("add device")) {
                            int iIndexOf = line.indexOf("/dev/");
                            strTrim = iIndexOf >= 0 ? line.substring(iIndexOf).trim() : null;
                        } else {
                            Matcher matcher = patternCompile.matcher(line);
                            if (strTrim != null && matcher.find()) {
                                boolean zEquals = matcher.group(1) != null ? "X".equals(matcher.group(1)) : "5".equals(matcher.group(i2));
                                int[] iArr = touchRange.get(strTrim);
                                if (iArr == null) {
                                    iArr = new int[i2];
                                    touchRange.put(strTrim, iArr);
                                }
                                iArr[zEquals ? (char) 0 : (char) 1] = Integer.parseInt(matcher.group(3));
                            }
                            i2 = 2;
                        }
                    }
                    processExec.destroy();
                    if (!touchRange.isEmpty()) {
                        rangesSource = String.join(" ", strArr2);
                        touchNote = BuildConfig.FLAVOR;
                        return;
                    }
                    sb.append(String.join(" ", strArr2)).append(" printed ").append(i3).append(" lines and no touch range; ");
                } catch (Throwable th) {
                    sb.append(String.join(" ", strArr2)).append(" failed: ").append(th.getClass().getSimpleName()).append("; ");
                }
                i++;
            } else {
                touchNote = sb.toString();
                return;
            }
        }
    }

    static String touchSummary() {
        StringBuilder sbAppend;
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, int[]> entry : touchRange.entrySet()) {
            sb.append(entry.getKey()).append(" range ").append(entry.getValue()[0]).append('x').append(entry.getValue()[1]).append("; ");
        }
        if (sb.length() == 0) {
            sbAppend = new StringBuilder().append("NO touchscreen range was read (").append(touchNote);
        } else {
            String strTrim = sb.toString().trim();
            sbAppend = new StringBuilder().append(strTrim).append(" (via ").append(rangesSource);
        }
        return sbAppend.append(")").toString();
    }

    static void say(String str) {
        try {
            PrintWriter printWriter = out;
            if (printWriter != null) {
                printWriter.println(str);
            }
        } catch (Throwable th) {
        }
    }

    static boolean maySay(boolean z) {
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (z) {
            if (jCurrentTimeMillis - lastSayAt < 120) {
                return false;
            }
            lastSayAt = jCurrentTimeMillis;
            return true;
        }
        if (sayCount >= 60 || jCurrentTimeMillis - lastSayAt < 300) {
            return false;
        }
        lastSayAt = jCurrentTimeMillis;
        sayCount++;
        return true;
    }

    static TouchDev touchDev(String str) {
        readRanges();
        int[] iArr = touchRange.get(str);
        if (iArr == null || iArr[0] <= 0 || iArr[1] <= 0) {
            return null;
        }
        return new TouchDev(str, iArr[0], iArr[1]);
    }

    static final class TouchDev {
        final int maxX;
        final int maxY;
        final String path;
        int slot = 0;
        final int[] x = new int[16];
        final int[] y = new int[16];
        final boolean[] on = new boolean[16];
        final boolean[] fresh = new boolean[16];
        final boolean[] gone = new boolean[16];
        int fireSlot = -1;

        TouchDev(String str, int i, int i2) {
            this.path = str;
            this.maxX = i;
            this.maxY = i2;
        }

        void event(int i, int i2, int i3) {
            try {
                if (i == 3) {
                    if (i2 == 47) {
                        this.slot = Math.max(0, Math.min(15, i3));
                    } else if (i2 == 57) {
                        if (i3 < 0) {
                            this.gone[this.slot] = true;
                        } else {
                            this.fresh[this.slot] = true;
                            this.on[this.slot] = true;
                        }
                    } else if (i2 == 53) {
                        this.x[this.slot] = i3;
                    } else if (i2 != 54) {
                    } else {
                        this.y[this.slot] = i3;
                    }
                } else if (i != 0 || i2 != 0) {
                } else {
                    frame();
                }
            } catch (Throwable th) {
                InputHelper.touchNote = "touch frame failed: " + th.getClass().getSimpleName();
            }
        }

        double dist(int i, float[] fArr) {
            float f = this.x[i] / this.maxX;
            float f2 = this.y[i] / this.maxY;
            switch (InputHelper.fireRot) {
                case 1:
                    float f3 = 1.0f - f;
                    f = f2;
                    f2 = f3;
                    break;
                case 2:
                    f = 1.0f - f;
                    f2 = 1.0f - f2;
                    break;
                case 3:
                    float f4 = 1.0f - f2;
                    f2 = f;
                    f = f4;
                    break;
            }
            if (fArr != null) {
                fArr[0] = InputHelper.fireW * f;
                fArr[1] = InputHelper.fireH * f2;
            }
            return Math.hypot((f * InputHelper.fireW) - InputHelper.fireX, (f2 * InputHelper.fireH) - InputHelper.fireY);
        }

        private boolean inside(int i) {
            return dist(i, null) <= ((double) InputHelper.fireR) * 1.15d;
        }

        private void explain(int i, boolean z, String str) {
            boolean z2 = System.currentTimeMillis() < InputHelper.testUntil;
            if ((z || z2) && InputHelper.maySay(z2)) {
                float[] fArr = new float[2];
                double dDist = InputHelper.fireW > 0 ? dist(i, fArr) : -1.0d;
                InputHelper.say("OK touch finger raw " + this.x[i] + "," + this.y[i] + " of " + this.maxX + "x" + this.maxY + " on " + this.path + " -> screen " + Math.round(fArr[0]) + "," + Math.round(fArr[1]) + " (fire circle " + InputHelper.fireX + "," + InputHelper.fireY + " r" + InputHelper.fireR + " x1.15=" + Math.round(((double) InputHelper.fireR) * 1.15d) + ", screen " + InputHelper.fireW + "x" + InputHelper.fireH + " rot" + InputHelper.fireRot + ") distance " + Math.round(dDist) + ": " + str);
            }
        }

        private void frame() {
            String str;
            InputHelper.touchFrames++;
            for (int i = 0; i < 16; i++) {
                if (this.fresh[i]) {
                    this.fresh[i] = false;
                    List<Controls.C> list = InputHelper.ctrls;
                    boolean z = InputHelper.fireOn && InputHelper.fireIdx >= 0;
                    boolean z2 = z && inside(i);
                    if (!z) {
                        str = InputHelper.fireOn ? "the fire circle has no pull circle index (fire button or Pull spot not set)" : "aim hold is not armed on the helper (no FIREAREA)";
                    } else if (!z2) {
                        str = "outside the fire circle, ignored";
                    } else if (InputHelper.editMode) {
                        str = "INSIDE, but the helper is in EDIT mode, so it is ignored (it plays only while the game is in front)";
                    } else if (this.fireSlot >= 0) {
                        str = "INSIDE, but another finger already holds fire";
                    } else if (InputHelper.fireIdx >= list.size()) {
                        str = "INSIDE, but the helper has only " + list.size() + " control(s) and the pull circle is number " + InputHelper.fireIdx + " (controls were not sent)";
                    } else if (list.get(InputHelper.fireIdx).isRecoil()) {
                        str = "INSIDE: the pull starts";
                    } else {
                        str = "INSIDE, but control " + InputHelper.fireIdx + " is not a pull circle";
                    }
                    explain(i, z, str);
                    if (System.currentTimeMillis() < InputHelper.testUntil) {
                        double dDist = InputHelper.fireW > 0 ? dist(i, new float[2]) : -1.0d;
                        InputHelper.say("TEST finger=" + (z ? z2 ? "inside" : "outside" : "noarm") + " d=" + (dDist < 0.0d ? 0L : Math.round(dDist)));
                    }
                    if (z2 && !InputHelper.editMode && this.fireSlot < 0 && InputHelper.fireIdx < list.size() && list.get(InputHelper.fireIdx).isRecoil()) {
                        this.fireSlot = i;
                        InputHelper.recoilKey(InputHelper.fireIdx + 900000, list.get(InputHelper.fireIdx), true);
                        InputHelper.say("OK firetouch down at " + this.x[i] + "," + this.y[i]);
                    }
                }
                if (this.gone[i]) {
                    this.gone[i] = false;
                    this.on[i] = false;
                    if (i == this.fireSlot) {
                        this.fireSlot = -1;
                        List<Controls.C> list2 = InputHelper.ctrls;
                        if (InputHelper.fireIdx >= 0 && InputHelper.fireIdx < list2.size() && list2.get(InputHelper.fireIdx).isRecoil()) {
                            InputHelper.recoilKey(InputHelper.fireIdx + 900000, list2.get(InputHelper.fireIdx), false);
                        }
                        InputHelper.say("OK firetouch up");
                    }
                }
            }
        }
    }

    static void handle(int i, int i2, int i3) {
        if (i == 1) {
            if (i3 == 2) {
                return;
            }
            if (editMode) {
                if (out != null) {
                    out.println("KEY " + i2 + " " + (i3 == 1 ? "down" : "up"));
                    return;
                }
                return;
            } else {
                Set<Integer> set = pressed;
                Integer numValueOf = Integer.valueOf(i2);
                if (i3 == 1) {
                    set.add(numValueOf);
                } else {
                    set.remove(numValueOf);
                }
                onKey(i2, i3 == 1);
                return;
            }
        }
        if (i != 2 || editMode) {
            return;
        }
        if (i2 == 0) {
            pendingX += i3;
        } else if (i2 == 1) {
            pendingY += i3;
        }
        wakeMouse();
    }

    static synchronized void index() {
        HashMap map = new HashMap();
        List<Controls.C> list = ctrls;
        for (int i = 0; i < list.size(); i++) {
            Controls.C c = list.get(i);
            if (!c.isPad()) {
                if (c.keys[0] != 0) {
                    map.put(Integer.valueOf(c.keys[0]), new int[]{i, 0});
                }
            } else {
                for (int i2 = 0; i2 < 4; i2++) {
                    if (c.keys[i2] != 0) {
                        map.put(Integer.valueOf(c.keys[i2]), new int[]{i, i2});
                    }
                }
            }
        }
        keyMap.clear();
        keyMap.putAll(map);
        padState.clear();
    }

    static void onKey(int i, boolean z) {
        int[] iArr;
        synchronized (InputHelper.class) {
            iArr = keyMap.get(Integer.valueOf(i));
        }
        if (iArr == null || iArr[0] >= ctrls.size()) {
            return;
        }
        Controls.C c = ctrls.get(iArr[0]);
        int i2 = iArr[1];
        switch (c.type) {
            case 0:
                padKey(iArr[0], c, i2, z);
                return;
            case 1:
                tapKey(i, c, z);
                return;
            case 2:
                holdKey(i, c, z);
                return;
            case 3:
                swipeKey(i, c, z);
                return;
            case 4:
                dragKey(i, c, z);
                return;
            case 5:
            default:
                recoilKey(i, c, z);
                return;
            case 6:
                doubleKey(i, c, z);
                return;
            case 7:
                infiniteKey(i, c, z);
                return;
            case 8:
                longPressKey(i, c, z);
                return;
            case 9:
                sensKey(i, c, z);
                return;
            case 10:
                comboKey(i, c, z);
                return;
        }
    }

    static void padKey(int i, Controls.C c, int i2, boolean z) {
        int[] iArr;
        int i3;
        int i4;
        synchronized (InputHelper.class) {
            iArr = padState.get(Integer.valueOf(i));
            i3 = iArr == null ? 0 : iArr[1];
        }
        int i5 = 1 << i2;
        int i6 = z ? i5 | i3 : (~i5) & i3;
        float f = (i6 & 1) != 0 ? -1.0f : 0.0f;
        if ((i6 & 2) != 0) {
            f += 1.0f;
        }
        float f2 = (i6 & 4) == 0 ? 0.0f : -1.0f;
        if ((i6 & 8) != 0) {
            f2 += 1.0f;
        }
        float fHypot = (float) Math.hypot(f2, f);
        int i7 = -1;
        if (iArr != null) {
            i4 = iArr[0];
        } else {
            i4 = -1;
        }
        if (fHypot == 0.0f) {
            if (i4 >= 0) {
                move(i4, c.cx, c.cy);
                up(i4);
            } else {
                i7 = i4;
            }
        } else {
            float f3 = c.cx + ((f2 / fHypot) * c.r);
            float f4 = c.cy + ((f / fHypot) * c.r);
            if (i4 < 0) {
                int i8 = nextId;
                nextId = i8 + 1;
                down(i8, c.cx, c.cy);
                i7 = i8;
            } else {
                i7 = i4;
            }
            move(i7, f3, f4);
        }
        synchronized (InputHelper.class) {
            padState.put(Integer.valueOf(i), new int[]{i7, i6});
        }
    }

    static void tapKey(final int i, final Controls.C c, boolean z) {
        if (!z || !gestureBusy.add(Integer.valueOf(i))) {
            return;
        }
        final int i2 = nextId;
        nextId = i2 + 1;
        new Thread(new Runnable() { // from class: com.tb.factoryreset.InputHelper$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                InputHelper.lambda$tapKey$1(i2, c, i);
            }
        }, "tap").start();
    }

    static /* synthetic */ void lambda$tapKey$1(int i, Controls.C c, int i2) {
        try {
            down(i, c.cx, c.cy);
            Thread.sleep(45L);
        } catch (Throwable th) {
            Trace.swallow("tap", th);
        }
        up(i);
        gestureBusy.remove(Integer.valueOf(i2));
    }

    static void holdKey(int i, Controls.C c, boolean z) {
        Integer num;
        synchronized (InputHelper.class) {
            num = keyPointer.get(Integer.valueOf(i));
        }
        if (z) {
            if (num != null) {
                return;
            }
            int i2 = nextId;
            nextId = i2 + 1;
            synchronized (InputHelper.class) {
                keyPointer.put(Integer.valueOf(i), Integer.valueOf(i2));
            }
            down(i2, c.cx, c.cy);
            return;
        }
        if (num == null) {
            return;
        }
        synchronized (InputHelper.class) {
            keyPointer.remove(Integer.valueOf(i));
        }
        up(num.intValue());
    }

    static void swipeKey(final int i, final Controls.C c, boolean z) {
        if (!z || !gestureBusy.add(Integer.valueOf(i))) {
            return;
        }
        final int i2 = nextId;
        nextId = i2 + 1;
        new Thread(new Runnable() { // from class: com.tb.factoryreset.InputHelper$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                InputHelper.lambda$swipeKey$2(c, i2, i);
            }
        }, "swipe").start();
    }

    static /* synthetic */ void lambda$swipeKey$2(Controls.C c, int i, int i2) {
        int iMax = Math.max(30, Math.min(3000, c.p[2]));
        try {
            down(i, c.cx, c.cy);
            int iMax2 = Math.max(2, iMax / 16);
            for (int i3 = 1; i3 <= iMax2; i3++) {
                Thread.sleep(iMax / iMax2);
                move(i, c.cx + (((c.p[0] - c.cx) * i3) / iMax2), c.cy + (((c.p[1] - c.cy) * i3) / iMax2));
            }
        } catch (Throwable th) {
            Trace.swallow("swipe", th);
        }
        up(i);
        gestureBusy.remove(Integer.valueOf(i2));
    }

    static void dragKey(final int i, final Controls.C c, boolean z) {
        Integer num;
        synchronized (InputHelper.class) {
            num = keyPointer.get(Integer.valueOf(i));
        }
        if (z) {
            if (num != null || !gestureBusy.add(Integer.valueOf(i))) {
                return;
            }
            final int i2 = nextId;
            nextId = i2 + 1;
            synchronized (InputHelper.class) {
                keyPointer.put(Integer.valueOf(i), Integer.valueOf(i2));
            }
            dragCancel.remove(Integer.valueOf(i));
            new Thread(new Runnable() { // from class: com.tb.factoryreset.InputHelper$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    InputHelper.lambda$dragKey$3(c, i2, i);
                }
            }, "drag").start();
            return;
        }
        if (num == null) {
            return;
        }
        dragCancel.add(Integer.valueOf(i));
        synchronized (InputHelper.class) {
            keyPointer.remove(Integer.valueOf(i));
        }
        up(num.intValue());
    }

    static /* synthetic */ void lambda$dragKey$3(Controls.C c, int i, int i2) {
        int iMax = Math.max(30, Math.min(3000, c.p[2]));
        try {
            down(i, c.cx, c.cy);
            int iMax2 = Math.max(2, iMax / 16);
            for (int i3 = 1; i3 <= iMax2 && !dragCancel.contains(Integer.valueOf(i2)); i3++) {
                Thread.sleep(iMax / iMax2);
                move(i, c.cx + (((c.p[0] - c.cx) * i3) / iMax2), c.cy + (((c.p[1] - c.cy) * i3) / iMax2));
            }
        } catch (Throwable th) {
            Trace.swallow("drag", th);
        }
        gestureBusy.remove(Integer.valueOf(i2));
    }

    static void doubleKey(final int i, final Controls.C c, boolean z) {
        if (!z || !gestureBusy.add(Integer.valueOf(i))) {
            return;
        }
        final int i2 = nextId;
        nextId = i2 + 1;
        new Thread(new Runnable() { // from class: com.tb.factoryreset.InputHelper$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                InputHelper.lambda$doubleKey$4(i2, c, i);
            }
        }, "tap2").start();
    }

    static /* synthetic */ void lambda$doubleKey$4(int i, Controls.C c, int i2) {
        try {
            down(i, c.cx, c.cy);
            Thread.sleep(40L);
            up(i);
            Thread.sleep(90L);
            down(i, c.cx, c.cy);
            Thread.sleep(40L);
            up(i);
        } catch (Throwable th) {
            Trace.swallow("tap2", th);
        }
        gestureBusy.remove(Integer.valueOf(i2));
    }

    static void infiniteKey(final int i, final Controls.C c, boolean z) {
        if (z && gestureBusy.add(Integer.valueOf(i))) {
            new Thread(new Runnable() { // from class: com.tb.factoryreset.InputHelper$$ExternalSyntheticLambda7
                @Override // java.lang.Runnable
                public final void run() {
                    InputHelper.lambda$infiniteKey$5(i, c);
                }
            }, "infinite").start();
        }
    }

    static /* synthetic */ void lambda$infiniteKey$5(int i, Controls.C c) {
        int i2 = nextId;
        nextId = i2 + 1;
        while (pressed.contains(Integer.valueOf(i))) {
            try {
                down(i2, c.cx, c.cy);
                Thread.sleep(35L);
                up(i2);
                Thread.sleep(25L);
            } catch (Throwable th) {
                Trace.swallow("infinite", th);
            }
        }
        gestureBusy.remove(Integer.valueOf(i));
    }

    static void longPressKey(final int i, final Controls.C c, boolean z) {
        if (!z || !gestureBusy.add(Integer.valueOf(i))) {
            return;
        }
        final int iMax = Math.max(80, Math.min(5000, c.p[0] <= 0 ? 700 : c.p[0]));
        final int i2 = nextId;
        nextId = i2 + 1;
        new Thread(new Runnable() { // from class: com.tb.factoryreset.InputHelper$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                InputHelper.lambda$longPressKey$6(i2, c, iMax, i);
            }
        }, "longpress").start();
    }

    static /* synthetic */ void lambda$longPressKey$6(int i, Controls.C c, int i2, int i3) {
        try {
            down(i, c.cx, c.cy);
            Thread.sleep(i2);
        } catch (Throwable th) {
            Trace.swallow("longpress", th);
        }
        up(i);
        gestureBusy.remove(Integer.valueOf(i3));
    }

    static void comboKey(int i, Controls.C c, boolean z) {
        int[] iArr;
        holdKey(i, c, z);
        int i2 = c.p[0];
        if (i2 <= 0) {
            return;
        }
        synchronized (InputHelper.class) {
            iArr = keyMap.get(Integer.valueOf(i2));
        }
        if (iArr == null || iArr[0] >= ctrls.size()) {
            if (!z || out == null) {
                return;
            }
            out.println("ERR combo second key " + i2 + " has no control");
            return;
        }
        Controls.C c2 = ctrls.get(iArr[0]);
        if (c2.type != 2) {
            if (c2.type != 8) {
                if (c2.type != 7) {
                    tapKey(i2, c2, z);
                    return;
                } else {
                    infiniteKey(i2, c2, z);
                    return;
                }
            }
            longPressKey(i2, c2, z);
            return;
        }
        holdKey(i2, c2, z);
    }

    static void sensKey(int i, Controls.C c, boolean z) {
        float f = (c.p[0] <= 0 ? 120 : c.p[0]) / 100.0f;
        float f2 = (c.p[1] <= 0 ? 60 : c.p[1]) / 100.0f;
        if (f <= 0.0f) {
            f = 1.0f;
        }
        if (aimHold) {
            sensMul = z ? f2 / f : 1.0f;
            if (out != null) {
                out.println("OK sens " + String.format(Locale.US, "%.2f", Float.valueOf(lookSens * sensMul)) + (z ? " (held)" : " (released)"));
                return;
            }
            return;
        }
        if (z) {
            sensMul = sensMul == 1.0f ? f2 / f : 1.0f;
            if (out != null) {
                out.println("OK sens " + String.format(Locale.US, "%.2f", Float.valueOf(lookSens * sensMul)));
            }
        }
    }

    static void recoilKey(final int i, final Controls.C c, boolean z) {
        Integer num;
        synchronized (InputHelper.class) {
            num = keyPointer.get(Integer.valueOf(i));
        }
        Math.max(10, Math.min(c.r, c.p[0] > 0 ? c.p[0] : c.r));
        Math.max(20, c.p[1] > 0 ? c.p[1] : DisplayText.DISPLAY_TEXT_MAXIMUM_SIZE);
        int i2 = c.p[3];
        if (z) {
            if (num != null || !gestureBusy.add(Integer.valueOf(i))) {
                return;
            }
            final int i3 = nextId;
            nextId = i3 + 1;
            synchronized (InputHelper.class) {
                keyPointer.put(Integer.valueOf(i), Integer.valueOf(i3));
            }
            new Thread(new Runnable() { // from class: com.tb.factoryreset.InputHelper$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    InputHelper.lambda$recoilKey$7(i3, c, i);
                }
            }, "recoil").start();
            return;
        }
        if (num == null) {
            return;
        }
        synchronized (InputHelper.class) {
            keyPointer.remove(Integer.valueOf(i));
        }
        up(num.intValue());
    }

    static /* synthetic */ void lambda$recoilKey$7(int i, Controls.C c, int i2) {
        String str;
        try {
            int i3 = injOk;
            int i4 = injRefused;
            down(i, c.cx, c.cy);
            if (System.currentTimeMillis() < testUntil) {
                if (injOk > i3) {
                    str = "sent";
                } else {
                    str = injRefused > i4 ? "refused" : "failed";
                }
                say("TEST pull=" + str + " via=" + routeName().replace(' ', '_'));
            }
            if (!held(i2)) {
                up(i);
                gestureBusy.remove(Integer.valueOf(i2));
                return;
            }
            char c2 = 0;
            int i5 = 0;
            while (alive(i2, i)) {
                Controls.C cLiveCircle = liveCircle(i2, c);
                int iMax = Math.max(10, Math.min(cLiveCircle.r, cLiveCircle.p[c2] > 0 ? cLiveCircle.p[c2] : cLiveCircle.r));
                int i6 = 1;
                int iMax2 = Math.max(20, cLiveCircle.p[1] > 0 ? cLiveCircle.p[1] : DisplayText.DISPLAY_TEXT_MAXIMUM_SIZE);
                int i7 = cLiveCircle.p[3];
                long jMax = Math.max(80L, (((long) iMax) * 1000) / ((long) iMax2));
                if (i7 == 1 || (i7 == 2 && i5 % 2 != 0)) {
                    i6 = -1;
                }
                long jCurrentTimeMillis = System.currentTimeMillis();
                while (alive(i2, i)) {
                    long jCurrentTimeMillis2 = System.currentTimeMillis() - jCurrentTimeMillis;
                    if (jCurrentTimeMillis2 >= jMax) {
                        break;
                    }
                    move(i, c.cx, c.cy + (((i6 * iMax) * jCurrentTimeMillis2) / jMax));
                    Thread.sleep(8L);
                }
                if (!alive(i2, i)) {
                    break;
                }
                move(i, c.cx, c.cy + (i6 * iMax));
                i5++;
                if (i7 == 2) {
                    move(i, c.cx, c.cy);
                    Thread.sleep(16L);
                } else {
                    up(i);
                    Thread.sleep(16L);
                    down(i, c.cx, c.cy);
                    if (!held(i2)) {
                        up(i);
                        gestureBusy.remove(Integer.valueOf(i2));
                        return;
                    }
                }
                c2 = 0;
            }
            gestureBusy.remove(Integer.valueOf(i2));
        } catch (Throwable th) {
            Trace.swallow("recoil", th);
        }
    }

    static Controls.C liveCircle(int i, Controls.C c) {
        if (i >= 900000 && i < 910000) {
            List<Controls.C> list = ctrls;
            int i2 = i - 900000;
            if (list != null && i2 >= 0 && i2 < list.size() && list.get(i2).isRecoil()) {
                return list.get(i2);
            }
        }
        return c;
    }

    static boolean alive(int i, int i2) {
        synchronized (InputHelper.class) {
            Integer num = keyPointer.get(Integer.valueOf(i));
            if (num != null && num.intValue() == i2) {
                Iterator<Touch> it = active.iterator();
                while (it.hasNext()) {
                    if (it.next().id == i2) {
                        return true;
                    }
                }
                return false;
            }
            return false;
        }
    }

    static boolean held(int i) {
        boolean z;
        synchronized (InputHelper.class) {
            z = keyPointer.get(Integer.valueOf(i)) != null;
        }
        return z;
    }

    static void wakeMouse() {
        synchronized (MOUSE_LOCK) {
            MOUSE_LOCK.notifyAll();
        }
    }

    static void startMouseLoop() {
        Thread thread = new Thread(new Runnable() { // from class: com.tb.factoryreset.InputHelper$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                InputHelper.lambda$startMouseLoop$8();
            }
        }, "mouse-look");
        thread.setDaemon(true);
        thread.start();
    }

    static /* synthetic */ void lambda$startMouseLoop$8() {
        while (true) {
            if (pendingX == 0 && pendingY == 0 && lookPointer < 0) {
                synchronized (MOUSE_LOCK) {
                    try {
                        try {
                            if (pendingX == 0 && pendingY == 0) {
                                MOUSE_LOCK.wait(1000L);
                            }
                        } catch (Throwable th) {
                            throw th;
                        }
                    } catch (InterruptedException e) {
                        return;
                    }
                }
            }
            try {
                Thread.sleep(Math.max(1, Math.min(40, rateMs)));
                int iRound = pendingX;
                int iRound2 = pendingY;
                if (iRound == 0 && iRound2 == 0) {
                    if (lookPointer >= 0 && System.currentTimeMillis() - lastMove > 60) {
                        up(lookPointer);
                        lookPointer = -1;
                    }
                } else {
                    pendingX -= iRound;
                    pendingY -= iRound2;
                    if (smoothPct > 0) {
                        float fMin = Math.min(0.95f, smoothPct / 100.0f);
                        float f = 1.0f - fMin;
                        smoothFx = (smoothFx * fMin) + (iRound * f);
                        smoothFy = (smoothFy * fMin) + (iRound2 * f);
                        iRound = Math.round(smoothFx);
                        iRound2 = Math.round(smoothFy);
                        smoothFx -= iRound;
                        smoothFy -= iRound2;
                        if (iRound != 0 || iRound2 != 0) {
                        }
                    }
                    if (lookX >= 0.0f) {
                        if (lookPointer < 0) {
                            int i = nextId;
                            nextId = i + 1;
                            lookPointer = i;
                            lookCurX = lookX;
                            lookCurY = lookY;
                            down(lookPointer, lookCurX, lookCurY);
                        }
                        lookCurX += iRound * lookSens * sensMul;
                        lookCurY += iRound2 * lookSens * sensMul;
                        float f2 = lookCurX - lookX;
                        float f3 = lookCurY - lookY;
                        float fHypot = (float) Math.hypot(f2, f3);
                        if (fHypot > lookR && fHypot > 0.0f) {
                            lookCurX = lookX + ((f2 * lookR) / fHypot);
                            lookCurY = lookY + ((f3 * lookR) / fHypot);
                        }
                        move(lookPointer, lookCurX, lookCurY);
                        lastMove = System.currentTimeMillis();
                    }
                }
            } catch (InterruptedException e2) {
                return;
            }
        }
    }

    static synchronized void send(int i, int i2) {
        try {
            int size = active.size();
            if (size == 0) {
                return;
            }
            MotionEvent.PointerProperties[] pointerPropertiesArr = new MotionEvent.PointerProperties[size];
            MotionEvent.PointerCoords[] pointerCoordsArr = new MotionEvent.PointerCoords[size];
            for (int i3 = 0; i3 < size; i3++) {
                Touch touch = active.get(i3);
                pointerPropertiesArr[i3] = new MotionEvent.PointerProperties();
                pointerPropertiesArr[i3].id = touch.id;
                pointerPropertiesArr[i3].toolType = 1;
                pointerCoordsArr[i3] = new MotionEvent.PointerCoords();
                pointerCoordsArr[i3].x = touch.x;
                pointerCoordsArr[i3].y = touch.y;
                pointerCoordsArr[i3].pressure = 1.0f;
                pointerCoordsArr[i3].size = 1.0f;
            }
            int i4 = (i == 5 || i == 6) ? i | (i2 << 8) : i;
            long jUptimeMillis = SystemClock.uptimeMillis();
            if (gestureDown == 0) {
                gestureDown = jUptimeMillis;
            }
            MotionEvent motionEventObtain = MotionEvent.obtain(gestureDown, jUptimeMillis, i4, size, pointerPropertiesArr, pointerCoordsArr, 0, 0, 1.0f, 1.0f, 0, 0, 4098, 0);
            injectOnce(motionEventObtain);
            motionEventObtain.recycle();
        } catch (Throwable th) {
            injectWhy = "building the event failed: " + th.getClass().getName() + " - " + th.getMessage();
        }
    }

    static synchronized boolean injectOnce(MotionEvent motionEvent) {
        Routes.build();
        if (routeIdx < 0) {
            routeIdx = firstBuilt();
            if (routeIdx < 0) {
                injector = 3;
                injectWhy = "none of the four routes could even be built: " + Routes.report().replace('\n', ' ');
                return false;
            }
            injector = routeIdx + 1;
        }
        Routes.R r = Routes.list.get(routeIdx);
        if (injectWith(injectMode, r, motionEvent, true)) {
            return true;
        }
        for (int i = routeIdx + 1; i < Routes.list.size(); i++) {
            Routes.R r2 = Routes.list.get(i);
            if (r2.ok && injectWith(injectMode, r2, motionEvent, true)) {
                routeIdx = i;
                int i2 = i + 1;
                injector = i2;
                lastInject = "route " + i2 + " (" + r2.name + ") took the event after " + r.name + " failed: " + r.why;
                injectWhy = BuildConfig.FLAVOR;
                return true;
            }
        }
        injector = 3;
        return false;
    }

    static int firstBuilt() {
        for (int i = 0; i < Routes.list.size(); i++) {
            if (Routes.list.get(i).ok) {
                return i;
            }
        }
        return -1;
    }

    static String routeName() {
        Routes.build();
        if (routeIdx < 0 || routeIdx >= Routes.list.size()) {
            return "none";
        }
        return Routes.list.get(routeIdx).name;
    }

    static synchronized boolean injectWith(int i, Routes.R r, MotionEvent motionEvent, boolean z) {
        injTried++;
        try {
            Object objInvoke = r.method.invoke(r.target, motionEvent, Integer.valueOf(i));
            if (!(objInvoke instanceof Boolean) || ((Boolean) objInvoke).booleanValue()) {
                injOk++;
                lastInject = "route " + (Routes.list.indexOf(r) + 1) + " (" + r.name + "), mode " + i + ": taken";
                return true;
            }
            injRefused++;
            lastInject = "route " + (Routes.list.indexOf(r) + 1) + " (" + r.name + "), mode " + i + ": the system returned false, so it did not take the event";
            injectWhy = lastInject;
            return false;
        } catch (InvocationTargetException e) {
            InvocationTargetException cause = e.getCause() == null ? e : (InvocationTargetException) e.getCause();
            injThrew++;
            lastInject = "route " + (Routes.list.indexOf(r) + 1) + " (" + r.name + "), mode " + i + ": threw " + chain(cause);
            injectWhy = lastInject;
            Routes.describe(cause);
            if (!z || i == 0) {
                return false;
            }
            boolean zInjectWith = injectWith(0, r, motionEvent, false);
            lastInject += (zInjectWith ? " | the same event as ASYNC was taken" : " | the same event as ASYNC was refused too");
            injectWhy = lastInject;
            return zInjectWith;
        } catch (Throwable th) {
            injThrew++;
            lastInject = "route " + (Routes.list.indexOf(r) + 1) + " (" + r.name + "), mode " + i + ": could not be called, " + chain(th);
            injectWhy = lastInject;
            return false;
        }
    }

    static String chain(Throwable th) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; th != null && i < 4; i++) {
            if (i > 0) {
                sb.append(" -> ");
            }
            sb.append(th.getClass().getName()).append(": ").append(th.getMessage());
            th = th.getCause();
        }
        return sb.toString();
    }

    static synchronized void down(int i, float f, float f2) {
        active.add(new Touch(i, f, f2));
        if (active.size() == 1) {
            send(0, 0);
        } else {
            send(5, active.size() - 1);
        }
    }

    static synchronized void move(int i, float f, float f2) {
        boolean z = false;
        for (Touch touch : active) {
            if (touch.id == i) {
                touch.x = f;
                touch.y = f2;
                z = true;
            }
        }
        if (z) {
            send(2, 0);
        }
    }

    static synchronized void up(int i) {
        if (active.size() <= 1) {
            gestureDown = 0L;
        }
        int i2 = 0;
        while (true) {
            if (i2 >= active.size()) {
                i2 = -1;
                break;
            } else if (active.get(i2).id == i) {
                break;
            } else {
                i2++;
            }
        }
        if (i2 < 0) {
            return;
        }
        if (active.size() == 1) {
            send(1, 0);
            active.clear();
        } else {
            send(6, i2);
            active.remove(i2);
        }
    }

    static synchronized void releaseAll() {
        while (!active.isEmpty()) {
            try {
                up(active.get(active.size() - 1).id);
            } catch (Throwable th) {
                System.out.println("ERR release " + String.valueOf(th));
            }
        }
        keyPointer.clear();
        padState.clear();
        pressed.clear();
        lookPointer = -1;
    }

    /* JADX WARN: Type inference failed for: r0v25, types: [java.lang.Throwable] */
    /* JADX WARN: Type inference failed for: r0v33, types: [java.lang.Throwable] */
    static boolean command(String str) {
        Throwable th = null;
        int i;
        int i2;
        String str2;
        Integer num;
        String str3;
        String str4;
        String str5;
        try {
            String strTrim = str.trim();
            if (strTrim.isEmpty()) {
                return true;
            }
            if (strTrim.equals("STOP")) {
                releaseAll();
                return false;
            }
            if (strTrim.equals("PING")) {
                if (out != null) {
                    PrintWriter printWriter = out;
                    String strRouteName = routeName();
                    if (injectWhy.isEmpty()) {
                        str5 = BuildConfig.FLAVOR;
                    } else {
                        str5 = " why=" + injectWhy;
                    }
                    printWriter.println("PONG injector=" + strRouteName + str5 + " mode=" + injectMode);
                }
                return true;
            }
            if (strTrim.startsWith("TEST ")) {
                String[] strArrSplit = strTrim.substring(5).trim().split(",");
                float f = Float.parseFloat(strArrSplit[0].trim());
                float f2 = Float.parseFloat(strArrSplit[1].trim());
                gestureDown = 0L;
                down(9001, f, f2);
                move(9001, f + 1.0f, f2 + 1.0f);
                up(9001);
                if (out != null) {
                    PrintWriter printWriter2 = out;
                    if (injector == 1) {
                        str3 = "inputmanager";
                    } else {
                        str3 = injector == 2 ? "input-service" : "none";
                    }
                    if (injectWhy.isEmpty()) {
                        str4 = BuildConfig.FLAVOR;
                    } else {
                        str4 = " why=" + injectWhy;
                    }
                    printWriter2.println("TESTED injector=" + str3 + str4);
                }
                return true;
            }
            if (strTrim.startsWith("CTRL ")) {
                List<Controls.C> list = Controls.parse(strTrim.substring(5).trim());
                synchronized (InputHelper.class) {
                    ctrls = list;
                }
                index();
                if (out != null) {
                    out.println("OK ctrl " + list.size());
                }
                return true;
            }
            if (strTrim.startsWith("LOOK ")) {
                String[] strArrSplit2 = strTrim.substring(5).trim().split(",");
                if (strArrSplit2.length >= 4) {
                    lookX = Float.parseFloat(strArrSplit2[0].trim());
                    lookY = Float.parseFloat(strArrSplit2[1].trim());
                    lookR = Float.parseFloat(strArrSplit2[2].trim());
                    lookSens = Float.parseFloat(strArrSplit2[3].trim());
                    if (lookSens <= 0.0f) {
                        lookSens = 1.0f;
                    }
                }
                if (out != null) {
                    out.println("OK look");
                }
                return true;
            }
            if (!strTrim.startsWith("FIREAREA")) {
                if (strTrim.startsWith("FIRE ")) {
                    String[] strArrSplit3 = strTrim.substring(5).trim().split(" ");
                    int i3 = Integer.parseInt(strArrSplit3[0].trim());
                    int i4 = Integer.parseInt(strArrSplit3[1].trim());
                    String strTrim2 = strArrSplit3.length > 2 ? strArrSplit3[2].trim() : "down";
                    synchronized (InputHelper.class) {
                        num = keyPointer.get(910000);
                    }
                    if (strTrim2.equalsIgnoreCase("down")) {
                        if (num == null) {
                            int i5 = nextId;
                            nextId = i5 + 1;
                            synchronized (InputHelper.class) {
                                keyPointer.put(910000, Integer.valueOf(i5));
                            }
                            down(i5, i3, i4);
                        }
                    } else if (strTrim2.equalsIgnoreCase("move")) {
                        if (num != null) {
                            move(num.intValue(), i3, i4);
                        }
                    } else if (num != null) {
                        synchronized (InputHelper.class) {
                            keyPointer.remove(910000);
                        }
                        up(num.intValue());
                    }
                    return true;
                }
                if (strTrim.startsWith("RECOIL ")) {
                    String[] strArrSplit4 = strTrim.substring(7).trim().split(" ");
                    int i6 = Integer.parseInt(strArrSplit4[0].trim());
                    boolean z = strArrSplit4.length < 2 || strArrSplit4[1].trim().equalsIgnoreCase("down");
                    List<Controls.C> list2 = ctrls;
                    if (i6 >= 0 && i6 < list2.size() && list2.get(i6).isRecoil()) {
                        recoilKey(900000 + i6, list2.get(i6), z);
                        if (out != null) {
                            out.println("OK recoil " + i6 + " " + (z ? "down" : "up"));
                        }
                    } else if (out != null) {
                        out.println("ERR no recoil circle at " + i6);
                    }
                    return true;
                }
                if (strTrim.startsWith("TOUCHTEST")) {
                    readRanges();
                    testUntil = System.currentTimeMillis() + 20000;
                    if (out != null) {
                        PrintWriter printWriter3 = out;
                        String str6 = touchSummary();
                        long j = touchFrames;
                        if (fireOn) {
                            str2 = fireX + "," + fireY + " r" + fireR + " screen " + fireW + "x" + fireH + " rot" + fireRot;
                        } else {
                            str2 = "NOT armed";
                        }
                        printWriter3.println("OK touchtest on for 20 s: touch the screen now. " + str6 + " | touch frames seen so far " + j + " | fire circle " + str2);
                    }
                    say("TEST range=" + (touchRange.isEmpty() ? "no" : "yes") + " devs=" + touchRange.size());
                    say("TEST fire=" + ((!fireOn || fireIdx < 0) ? "noarm" : "armed") + " idx=" + fireIdx + " ctrls=" + ctrls.size() + " mode=" + (editMode ? "edit" : "play"));
                    return true;
                }
                if (strTrim.equals("DIAG")) {
                    if (out != null) {
                        out.println("DIAG mode=" + injectMode + " injector=" + (routeIdx < 0 ? "untried" : routeName()) + " tried=" + injTried + " taken=" + injOk + " refused=" + injRefused + " threw=" + injThrew + " last=" + (lastInject.isEmpty() ? "nothing yet" : lastInject) + " why=" + (injectWhy.isEmpty() ? "none" : injectWhy) + " gate=" + gateLast + (Routes.permissionDenied ? " PERMISSION_DENIED " + Routes.permissionWhy : BuildConfig.FLAVOR) + " routes=[" + Routes.report().replace('\n', ' ') + "]");
                    }
                    return true;
                }
                if (strTrim.startsWith("SMOOTH ")) {
                    try {
                        smoothPct = Math.max(0, Math.min(90, Integer.parseInt(strTrim.substring(7).trim())));
                    } catch (Throwable thc) {
                        Trace.swallow("helper.smooth", thc);
                    }
                    if (out != null) {
                        out.println("OK smooth " + smoothPct + (smoothPct == 0 ? " (raw)" : "%"));
                    }
                    return true;
                }
                if (strTrim.startsWith("AIMHOLD ")) {
                    aimHold = "0".equals(strTrim.substring(8).trim()) ? false : true;
                    sensMul = 1.0f;
                    if (out != null) {
                        out.println("OK aimhold " + (aimHold ? "hold" : "switch"));
                    }
                    return true;
                }
                if (strTrim.startsWith("INJMODE ")) {
                    try {
                        i = Integer.parseInt(strTrim.substring(8).trim());
                    } catch (Throwable th2) {
                        i = 2;
                    }
                    injectMode = i != 0 ? 2 : 0;
                    if (out != null) {
                        out.println("OK injmode " + injectMode);
                    }
                    return true;
                }
                if (strTrim.startsWith("RATE ")) {
                    try {
                        i2 = Integer.parseInt(strTrim.substring(5).trim());
                    } catch (Throwable th3) {
                        i2 = 125;
                    }
                    int iMax = Math.max(50, Math.min(1000, i2));
                    rateMs = Math.max(1, Math.round(1000.0f / iMax));
                    if (out != null) {
                        out.println("OK rate " + iMax);
                        return true;
                    }
                    return true;
                }
                if (strTrim.startsWith("MODE ")) {
                    editMode = strTrim.substring(5).trim().equalsIgnoreCase("edit");
                    if (editMode) {
                        Iterator it = new ArrayList(keyPointer.keySet()).iterator();
                        while (it.hasNext()) {
                            up(keyPointer.get((Integer) it.next()).intValue());
                        }
                        keyPointer.clear();
                    }
                    if (out != null) {
                        out.println("OK mode " + (editMode ? "edit" : "play"));
                        return true;
                    }
                    return true;
                }
                return true;
            }
            try {
                String[] strArrSplit5 = strTrim.substring(8).trim().split(" ");
                if (strArrSplit5.length < 7) {
                    fireOn = false;
                    if (out != null) {
                        out.println("OK firearea off");
                    }
                    return true;
                }
                fireX = Integer.parseInt(strArrSplit5[0]);
                fireY = Integer.parseInt(strArrSplit5[1]);
                fireR = Integer.parseInt(strArrSplit5[2]);
                fireW = Integer.parseInt(strArrSplit5[3]);
                fireH = Integer.parseInt(strArrSplit5[4]);
                fireRot = Integer.parseInt(strArrSplit5[5]);
                fireIdx = Integer.parseInt(strArrSplit5[6]);
                fireOn = true;
                sayCount = 0;
                readRanges();
                if (out == null) {
                    return true;
                }
                out.println("OK firearea " + fireX + "," + fireY + " r" + fireR + " (x1.15 = " + Math.round(((double) fireR) * 1.15d) + ") screen " + fireW + "x" + fireH + " rot" + fireRot + " idx" + fireIdx + " | pull circles known to the helper: " + ctrls.size() + " | mode " + (editMode ? "EDIT (will not fire)" : "play") + " | touch: " + touchSummary() + " | touch frames seen so far " + touchFrames);
                return true;
            } catch (Throwable th4) {
                th = th4;
            }
            th = th;
            if (out != null) {
                out.println("ERR " + th.getClass().getSimpleName());
                return true;
            }
            return true;
        } catch (Throwable th5) {
            th = th5;
        }
            return true;
    }
}
