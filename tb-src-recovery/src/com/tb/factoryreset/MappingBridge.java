package com.tb.factoryreset;

import android.content.Context;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class MappingBridge {
    static final String HELPER_LOG = "/data/local/tmp/tbfr_helper.log";
    static final int PORT = 47120;
    static final String SCAN_PIDS = "o=$(ps -A -o PID,ARGS 2>/dev/null); if [ $(echo \"$o\" | wc -l) -gt 10 ]; then echo \"$o\" | grep '[c]om.tb.factoryreset.InputHelper' | while read p r; do echo $p; done; else for d in /proc/[0-9]*; do tr '\\0' ' ' < $d/cmdline 2>/dev/null | grep -q '[c]om.tb.factoryreset.InputHelper' && echo ${d#/proc/}; done; fi";
    static volatile KeySink keySink;
    private static volatile PrintWriter out;
    private static volatile boolean running;
    private static volatile Socket sock;
    static volatile String lastError = BuildConfig.FLAVOR;
    static volatile String lastReport = BuildConfig.FLAVOR;
    static volatile String lastAck = BuildConfig.FLAVOR;
    private static final Object ENSURE = new Object();
    static volatile String ensureLine = BuildConfig.FLAVOR;
    private static final ExecutorService SENDER = Executors.newSingleThreadExecutor(new ThreadFactory() { // from class: com.tb.factoryreset.MappingBridge$$ExternalSyntheticLambda0
        @Override // java.util.concurrent.ThreadFactory
        public final Thread newThread(Runnable runnable) {
            return MappingBridge.lambda$static$2(runnable);
        }
    });
    static volatile int generation = 0;
    static volatile long aimTestStart = 0;
    static volatile String aimRange = BuildConfig.FLAVOR;
    static volatile String aimFire = BuildConfig.FLAVOR;
    static volatile String aimFinger = BuildConfig.FLAVOR;
    static volatile String aimFingerD = BuildConfig.FLAVOR;
    static volatile String aimPull = BuildConfig.FLAVOR;
    static volatile String aimPullVia = BuildConfig.FLAVOR;

    interface KeySink {
        void onKey(int i, boolean z);
    }

    private MappingBridge() {
    }

    static boolean running() {
        return running && out != null;
    }

    static String ensure(final Context context, long j) {
        boolean zRunning = running();
        String str = BuildConfig.FLAVOR;
        if (zRunning) {
            ensureLine = BuildConfig.FLAVOR;
            return BuildConfig.FLAVOR;
        }
        if (!KeepAliveService.wantsBridge(context)) {
            return "The helper was stopped by hand. Start it from Gaming.";
        }
        if (!Shell.ready(Adb.get(context)) && !Shell.shizukuReady()) {
            ensureLine = "The helper cannot start: no wireless adb and no Shizuku. Turn on Wireless debugging (Connection) or start Shizuku.";
            Activator.log("Helper: " + ensureLine);
            return ensureLine;
        }
        final String[] strArr = {null};
        Thread thread = new Thread(new Runnable() { // from class: com.tb.factoryreset.MappingBridge$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                MappingBridge.lambda$ensure$0(strArr, context);
            }
        }, "bridge-ensure");
        thread.setDaemon(true);
        thread.start();
        try {
            thread.join(j);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (running()) {
            ensureLine = BuildConfig.FLAVOR;
            Activator.log("Helper: up before the game.");
            return BuildConfig.FLAVOR;
        }
        if (strArr[0] == null) {
            str = " in " + (j / 1000) + " s (still trying)";
        }
        ensureLine = "The helper did not come up" + str + ": " + ((lastError == null || lastError.isEmpty()) ? "see the bridge steps in LOG" : lastError) + ".";
        Activator.log("Helper: " + ensureLine);
        return ensureLine;
    }

    static /* synthetic */ void lambda$ensure$0(String[] strArr, Context context) {
        synchronized (ENSURE) {
            if (running()) {
                strArr[0] = BuildConfig.FLAVOR;
                return;
            }
            try {
                start(context);
            } catch (Throwable th) {
                Trace.swallow("bridge.ensure", th);
            }
            strArr[0] = running() ? BuildConfig.FLAVOR : "x";
        }
    }

    static String start(Context context) {
        String strStartSteps = startSteps(context);
        lastReport = strStartSteps;
        for (String str : strStartSteps.split("\n")) {
            Trace.step("bridge: " + str);
        }
        return strStartSteps;
    }

    private static String startSteps(Context context) {
        Throwable th = null;
        AdbManager adbManager;
        String str;
        int i;
        String strTrim;
        String str2;
        String str3;
        String strReplace;
        String str4;
        String str5;
        if (running()) {
            return "The bridge is already connected.";
        }
        stop();
        StringBuilder sb = new StringBuilder();
        AdbManager adbManager2 = Adb.get(context);
        if (!Shell.ready(adbManager2)) {
            sb.append("1. adb session: none (").append(Adb.lastError).append(")\n");
            sb.append("   Opening one ...\n");
            AdbManager adbManagerOpenSession = Activator.openSession(context);
            if (adbManagerOpenSession == null) {
                sb.append("   Could not open one: ").append(Adb.lastError).append("\n");
                sb.append("   Nothing else can run without it. Press ACTIVATE ALL, then try again.\n");
                lastError = "no adb session";
                return sb.toString();
            }
            Adb.adopt(adbManagerOpenSession);
            sb.append("   adb session opened.\n");
            adbManager = adbManagerOpenSession;
        } else {
            sb.append("1. adb session: connected.\n");
            adbManager = adbManager2;
        }
        sb.append("2. Wireless debugging: ").append(Wireless.isOn(context) ? "on" : "off").append(", this app may switch it on by itself: ").append(Wireless.canWrite(context) ? "yes" : "no").append(".\n");
        String strTrim2 = Shell.run(adbManager, "pm path " + context.getPackageName()).trim();
        int iIndexOf = strTrim2.indexOf(58);
        String strTrim3 = iIndexOf >= 0 ? strTrim2.substring(iIndexOf + 1).trim() : BuildConfig.FLAVOR;
        if (strTrim3.isEmpty()) {
            sb.append("3. The app's own apk: not found (pm path said ").append(strTrim2.replace('\n', ' ')).append(").\n");
            lastError = "apk path not found";
            return sb.toString();
        }
        String strReplace2 = Shell.run(adbManager, "ls -l " + strTrim3 + " 2>&1").trim().replace('\n', ' ');
        String strTrim4 = Shell.run(adbManager, "head -c 4 " + strTrim3 + " 2>/dev/null | od -c | head -1").trim();
        sb.append("3. The app's own apk: ").append(strTrim3).append("\n   ").append(strReplace2).append(strTrim4.isEmpty() ? BuildConfig.FLAVOR : "\n   first bytes: " + strTrim4).append("\n");
        String strPidOf = pidOf(adbManager);
        Shell.run(adbManager, "killall -9 tbfrhelper 2>/dev/null; true");
        Shell.run(adbManager, "o=$(ps -A -o PID,ARGS 2>/dev/null); if [ $(echo \"$o\" | wc -l) -gt 10 ]; then echo \"$o\" | grep '[c]om.tb.factoryreset.InputHelper' | while read p r; do echo $p; done; else for d in /proc/[0-9]*; do tr '\\0' ' ' < $d/cmdline 2>/dev/null | grep -q '[c]om.tb.factoryreset.InputHelper' && echo ${d#/proc/}; done; fi | while read p; do kill -9 $p 2>/dev/null; done; true");
        sleepQuiet(400L);
        String str6 = "pid ";
        sb.append("4. Old helper: ").append(strPidOf.isEmpty() ? "none was running" : "pid " + strPidOf + ", stopped now").append(".\n");
        sb.append("4.1 Touch gate: ").append(TouchGate.setOff(context)).append("\n");
        String strPrepare = HelperDex.prepare(adbManager, strTrim3);
        boolean zStartsWith = strPrepare.startsWith("written from the apk:");
        sb.append("4.2 The helper's dex: ").append(strPrepare).append("\n");
        boolean zIsEmpty = Shell.run(adbManager, "command -v setsid 2>/dev/null").trim().isEmpty();
        ArrayList arrayList = new ArrayList();
        ArrayList arrayList2 = new ArrayList();
        ArrayList arrayList3 = new ArrayList();
        String str7 = !zIsEmpty ? "setsid nohup " : "nohup ";
        if (zStartsWith) {
            arrayList.add(str7 + "app_process -Djava.class.path=/data/local/tmp/tbfr.dex --nice-name=tbfrhelper /data/local/tmp com.tb.factoryreset.InputHelper 47120");
            arrayList2.add("app_process against the dex taken out of our apk, named tbfrhelper" + (!zIsEmpty ? ", detached with setsid" : BuildConfig.FLAVOR));
            arrayList3.add("/data/local/tmp/tbfr.dex");
            arrayList.add(str7 + "app_process -Djava.class.path=/data/local/tmp/tbfr.dex /data/local/tmp com.tb.factoryreset.InputHelper 47120");
            arrayList2.add("app_process against the dex taken out of our apk, unnamed");
            arrayList3.add("/data/local/tmp/tbfr.dex");
        }
        arrayList.add(str7 + "app_process -Djava.class.path=" + strTrim3 + " --nice-name=tbfrhelper /data/local/tmp com.tb.factoryreset.InputHelper 47120");
        arrayList2.add("app_process, the installed apk as its classpath, named tbfrhelper");
        arrayList3.add(strTrim3);
        arrayList.add(str7 + "app_process -Djava.class.path=" + strTrim3 + " /system/bin com.tb.factoryreset.InputHelper 47120");
        arrayList2.add("app_process, the installed apk as its classpath");
        arrayList3.add(strTrim3);
        arrayList.add(str7 + "app_process /system/bin com.tb.factoryreset.InputHelper 47120");
        arrayList2.add("app_process with CLASSPATH in the environment");
        arrayList3.add(strTrim3);
        String strReplace3 = Shell.run(adbManager, "cp -f " + strTrim3 + " /data/local/tmp/tbfr_helper.apk 2>&1; ls -l /data/local/tmp/tbfr_helper.apk 2>&1").trim().replace('\n', ' ');
        if (strReplace3.contains("/data/local/tmp/tbfr_helper.apk") && !strReplace3.contains("No such file")) {
            arrayList.add(str7 + "app_process -Djava.class.path=/data/local/tmp/tbfr_helper.apk --nice-name=tbfrhelper /data/local/tmp com.tb.factoryreset.InputHelper 47120");
            arrayList2.add("app_process, a copy of the apk in /data/local/tmp");
            arrayList3.add("/data/local/tmp/tbfr_helper.apk");
        } else {
            sb.append("4.3 A copy of the apk in /data/local/tmp could not be made: ").append(strReplace3).append("\n");
        }
        String str8 = BuildConfig.FLAVOR;
        int i2 = 0;
        while (true) {
            if (i2 >= arrayList.size()) {
                str = "listening";
                break;
            }
            String str9 = str8;
            String str10 = "CLASSPATH=" + ((String) arrayList3.get(i2)) + " " + ((String) arrayList.get(i2));
            int i3 = i2 + 1;
            sb.append("5.").append(i3).append(" Starting it: ").append((String) arrayList2.get(i2)).append(".\n");
            sb.append("     Command: ").append(str10).append("\n");
            str = "listening";
            try {
                strTrim = Shell.run(adbManager, "timeout 3 " + str10 + " 2>&1; echo rc=$?", 14000L).trim();
            } catch (Throwable thc) {
                strTrim = "the shell call itself failed: " + thc.getClass().getSimpleName();
            }
            int iLastIndexOf = strTrim.lastIndexOf("rc=");
            if (iLastIndexOf >= 0) {
                String strTrim5 = strTrim.substring(iLastIndexOf + 3).trim();
                strTrim = strTrim.substring(0, iLastIndexOf).trim();
                str2 = strTrim5;
            } else {
                str2 = BuildConfig.FLAVOR;
            }
            StringBuilder sbAppend = sb.append("     3-second run, exit code ").append(str2.isEmpty() ? "not reported" : str2);
            if (str2.equals("124")) {
                str3 = " (still running when the 3 seconds ran out, which is what a helper that is listening looks like)";
            } else if (str2.equals("0")) {
                str3 = " (it exited by itself straight away, so it never stayed up)";
            } else {
                str3 = str2.isEmpty() ? " (the shell did not report one)" : " (it failed)";
            }
            sbAppend.append(str3).append(":\n");
            if (strTrim.isEmpty()) {
                sb.append("       it printed nothing.\n");
            } else {
                Iterator<String> it = head(strTrim, 8).iterator();
                while (it.hasNext()) {
                    sb.append("       | ").append(it.next()).append("\n");
                }
            }
            try {
                strReplace = Shell.run(adbManager, ("rm -f /data/local/tmp/tbfr_helper.log; " + str10 + " >/data/local/tmp/tbfr_helper.log 2>&1 &") + " echo detached-rc=$?", 14000L).trim().replace('\n', ' ');
            } catch (Throwable th2) {
                strReplace = "the shell call itself failed: " + th2.getClass().getSimpleName();
            }
            StringBuilder sbAppend2 = sb.append("     Started detached; the shell said: ");
            if (strReplace.isEmpty()) {
                strReplace = "nothing";
            }
            sbAppend2.append(strReplace).append("\n");
            String strPidOf2 = str9;
            for (int i4 = 0; i4 < 10 && strPidOf2.isEmpty(); i4++) {
                sleepQuiet(250L);
                strPidOf2 = pidOf(adbManager);
            }
            String strLogTail = logTail(context, 8);
            StringBuilder sbAppend3 = sb.append("     After 2.5 s: process ");
            if (strPidOf2.isEmpty()) {
                str5 = "not running";
                str4 = str6;
            } else {
                str4 = str6;
                str5 = str4 + strPidOf2;
            }
            sbAppend3.append(str5).append(", port ").append(listening(adbManager).isEmpty() ? "nothing listening" : str).append(".\n");
            sb.append("     It wrote: ").append(strLogTail.isEmpty() ? "nothing, so it never ran" : strLogTail).append("\n");
            if (strPidOf2.isEmpty() && strLogTail.isEmpty()) {
                str8 = strPidOf2;
                str6 = str4;
                i2 = i3;
            } else {
                str8 = strPidOf2;
                break;
            }
        }
        if (!str8.isEmpty() || !logTail(context, 2).isEmpty()) {
            i = 0;
        } else {
            sb.append("5.4 One direct run, to hear it (three seconds):\n");
            i = 0;
            sb.append("     ").append(Shell.run(adbManager, "timeout 3 app_process -Djava.class.path=" + ((String) arrayList3.get(0)) + " /data/local/tmp com.tb.factoryreset.InputHelper 47120 2>&1", 9000L).trim().replace('\n', ' ')).append("\n");
        }
        sb.append("6. Port ").append(PORT).append(": ").append(listening(adbManager).isEmpty() ? "nothing is listening" : str).append(".\n");
        sb.append("6.1 Ping: ").append(pingLine()).append("\n");
        String strLogTail2 = logTail(context, 6);
        if (!strLogTail2.isEmpty()) {
            sb.append("7. It wrote: ").append(strLogTail2).append("\n");
        }
        for (int i5 = i; i5 < 12; i5++) {
            try {
                Socket socket = new Socket();
                socket.connect(new InetSocketAddress("127.0.0.1", PORT), 600);
                sock = socket;
                try {
                    out = new PrintWriter(socket.getOutputStream(), true);
                    final BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                    String line = bufferedReader.readLine();
                    try {
                        running = true;
                        generation++;
                        Thread thread = new Thread(new Runnable() { // from class: com.tb.factoryreset.MappingBridge$$ExternalSyntheticLambda2
                            @Override // java.lang.Runnable
                            public final void run() {
                                MappingBridge.lambda$startSteps$1(bufferedReader);
                            }
                        }, "bridge-read");
                        thread.setDaemon(true);
                        thread.start();
                        StringBuilder sbAppend4 = sb.append("8. Connect: connected. ");
                        if (line == null) {
                            line = "The helper said nothing.";
                        }
                        sbAppend4.append(line).append("\n");
                        sb.append("8.1 Ping: ").append(pingLine()).append("\n");
                        lastError = BuildConfig.FLAVOR;
                        return sb.toString();
                    } catch (Throwable th3) {
                        th = th3;
                        lastError = th.getClass().getSimpleName();
                        sleepQuiet(300L);
                    }
                } catch (Throwable th4) {
                    th = th4;
                }
            } catch (Throwable th5) {
                th = th5;
            }
        }
        sb.append("8. Connect: ").append(lastError).append(" on 127.0.0.1:").append(PORT).append(".\n");
        String strLogTail3 = logTail(context, 10);
        if (!strLogTail3.isEmpty()) {
            sb.append("   It wrote: ").append(strLogTail3).append("\n");
        }
        sb.append("   Process now: ").append(pidOf(adbManager).isEmpty() ? "gone" : "still running").append(".\n");
        return sb.toString();
    }

    static /* synthetic */ void lambda$startSteps$1(BufferedReader bufferedReader) {
        while (true) {
            try {
                String line = bufferedReader.readLine();
                if (line == null) {
                    break;
                }
                if (line.startsWith("KEY ")) {
                    String[] strArrSplit = line.split(" ");
                    if (strArrSplit.length >= 3 && keySink != null) {
                        try {
                            keySink.onKey(Integer.parseInt(strArrSplit[1]), strArrSplit[2].equals("down"));
                        } catch (Throwable th) {
                            Trace.swallow("MappingBridge:key", th);
                        }
                    }
                } else if (line.startsWith("TEST ")) {
                    aimLine(line.substring(5).trim());
                } else if (line.startsWith("ERR ")) {
                    lastError = line.substring(4);
                } else if (line.startsWith("TESTED") || line.startsWith("PONG") || line.startsWith("DIAG") || line.startsWith("OK ")) {
                    lastAck = line;
                    if (line.startsWith("OK touch") || line.startsWith("OK firetouch") || line.startsWith("OK firearea")) {
                        Activator.log("Helper: " + line);
                    }
                }
            } catch (Throwable th2) {
                Trace.swallow("MappingBridge.reader", th2);
            }
        }
        running = false;
        Trace.step("bridge: the helper connection ended");
    }

    private static List<String> head(String str, int i) {
        ArrayList arrayList = new ArrayList();
        for (String str2 : str.split("\n")) {
            if (arrayList.size() >= i) {
                break;
            }
            String strTrim = str2.trim();
            if (!strTrim.isEmpty()) {
                arrayList.add(strTrim);
            }
        }
        return arrayList;
    }

    static String pingLine() {
        String str = BuildConfig.FLAVOR;
        long jCurrentTimeMillis = System.currentTimeMillis();
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress("127.0.0.1", PORT), 800);
            socket.setSoTimeout(1500);
            PrintWriter printWriter = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            String line = bufferedReader.readLine();
            printWriter.println("PING");
            String line2 = bufferedReader.readLine();
            long jCurrentTimeMillis2 = System.currentTimeMillis() - jCurrentTimeMillis;
            if (line2 == null || !line2.startsWith("PONG")) {
                return line2 != null ? "the helper answered \"" + line2 + "\" instead of PONG, in " + jCurrentTimeMillis2 + " ms." : "the connection opened but the helper closed it without answering, in " + jCurrentTimeMillis2 + " ms.";
            }
            return "the helper answered PONG in " + jCurrentTimeMillis2 + " ms" + (line == null ? BuildConfig.FLAVOR : " (it said \"" + line + "\" when it connected)") + ".";
        } catch (ConnectException e) {
            return "no answer: nothing is listening on 47120 (ConnectException).";
        } catch (SocketTimeoutException e2) {
            return "no answer within " + (System.currentTimeMillis() - jCurrentTimeMillis) + " ms: the connection opened but nothing was said (SocketTimeoutException).";
        } catch (Throwable th) {
            long jCurrentTimeMillis3 = System.currentTimeMillis() - jCurrentTimeMillis;
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() != null) {
                str = " - " + th.getMessage();
            }
            return "no answer in " + jCurrentTimeMillis3 + " ms: " + simpleName + str;
        } finally {
            try {
                socket.close();
            } catch (Throwable th2) {
                Trace.swallow("bridge.ping", th2);
            }
        }
    }

    static String pidOf(AdbManager adbManager) {
        try {
            return Shell.run(adbManager, "o=$(ps -A -o PID,ARGS 2>/dev/null); if [ $(echo \"$o\" | wc -l) -gt 10 ]; then echo \"$o\" | grep '[c]om.tb.factoryreset.InputHelper' | while read p r; do echo $p; done; else for d in /proc/[0-9]*; do tr '\\0' ' ' < $d/cmdline 2>/dev/null | grep -q '[c]om.tb.factoryreset.InputHelper' && echo ${d#/proc/}; done; fi 2>/dev/null").trim().replace('\n', ' ');
        } catch (Throwable th) {
            Trace.swallow("bridge.pid", th);
            return BuildConfig.FLAVOR;
        }
    }

    static String listening(AdbManager adbManager) {
        try {
            return Shell.run(adbManager, "cat /proc/net/tcp /proc/net/tcp6 2>/dev/null | grep -i ':B800 '").trim();
        } catch (Throwable th) {
            Trace.swallow("bridge.listen", th);
            return BuildConfig.FLAVOR;
        }
    }

    private static void sleepQuiet(long j) {
        try {
            Thread.sleep(j);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static String helperState(Context context) {
        AdbManager adbManager = Adb.get(context);
        if (!Shell.ready(adbManager)) {
            return "No adb connection, so the helper cannot be checked: " + Adb.lastError;
        }
        String strPidOf = pidOf(adbManager);
        String strLogTail = logTail(context, 6);
        return (strPidOf.isEmpty() ? "The helper process is not running." : "The helper process is running (pid " + strPidOf + ").") + (strLogTail.isEmpty() ? " It wrote nothing to /data/local/tmp/tbfr_helper.log." : " It wrote: " + strLogTail);
    }

    static String logTail(Context context, int i) {
        AdbManager adbManager = Adb.get(context);
        if (!Shell.ready(adbManager)) {
            return BuildConfig.FLAVOR;
        }
        try {
            return Shell.run(adbManager, "tail -n " + Math.max(1, i) + " /data/local/tmp/tbfr_helper.log 2>/dev/null").trim().replace('\n', ' ').replace("\r", " ");
        } catch (Throwable th) {
            Trace.swallow("helper.log", th);
            return BuildConfig.FLAVOR;
        }
    }

    static /* synthetic */ Thread lambda$static$2(Runnable runnable) {
        Thread thread = new Thread(runnable, "bridge-send");
        thread.setDaemon(true);
        return thread;
    }

    static void send(final String str) {
        try {
            SENDER.execute(new Runnable() { // from class: com.tb.factoryreset.MappingBridge$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    MappingBridge.sendNow(str);
                }
            });
        } catch (Throwable th) {
            Trace.swallow("MappingBridge.queue", th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void sendNow(String str) {
        try {
            if (out == null) {
                if (str.length() > 20) {
                    str = str.substring(0, 20);
                }
                lastError = "bridge not connected, so \"" + str + "\" was not sent";
                Trace.step(lastError);
                return;
            }
            out.println(str);
            if (out.checkError()) {
                lastError = "the helper's connection broke while sending; the background service restarts the bridge";
                Trace.step(lastError);
                running = false;
            }
        } catch (Throwable th) {
            Trace.swallow("MappingBridge.send", th);
        }
    }

    static void push(Context context, String str) {
        if (running()) {
            send("CTRL " + Controls.serialize(Controls.load(context, str)));
            send("LOOK " + GameBoost.mapLook(context, str));
            send("RATE " + GameBoost.pollHz(context));
            send("INJMODE " + GameBoost.injMode(context));
            send("SMOOTH " + GameBoost.smooth(context));
            send("AIMHOLD " + (GameBoost.aimHold(context) ? 1 : 0));
        }
    }

    static void fire(int i, int i2, String str) {
        send("FIRE " + i + " " + i2 + " " + str);
    }

    static void fireArea(int i, int i2, int i3, int i4, int i5, int i6, int i7) {
        send(i7 < 0 ? "FIREAREA off" : "FIREAREA " + i + " " + i2 + " " + i3 + " " + i4 + " " + i5 + " " + i6 + " " + i7);
    }

    static void touchTest() {
        send("TOUCHTEST");
    }

    static boolean aimTestActive() {
        return aimTestStart > 0 && System.currentTimeMillis() - aimTestStart < 22000;
    }

    static void aimTestBegin() {
        aimTestStart = System.currentTimeMillis();
        aimRange = BuildConfig.FLAVOR;
        aimFire = BuildConfig.FLAVOR;
        aimFinger = BuildConfig.FLAVOR;
        aimFingerD = BuildConfig.FLAVOR;
        aimPull = BuildConfig.FLAVOR;
        aimPullVia = BuildConfig.FLAVOR;
    }

    static void aimTestEnd() {
        aimTestStart = 0L;
    }

    static void aimLine(String str) {
        try {
            for (String str2 : str.split("\\s+")) {
                int iIndexOf = str2.indexOf(61);
                if (iIndexOf > 0) {
                    String strSubstring = str2.substring(0, iIndexOf);
                    String strSubstring2 = str2.substring(iIndexOf + 1);
                    if (strSubstring.equals("range")) {
                        aimRange = strSubstring2;
                    } else if (strSubstring.equals("fire")) {
                        aimFire = strSubstring2;
                    } else if (strSubstring.equals("finger")) {
                        aimFinger = strSubstring2;
                    } else if (strSubstring.equals("d")) {
                        aimFingerD = strSubstring2;
                    } else if (strSubstring.equals("pull")) {
                        aimPull = strSubstring2;
                    } else if (strSubstring.equals("via")) {
                        aimPullVia = strSubstring2.replace('_', ' ');
                    }
                }
            }
        } catch (Throwable th) {
            Trace.swallow("bridge.aimtest", th);
        }
    }

    static String aimSentence() {
        String str;
        if ("no".equals(aimRange)) {
            return "The touchscreen range could not be read";
        }
        if ("noarm".equals(aimFire)) {
            return "Fire circle not armed: place the fire button";
        }
        if ("sent".equals(aimPull)) {
            return "Pull sent: all three stages work";
        }
        if ("refused".equals(aimPull) || "failed".equals(aimPull)) {
            return "Finger inside, but the pull was refused";
        }
        if ("inside".equals(aimFinger)) {
            return "Finger inside the circle, starting the pull";
        }
        if (!"outside".equals(aimFinger)) {
            return "yes".equals(aimRange) ? "Range read: touch the fire circle now" : "Waiting for the helper ...";
        }
        if (aimFingerD.isEmpty()) {
            str = BuildConfig.FLAVOR;
        } else {
            str = " (" + aimFingerD + " px)";
        }
        return "Finger seen, but outside the circle" + str;
    }

    static String aimShort() {
        if ("no".equals(aimRange)) {
            return "range NOT read";
        }
        if ("noarm".equals(aimFire)) {
            return "circle not armed";
        }
        if ("sent".equals(aimPull)) {
            return "pull sent";
        }
        if ("refused".equals(aimPull) || "failed".equals(aimPull)) {
            return "pull refused";
        }
        if ("inside".equals(aimFinger)) {
            return "finger inside";
        }
        if ("outside".equals(aimFinger)) {
            return "finger outside (" + aimFingerD + " px)";
        }
        return "yes".equals(aimRange) ? "range read" : "test: waiting";
    }

    static String aimVerdict() {
        if (!"yes".equals(aimRange)) {
            return "Verdict: the touchscreen cannot be read, so nothing else can work.";
        }
        if ("noarm".equals(aimFire)) {
            return "Verdict: touches are read, but the fire circle is not armed. Place the fire button again.";
        }
        if ("sent".equals(aimPull)) {
            return "Verdict: everything works - range, finger on the circle, pull sent.";
        }
        if ("inside".equals(aimFinger)) {
            return "Verdict: the finger is seen on the circle, but the pull was refused (" + (aimPullVia.isEmpty() ? "no route" : aimPullVia) + ").";
        }
        return "outside".equals(aimFinger) ? "Verdict: touches are read, but none landed on the fire circle. Move the circle onto the fire button." : "Verdict: no touch was seen in 20 s, so the touchscreen is not being read.";
    }

    static void mode(boolean z) {
        send("MODE " + (z ? "edit" : "play"));
    }

    static void injMode(int i) {
        send("INJMODE " + (i == 0 ? 0 : 2));
    }

    static void askDiag() {
        send("DIAG");
    }

    static void recoil(int i, boolean z) {
        send("RECOIL " + i + " " + (z ? "down" : "up"));
    }

    static void stop() {
        try {
            if (out != null) {
                out.println("STOP");
            }
        } catch (Throwable th) {
            Trace.swallow("MappingBridge:96", th);
        }
        running = false;
        try {
            if (sock != null) {
                sock.close();
            }
        } catch (Throwable th2) {
            Trace.swallow("MappingBridge:98", th2);
        }
        sock = null;
        out = null;
    }
}
