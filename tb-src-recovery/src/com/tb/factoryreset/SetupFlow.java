package com.tb.factoryreset;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.webkit.DownloadListener;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;
import org.conscrypt.BuildConfig;
import org.json.JSONArray;
import org.json.JSONObject;

/* JADX INFO: loaded from: classes.dex */
final class SetupFlow {
    static volatile Context APPCTX = null;
    static final String BROWSER_UA = "Mozilla/5.0 (Linux; Android 16) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36";
    private static volatile MediaPlayer CURRENT;
    static volatile boolean RUNNING = false;
    static volatile boolean CANCEL = false;
    static final String[] NASHEED_PATHS = {"/sdcard/Download/tab_setup_nasheed.mp3", "/sdcard/Download/tab_setup_nasheed.m4a", "/sdcard/Download/tab_setup_nasheed.ogg", "/sdcard/Download/tab_setup_nasheed.wav"};
    private static volatile int SAVED_VOL = -1;
    private static volatile boolean KEEP = false;
    static final String[] DEFAULT_LINKS = {"https://www.mediafire.com/file/hcdnv8zp9lfvsf0/SwiftAssess.apk/file", "https://www.mediafire.com/file/paq3aipne3b8nny/Knox_Manage.apk/file"};
    static final List<String> FAILS = Collections.synchronizedList(new ArrayList());
    private static volatile boolean FINISHING = false;
    static final String[] BUNDLED_AUDIO = {"setup_audio.mp3", "setup_audio.m4a", "setup_audio.ogg", "setup_audio.wav"};
    private static volatile boolean PLAYED = false;

    interface Sink {
        void say(String str);
    }

    private SetupFlow() {
    }

    static void start(final Context context, String str, final Sink sink) {
        if (RUNNING) {
            sink.say("A set-up is already running.");
            return;
        }
        final List<String> listLinks = links(effectiveInput(str));
        if (listLinks.isEmpty()) {
            sink.say("That is not a link. It has to start with http:// or https:// - one link per line for more than one.");
            return;
        }
        RUNNING = true;
        FAILS.clear();
        final boolean z = CURRENT != null;
        CANCEL = false;
        if (!z) {
            PLAYED = false;
        }
        APPCTX = context.getApplicationContext();
        try {
            String strEngage = Kiosk.engage(context);
            try {
                sink.say("Locking the tablet for the set-up:");
                for (String str2 : strEngage.split("\n")) {
                    sink.say("  " + str2);
                }
            } catch (Throwable th) {
                Trace.swallow("setup.lock.say", th);
            }
            new Thread(new Runnable() { // from class: com.tb.factoryreset.SetupFlow$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() throws Throwable {
                    SetupFlow.lambda$start$0(context, sink, z, listLinks);
                }
            }, "setup-flow").start();
        } catch (Throwable th2) {
            RUNNING = false;
            sink.say("The set-up could not start: " + th2.getClass().getSimpleName() + (th2.getMessage() == null ? BuildConfig.FLAVOR : ": " + th2.getMessage()));
        }
    }

    /*  JADX ERROR: Type inference failed
        jadx.core.utils.exceptions.JadxOverflowException: Type inference error: updates count limit reached with updateSeq = 28751. Try increasing type updates limit count.
        	at jadx.core.utils.ErrorsCounter.addError(ErrorsCounter.java:59)
        	at jadx.core.utils.ErrorsCounter.error(ErrorsCounter.java:31)
        	at jadx.core.dex.attributes.nodes.NotificationAttrNode.addError(NotificationAttrNode.java:19)
        	at jadx.core.dex.visitors.typeinference.TypeInferenceVisitor.visit(TypeInferenceVisitor.java:79)
        */
    static /* synthetic */ void lambda$start$0(android.content.Context r31, com.tb.factoryreset.SetupFlow.Sink r32, boolean r33, java.util.List r34) throws java.lang.Throwable {
        /*
            Method dump skipped, instruction units count: 2875
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: com.tb.factoryreset.SetupFlow.lambda$start$0(android.content.Context, com.tb.factoryreset.SetupFlow$Sink, boolean, java.util.List):void");
    }

    static void restoreVolume() {
        try {
            if (SAVED_VOL >= 0 && APPCTX != null) {
                ((AudioManager) APPCTX.getSystemService("audio")).setStreamVolume(3, SAVED_VOL, 0);
            }
        } catch (Throwable th) {
            Trace.swallow("SetupFlow:167", th);
        }
        SAVED_VOL = -1;
    }

    /* JADX WARN: Code duplicated, block: B:52:0x0134 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:58:? A[SYNTHETIC] */
    static File unpackAsset(Context context, String str, Sink sink) throws Exception {
        Throwable th = null;
        File file = new File(context.getCacheDir(), "nasheed_" + str);
        long j = context.getSharedPreferences("audio", 0).getLong("len:" + str, -1L);
        long j2 = 0;
        if (file.isFile() && j > 0 && file.length() == j) {
            return file;
        }
        File file2 = new File(context.getCacheDir(), "nasheed_" + str + ".part");
        InputStream inputStreamOpen = context.getAssets().open(str);
        try {
            FileOutputStream fileOutputStream = new FileOutputStream(file2);
            try {
                byte[] bArr = new byte[65536];
                long j3 = 0;
                while (true) {
                    int i = inputStreamOpen.read(bArr);
                    if (i <= 0) {
                        break;
                    }
                    fileOutputStream.write(bArr, 0, i);
                    j3 += (long) i;
                    j2 = j2;
                    if (inputStreamOpen != null) {
                        throw th;
                    }
                    try {
                        inputStreamOpen.close();
                        throw th;
                    } catch (Throwable thc) {
                        thc.addSuppressed(thc);
                        throw th;
                    }
                }
                long j4 = j2;
                fileOutputStream.close();
                if (inputStreamOpen != null) {
                    inputStreamOpen.close();
                }
                if (j3 <= j4 || file2.length() != j3) {
                    sink.say("Audio: the built-in file could not be unpacked (" + j3 + " bytes written), so there is no sound");
                    return null;
                }
                file.delete();
                if (!file2.renameTo(file)) {
                    sink.say("Audio: the unpacked file could not be moved into place, so there is no sound");
                    return null;
                }
                context.getSharedPreferences("audio", 0).edit().putLong("len:" + str, j3).commit();
                sink.say("Audio: unpacked " + str + ", " + j3 + " bytes, complete");
                return file;
            } catch (Throwable th2) {
                try {
                    fileOutputStream.close();
                    throw th2;
                } catch (Throwable th3) {
                    th2.addSuppressed(th3);
                    throw th2;
                }
            }
        } catch (Throwable th4) {
            if (inputStreamOpen != null) {
                throw th4;
            }
            inputStreamOpen.close();
            throw th4;
        }
    }

    static void warmAudio(final Context context) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.SetupFlow$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                SetupFlow.lambda$warmAudio$2(context);
            }
        }, "audio-warm").start();
    }

    static /* synthetic */ void lambda$warmAudio$1(String str) {
    }

    static /* synthetic */ void lambda$warmAudio$2(Context context) {
        try {
            String strBundledAudio = bundledAudio(context);
            if (strBundledAudio != null) {
                unpackAsset(context, strBundledAudio, new Sink() { // from class: com.tb.factoryreset.SetupFlow$$ExternalSyntheticLambda8
                    @Override // com.tb.factoryreset.SetupFlow.Sink
                    public final void say(String str) {
                        SetupFlow.lambda$warmAudio$1(str);
                    }
                });
            }
        } catch (Throwable th) {
            Trace.swallow("SetupFlow:195", th);
        }
    }

    static void raiseVolume(Context context, Sink sink) {
        try {
            AudioManager audioManager = (AudioManager) context.getSystemService("audio");
            int streamVolume = audioManager.getStreamVolume(3);
            int streamMaxVolume = audioManager.getStreamMaxVolume(3);
            int iMax = Math.max(1, Math.round(streamMaxVolume * 0.6f));
            if (SAVED_VOL < 0) {
                SAVED_VOL = streamVolume;
            }
            if (streamVolume < iMax) {
                audioManager.setStreamVolume(3, iMax, 0);
                sink.say("Audio: media volume was " + streamVolume + "/" + streamMaxVolume + ", raised to " + audioManager.getStreamVolume(3) + "/" + streamMaxVolume + " for the clip");
            }
        } catch (Throwable th) {
            sink.say("Audio: could not raise the volume (" + th.getClass().getSimpleName() + ")");
        }
    }

    static String netReport(Context context) {
        String str;
        String str2;
        StringBuilder sb = new StringBuilder();
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService("connectivity");
            Network activeNetwork = connectivityManager.getActiveNetwork();
            if (activeNetwork == null) {
                sb.append("Network: NONE active. Nothing can be downloaded until Wi-Fi or mobile data is connected.");
            } else {
                NetworkCapabilities networkCapabilities = connectivityManager.getNetworkCapabilities(activeNetwork);
                boolean z = true;
                boolean z2 = networkCapabilities != null && networkCapabilities.hasTransport(1);
                boolean z3 = networkCapabilities != null && networkCapabilities.hasTransport(0);
                if (networkCapabilities == null || !networkCapabilities.hasCapability(16)) {
                    z = false;
                }
                StringBuilder sbAppend = sb.append("Network: ");
                if (z2) {
                    str2 = "Wi-Fi";
                } else {
                    str2 = z3 ? "mobile data" : "other";
                }
                sbAppend.append(str2).append(", internet ").append(z ? "confirmed by Android" : "NOT confirmed by Android");
            }
        } catch (Throwable th) {
            sb.append("Network: state unreadable (").append(th.getClass().getSimpleName()).append(")");
        }
        try {
            sb.append("\nMediaFire reachable: HTTP ").append(Net.status("https://www.mediafire.com/")).append(" in ").append(System.currentTimeMillis() - System.currentTimeMillis()).append(" ms");
        } catch (Throwable th2) {
            StringBuilder sbAppend2 = sb.append("\nMediaFire NOT reachable: ").append(th2.getClass().getSimpleName());
            if (th2.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = " - " + th2.getMessage();
            }
            sbAppend2.append(str);
        }
        return sb.toString();
    }

    static String effectiveInput(String str) {
        if (str != null && !links(str).isEmpty()) {
            return str;
        }
        StringBuilder sb = new StringBuilder();
        for (String str2 : DEFAULT_LINKS) {
            sb.append(str2).append('\n');
        }
        return sb.toString();
    }

    static boolean isOverride(String str) {
        return (str == null || links(str).isEmpty()) ? false : true;
    }

    static String blockerReport(Context context, AdbManager adbManager, File file, String str) {
        String strSubstring;
        String strSig;
        boolean z;
        StringBuilder sb = new StringBuilder("Blocker report for " + str + ":\n");
        try {
            PackageManager packageManager = context.getPackageManager();
            String strSig2 = sig(packageManager.getPackageArchiveInfo(file.getAbsolutePath(), 134217728));
            try {
                strSig = sig(packageManager.getPackageInfo(str, 134217728));
                z = true;
            } catch (Throwable th) {
                strSig = null;
                z = false;
            }
            sb.append("  installed already: ").append(z ? "yes" : "no").append('\n');
            sb.append("  new file signer: ").append(strSig2).append('\n');
            if (z) {
                sb.append("  installed signer: ").append(strSig).append((strSig == null || !strSig.equals(strSig2)) ? "  (DIFFERENT signer: Android refuses this update. Uninstall the old copy first.)" : "  (same signer, a normal update)").append('\n');
            }
            if (z) {
                try {
                    sb.append("  installer of the old copy: ").append(packageManager.getInstallSourceInfo(str).getInstallingPackageName()).append('\n');
                } catch (Throwable th2) {
                    sb.append("  installer: unreadable ").append(th2.getClass().getSimpleName()).append('\n');
                }
            }
        } catch (Throwable th3) {
            sb.append("  signer check failed: ").append(th3.getClass().getName()).append(" - ").append(th3.getMessage()).append('\n');
        }
        String[][] strArr = {new String[]{"verifier_enable (global)", "settings get global package_verifier_enable"}, new String[]{"verify adb installs (global)", "settings get global verifier_verify_adb_installs"}, new String[]{"Play Protect consent (secure)", "settings get secure package_verifier_user_consent"}, new String[]{"verifier-related packages", "pm list packages | grep -i -E 'verif|protect|packageinstaller|vending'"}};
        for (int i = 0; i < 4; i++) {
            String[] strArr2 = strArr[i];
            try {
                String strRun = Shell.run(adbManager, strArr2[1]);
                strSubstring = strRun == null ? "(nothing)" : strRun.trim().replace("\n", ", ");
            } catch (Throwable th4) {
                strSubstring = "FAILED " + th4.getClass().getSimpleName() + " - " + th4.getMessage();
            }
            StringBuilder sbAppend = sb.append("  ").append(strArr2[0]).append(": ");
            if (strSubstring.length() > 220) {
                strSubstring = strSubstring.substring(0, 220);
            }
            sbAppend.append(strSubstring).append('\n');
        }
        sb.append("  If it still fails with all of that off: open Play Store > profile > Play Protect > Settings, and turn off \"Scan apps with Play Protect\" by hand once. Android gives no app the right to flip that one.\n");
        return sb.toString().trim();
    }

    static String sig(PackageInfo packageInfo) {
        if (packageInfo == null) {
            return "unreadable";
        }
        try {
            if (packageInfo.signingInfo == null) {
                return "unreadable";
            }
            Signature[] apkContentsSigners = packageInfo.signingInfo.getApkContentsSigners();
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            StringBuilder sb = new StringBuilder();
            for (Signature signature : apkContentsSigners) {
                byte[] bArrDigest = messageDigest.digest(signature.toByteArray());
                for (int i = 0; i < 6; i++) {
                    sb.append(String.format("%02x", Byte.valueOf(bArrDigest[i])));
                }
                sb.append("... ");
            }
            return sb.toString().trim();
        } catch (Throwable th) {
            return "unreadable (" + th.getClass().getSimpleName() + ")";
        }
    }

    static void testAudio(final Context context, final Sink sink) {
        new Thread(new Runnable() { // from class: com.tb.factoryreset.SetupFlow$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                SetupFlow.lambda$testAudio$3(context, sink);
            }
        }, "audio-test").start();
    }

    static /* synthetic */ void lambda$testAudio$3(Context context, Sink sink) {
        String str;
        MediaPlayer mediaPlayerPlayNasheed = null;
        try {
            PLAYED = false;
            mediaPlayerPlayNasheed = playNasheed(context, new File(context.getCacheDir(), "audiotest"), sink);
            if (mediaPlayerPlayNasheed != null) {
                try {
                    Thread.sleep(5000L);
                } catch (InterruptedException e) {
                    Trace.swallow("SetupFlow:285", e);
                }
            }
        } catch (Throwable th) {
            try {
                String simpleName = th.getClass().getSimpleName();
                if (th.getMessage() == null) {
                    str = BuildConfig.FLAVOR;
                } else {
                    str = " - " + th.getMessage();
                }
                sink.say("Audio test failed: " + simpleName + str);
            } finally {
                stopAudio(null);
                sink.say("Audio test finished.");
            }
        }
    }

    static List<String> links(String str) {
        ArrayList arrayList = new ArrayList();
        if (str == null) {
            return arrayList;
        }
        for (String str2 : str.split("[\\s,]+")) {
            String strTrim = str2.trim();
            if (strTrim.startsWith("http://") || strTrim.startsWith("https://")) {
                arrayList.add(strTrim);
            }
        }
        return arrayList;
    }

    static String fileNameOf(String str) {
        try {
            String str2 = str.split("[?#]")[0];
            String strDecode = URLDecoder.decode(str2.substring(str2.lastIndexOf(47) + 1), "UTF-8");
            if (!strDecode.isEmpty() && !strDecode.equals("file")) {
                return safeName(strDecode);
            }
            return "download.apk";
        } catch (Throwable th) {
            return "download.apk";
        }
    }

    static int[] fetchAndInstall(Context context, AdbManager adbManager, File file, File file2, String str, String str2, Sink sink) {
        String str3;
        String strSafeName = safeName(str);
        if (!strSafeName.toLowerCase(Locale.US).endsWith(".apk") && !strSafeName.toLowerCase(Locale.US).endsWith(".zip")) {
            strSafeName = strSafeName + ".apk";
        }
        File file3 = new File(file, strSafeName);
        if (str == null || str.isEmpty()) {
            str = "file";
        }
        sink.say("  " + str + " ...");
        try {
            long jDownloadFrom = downloadFrom(context, str2, file3, sink);
            sink.say("  link: " + str2);
            sink.say("  downloaded " + jDownloadFrom + " bytes (" + mb(jDownloadFrom) + "), sha256 " + sha256(file3));
            if (looksLikeZip(file3) && isApkItself(file3)) {
                sink.say("  this file is an app (AndroidManifest.xml at its root), so it is installed as it is. It came straight from the link, not from inside a bundle.");
                if (!file3.getName().toLowerCase(Locale.US).endsWith(".apk")) {
                    File file4 = new File(file, file3.getName() + ".apk");
                    if (file3.renameTo(file4)) {
                        file3 = file4;
                    }
                }
                sink.say("  final path: " + file3.getAbsolutePath());
                int iInstallOne = installOne(context, adbManager, file3, sink);
                return new int[]{iInstallOne, iInstallOne ^ 1};
            }
            if (!isApkItself(file3)) {
                sink.say("  refused: this file is not an Android app (it has no AndroidManifest.xml). Nothing is unpacked or installed from it. Link: " + str2);
                FAILS.add(file3.getName() + " (link " + str2 + "): not an app");
                file3.delete();
                return new int[]{0, 1};
            }
            if (!file3.getName().toLowerCase(Locale.US).endsWith(".apk")) {
                File file5 = new File(file, file3.getName() + ".apk");
                if (file3.renameTo(file5)) {
                    file3 = file5;
                }
            }
            int iInstallOne2 = installOne(context, adbManager, file3, sink);
            return new int[]{iInstallOne2, iInstallOne2 ^ 1};
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str3 = BuildConfig.FLAVOR;
            } else {
                str3 = " - " + th.getMessage();
            }
            sink.say("  the download failed (" + simpleName + str3 + "), so it was skipped");
            file3.delete();
            return new int[]{0, 1};
        }
    }

    static final class Remote {
        String name = BuildConfig.FLAVOR;
        long size = 0;
        String page = BuildConfig.FLAVOR;

        Remote() {
        }
    }

    static boolean isMediaFireFolder(String str) {
        return str != null && str.toLowerCase(Locale.US).contains("mediafire.com/folder/");
    }

    static String folderKey(String str) {
        int iIndexOf = str.indexOf("/folder/");
        if (iIndexOf < 0) {
            return null;
        }
        String strSubstring = str.substring(iIndexOf + "/folder/".length());
        int length = strSubstring.length();
        char[] cArr = {'?', '#', '/'};
        for (int i = 0; i < 3; i++) {
            int iIndexOf2 = strSubstring.indexOf(cArr[i]);
            if (iIndexOf2 >= 0 && iIndexOf2 < length) {
                length = iIndexOf2;
            }
        }
        String strSubstring2 = strSubstring.substring(0, length);
        if (strSubstring2.isEmpty()) {
            return null;
        }
        return strSubstring2;
    }

    static List<Remote> folderFiles(String str, Sink sink) throws Exception {
        JSONObject jSONObjectOptJSONObject;
        JSONArray jSONArrayOptJSONArray;
        String text = getText("https://www.mediafire.com/api/1.5/folder/get_content.php?content_type=files&filter=all&folder_key=" + str + "&response_format=json&version=1.5");
        ArrayList arrayList = new ArrayList();
        JSONObject jSONObjectOptJSONObject2 = new JSONObject(text).optJSONObject("response");
        if (jSONObjectOptJSONObject2 == null || (jSONObjectOptJSONObject = jSONObjectOptJSONObject2.optJSONObject("folder_content")) == null || (jSONArrayOptJSONArray = jSONObjectOptJSONObject.optJSONArray("files")) == null) {
            return arrayList;
        }
        int i = 0;
        while (i < jSONArrayOptJSONArray.length()) {
            JSONObject jSONObject = jSONArrayOptJSONArray.getJSONObject(i);
            Remote remote = new Remote();
            i++;
            remote.name = jSONObject.optString("filename", "file-" + i);
            remote.size = jSONObject.optLong("size", 0L);
            remote.page = "https://www.mediafire.com/file/" + jSONObject.optString("quickkey", BuildConfig.FLAVOR) + "/" + remote.name + "/file";
            JSONObject jSONObjectOptJSONObject3 = jSONObject.optJSONObject("links");
            if (jSONObjectOptJSONObject3 != null) {
                String strOptString = jSONObjectOptJSONObject3.optString("direct_download", BuildConfig.FLAVOR);
                String strOptString2 = jSONObjectOptJSONObject3.optString("normal_download", BuildConfig.FLAVOR);
                if (strOptString != null && strOptString.startsWith("http")) {
                    remote.page = strOptString;
                } else if (strOptString2 != null && strOptString2.startsWith("http")) {
                    remote.page = strOptString2;
                }
            }
            arrayList.add(remote);
        }
        return arrayList;
    }

    static String resolveMediaFire(String str) throws Exception {
        Matcher matcher = Pattern.compile("https://download[0-9]*\\.mediafire\\.com/[^\"'<> ]+").matcher(getText(str));
        if (matcher.find()) {
            return matcher.group().replace("&amp;", "&");
        }
        return null;
    }

    static String resolveWithWebView(final Context context, final String str) {
        final CountDownLatch countDownLatch = new CountDownLatch(1);
        final String[] strArr = new String[1];
        final WebView[] webViewArr = new WebView[1];
        Handler handler = new Handler(Looper.getMainLooper());
        handler.post(new Runnable() { // from class: com.tb.factoryreset.SetupFlow$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                SetupFlow.lambda$resolveWithWebView$4(context, strArr, countDownLatch, str, webViewArr);
            }
        });
        try {
            countDownLatch.await(70L, TimeUnit.SECONDS);
        } catch (Throwable th) {
            Trace.swallow("SetupFlow:476", th);
        }
        handler.post(new Runnable() { // from class: com.tb.factoryreset.SetupFlow$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                SetupFlow.lambda$resolveWithWebView$5(webViewArr);
            }
        });
        return strArr[0];
    }

    static /* synthetic */ void lambda$resolveWithWebView$4(Context context, final String[] strArr, final CountDownLatch countDownLatch, String str, WebView[] webViewArr) {
        try {
            WebView webView = new WebView(context);
            WebSettings settings = webView.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setDomStorageEnabled(true);
            settings.setUserAgentString("Mozilla/5.0 (Linux; Android 16) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
            webView.setWebViewClient(new WebViewClient() { // from class: com.tb.factoryreset.SetupFlow.1
                @Override // android.webkit.WebViewClient
                public void onPageFinished(WebView webView2, String str2) {
                    webView2.evaluateJavascript("(function(){var b=document.getElementById('downloadButton');if(b){b.click();return 'clicked';}return 'none';})()", null);
                }
            });
            webView.setDownloadListener(new DownloadListener() { // from class: com.tb.factoryreset.SetupFlow.2
                @Override // android.webkit.DownloadListener
                public void onDownloadStart(String str2, String str3, String str4, String str5, long j) {
                    if (strArr[0] == null) {
                        strArr[0] = str2;
                    }
                    countDownLatch.countDown();
                }
            });
            webView.loadUrl(str);
            webViewArr[0] = webView;
        } catch (Throwable th) {
            Activator.log("The browser could not open the MediaFire page: " + String.valueOf(th));
            countDownLatch.countDown();
        }
    }

    static /* synthetic */ void lambda$resolveWithWebView$5(WebView[] webViewArr) {
        try {
            if (webViewArr[0] != null) {
                webViewArr[0].stopLoading();
                webViewArr[0].destroy();
            }
        } catch (Throwable th) {
            Trace.swallow("SetupFlow:477", th);
        }
    }

    static boolean isApkFile(File file) {
        boolean z = false;
        if (file != null) {
            FileInputStream fileInputStream = null;
            try {
                if (file.isFile() && file.length() >= 1024) {
                    FileInputStream fileInputStream2 = new FileInputStream(file);
                    try {
                        if (fileInputStream2.read() == 80 && fileInputStream2.read() == 75) {
                            z = true;
                        }
                        try {
                            fileInputStream2.close();
                        } catch (Throwable th) {
                            Trace.swallow("SetupFlow:491", th);
                        }
                        return z;
                    } catch (Throwable th2) {
                        fileInputStream = fileInputStream2;
                        if (fileInputStream != null) {
                            try {
                                fileInputStream.close();
                            } catch (Throwable th3) {
                                Trace.swallow("SetupFlow:491", th3);
                            }
                        }
                        return false;
                    }
                }
            } catch (Throwable th4) {
            }
        }
        return false;
    }

    static String failSummary() {
        if (FAILS.isEmpty()) {
            return BuildConfig.FLAVOR;
        }
        StringBuilder sb = new StringBuilder("Failed: ");
        for (int i = 0; i < FAILS.size(); i++) {
            if (i > 0) {
                sb.append(" ; ");
            }
            sb.append(FAILS.get(i));
        }
        return sb.toString();
    }

    static String shellInstall(Context context, AdbManager adbManager, File file, Sink sink) {
        String str;
        String strRun;
        String str2 = BuildConfig.FLAVOR;
        sink.say("  road 2: pm install from /data/local/tmp (a path pm can read)");
        if (!Shell.ready(adbManager)) {
            return "no adb connection: " + Adb.lastError;
        }
        File externalFilesDir = context.getExternalFilesDir(null);
        if (externalFilesDir == null) {
            sink.say("  the app's external folder is not available, so the shell cannot reach the file");
            return "no folder the shell can read";
        }
        File file2 = new File(externalFilesDir, "road2_" + file.getName());
        String str3 = "/data/local/tmp/tab_" + System.nanoTime() + ".apk";
        try {
            FileInputStream fileInputStream = new FileInputStream(file);
            try {
                FileOutputStream fileOutputStream = new FileOutputStream(file2);
                try {
                    copy(fileInputStream, fileOutputStream);
                    fileOutputStream.close();
                    fileInputStream.close();
                    sink.say("  staged for the shell: " + file2.getAbsolutePath() + " (" + file2.length() + " bytes)");
                    String strRun2 = Shell.run(adbManager, "cp " + quote(file2.getAbsolutePath()) + " " + str3 + " && ls -l " + str3, 60000L);
                    sink.say("  cp and ls printed, exactly: " + (strRun2 == null ? BuildConfig.FLAVOR : strRun2.trim().replace('\n', ' ')));
                    if (strRun2 == null || !strRun2.contains(String.valueOf(file.length()))) {
                        String str4 = "the copy in /data/local/tmp is missing or the wrong size (expected " + file.length() + " bytes)";
                        try {
                            file2.delete();
                        } catch (Throwable th) {
                            Trace.swallow("SetupFlow:532", th);
                        }
                        try {
                            Shell.run(adbManager, "rm -f " + str3);
                        } catch (Throwable th2) {
                            Trace.swallow("SetupFlow:533", th2);
                        }
                        return str4;
                    }
                    try {
                        strRun = Shell.run(adbManager, "pm install -r -g " + str3, 180000L);
                    } catch (Throwable th3) {
                        String name = th3.getClass().getName();
                        if (th3.getMessage() == null) {
                            str = BuildConfig.FLAVOR;
                        } else {
                            str = " - " + th3.getMessage();
                        }
                        strRun = "the shell refused: " + name + str;
                    }
                    String strReplace = strRun == null ? BuildConfig.FLAVOR : strRun.trim().replace('\n', ' ');
                    if (strReplace.length() > 700) {
                        strReplace = strReplace.substring(0, 700) + " ...";
                    }
                    sink.say("  pm printed, exactly: " + strReplace);
                    String strAnswer = answer(strRun);
                    try {
                        file2.delete();
                    } catch (Throwable th4) {
                        Trace.swallow("SetupFlow:532", th4);
                    }
                    try {
                        Shell.run(adbManager, "rm -f " + str3);
                    } catch (Throwable th5) {
                        Trace.swallow("SetupFlow:533", th5);
                    }
                    return strAnswer;
                } catch (Throwable th6) {
                    try {
                        fileOutputStream.close();
                        throw th6;
                    } catch (Throwable th7) {
                        th6.addSuppressed(th7);
                        throw th6;
                    }
                }
            } catch (Throwable th8) {
                try {
                    fileInputStream.close();
                    throw th8;
                } catch (Throwable th9) {
                    th8.addSuppressed(th9);
                    throw th8;
                }
            }
        } catch (Throwable th10) {
            try {
                String name2 = th10.getClass().getName();
                if (th10.getMessage() != null) {
                    str2 = " - " + th10.getMessage();
                }
                return "FAILED: " + name2 + str2;
            } finally {
                try {
                    file2.delete();
                } catch (Throwable th11) {
                    Trace.swallow("SetupFlow:532", th11);
                }
                try {
                    Shell.run(adbManager, "rm -f " + str3);
                } catch (Throwable th12) {
                    Trace.swallow("SetupFlow:533", th12);
                }
            }
        }
    }

    private static void copy(InputStream inputStream, OutputStream outputStream) throws Exception {
        byte[] bArr = new byte[65536];
        while (true) {
            int i = inputStream.read(bArr);
            if (i <= 0) {
                outputStream.flush();
                return;
            }
            outputStream.write(bArr, 0, i);
        }
    }

    static String sessionInstall(Context context, File file, String str, Sink sink) {
        return sessionInstall(context, file, str, sink, false);
    }

    /* JADX WARN: Code duplicated, block: B:110:0x0190 A[Catch: all -> 0x01c6, TryCatch #5 {all -> 0x01c6, blocks: (B:107:0x0181, B:111:0x01a6, B:110:0x0190, B:106:0x017c, B:103:0x0177), top: B:133:0x0175, inners: #16 }] */
    /* JADX WARN: Code duplicated, block: B:129:0x00be A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:153:0x0177 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:157:0x00f4 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:23:0x008f A[Catch: all -> 0x0151, TRY_ENTER, TRY_LEAVE, TryCatch #12 {all -> 0x0151, blocks: (B:20:0x0083, B:23:0x008f, B:79:0x0150, B:78:0x014d, B:21:0x0087, B:75:0x0148), top: B:146:0x0083, inners: #4, #8 }] */
    /* JADX WARN: Code duplicated, block: B:26:0x00b1 A[Catch: all -> 0x016d, TRY_ENTER, TryCatch #9 {all -> 0x016d, blocks: (B:15:0x006a, B:26:0x00b1, B:27:0x00b4, B:40:0x00d4, B:48:0x00e3, B:62:0x0103, B:66:0x011e, B:65:0x010b, B:61:0x00fe, B:32:0x00c3, B:97:0x016c, B:96:0x0169, B:16:0x006e, B:24:0x0092, B:89:0x015f, B:88:0x015c, B:85:0x0157, B:29:0x00be, B:93:0x0164, B:56:0x00f4, B:58:0x00f9), top: B:141:0x006a, inners: #0, #3, #6, #18 }] */
    /* JADX WARN: Code duplicated, block: B:39:0x00d3  */
    /* JADX WARN: Code duplicated, block: B:42:0x00d8  */
    /* JADX WARN: Code duplicated, block: B:48:0x00e3 A[Catch: all -> 0x016d, TRY_ENTER, TryCatch #9 {all -> 0x016d, blocks: (B:15:0x006a, B:26:0x00b1, B:27:0x00b4, B:40:0x00d4, B:48:0x00e3, B:62:0x0103, B:66:0x011e, B:65:0x010b, B:61:0x00fe, B:32:0x00c3, B:97:0x016c, B:96:0x0169, B:16:0x006e, B:24:0x0092, B:89:0x015f, B:88:0x015c, B:85:0x0157, B:29:0x00be, B:93:0x0164, B:56:0x00f4, B:58:0x00f9), top: B:141:0x006a, inners: #0, #3, #6, #18 }] */
    /* JADX WARN: Code duplicated, block: B:50:0x00e9  */
    /* JADX WARN: Code duplicated, block: B:58:0x00f9 A[Catch: all -> 0x00fd, TRY_LEAVE, TryCatch #18 {all -> 0x00fd, blocks: (B:56:0x00f4, B:58:0x00f9), top: B:157:0x00f4, outer: #9 }] */
    /* JADX WARN: Code duplicated, block: B:64:0x0109  */
    /* JADX WARN: Code duplicated, block: B:65:0x010b A[Catch: all -> 0x016d, TryCatch #9 {all -> 0x016d, blocks: (B:15:0x006a, B:26:0x00b1, B:27:0x00b4, B:40:0x00d4, B:48:0x00e3, B:62:0x0103, B:66:0x011e, B:65:0x010b, B:61:0x00fe, B:32:0x00c3, B:97:0x016c, B:96:0x0169, B:16:0x006e, B:24:0x0092, B:89:0x015f, B:88:0x015c, B:85:0x0157, B:29:0x00be, B:93:0x0164, B:56:0x00f4, B:58:0x00f9), top: B:141:0x006a, inners: #0, #3, #6, #18 }] */
    static String sessionInstall(Context context, File file, String str, Sink sink, final boolean z) {
        Throwable th18 = null;
        Throwable th;
        int i;
        int iCreateSession;
        PackageInstaller.Session sessionOpenSession;
        FileInputStream fileInputStream;
        FileInputStream fileInputStream2;
        OutputStream outputStreamOpenWrite;
        String str2;
        String str3 = BuildConfig.FLAVOR;
        final CountDownLatch countDownLatch = new CountDownLatch(1);
        final int[] iArr = {-99};
        final String[] strArr = {null};
        String str4 = "com.tb.factoryreset.SESSION_" + System.nanoTime();
        BroadcastReceiver broadcastReceiver = new BroadcastReceiver() { // from class: com.tb.factoryreset.SetupFlow.3
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                iArr[0] = intent.getIntExtra("android.content.pm.extra.STATUS", -98);
                strArr[0] = intent.getStringExtra("android.content.pm.extra.STATUS_MESSAGE");
                if (iArr[0] == -1) {
                    strArr[0] = "Android wants the user to confirm on screen (pending user action)";
                    if (z) {
                        try {
                            Intent intent2 = (Intent) intent.getParcelableExtra("android.intent.extra.INTENT");
                            if (intent2 != null) {
                                intent2.addFlags(268435456);
                                context2.startActivity(intent2);
                                iArr[0] = -77;
                                strArr[0] = "the install prompt was shown";
                            }
                        } catch (Throwable th2) {
                            strArr[0] = "could not show the install prompt: " + th2.getClass().getSimpleName();
                        }
                    }
                    countDownLatch.countDown();
                    return;
                }
                countDownLatch.countDown();
            }
        };
        PackageInstaller packageInstaller = context.getPackageManager().getPackageInstaller();
        try {
            context.registerReceiver(broadcastReceiver, new IntentFilter(str4), 4);
            PackageInstaller.SessionParams sessionParams = new PackageInstaller.SessionParams(1);
            if (str != null) {
                try {
                    sessionParams.setAppPackageName(str);
                    try {
                        sessionParams.setRequireUserAction(2);
                    } catch (Throwable th2) {
                        Trace.swallow("SetupFlow:uan", th2);
                    }
                    iCreateSession = packageInstaller.createSession(sessionParams);
                    try {
                        sessionOpenSession = packageInstaller.openSession(iCreateSession);
                        try {
                            fileInputStream = new FileInputStream(file);
                            try {
                                fileInputStream2 = fileInputStream;
                                try {
                                    outputStreamOpenWrite = sessionOpenSession.openWrite("base.apk", 0L, file.length());
                                    try {
                                        copy(fileInputStream2, outputStreamOpenWrite);
                                        sessionOpenSession.fsync(outputStreamOpenWrite);
                                        if (outputStreamOpenWrite != null) {
                                            outputStreamOpenWrite.close();
                                        }
                                        fileInputStream2.close();
                                        sessionOpenSession.commit(PendingIntent.getBroadcast(context, iCreateSession, new Intent(str4).setPackage(context.getPackageName()), 167772160).getIntentSender());
                                        if (sessionOpenSession != null) {
                                            sessionOpenSession.close();
                                        }
                                        if (!countDownLatch.await(150L, TimeUnit.SECONDS)) {
                                            try {
                                                packageInstaller.abandonSession(iCreateSession);
                                            } catch (Throwable th3) {
                                                Trace.swallow("SetupFlow:571", th3);
                                            }
                                            try {
                                                context.unregisterReceiver(broadcastReceiver);
                                            } catch (Throwable th4) {
                                                Trace.swallow("SetupFlow:578", th4);
                                            }
                                            return "no answer from the installer within 150 s";
                                        }
                                        if (iArr[0] == 0) {
                                            try {
                                                context.unregisterReceiver(broadcastReceiver);
                                            } catch (Throwable th5) {
                                                Trace.swallow("SetupFlow:578", th5);
                                            }
                                            return "Success";
                                        }
                                        if (iArr[0] == -77) {
                                            try {
                                                context.unregisterReceiver(broadcastReceiver);
                                            } catch (Throwable th6) {
                                                Trace.swallow("SetupFlow:578", th6);
                                            }
                                            return "Prompt shown";
                                        }
                                        try {
                                            if (iArr[0] == -1) {
                                                packageInstaller.abandonSession(iCreateSession);
                                            }
                                        } catch (Throwable th7) {
                                            Trace.swallow("SetupFlow:573", th7);
                                        }
                                        int i2 = iArr[0];
                                        if (strArr[0] == null) {
                                            str2 = BuildConfig.FLAVOR;
                                        } else {
                                            str2 = ": " + strArr[0];
                                        }
                                        String str5 = "Failure [status " + i2 + str2 + "]";
                                        try {
                                            context.unregisterReceiver(broadcastReceiver);
                                        } catch (Throwable th8) {
                                            Trace.swallow("SetupFlow:578", th8);
                                        }
                                        return str5;
                                    } catch (Throwable th9) {
                                        if (outputStreamOpenWrite == null) {
                                            throw th9;
                                        }
                                        try {
                                            outputStreamOpenWrite.close();
                                            throw th9;
                                        } catch (Throwable th10) {
                                            th9.addSuppressed(th10);
                                            throw th9;
                                        }
                                        th = th;
                                        i = iCreateSession;
                                        if (i >= 0) {
                                            try {
                                                packageInstaller.abandonSession(i);
                                            } catch (Throwable th11) {
                                                Trace.swallow("SetupFlow:576", th11);
                                            }
                                        }
                                        String name = th.getClass().getName();
                                        if (th.getMessage() != null) {
                                            str3 = ": " + th.getMessage();
                                        }
                                        return "FAILED: " + name + str3;
                                    }
                                } catch (Throwable th12) {
                                    th = th12;
                                    Throwable th13 = th;
                                    try {
                                        fileInputStream2.close();
                                        throw th13;
                                    } catch (Throwable th14) {
                                        th13.addSuppressed(th14);
                                        throw th13;
                                    }
                                }
                            } catch (Throwable th15) {
                                th = th15;
                                fileInputStream2 = fileInputStream;
                            }
                        } catch (Throwable th16) {
                            if (sessionOpenSession == null) {
                                throw th16;
                            }
                            try {
                                sessionOpenSession.close();
                                throw th16;
                            } catch (Throwable th17) {
                                th16.addSuppressed(th17);
                                throw th16;
                            }
                        }
                    } catch (Throwable th18) {
                        th = th18;
                        i = iCreateSession;
                    }
                    th = th18;
                    i = iCreateSession;
                } catch (Throwable th19) {
                    th = th19;
                    i = -1;
                }
            } else {
                sessionParams.setRequireUserAction(2);
                iCreateSession = packageInstaller.createSession(sessionParams);
                sessionOpenSession = packageInstaller.openSession(iCreateSession);
                fileInputStream = new FileInputStream(file);
                fileInputStream2 = fileInputStream;
                outputStreamOpenWrite = sessionOpenSession.openWrite("base.apk", 0L, file.length());
                copy(fileInputStream2, outputStreamOpenWrite);
                sessionOpenSession.fsync(outputStreamOpenWrite);
                if (outputStreamOpenWrite != null) {
                    outputStreamOpenWrite.close();
                }
                fileInputStream2.close();
                sessionOpenSession.commit(PendingIntent.getBroadcast(context, iCreateSession, new Intent(str4).setPackage(context.getPackageName()), 167772160).getIntentSender());
                if (sessionOpenSession != null) {
                    sessionOpenSession.close();
                }
                if (!countDownLatch.await(150L, TimeUnit.SECONDS)) {
                    packageInstaller.abandonSession(iCreateSession);
                    context.unregisterReceiver(broadcastReceiver);
                    return "no answer from the installer within 150 s";
                }
                if (iArr[0] == 0) {
                    context.unregisterReceiver(broadcastReceiver);
                    return "Success";
                }
                if (iArr[0] == -77) {
                    context.unregisterReceiver(broadcastReceiver);
                    return "Prompt shown";
                }
                if (iArr[0] == -1) {
                    packageInstaller.abandonSession(iCreateSession);
                }
                int i3 = iArr[0];
                if (strArr[0] == null) {
                    str2 = BuildConfig.FLAVOR;
                } else {
                    str2 = ": " + strArr[0];
                }
                String str6 = "Failure [status " + i3 + str2 + "]";
                context.unregisterReceiver(broadcastReceiver);
                return str6;
                th = th18;
                i = iCreateSession;
            }
        } catch (Throwable th20) {
            th = th20;
            i = -1;
        }
        try {
            if (i >= 0) {
                packageInstaller.abandonSession(i);
            }
            String name2 = th.getClass().getName();
            if (th.getMessage() != null) {
                str3 = ": " + th.getMessage();
            }
            return "FAILED: " + name2 + str3;
        } finally {
            try {
                context.unregisterReceiver(broadcastReceiver);
            } catch (Throwable th21) {
                Trace.swallow("SetupFlow:578", th21);
            }
        }
    }

    /* JADX WARN: Code duplicated, block: B:43:0x0184  */
    static boolean installOne(Context context, AdbManager adbManager, File file, Sink sink) {
        boolean z = false;
        if (!isApkFile(file)) {
            sink.say("  " + file.getName() + ": this is not an APK - the server sent a page or an error instead of the app. Skipped.");
            file.delete();
            return false;
        }
        String strPackageNameOf = packageNameOf(context, file);
        boolean z2 = true;
        boolean z3 = strPackageNameOf != null && isInstalled(context, strPackageNameOf);
        String name = file.getName();
        String str = BuildConfig.FLAVOR;
        sink.say("Installing " + name + (strPackageNameOf == null ? BuildConfig.FLAVOR : " (" + strPackageNameOf + ")") + " ...");
        sink.say("  road 1: PackageInstaller session as device owner, the APK bytes are streamed in (no path is handed over)");
        String strSessionInstall = sessionInstall(context, file, strPackageNameOf, sink);
        sink.say("  session result: " + strSessionInstall);
        if (!strSessionInstall.startsWith("Success") && strSessionInstall.contains("INSTALL_FAILED_VERIFICATION_FAILURE")) {
            try {
                for (String str2 : blockerReport(context, adbManager, file, strPackageNameOf).split("\n")) {
                    sink.say("  " + str2);
                }
            } catch (Throwable th) {
                sink.say("  blocker report failed: " + th.getClass().getName() + " - " + th.getMessage());
            }
            sink.say("  the verifier refused this file although Play Protect was switched off for the set-up. Trying once more ...");
            strSessionInstall = sessionInstall(context, file, strPackageNameOf, sink);
            sink.say("  session result on the retry: " + strSessionInstall);
        }
        boolean zStartsWith = strSessionInstall.startsWith("Success");
        String absolutePath = file.getAbsolutePath();
        if (zStartsWith) {
            z2 = zStartsWith;
        } else {
            String strShellInstall = shellInstall(context, adbManager, file, sink);
            if (strShellInstall.startsWith("Success")) {
                strSessionInstall = strShellInstall;
            } else {
                strSessionInstall = "session: " + strSessionInstall + " | shell: " + strShellInstall;
                z2 = zStartsWith;
            }
        }
        if (z2 && strPackageNameOf != null) {
            boolean zIsInstalled = isInstalled(context, strPackageNameOf);
            sink.say("  read back: " + strPackageNameOf + (zIsInstalled ? " is installed" : " is NOT visible, so the install is not counted"));
            if (zIsInstalled) {
                z = z2;
            } else {
                strSessionInstall = "installer said success but the package is not visible";
            }
        } else {
            z = z2;
        }
        if (z && strPackageNameOf != null && !z3) {
            Mdm.recordInstalled(context, strPackageNameOf);
        }
        String name2 = file.getName();
        if (strPackageNameOf != null && z3) {
            str = "  (it was already on the tablet, so REMOVE will not touch it)";
        }
        sink.say("  " + name2 + ": " + strSessionInstall + str);
        if (!z) {
            FAILS.add(file.getName() + " (path tried " + absolutePath + "): " + strSessionInstall);
        }
        sink.say("  file " + (file.delete() ? "deleted" : "could not be deleted") + ": " + file.getName());
        return z;
    }

    static final class Jar {
        final Map<String, String> cookies = new LinkedHashMap();

        Jar() {
        }

        void take(HttpURLConnection httpURLConnection) {
            try {
                for (Map.Entry<String, List<String>> entry : httpURLConnection.getHeaderFields().entrySet()) {
                    if (entry.getKey() != null && entry.getKey().equalsIgnoreCase("Set-Cookie") && entry.getValue() != null) {
                        for (String str : entry.getValue()) {
                            int iIndexOf = str.indexOf(61);
                            if (iIndexOf > 0) {
                                int iIndexOf2 = str.indexOf(59, iIndexOf);
                                this.cookies.put(str.substring(0, iIndexOf), iIndexOf2 > iIndexOf ? str.substring(iIndexOf + 1, iIndexOf2) : str.substring(iIndexOf + 1));
                            }
                        }
                    }
                }
            } catch (Throwable th) {
                Trace.swallow("SetupFlow:642", th);
            }
        }

        String header() {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, String> entry : this.cookies.entrySet()) {
                if (sb.length() > 0) {
                    sb.append("; ");
                }
                sb.append(entry.getKey()).append('=').append(entry.getValue());
            }
            return sb.toString();
        }
    }

    static String firstMatch(String str, String str2) {
        if (str == null) {
            return null;
        }
        Matcher matcher = Pattern.compile(str2).matcher(str);
        if (matcher.find()) {
            return matcher.group(matcher.groupCount() < 1 ? 0 : 1);
        }
        return null;
    }

    static String quickKeyOf(String str) {
        int iIndexOf = str.indexOf("/file/");
        if (iIndexOf < 0) {
            return BuildConfig.FLAVOR;
        }
        String strSubstring = str.substring(iIndexOf + "/file/".length());
        int iIndexOf2 = strSubstring.indexOf(47);
        return iIndexOf2 > 0 ? strSubstring.substring(0, iIndexOf2) : strSubstring;
    }

    static String getText(String str, Jar jar, String str2) throws Exception {
        HttpURLConnection httpURLConnection = null;
        for (int i = 0; i < 6; i++) {
            httpURLConnection = (HttpURLConnection) new URL(str).openConnection();
            httpURLConnection.setInstanceFollowRedirects(false);
            httpURLConnection.setConnectTimeout(20000);
            httpURLConnection.setReadTimeout(30000);
            httpURLConnection.setRequestProperty("User-Agent", BROWSER_UA);
            httpURLConnection.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
            if (jar != null && !jar.header().isEmpty()) {
                httpURLConnection.setRequestProperty("Cookie", jar.header());
            }
            if (str2 != null) {
                httpURLConnection.setRequestProperty("Referer", str2);
            }
            int responseCode = httpURLConnection.getResponseCode();
            if (jar != null) {
                jar.take(httpURLConnection);
            }
            if (responseCode >= 300 && responseCode < 400 && httpURLConnection.getHeaderField("Location") != null) {
                str = httpURLConnection.getHeaderField("Location");
                httpURLConnection.disconnect();
            } else {
                if (responseCode == 200) {
                    break;
                }
                throw new RuntimeException("the server answered " + responseCode);
            }
        }
        if (httpURLConnection == null) {
            throw new RuntimeException("could not reach it");
        }
        try {
            InputStream inputStream = httpURLConnection.getInputStream();
            try {
                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                byte[] bArr = new byte[32768];
                do {
                    int i2 = inputStream.read(bArr);
                    if (i2 <= 0) {
                        break;
                    }
                    byteArrayOutputStream.write(bArr, 0, i2);
                } while (byteArrayOutputStream.size() <= 4194304);
                String string = byteArrayOutputStream.toString("UTF-8");
                if (inputStream != null) {
                    inputStream.close();
                }
                httpURLConnection.disconnect();
                return string;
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
            httpURLConnection.disconnect();
            throw th3;
        }
    }

    /* JADX WARN: Code duplicated, block: B:71:0x0107 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:86:? A[Catch: all -> 0x0110, SYNTHETIC, TRY_LEAVE, TryCatch #0 {all -> 0x0110, blocks: (B:28:0x0091, B:41:0x00e5, B:61:0x010f, B:60:0x010c, B:29:0x0095, B:39:0x00e0, B:53:0x0102, B:52:0x00ff, B:57:0x0107), top: B:67:0x0091, inners: #1, #3 }] */
    static long download(String str, File file, Jar jar, String str2, Sink sink) throws Exception {
        Throwable th = null;
        HttpURLConnection httpURLConnection = null;
        String headerField = str;
        for (int i = 0; i < 8; i++) {
            httpURLConnection = (HttpURLConnection) new URL(headerField).openConnection();
            httpURLConnection.setInstanceFollowRedirects(false);
            httpURLConnection.setConnectTimeout(20000);
            httpURLConnection.setReadTimeout(60000);
            httpURLConnection.setRequestProperty("User-Agent", BROWSER_UA);
            if (jar != null && !jar.header().isEmpty()) {
                httpURLConnection.setRequestProperty("Cookie", jar.header());
            }
            if (str2 != null) {
                httpURLConnection.setRequestProperty("Referer", str2);
            }
            int responseCode = httpURLConnection.getResponseCode();
            if (jar != null) {
                jar.take(httpURLConnection);
            }
            if (responseCode >= 300 && responseCode < 400 && httpURLConnection.getHeaderField("Location") != null) {
                headerField = httpURLConnection.getHeaderField("Location");
                httpURLConnection.disconnect();
            } else {
                if (responseCode == 200) {
                    break;
                }
                throw new RuntimeException("the server answered " + responseCode);
            }
        }
        if (httpURLConnection == null) {
            throw new RuntimeException("could not reach the file");
        }
        try {
            InputStream inputStream = httpURLConnection.getInputStream();
            try {
                FileOutputStream fileOutputStream = new FileOutputStream(file);
                try {
                    byte[] bArr = new byte[65536];
                    int i2 = 0;
                    long j = 0;
                    while (true) {
                        int i3 = inputStream.read(bArr);
                        if (i3 <= 0) {
                            break;
                        }
                        fileOutputStream.write(bArr, 0, i3);
                        j += (long) i3;
                        if (j / 10485760 > i2) {
                            i2 = (int) (j / 10485760);
                            sink.say("    " + (i2 * 10) + " MB");
                        }
                        if (inputStream != null) {
                            throw th;
                        }
                        try {
                            inputStream.close();
                            throw th;
                        } catch (Throwable thc) {
                            thc.addSuppressed(thc);
                            throw th;
                        }
                    }
                    fileOutputStream.close();
                    if (inputStream != null) {
                        inputStream.close();
                    }
                    httpURLConnection.disconnect();
                    if (j <= 0) {
                        throw new RuntimeException("the download was empty");
                    }
                    return j;
                } catch (Throwable th2) {
                    try {
                        fileOutputStream.close();
                        throw th2;
                    } catch (Throwable th3) {
                        th2.addSuppressed(th3);
                        throw th2;
                    }
                }
            } catch (Throwable th4) {
                if (inputStream != null) {
                    throw th4;
                }
                inputStream.close();
                throw th4;
            }
        } catch (Throwable th5) {
            httpURLConnection.disconnect();
            throw th5;
        }
    }

    static long downloadFrom(Context context, String str, File file, Sink sink) throws Exception {
        String str2;
        if (str == null || !str.toLowerCase(Locale.US).contains("mediafire.com/file/")) {
            return download(str, file, sink);
        }
        try {
            Jar jar = new Jar();
            sink.say("  opening the file page ...");
            String strFirstMatch = firstMatch(getText(str, jar, null), "dkey=([A-Za-z0-9]+)");
            if (strFirstMatch == null) {
                throw new RuntimeException("the page carried no dkey");
            }
            String str3 = "https://www.mediafire.com/file/" + quickKeyOf(str) + "/x/file?dkey=" + strFirstMatch;
            sink.say("  asking for the download link ...");
            String strFirstMatch2 = firstMatch(getText(str3, jar, str), "https://download[0-9]*\\.mediafire\\.com/[^\"'\\s<]+");
            if (strFirstMatch2 == null) {
                throw new RuntimeException("no download address came back");
            }
            sink.say("  downloading from the file host ...");
            return download(strFirstMatch2, file, jar, str, sink);
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str2 = BuildConfig.FLAVOR;
            } else {
                str2 = " - " + th.getMessage();
            }
            sink.say("  the direct way did not work (" + simpleName + str2 + "), trying the browser");
            String strResolveWithWebView = resolveWithWebView(context, str);
            if (strResolveWithWebView == null) {
                throw new RuntimeException("the browser gave no download link either");
            }
            return download(strResolveWithWebView, file, new Jar(), str, sink);
        }
    }

    static boolean looksLikeZip(File file) {
        try {
            FileInputStream fileInputStream = new FileInputStream(file);
            try {
                boolean z = fileInputStream.read() == 80 && fileInputStream.read() == 75;
                fileInputStream.close();
                return z;
            } catch (Throwable th) {
                try {
                    fileInputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Throwable th3) {
            return false;
        }
    }

    static boolean isApkItself(File file) {
        try {
            ZipFile zipFile = new ZipFile(file);
            try {
                boolean z = zipFile.getEntry("AndroidManifest.xml") != null;
                zipFile.close();
                return z;
            } catch (Throwable th) {
                try {
                    zipFile.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Throwable th3) {
            return false;
        }
    }

    static String sha256(File file) {
        int i;
        try {
            FileInputStream fileInputStream = new FileInputStream(file);
            try {
                MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
                byte[] bArr = new byte[65536];
                while (true) {
                    int i2 = fileInputStream.read(bArr);
                    if (i2 <= 0) {
                        break;
                    }
                    messageDigest.update(bArr, 0, i2);
                    return "unreadable";
                }
                StringBuilder sb = new StringBuilder();
                for (byte b : messageDigest.digest()) {
                    sb.append(String.format("%02x", Byte.valueOf(b)));
                }
                String string = sb.toString();
                fileInputStream.close();
                return string;
            } catch (Throwable th) {
                try {
                    fileInputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Throwable th3) {
            return "unreadable";
        }
    }

    static String safeName(String str) {
        String str2 = "file";
        String strTrim = (str == null ? "file" : new File(str).getName()).replaceAll("[^A-Za-z0-9._ -]", "_").trim();
        if (!strTrim.isEmpty() && !strTrim.equals(".") && !strTrim.equals("..")) {
            str2 = strTrim;
        }
        return str2.length() > 90 ? str2.substring(str2.length() - 90) : str2;
    }

    static String mb(long j) {
        if (j <= 0) {
            return "size not given";
        }
        return String.format(Locale.US, "%.1f", Double.valueOf(j / 1048576.0d)) + " MB";
    }

    static String getText(String str) throws Exception {
        HttpURLConnection httpURLConnection = null;
        for (int i = 0; i < 6; i++) {
            httpURLConnection = (HttpURLConnection) new URL(str).openConnection();
            httpURLConnection.setInstanceFollowRedirects(true);
            httpURLConnection.setConnectTimeout(20000);
            httpURLConnection.setReadTimeout(30000);
            httpURLConnection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 16) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
            int responseCode = httpURLConnection.getResponseCode();
            if (responseCode >= 300 && responseCode < 400 && httpURLConnection.getHeaderField("Location") != null) {
                str = httpURLConnection.getHeaderField("Location");
                httpURLConnection.disconnect();
            } else {
                if (responseCode == 200) {
                    break;
                }
                throw new RuntimeException("the server answered " + responseCode);
            }
        }
        if (httpURLConnection == null) {
            throw new RuntimeException("could not reach it");
        }
        try {
            InputStream inputStream = httpURLConnection.getInputStream();
            try {
                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                byte[] bArr = new byte[32768];
                do {
                    int i2 = inputStream.read(bArr);
                    if (i2 <= 0) {
                        break;
                    }
                    byteArrayOutputStream.write(bArr, 0, i2);
                } while (byteArrayOutputStream.size() <= 4194304);
                String string = byteArrayOutputStream.toString("UTF-8");
                if (inputStream != null) {
                    inputStream.close();
                }
                httpURLConnection.disconnect();
                return string;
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
            httpURLConnection.disconnect();
            throw th3;
        }
    }

    static void cancel() {
        CANCEL = true;
        MediaPlayer mediaPlayer = CURRENT;
        CURRENT = null;
        stopAudio(mediaPlayer);
    }

    static void beginAudio(Context context, Sink sink) {
        APPCTX = context.getApplicationContext();
        FINISHING = false;
        PLAYED = false;
        playNasheed(context, new File(context.getCacheDir(), "audiojob"), sink);
    }

    static void finishAudio(Sink sink) {
        MediaPlayer mediaPlayer = CURRENT;
        if (mediaPlayer == null) {
            return;
        }
        try {
            FINISHING = true;
            int iMax = Math.max(0, mediaPlayer.getDuration() - mediaPlayer.getCurrentPosition());
            mediaPlayer.setLooping(false);
            mediaPlayer.setOnCompletionListener(new MediaPlayer.OnCompletionListener() { // from class: com.tb.factoryreset.SetupFlow$$ExternalSyntheticLambda7
                @Override // android.media.MediaPlayer.OnCompletionListener
                public final void onCompletion(MediaPlayer mediaPlayer2) {
                    SetupFlow.stopAudio(mediaPlayer2);
                }
            });
            sink.say("Audio: the set-up is over, the clip plays to its end (" + (iMax / 1000) + " s left) and then stops");
            long jCurrentTimeMillis = System.currentTimeMillis() + ((long) iMax) + 4000;
            while (CURRENT == mediaPlayer && System.currentTimeMillis() < jCurrentTimeMillis) {
                try {
                    Thread.sleep(300L);
                } catch (InterruptedException e) {
                }
            }
        } catch (Throwable th) {
            sink.say("Audio: could not let the clip finish (" + th.getClass().getSimpleName() + ")");
        }
        if (CURRENT == mediaPlayer) {
            stopAudio(mediaPlayer);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void stopAudio(MediaPlayer mediaPlayer) {
        KEEP = false;
        restoreVolume();
        if (mediaPlayer == null) {
            return;
        }
        if (mediaPlayer == CURRENT) {
            CURRENT = null;
        }
        try {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.stop();
            }
        } catch (Throwable th) {
            Trace.swallow("SetupFlow:886", th);
        }
        try {
            mediaPlayer.release();
        } catch (Throwable th2) {
            Trace.swallow("SetupFlow:887", th2);
        }
    }

    static String packageNameOf(Context context, File file) {
        try {
            PackageInfo packageArchiveInfo = context.getPackageManager().getPackageArchiveInfo(file.getAbsolutePath(), 0);
            if (packageArchiveInfo == null) {
                return null;
            }
            return packageArchiveInfo.packageName;
        } catch (Throwable th) {
            return null;
        }
    }

    static boolean isInstalled(Context context, String str) {
        try {
            context.getPackageManager().getPackageInfo(str, 0);
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    static String answer(String str) {
        if (str == null) {
            return "no answer";
        }
        String[] strArrSplit = str.split("\n");
        for (String str2 : strArrSplit) {
            String strTrim = str2.trim();
            if (strTrim.startsWith("Success") || strTrim.startsWith("Failure")) {
                return strTrim;
            }
        }
        for (String str3 : strArrSplit) {
            String strTrim2 = str3.trim();
            if (strTrim2.matches("^(Caused by: )?[A-Za-z0-9_.$]+(Exception|Error)(:.*)?$")) {
                return "FAILED: " + strTrim2.replace("Caused by: ", BuildConfig.FLAVOR);
            }
        }
        for (String str4 : strArrSplit) {
            String strTrim3 = str4.trim();
            int iIndexOf = strTrim3.indexOf("INSTALL_FAILED_");
            if (iIndexOf >= 0) {
                return "Failure: " + strTrim3.substring(iIndexOf);
            }
        }
        for (String str5 : strArrSplit) {
            String strTrim4 = str5.trim();
            if (strTrim4.startsWith("Error") || strTrim4.startsWith("error:")) {
                return strTrim4;
            }
        }
        for (String str6 : strArrSplit) {
            String strTrim5 = str6.trim();
            if (!strTrim5.isEmpty() && !strTrim5.startsWith("at ")) {
                return strTrim5;
            }
        }
        return "no answer";
    }

    private static String quote(String str) {
        return "'" + str.replace("'", "'\\''") + "'";
    }

    /* JADX WARN: Code duplicated, block: B:61:0x00e7 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:76:? A[Catch: all -> 0x00f0, SYNTHETIC, TRY_LEAVE, TryCatch #0 {all -> 0x00f0, blocks: (B:18:0x0073, B:31:0x00c5, B:51:0x00ef, B:50:0x00ec, B:19:0x0077, B:29:0x00c0, B:43:0x00e2, B:42:0x00df, B:47:0x00e7), top: B:57:0x0073, inners: #1, #3 }] */
    private static long download(String str, File file, Sink sink) throws Exception {
        Throwable th = null;
        HttpURLConnection httpURLConnection = null;
        String headerField = str;
        for (int i = 0; i < 6; i++) {
            httpURLConnection = (HttpURLConnection) new URL(headerField).openConnection();
            httpURLConnection.setConnectTimeout(20000);
            httpURLConnection.setReadTimeout(30000);
            httpURLConnection.setInstanceFollowRedirects(true);
            httpURLConnection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 16) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
            httpURLConnection.setRequestProperty("Referer", "https://www.mediafire.com/");
            int responseCode = httpURLConnection.getResponseCode();
            if (responseCode >= 300 && responseCode < 400 && httpURLConnection.getHeaderField("Location") != null) {
                headerField = httpURLConnection.getHeaderField("Location");
                httpURLConnection.disconnect();
            } else {
                if (responseCode == 200) {
                    break;
                }
                throw new RuntimeException("the server answered " + responseCode);
            }
        }
        if (httpURLConnection == null) {
            throw new RuntimeException("could not reach the link");
        }
        try {
            InputStream inputStream = httpURLConnection.getInputStream();
            try {
                FileOutputStream fileOutputStream = new FileOutputStream(file);
                try {
                    byte[] bArr = new byte[65536];
                    int i2 = 0;
                    long j = 0;
                    while (true) {
                        int i3 = inputStream.read(bArr);
                        if (i3 <= 0) {
                            break;
                        }
                        fileOutputStream.write(bArr, 0, i3);
                        j += (long) i3;
                        if (j / 1048576 > i2) {
                            i2 = (int) (j / 1048576);
                            sink.say("  " + i2 + " MB");
                        }
                        if (inputStream != null) {
                            throw th;
                        }
                        try {
                            inputStream.close();
                            throw th;
                        } catch (Throwable th) {
                            th.addSuppressed(th);
                            throw th;
                        }
                    }
                    fileOutputStream.close();
                    if (inputStream != null) {
                        inputStream.close();
                    }
                    httpURLConnection.disconnect();
                    if (j <= 0) {
                        throw new RuntimeException("the download was empty");
                    }
                    return j;
                } catch (Throwable th2) {
                    try {
                        fileOutputStream.close();
                        throw th2;
                    } catch (Throwable th3) {
                        th2.addSuppressed(th3);
                        throw th2;
                    }
                }
            } catch (Throwable th4) {
                if (inputStream != null) {
                    throw th4;
                }
                inputStream.close();
                throw th4;
            }
        } catch (Throwable th5) {
            httpURLConnection.disconnect();
            throw th5;
        }
    }

    private static void copy(InputStream inputStream, File file) throws Exception {
        FileOutputStream fileOutputStream = new FileOutputStream(file);
        try {
            byte[] bArr = new byte[65536];
            while (true) {
                int i = inputStream.read(bArr);
                if (i <= 0) {
                    fileOutputStream.close();
                    return;
                }
                fileOutputStream.write(bArr, 0, i);
            }
        } catch (Throwable th) {
            try {
                fileOutputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    static String bundledAudio(Context context) {
        for (String str : BUNDLED_AUDIO) {
            try {
                InputStream inputStreamOpen = context.getAssets().open(str);
                if (inputStreamOpen != null) {
                    if (inputStreamOpen != null) {
                        inputStreamOpen.close();
                    }
                    return str;
                }
                if (inputStreamOpen != null) {
                    inputStreamOpen.close();
                }
            } catch (Throwable th) {
                Trace.swallow("SetupFlow:972", th);
            }
        }
        return null;
    }

    private static MediaPlayer playNasheed(Context context, File file, final Sink sink) {
        File file2;
        String str;
        String str2;
        String str3 = BuildConfig.FLAVOR;
        if (PLAYED) {
            return null;
        }
        PLAYED = true;
        try {
            String strBundledAudio = bundledAudio(context);
            if (strBundledAudio != null) {
                MediaPlayer mediaPlayer = CURRENT;
                CURRENT = null;
                stopAudio(mediaPlayer);
                File fileUnpackAsset = unpackAsset(context, strBundledAudio, sink);
                if (fileUnpackAsset == null) {
                    return null;
                }
                MediaPlayer mediaPlayer2 = new MediaPlayer();
                mediaPlayer2.setAudioAttributes(new AudioAttributes.Builder().setUsage(1).setContentType(2).build());
                mediaPlayer2.setOnErrorListener(new MediaPlayer.OnErrorListener() { // from class: com.tb.factoryreset.SetupFlow$$ExternalSyntheticLambda1
                    @Override // android.media.MediaPlayer.OnErrorListener
                    public final boolean onError(MediaPlayer mediaPlayer3, int i, int i2) {
                        return SetupFlow.lambda$playNasheed$7(sink, mediaPlayer3, i, i2);
                    }
                });
                mediaPlayer2.setDataSource(fileUnpackAsset.getAbsolutePath());
                mediaPlayer2.setLooping(false);
                mediaPlayer2.setOnCompletionListener(new MediaPlayer.OnCompletionListener() { // from class: com.tb.factoryreset.SetupFlow$$ExternalSyntheticLambda2
                    @Override // android.media.MediaPlayer.OnCompletionListener
                    public final void onCompletion(MediaPlayer mediaPlayer3) {
                        SetupFlow.lambda$playNasheed$8(sink, mediaPlayer3);
                    }
                });
                mediaPlayer2.prepare();
                mediaPlayer2.seekTo(0);
                raiseVolume(context, sink);
                mediaPlayer2.start();
                CURRENT = mediaPlayer2;
                sink.say("Audio: player created and started at 0:00, length " + (mediaPlayer2.getDuration() / 1000) + " s");
                try {
                    Thread.sleep(600L);
                } catch (InterruptedException e) {
                    Trace.swallow("SetupFlow:1003", e);
                }
                try {
                    str = "playing=" + mediaPlayer2.isPlaying() + ", position " + mediaPlayer2.getCurrentPosition() + " ms" + (mediaPlayer2.getCurrentPosition() > 5000 ? " (NOT from the start)" : BuildConfig.FLAVOR);
                } catch (Throwable th) {
                    str = "state unreadable";
                }
                try {
                    AudioManager audioManager = (AudioManager) context.getSystemService("audio");
                    str3 = ", media volume " + audioManager.getStreamVolume(3) + "/" + audioManager.getStreamMaxVolume(3);
                    AudioDeviceInfo routedDevice = mediaPlayer2.getRoutedDevice();
                    str2 = str3 + ", output " + (routedDevice == null ? "not reported" : "type " + routedDevice.getType() + " " + String.valueOf(routedDevice.getProductName()));
                } catch (Throwable th2) {
                    Trace.swallow("SetupFlow:1012", th2);
                    str2 = str3;
                }
                sink.say("Audio check: " + str + str2);
                return mediaPlayer2;
            }
            File[] fileArrListFiles = file.listFiles();
            if (fileArrListFiles != null) {
                int length = fileArrListFiles.length;
                int i = 0;
                while (true) {
                    if (i < length) {
                        file2 = fileArrListFiles[i];
                        String lowerCase = file2.getName().toLowerCase(Locale.US);
                        if (lowerCase.endsWith(".mp3") || lowerCase.endsWith(".m4a") || lowerCase.endsWith(".ogg") || lowerCase.endsWith(".wav") || lowerCase.endsWith(".opus")) {
                            break;
                            break;
                            break;
                            break;
                            break;
                        }
                        i++;
                    } else {
                        file2 = null;
                        break;
                    }
                }
            } else {
                file2 = null;
                break;
            }
            if (file2 == null) {
                for (String str4 : NASHEED_PATHS) {
                    File file3 = new File(str4);
                    if (file3.isFile()) {
                        file2 = file3;
                        break;
                    }
                }
            }
            if (file2 == null) {
                sink.say("No audio file found, so the set-up runs without sound. Drop one at " + NASHEED_PATHS[0]);
                return null;
            }
            MediaPlayer mediaPlayer3 = new MediaPlayer();
            mediaPlayer3.setDataSource(file2.getAbsolutePath());
            mediaPlayer3.setLooping(false);
            mediaPlayer3.setOnCompletionListener(new MediaPlayer.OnCompletionListener() { // from class: com.tb.factoryreset.SetupFlow$$ExternalSyntheticLambda3
                @Override // android.media.MediaPlayer.OnCompletionListener
                public final void onCompletion(MediaPlayer mediaPlayer4) {
                    SetupFlow.stopAudio(mediaPlayer4);
                }
            });
            mediaPlayer3.prepare();
            mediaPlayer3.start();
            CURRENT = mediaPlayer3;
            sink.say("Playing " + file2.getName());
            return mediaPlayer3;
        } catch (Throwable th3) {
            sink.say("The audio could not play (" + th3.getClass().getSimpleName() + "), so the set-up runs without sound");
            return null;
        }
    }

    static /* synthetic */ boolean lambda$playNasheed$7(Sink sink, MediaPlayer mediaPlayer, int i, int i2) {
        sink.say("Audio: the player reported error " + i + "/" + i2);
        return true;
    }

    static /* synthetic */ void lambda$playNasheed$8(Sink sink, MediaPlayer mediaPlayer) {
        sink.say("Audio: the clip finished and stopped (played once).");
        stopAudio(mediaPlayer);
    }

    static String applyBundledWallpaper(Context context) {
        return Wallpaper.applyBundled(context, null, null).replace("\n", " | ");
    }

    static Bitmap drawWallpaper(Context context) {
        Bitmap bitmapCreateBitmap = Bitmap.createBitmap(1440, 2560, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmapCreateBitmap);
        Theme.Palette palette = Theme.palette(context, true);
        Paint paint = new Paint(1);
        float f = 1440;
        float f2 = 2560;
        paint.setShader(new LinearGradient(0.0f, 0.0f, f, f2, palette.bg, palette.card2, Shader.TileMode.CLAMP));
        canvas.drawRect(0.0f, 0.0f, f, f2, paint);
        paint.setShader(null);
        paint.setColor(palette.acc);
        paint.setAlpha(40);
        canvas.drawCircle(0.78f * f, 0.18f * f2, 0.42f * f, paint);
        paint.setAlpha(0xff);
        paint.setColor(palette.txt);
        paint.setTextSize(96.0f);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        float f3 = f / 2.0f;
        float f4 = f2 * 0.5f;
        canvas.drawText("TAB UNLOCKER", f3, f4, paint);
        paint.setColor(palette.acc);
        paint.setTextSize(44.0f);
        canvas.drawText("MDM", f3, f4 + 90.0f, paint);
        return bitmapCreateBitmap;
    }

    private static void speak(Context context, final String str) {
        try {
            final TextToSpeech[] textToSpeechArr = new TextToSpeech[1];
            textToSpeechArr[0] = new TextToSpeech(context, new TextToSpeech.OnInitListener() { // from class: com.tb.factoryreset.SetupFlow$$ExternalSyntheticLambda6
                @Override // android.speech.tts.TextToSpeech.OnInitListener
                public final void onInit(int i) {
                    SetupFlow.lambda$speak$10(textToSpeechArr, str, i);
                }
            });
        } catch (Throwable th) {
            Activator.log("Speech failed: " + String.valueOf(th));
        }
    }

    static /* synthetic */ void lambda$speak$10(TextToSpeech[] textToSpeechArr, String str, int i) {
        if (i == 0) {
            try {
                textToSpeechArr[0].setLanguage(Locale.US);
                textToSpeechArr[0].speak(str, 0, null, "setup-done");
            } catch (Throwable th) {
                Trace.swallow("SetupFlow:1100", th);
            }
        }
    }

    private static void deleteTree(File file) {
        try {
            File[] fileArrListFiles = file.listFiles();
            if (fileArrListFiles != null) {
                for (File file2 : fileArrListFiles) {
                    deleteTree(file2);
                }
            }
            file.delete();
        } catch (Throwable th) {
            Trace.swallow("SetupFlow:1110", th);
        }
    }
}
