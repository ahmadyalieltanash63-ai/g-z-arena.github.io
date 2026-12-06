package com.tb.factoryreset;

import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.DisplayMetrics;
import io.github.muntashirakon.adb.android.AdbMdns;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Connect {
    static final String CONNECT_SERVICE = "adb-tls-connect";
    static final String PAIR_SERVICE = "adb-tls-pairing";
    private static AdbMdns cmd;
    private static WifiManager.MulticastLock lock;
    private static AdbMdns pmd;
    static volatile int pairingPort = 0;
    static volatile int connectPort = 0;
    static volatile String manualHost = BuildConfig.FLAVOR;
    static volatile int manualPort = 0;
    private static final AtomicBoolean FINDING = new AtomicBoolean();

    interface Body {
        void run() throws Throwable;
    }

    private Connect() {
    }

    static void say(String str) {
        Activator.log(str);
    }

    private static void step(String str, long j, final Body body) {
        say(BuildConfig.FLAVOR);
        say(str);
        final Throwable[] thArr = new Throwable[1];
        final AtomicBoolean atomicBoolean = new AtomicBoolean(false);
        Thread thread = new Thread(new Runnable() { // from class: com.tb.factoryreset.Connect$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                Connect.lambda$step$0(body, thArr, atomicBoolean);
            }
        }, "selftest");
        thread.setDaemon(true);
        thread.start();
        long jCurrentTimeMillis = System.currentTimeMillis() + j;
        while (System.currentTimeMillis() < jCurrentTimeMillis && !atomicBoolean.get()) {
            sleep(100L);
        }
        if (!atomicBoolean.get()) {
            say("   no answer within " + (j / 1000) + "s. This step is still running in the background; the report continues without it.");
        } else if (thArr[0] != null) {
            say("   this step threw " + why(thArr[0]));
        }
    }

    static /* synthetic */ void lambda$step$0(Body body, Throwable[] thArr, AtomicBoolean atomicBoolean) {
        try {
            body.run();
        } catch (Throwable th) {
            thArr[0] = th;
        }
        atomicBoolean.set(true);
    }

    static String why(Throwable th) {
        if (th == null) {
            return "unknown";
        }
        String message = th.getMessage();
        return th.getClass().getSimpleName() + ((message == null || message.trim().isEmpty()) ? BuildConfig.FLAVOR : ": " + message);
    }

    static void sleep(long j) {
        try {
            Thread.sleep(j);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static void findPorts(Context context, long j) {
        if (!FINDING.compareAndSet(false, true)) {
            say("Port discovery is already running.");
            return;
        }
        try {
            findPortsNow(context, j);
        } finally {
            FINDING.set(false);
        }
    }

    private static void findPortsNow(Context context, long j) {
        stopWatches();
        try {
            WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService("wifi");
            if (wifiManager != null) {
                lock = wifiManager.createMulticastLock("tbfr-mdns");
                lock.setReferenceCounted(false);
                lock.acquire();
            }
        } catch (Throwable th) {
            say("The multicast lock could not be taken (" + why(th) + "), so discovery may come back empty on a Wi-Fi that drops multicast.");
        }
        pairingPort = 0;
        connectPort = 0;
        try {
            pmd = new AdbMdns(context.getApplicationContext(), "adb-tls-pairing", new AdbMdns.OnAdbDaemonDiscoveredListener() { // from class: com.tb.factoryreset.Connect.1
                @Override // io.github.muntashirakon.adb.android.AdbMdns.OnAdbDaemonDiscoveredListener
                public void onPortChanged(InetAddress inetAddress, int i) {
                    if (i > 0) {
                        Connect.pairingPort = i;
                    }
                }
            });
            pmd.start();
        } catch (Throwable th2) {
            say("Looking for the pairing port could not start: " + why(th2) + ". Type the port from the popup instead.");
            pmd = null;
        }
        try {
            cmd = new AdbMdns(context.getApplicationContext(), "adb-tls-connect", new AdbMdns.OnAdbDaemonDiscoveredListener() { // from class: com.tb.factoryreset.Connect.2
                @Override // io.github.muntashirakon.adb.android.AdbMdns.OnAdbDaemonDiscoveredListener
                public void onPortChanged(InetAddress inetAddress, int i) {
                    if (i > 0) {
                        Connect.connectPort = i;
                    }
                }
            });
            cmd.start();
        } catch (Throwable th3) {
            say("Looking for the connect port could not start: " + why(th3) + ". Type the port from Wireless debugging instead.");
            cmd = null;
        }
        long jCurrentTimeMillis = System.currentTimeMillis() + Math.max(1500L, j);
        while (System.currentTimeMillis() < jCurrentTimeMillis && (pairingPort <= 0 || connectPort <= 0)) {
            sleep(200L);
        }
        say("Pairing port: " + (pairingPort > 0 ? String.valueOf(pairingPort) : "not advertised") + "   Connect port: " + (connectPort > 0 ? String.valueOf(connectPort) : "not advertised"));
    }

    static boolean canDiscover(Context context) {
        boolean z = false;
        try {
            if (Build.VERSION.SDK_INT < 33) {
                return true;
            }
            boolean z2 = context.checkSelfPermission("android.permission.NEARBY_WIFI_DEVICES") == 0;
            if (Build.VERSION.SDK_INT < 37) {
                return z2;
            }
            if (z2 && context.checkSelfPermission("android.permission.ACCESS_LOCAL_NETWORK") == 0) {
                z = true;
            }
            return z;
        } catch (Throwable th) {
            return false;
        }
    }

    static String permissionLine(Context context) {
        return canDiscover(context) ? "Nearby Wi-Fi devices permission: granted, so the tablet's ports can be read." : "Nearby Wi-Fi devices permission: NOT granted. Android 13 and newer return nothing from port discovery without it, so automatic discovery may find nothing; the port fields below still work, and the tablet shows both ports on its Wireless debugging screen.";
    }

    /* JADX WARN: Code duplicated, block: B:19:0x0028 A[Catch: all -> 0x0044, TRY_LEAVE, TryCatch #1 {, blocks: (B:4:0x0003, B:11:0x0014, B:12:0x0016, B:18:0x0026, B:19:0x0028, B:27:0x0040, B:26:0x003b, B:17:0x0021, B:10:0x000f, B:14:0x001a, B:21:0x002c, B:23:0x0034, B:7:0x0008), top: B:35:0x0003, inners: #0, #2, #3 }] */
    /* JADX WARN: Code duplicated, block: B:23:0x0034 A[Catch: all -> 0x003a, TRY_LEAVE, TryCatch #2 {all -> 0x003a, blocks: (B:21:0x002c, B:23:0x0034), top: B:37:0x002c, outer: #1 }] */
    /* JADX WARN: Code duplicated, block: B:33:0x001a A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:37:0x002c A[EXC_TOP_SPLITTER, SYNTHETIC] */
    static synchronized void stopWatches() {
        if (pmd != null) {
            try {
                pmd.stop();
            } catch (Throwable th) {
                Trace.swallow("Connect:pmd", th);
            }
            pmd = null;
            if (cmd != null) {
                try {
                    cmd.stop();
                } catch (Throwable th2) {
                    Trace.swallow("Connect:cmd", th2);
                }
                cmd = null;
                if (lock != null) {
                    try {
                        if (lock.isHeld()) {
                            lock.release();
                        }
                    } catch (Throwable th3) {
                        Trace.swallow("Connect:lock", th3);
                    }
                    lock = null;
                }
            } else if (lock != null) {
                if (lock.isHeld()) {
                    lock.release();
                }
                lock = null;
            }
        } else if (cmd != null) {
            cmd.stop();
            cmd = null;
            if (lock != null) {
                if (lock.isHeld()) {
                    lock.release();
                }
                lock = null;
            }
        } else if (lock != null) {
            if (lock.isHeld()) {
                lock.release();
            }
            lock = null;
        }
        throw th;
    }

    static boolean watching() {
        return (pmd == null && cmd == null) ? false : true;
    }

    static List<String> hosts(Context context) {
        ArrayList arrayList = new ArrayList();
        String strTrim = manualHost == null ? BuildConfig.FLAVOR : manualHost.trim();
        if (!strTrim.isEmpty()) {
            arrayList.add(strTrim);
        }
        if (!arrayList.contains("127.0.0.1")) {
            arrayList.add("127.0.0.1");
        }
        String strIp = Wireless.ip(context);
        if (strIp != null && !strIp.trim().isEmpty() && !arrayList.contains(strIp.trim())) {
            arrayList.add(strIp.trim());
        }
        return arrayList;
    }

    static boolean pair(Context context, int i, String str) {
        if (i <= 0) {
            i = pairingPort;
        }
        if (i <= 0) {
            say("Pairing: no port. Open Settings > Developer options > Wireless debugging, tap 'Pair device with pairing code', then wait for automatic discovery (or type the port it shows).");
            return false;
        }
        if (str == null || str.trim().isEmpty()) {
            say("Pairing: no code typed. The six digits are in the pairing popup; they are only needed this once.");
            return false;
        }
        say("Pairing with the code, on port " + i + " ...");
        Adb.suspend();
        try {
            try {
                AdbManager adbManager = AdbManager.get(context);
                try {
                    adbManager.disconnect();
                } catch (Throwable th) {
                    Trace.swallow("Connect:pair.disconnect", th);
                }
                for (String str2 : hosts(context)) {
                    try {
                        boolean zPair = adbManager.pair(str2, i, str.trim());
                        say("  pair " + str2 + ":" + i + " -> " + (zPair ? "accepted by the tablet" : "refused"));
                        if (zPair) {
                            Activator.setPaired(context, true);
                            say("Paired. The tablet keeps this key, so the code is never needed again.");
                            Adb.resume();
                            return true;
                        }
                        continue;
                    } catch (Throwable th2) {
                        say("  pair " + str2 + ":" + i + " -> " + why(th2));
                    }
                }
                say("Pairing did not go through. The usual reasons: the popup closed (the port changes when it reopens), a wrong digit, or the tablet is on another Wi-Fi network than the one it advertises on.");
                Adb.resume();
                return false;
            } catch (Throwable th3) {
                say("  the app's adb key could not be prepared: " + why(th3));
                Adb.resume();
                return false;
            }
        } catch (Throwable th4) {
            Adb.resume();
            throw th4;
        }
    }

    static boolean connect(Context context, int i) {
        Iterator<String> it;
        boolean z;
        if (i <= 0) {
            i = connectPort;
        }
        if (i <= 0) {
            i = manualPort;
        }
        if (i <= 0) {
            say("Connect: no port. Wireless debugging shows one (like 192.168.1.20:37123); type the number after the colon.");
            return false;
        }
        manualPort = i;
        say("Connecting on port " + i + " ...");
        Adb.suspend();
        try {
            try {
                AdbManager adbManager = AdbManager.get(context);
                try {
                    adbManager.disconnect();
                    while (true) {
                        if (!it.hasNext()) {
                            z = false;
                            break;
                        }
                        String next = it.next();
                        try {
                            boolean zConnect = adbManager.connect(next, i);
                            say("  connect " + next + ":" + i + " -> " + (zConnect ? "connected" : "refused"));
                            if (zConnect) {
                                Adb.adopt(adbManager);
                                z = true;
                                break;
                            }
                            continue;
                        } catch (Throwable th) {
                            say("  connect " + next + ":" + i + " -> " + why(th));
                        }
                    }
                } catch (Throwable th2) {
                    Trace.swallow("Connect:connect.disconnect", th2);
                }
                it = hosts(context).iterator();
                Adb.resume();
                if (!z) {
                    say("No address answered. If the tablet has never paired with this app, pair first; if it has, Wireless debugging may have restarted on a new port.");
                    return false;
                }
                say("Connected. This is the shell identity every touch feature needs.");
                return true;
            } catch (Throwable th3) {
                say("  the app's adb key could not be prepared: " + why(th3));
                Adb.resume();
                return false;
            }
        } catch (Throwable th4) {
            Adb.resume();
            throw th4;
        }
    }

    private static String shOut(Context context, String str) {
        AdbManager adbManager = Adb.get(context);
        if (!Shell.ready(adbManager)) {
            return "(no shell: " + ((Adb.lastError == null || Adb.lastError.isEmpty()) ? "no adb session and no Shizuku" : Adb.lastError) + ")";
        }
        try {
            String strTrim = Shell.run(adbManager, str).trim();
            return strTrim.isEmpty() ? "(no output)" : strTrim.replace("\n", " | ");
        } catch (Throwable th) {
            return "(failed: " + why(th) + ")";
        }
    }

    static String version(Context context) {
        try {
            PackageInfo packageInfo = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return packageInfo.versionName + " (" + packageInfo.getLongVersionCode() + ")";
        } catch (Throwable th) {
            return "unknown";
        }
    }

    static String identity(Context context) {
        if (Shell.ready(Adb.get(context))) {
            return "id: " + emptyTo(shOut(context, "id"), "(the shell gave no output)");
        }
        return "id: no shell yet - " + ((Adb.lastError == null || Adb.lastError.isEmpty()) ? "no adb session and no Shizuku" : Adb.lastError);
    }

    static String forget(Context context) {
        Activator.setPaired(context, false);
        Adb.drop();
        try {
            try {
                AdbManager.get(context).disconnect();
            } catch (Throwable th) {
                Trace.swallow("Connect:forget.disconnect", th);
            }
            return "The pairing is forgotten in this app. Android still remembers the key it accepted until Wireless debugging is reset or its authorisations are revoked, so the next PAIR makes a fresh one.\nThe app's adb session was dropped too, so nothing is connected now.";
        } catch (Throwable th2) {
            Trace.swallow("Connect:forget", th2);
            return "The pairing is forgotten in this app. Android still remembers the key it accepted until Wireless debugging is reset or its authorisations are revoked, so the next PAIR makes a fresh one.\nThe app's adb session was dropped too, so nothing is connected now.";
        }
    }

    static String touchTest(Context context) {
        StringBuilder sb = new StringBuilder();
        try {
            DisplayMetrics displayMetrics = context.getResources().getDisplayMetrics();
            int i = displayMetrics.widthPixels / 2;
            int i2 = displayMetrics.heightPixels / 2;
            sb.append("screen: ").append(displayMetrics.widthPixels).append(" x ").append(displayMetrics.heightPixels).append(" pixels\n");
            sb.append("command: input tap ").append(i).append(' ').append(i2).append('\n');
            sb.append("the shell answered: ").append(shOut(context, "input tap " + i + " " + i2 + "; echo exit=$?")).append('\n');
            sb.append("what that proves: the shell accepted the tap command. Whether the touch visibly landed can only be seen on the screen.\n");
            sb.append("route for touches now: ").append(Injector.name(context));
        } catch (Throwable th) {
            sb.append("the touch test threw ").append(why(th));
        }
        return sb.toString();
    }

    static String permissions(Context context) {
        boolean zCanDrawOverlays;
        boolean z;
        StringBuilder sb = new StringBuilder();
        sb.append("Nearby Wi-Fi devices (reading the tablet's ports): ").append(canDiscover(context) ? "granted" : "NOT granted").append('\n');
        boolean z2 = false;
        try {
            zCanDrawOverlays = Settings.canDrawOverlays(context);
        } catch (Throwable th) {
            zCanDrawOverlays = false;
        }
        sb.append("Display over other apps (the panel, the crosshair, the snap handles): ").append(zCanDrawOverlays ? "allowed" : "NOT allowed").append('\n');
        try {
            NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
            z = notificationManager != null && notificationManager.areNotificationsEnabled();
        } catch (Throwable th2) {
            z = false;
        }
        sb.append("Notifications (the pairing prompt and the running notice): ").append(z ? "allowed" : "NOT allowed").append('\n');
        try {
            PowerManager powerManager = (PowerManager) context.getSystemService("power");
            if (powerManager != null && powerManager.isIgnoringBatteryOptimizations(context.getPackageName())) {
                z2 = true;
            }
        } catch (Throwable th3) {
        }
        sb.append("Battery exemption (Android will not freeze the app in the background): ").append(z2 ? "granted" : "NOT granted").append('\n');
        sb.append("WRITE_SECURE_SETTINGS (the app may switch Wireless debugging on by itself): ").append(Wireless.canWrite(context) ? "granted" : "NOT granted");
        return sb.toString();
    }

    static String addressOrder(Context context) {
        StringBuilder sb = new StringBuilder();
        List<String> listHosts = hosts(context);
        int i = 0;
        while (i < listHosts.size()) {
            int i2 = i + 1;
            sb.append(i2).append(". ").append(listHosts.get(i));
            if (i == 0 && !manualHost.trim().isEmpty()) {
                sb.append("  (typed by hand)");
            } else if (listHosts.get(i).equals("127.0.0.1")) {
                sb.append("  (the tablet talking to itself)");
            } else {
                sb.append("  (the tablet's Wi-Fi address)");
            }
            sb.append('\n');
            i = i2;
        }
        return sb.toString().trim();
    }

    private static String emptyTo(String str, String str2) {
        return (str == null || str.trim().isEmpty()) ? str2 : str.trim();
    }
}
