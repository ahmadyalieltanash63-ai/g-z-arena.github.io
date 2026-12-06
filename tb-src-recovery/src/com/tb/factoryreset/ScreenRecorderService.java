package com.tb.factoryreset;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.hardware.display.VirtualDisplay;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.media.MediaRecorder;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.system.Os;
import android.system.OsConstants;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
public class ScreenRecorderService extends Service {
    static final String ACTION_START = "com.tb.factoryreset.REC_START";
    static final String ACTION_STOP = "com.tb.factoryreset.REC_STOP";
    static final String CHANNEL = "screen_rec";
    static final int NOTIF = 4107;
    static volatile boolean RECORDING = false;
    static volatile String last = "Nothing recorded yet.";
    static volatile Uri lastUri = null;
    static volatile int pendingCode;
    static volatile Intent pendingData;
    private VirtualDisplay display;
    private ParcelFileDescriptor outFd;
    private Uri outUri;
    private MediaProjection projection;
    private MediaRecorder recorder;
    private long startedAt;
    private String name = BuildConfig.FLAVOR;
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        try {
            return onStartCommand0(intent, i, i2);
        } catch (Throwable th) {
            boolean zFailed = Guard.failed(this, "ScreenRecorderService.onStartCommand", th);
            if (!zFailed) {
                try {
                    stopSelf();
                } catch (Throwable th2) {
                    Trace.swallow("guard.stop", th2);
                }
            }
            return zFailed ? 1 : 2;
        }
    }

    /* JADX WARN: Code duplicated, block: B:68:0x0195 A[Catch: all -> 0x01d9, TryCatch #4 {all -> 0x01d9, blocks: (B:66:0x018f, B:68:0x0195, B:70:0x01a0, B:69:0x019b, B:65:0x018a), top: B:108:0x018f, outer: #7 }] */
    /* JADX WARN: Code duplicated, block: B:69:0x019b A[Catch: all -> 0x01d9, TryCatch #4 {all -> 0x01d9, blocks: (B:66:0x018f, B:68:0x0195, B:70:0x01a0, B:69:0x019b, B:65:0x018a), top: B:108:0x018f, outer: #7 }] */
    private int onStartCommand0(Intent intent, int i, int i2) {
        String str;
        String str2;
        Throwable th;
        int[] iArr = null;
        List<int[]> list;
        int i3 = 0;
        boolean z = false;
        String str3;
        MediaRecorder mediaRecorder;
        String action = intent == null ? null : intent.getAction();
        int i4 = 2;
        if (ACTION_STOP.equals(action)) {
            stopRecording("Stopped from the notification or the app.");
            return 2;
        }
        startFg();
        if (!ACTION_START.equals(action)) {
            stopForegroundAndSelf();
            return 2;
        }
        if (RECORDING) {
            return 2;
        }
        this.outUri = null;
        this.outFd = null;
        String str4 = BuildConfig.FLAVOR;
        this.name = BuildConfig.FLAVOR;
        this.startedAt = 0L;
        this.display = null;
        this.recorder = null;
        this.projection = null;
        Intent intent2 = pendingData;
        int i5 = pendingCode;
        pendingData = null;
        if (intent2 == null) {
            fail("Android's recording dialog gave no permission data, so nothing was recorded.");
            return 2;
        }
        try {
            this.projection = ((MediaProjectionManager) getSystemService("media_projection")).getMediaProjection(i5, intent2);
            if (this.projection == null) {
                fail("Android returned no projection for that permission.");
                return 2;
            }
            this.projection.registerCallback(new AnonymousClass1(), this.main);
            int[] iArrScreenSize = Wallpaper.screenSize(this);
            int i6 = getResources().getDisplayMetrics().densityDpi;
            this.name = "TAB_REC_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".mp4";
            ContentValues contentValues = new ContentValues();
            contentValues.put("_display_name", this.name);
            contentValues.put("mime_type", "video/mp4");
            contentValues.put("relative_path", "Movies/TAB");
            contentValues.put("is_pending", (Integer) 1);
            ContentResolver contentResolver = getContentResolver();
            this.outUri = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, contentValues);
            if (this.outUri == null) {
                fail("MediaStore refused to create the file in Movies/TAB.");
                return 2;
            }
            this.outFd = contentResolver.openFileDescriptor(this.outUri, "rw");
            List<int[]> listPlan = plan(iArrScreenSize[0], iArrScreenSize[1]);
            StringBuilder sb = new StringBuilder();
            Throwable th2 = null;
            int i7 = 0;
            int i8 = 0;
            boolean z2 = false;
            int i9 = 0;
            int i10 = 0;
            int i11 = 0;
            while (true) {
                int i12 = i4;
                th = th2;
                if (i8 >= listPlan.size() || z2) {
                    break;
                }
                int[] iArr2 = listPlan.get(i8);
                int i13 = iArr2[0];
                i9 = iArr2[1];
                int i14 = iArr2[i12];
                str = str4;
                try {
                    int i15 = iArr2[3];
                    try {
                        if (this.recorder != null) {
                            this.recorder.release();
                            iArr = iArrScreenSize;
                            try {
                                this.recorder = null;
                            } catch (Throwable th3) {
                                th = th3;
                                Trace.swallow("rec.release", th);
                            }
                        } else {
                            iArr = iArrScreenSize;
                        }
                    } catch (Throwable th4) {
                        th = th4;
                        iArr = iArrScreenSize;
                    }
                    try {
                        this.outFd.getFileDescriptor();
                        list = listPlan;
                        try {
                            Os.ftruncate(this.outFd.getFileDescriptor(), 0L);
                            try {
                                i3 = i8;
                                z = z2;
                                try {
                                    Os.lseek(this.outFd.getFileDescriptor(), 0L, OsConstants.SEEK_SET);
                                } catch (Throwable th5) {
                                    th = th5;
                                    Trace.swallow("rec.trunc", th);
                                }
                            } catch (Throwable th6) {
                                th = th6;
                                i3 = i8;
                                z = z2;
                                Trace.swallow("rec.trunc", th);
                                if (Build.VERSION.SDK_INT >= 31) {
                                    mediaRecorder = new MediaRecorder(this);
                                } else {
                                    mediaRecorder = new MediaRecorder();
                                }
                                this.recorder = mediaRecorder;
                                this.recorder.setVideoSource(i12);
                                this.recorder.setOutputFormat(i12);
                                this.recorder.setVideoEncoder(i12);
                                this.recorder.setVideoSize(i13, i9);
                                this.recorder.setVideoFrameRate(i14);
                                this.recorder.setVideoEncodingBitRate(i15);
                                this.recorder.setOutputFile(this.outFd.getFileDescriptor());
                                this.recorder.prepare();
                                z2 = true;
                                th2 = th;
                                i8 = i3 + 1;
                                i10 = i14;
                                i11 = i15;
                                i7 = i13;
                                str4 = str;
                                iArrScreenSize = iArr;
                                listPlan = list;
                                i4 = 2;
                            }
                        } catch (Throwable th7) {
                            th = th7;
                            z = z2;
                            i3 = i8;
                        }
                    } catch (Throwable th8) {
                        th = th8;
                        list = listPlan;
                    }
                    try {
                        if (Build.VERSION.SDK_INT >= 31) {
                            mediaRecorder = new MediaRecorder(this);
                        } else {
                            mediaRecorder = new MediaRecorder();
                        }
                        this.recorder = mediaRecorder;
                        this.recorder.setVideoSource(i12);
                        this.recorder.setOutputFormat(i12);
                        this.recorder.setVideoEncoder(i12);
                        this.recorder.setVideoSize(i13, i9);
                        this.recorder.setVideoFrameRate(i14);
                        this.recorder.setVideoEncodingBitRate(i15);
                        this.recorder.setOutputFile(this.outFd.getFileDescriptor());
                        this.recorder.prepare();
                        z2 = true;
                    } catch (Throwable th9) {
                        th = th9;
                        int i16 = i15 / 1000;
                        String simpleName = th.getClass().getSimpleName();
                        if (th.getMessage() == null) {
                            str3 = str;
                        } else {
                            str3 = " - " + th.getMessage();
                        }
                        String str5 = i13 + "x" + i9 + " at " + i14 + " fps, " + i16 + " kbps: " + simpleName + str3;
                        sb.append(sb.length() == 0 ? str : "; ").append(str5);
                        Activator.log("Screen recording: prepare failed for " + str5);
                        z2 = z;
                    }
                    th2 = th;
                    i8 = i3 + 1;
                    i10 = i14;
                    i11 = i15;
                    i7 = i13;
                    str4 = str;
                    iArrScreenSize = iArr;
                    listPlan = list;
                    i4 = 2;
                } catch (Throwable th10) {
                    th = th10;
                    String name = th.getClass().getName();
                    if (th.getMessage() == null) {
                        str2 = str;
                    } else {
                        str2 = " - " + th.getMessage();
                    }
                    fail("Could not start: " + name + str2);
                    return 2;
                }
            }
            int[] iArr3 = iArrScreenSize;
            if (z2) {
                int i17 = i7;
                int i18 = i9;
                this.display = this.projection.createVirtualDisplay("TAB-rec", i17, i18, i6, 16, this.recorder.getSurface(), null, null);
                this.recorder.start();
                this.startedAt = System.currentTimeMillis();
                RECORDING = true;
                last = "Recording " + i17 + "x" + i18 + " at " + i10 + " fps, " + (i11 / 1000) + " kbps (screen " + iArr3[0] + "x" + iArr3[1] + ") to Movies/TAB/" + this.name + ". Stop it from the notification or the app.";
                Activator.log("Screen recording started: " + last);
                return 2;
            }
            fail("The encoder on this phone refused every size it was offered (" + String.valueOf(sb) + "). Cause: " + describe(th) + ". Close other apps that use the camera or the screen recorder and try again.");
            return 2;
        } catch (Throwable th11) {
            th = th11;
            str = BuildConfig.FLAVOR;
            return 2;
        }
    }

    /* JADX INFO: renamed from: com.tb.factoryreset.ScreenRecorderService$1, reason: invalid class name */
    class AnonymousClass1 extends MediaProjection.Callback {
        AnonymousClass1() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onStop$0() {
            if (ScreenRecorderService.RECORDING) {
                ScreenRecorderService.this.stopRecording("Android ended the recording (the system stopped the screen capture).");
            }
        }

        @Override // android.media.projection.MediaProjection.Callback
        public void onStop() {
            ScreenRecorderService.this.main.post(new Runnable() { // from class: com.tb.factoryreset.ScreenRecorderService$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.lambda$onStop$0();
                }
            });
        }
    }

    private static String describe(Throwable th) {
        if (th == null) {
            return "unknown";
        }
        String message = th.getMessage();
        String str = BuildConfig.FLAVOR;
        String message2 = message == null ? BuildConfig.FLAVOR : th.getMessage();
        if (message2.contains("-12")) {
            return "the encoder ran out of resources or rejected the settings (error -12)";
        }
        if (message2.contains("-19")) {
            return "the output file could not be written (error -19)";
        }
        if (message2.contains("-22")) {
            return "an invalid setting was passed to the encoder (error -22)";
        }
        String simpleName = th.getClass().getSimpleName();
        if (!message2.isEmpty()) {
            str = " - " + message2;
        }
        return simpleName + str;
    }

    private static int align(int i, int i2) {
        int iMax = Math.max(2, i2);
        return Math.max(iMax, (i / iMax) * iMax);
    }

    /* JADX WARN: Code duplicated, block: B:100:0x017c A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:102:0x01ad A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:119:0x0233 A[SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:45:0x00d1  */
    /* JADX WARN: Code duplicated, block: B:46:0x00d4  */
    /* JADX WARN: Code duplicated, block: B:50:0x012d  */
    /* JADX WARN: Code duplicated, block: B:52:0x0132  */
    /* JADX WARN: Code duplicated, block: B:53:0x0135  */
    /* JADX WARN: Code duplicated, block: B:56:0x0148  */
    /* JADX WARN: Code duplicated, block: B:57:0x014b  */
    /* JADX WARN: Code duplicated, block: B:60:0x0156  */
    /* JADX WARN: Code duplicated, block: B:61:0x0159  */
    /* JADX WARN: Code duplicated, block: B:66:0x0182  */
    /* JADX WARN: Code duplicated, block: B:82:0x01d0  */
    /* JADX WARN: Code duplicated, block: B:85:0x01ff  */
    /* JADX WARN: Code duplicated, block: B:92:0x0218  */
    private List<int[]> plan(int i, int i2) {
        Throwable th = null;
        int iIntValue = 0;
        int iIntValue2 = 0;
        int iMin = 0;
        int widthAlignment = 0;
        int i3 = 0;
        int i4 = 0;
        String str;
        int i5 = 0;
        double[] dArr = null;
        int i6 = 0;
        int i7 = 0;
        int i8 = 0;
        int i9 = 0;
        int i10 = 0;
        int i11 = 0;
        MediaCodecInfo.VideoCapabilities videoCapabilities;
        int i12 = 0;
        int iAlign = 0;
        int iAlign2 = 0;
        int i13 = 0;
        int iMin2 = 0;
        int iMax = 0;
        int iMin3 = 0;
        int[] iArr = null;
        MediaCodecInfo.CodecCapabilities capabilitiesForType;
        ArrayList arrayList = new ArrayList();
        int i14 = 0;
        MediaCodecInfo.VideoCapabilities videoCapabilities2 = null;
        try {
            for (MediaCodecInfo mediaCodecInfo : new MediaCodecList(0).getCodecInfos()) {
                if (mediaCodecInfo.isEncoder()) {
                    for (String str2 : mediaCodecInfo.getSupportedTypes()) {
                        if (str2.equalsIgnoreCase("video/avc") && (capabilitiesForType = mediaCodecInfo.getCapabilitiesForType(str2)) != null && capabilitiesForType.getVideoCapabilities() != null) {
                            videoCapabilities2 = capabilitiesForType.getVideoCapabilities();
                            break;
                        }
                    }
                    if (videoCapabilities2 != null) {
                        break;
                    }
                }
            }
            while (true) {
                i7 = i14;
                if (i6 < i5) {
                    double d = dArr[i6];
                    if (i >= i2) {
                        i8 = 1;
                    } else {
                        i8 = i7;
                    }
                    i9 = iIntValue;
                    int i15 = (int) (((double) i) * d);
                    int i16 = i5;
                    double[] dArr2 = dArr;
                    int i17 = (int) (((double) i2) * d);
                    if (i8 != 0) {
                        i10 = i9;
                    } else {
                        i10 = i4;
                    }
                    i11 = i4;
                    double d2 = i10;
                    videoCapabilities = videoCapabilities2;
                    double d3 = i15;
                    double d4 = d2 / d3;
                    if (i8 != 0) {
                        i12 = i11;
                    } else {
                        i12 = i9;
                    }
                    double d5 = i12;
                    double d6 = i17;
                    double dMin = Math.min(1.0d, Math.min(d4, d5 / d6));
                    iAlign = align((int) (d3 * dMin), widthAlignment);
                    iAlign2 = align((int) (dMin * d6), i3);
                    if (videoCapabilities != null) {
                        try {
                            if (!videoCapabilities.isSizeSupported(iAlign, iAlign2)) {
                                for (i13 = i7; i13 < 6 && !videoCapabilities.isSizeSupported(iAlign, iAlign2); i13++) {
                                    iAlign = align((int) (((double) iAlign) * 0.9d), widthAlignment);
                                    iAlign2 = align((int) (((double) iAlign2) * 0.9d), i3);
                                }
                            }
                        } catch (Throwable thc) {
                            Trace.swallow("rec.size", thc);
                        }
                    }
                    if (videoCapabilities != null) {
                        try {
                            iMin2 = (int) Math.min(60.0d, Math.floor(((Double) videoCapabilities.getSupportedFrameRatesFor(iAlign, iAlign2).getUpper()).doubleValue()));
                        } catch (Throwable th2) {
                            Trace.swallow("rec.fps", th2);
                            iMin2 = 30;
                        }
                    } else {
                        iMin2 = 60;
                    }
                    iMax = Math.max(24, iMin2);
                    int i18 = widthAlignment;
                    int i19 = i3;
                    iMin3 = (int) Math.min(iMin, Math.max(iIntValue2, (long) (((double) iMax) * ((double) iAlign2) * ((double) iAlign) * 0.12d)));
                    if (arrayList.isEmpty()) {
                        arrayList.add(new int[]{iAlign, iAlign2, iMax, iMin3});
                    } else {
                        iArr = (int[]) arrayList.get(arrayList.size() - 1);
                        if (iArr[i7] == iAlign || iArr[1] != iAlign2 || iArr[2] != iMax) {
                            arrayList.add(new int[]{iAlign, iAlign2, iMax, iMin3});
                        }
                    }
                    i6++;
                    i14 = i7;
                    widthAlignment = i18;
                    videoCapabilities2 = videoCapabilities;
                    i4 = i11;
                    i5 = i16;
                    iIntValue = i9;
                    dArr = dArr2;
                    i3 = i19;
                } else {
                    int[] iArr2 = (int[]) arrayList.get(arrayList.size() - 1);
                    arrayList.add(new int[]{iArr2[i7], iArr2[1], 30, Math.max(iIntValue2, iArr2[i5] / 2)});
                    return arrayList;
                }
            }
        } catch (Throwable th3) {
            Trace.swallow("rec.caps", th3);
        }
        iIntValue = 4096;
        iIntValue2 = 1000000;
        iMin = 16000000;
        if (videoCapabilities2 == null) {
            iIntValue2 = 1000000;
            widthAlignment = 2;
            i3 = 2;
            i4 = 4096;
        } else {
            try {
                widthAlignment = videoCapabilities2.getWidthAlignment();
                try {
                    int heightAlignment = videoCapabilities2.getHeightAlignment();
                    try {
                        int iIntValue3 = ((Integer) videoCapabilities2.getSupportedWidths().getUpper()).intValue();
                        try {
                            iIntValue = ((Integer) videoCapabilities2.getSupportedHeights().getUpper()).intValue();
                            iIntValue2 = ((Integer) videoCapabilities2.getBitrateRange().getLower()).intValue();
                            iMin = Math.min(16000000, ((Integer) videoCapabilities2.getBitrateRange().getUpper()).intValue());
                            i4 = iIntValue;
                            iIntValue = iIntValue3;
                            i3 = heightAlignment;
                            widthAlignment = widthAlignment;
                            iIntValue2 = iIntValue2;
                        } catch (Throwable th4) {
                            th = th4;
                            int i20 = iIntValue2;
                            i4 = iIntValue;
                            iIntValue = iIntValue3;
                            i3 = heightAlignment;
                            widthAlignment = widthAlignment;
                            iIntValue2 = i20;
                            Trace.swallow("rec.caps2", th);
                        }
                    } catch (Throwable th5) {
                        th = th5;
                        i3 = heightAlignment;
                        i4 = 4096;
                        Trace.swallow("rec.caps2", th);
                        if (videoCapabilities2 == null) {
                            str = " (no H.264 encoder answered, using defaults)";
                        } else {
                            str = BuildConfig.FLAVOR;
                        }
                        Activator.log("Screen recording: encoder limits: alignment " + widthAlignment + "x" + i3 + ", max " + iIntValue + "x" + i4 + ", bitrate " + iIntValue2 + ".." + iMin + str);
                        i5 = 3;
                        dArr = new double[]{1.0d, 0.75d, 0.5d};
                        i6 = 0;
                        while (true) {
                            i7 = i14;
                            if (i6 < i5) {
                                double d7 = dArr[i6];
                                if (i >= i2) {
                                    i8 = 1;
                                } else {
                                    i8 = i7;
                                }
                                i9 = iIntValue;
                                int i110 = (int) (((double) i) * d7);
                                int i111 = i5;
                                double[] dArr3 = dArr;
                                int i112 = (int) (((double) i2) * d7);
                                if (i8 != 0) {
                                    i10 = i9;
                                } else {
                                    i10 = i4;
                                }
                                i11 = i4;
                                double d8 = i10;
                                videoCapabilities = videoCapabilities2;
                                double d9 = i110;
                                double d10 = d8 / d9;
                                if (i8 != 0) {
                                    i12 = i11;
                                } else {
                                    i12 = i9;
                                }
                                double d11 = i12;
                                double d12 = i112;
                                double dMin2 = Math.min(1.0d, Math.min(d10, d11 / d12));
                                iAlign = align((int) (d9 * dMin2), widthAlignment);
                                iAlign2 = align((int) (dMin2 * d12), i3);
                                if (videoCapabilities != null) {
                                    if (!videoCapabilities.isSizeSupported(iAlign, iAlign2)) {
                                        while (i13 < 6) {
                                            iAlign = align((int) (((double) iAlign) * 0.9d), widthAlignment);
                                            iAlign2 = align((int) (((double) iAlign2) * 0.9d), i3);
                                        }
                                    }
                                }
                                if (videoCapabilities != null) {
                                    iMin2 = (int) Math.min(60.0d, Math.floor(((Double) videoCapabilities.getSupportedFrameRatesFor(iAlign, iAlign2).getUpper()).doubleValue()));
                                } else {
                                    iMin2 = 60;
                                }
                                iMax = Math.max(24, iMin2);
                                int i113 = widthAlignment;
                                int i114 = i3;
                                iMin3 = (int) Math.min(iMin, Math.max(iIntValue2, (long) (((double) iMax) * ((double) iAlign2) * ((double) iAlign) * 0.12d)));
                                if (arrayList.isEmpty()) {
                                    iArr = (int[]) arrayList.get(arrayList.size() - 1);
                                    if (iArr[i7] == iAlign) {
                                        arrayList.add(new int[]{iAlign, iAlign2, iMax, iMin3});
                                    } else {
                                        arrayList.add(new int[]{iAlign, iAlign2, iMax, iMin3});
                                    }
                                } else {
                                    arrayList.add(new int[]{iAlign, iAlign2, iMax, iMin3});
                                }
                                i6++;
                                i14 = i7;
                                widthAlignment = i113;
                                videoCapabilities2 = videoCapabilities;
                                i4 = i11;
                                i5 = i111;
                                iIntValue = i9;
                                dArr = dArr3;
                                i3 = i114;
                            } else {
                                int[] iArr3 = (int[]) arrayList.get(arrayList.size() - 1);
                                arrayList.add(new int[]{iArr3[i7], iArr3[1], 30, Math.max(iIntValue2, iArr3[i5] / 2)});
                                return arrayList;
                            }
                        }
                    }
                } catch (Throwable th6) {
                    th = th6;
                    i3 = 2;
                }
            } catch (Throwable th7) {
                th = th7;
                widthAlignment = 2;
                i3 = 2;
            }
        }
        if (videoCapabilities2 == null) {
            str = " (no H.264 encoder answered, using defaults)";
        } else {
            str = BuildConfig.FLAVOR;
        }
        Activator.log("Screen recording: encoder limits: alignment " + widthAlignment + "x" + i3 + ", max " + iIntValue + "x" + i4 + ", bitrate " + iIntValue2 + ".." + iMin + str);
        i5 = 3;
        dArr = new double[]{1.0d, 0.75d, 0.5d};
        i6 = 0;
        return arrayList;
    }

    private void startFg() {
        ((NotificationManager) getSystemService("notification")).createNotificationChannel(new NotificationChannel(CHANNEL, "Screen recording", 2));
        try {
            startForeground(NOTIF, new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("Recording the screen").setContentText("Tap STOP to finish and save.").setContentIntent(PendingIntent.getActivity(this, 22, new Intent(this, (Class<?>) MainActivity.class), 201326592)).setOngoing(true).setUsesChronometer(true).addAction(new Notification.Action.Builder((Icon) null, "STOP", PendingIntent.getService(this, 21, new Intent(this, (Class<?>) ScreenRecorderService.class).setAction(ACTION_STOP), 201326592)).build()).build(), 32);
        } catch (Throwable th) {
            Activator.log("Recorder notification failed: " + String.valueOf(th));
        }
    }

    private void fail(String str) {
        RECORDING = false;
        last = "Not recorded: " + str;
        Activator.log("Screen recording: " + last);
        cleanup(true);
        stopForegroundAndSelf();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopRecording(String str) {
        String str2;
        String str3;
        String str4 = BuildConfig.FLAVOR;
        if (!RECORDING) {
            stopForegroundAndSelf();
            return;
        }
        RECORDING = false;
        long jCurrentTimeMillis = (System.currentTimeMillis() - this.startedAt) / 1000;
        try {
            this.recorder.stop();
            str3 = null;
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str2 = BuildConfig.FLAVOR;
            } else {
                str2 = " - " + th.getMessage();
            }
            str3 = "the recorder refused to finish: " + simpleName + str2;
        }
        cleanup(false);
        if (this.outUri != null) {
            long statSize = -1;
            try {
                ContentValues contentValues = new ContentValues();
                contentValues.put("is_pending", (Integer) 0);
                getContentResolver().update(this.outUri, contentValues, null, null);
                ParcelFileDescriptor parcelFileDescriptorOpenFileDescriptor = getContentResolver().openFileDescriptor(this.outUri, "r");
                try {
                    statSize = parcelFileDescriptorOpenFileDescriptor.getStatSize();
                    if (parcelFileDescriptorOpenFileDescriptor != null) {
                        parcelFileDescriptorOpenFileDescriptor.close();
                    }
                    if (str3 != null || statSize <= 0) {
                        try {
                            getContentResolver().delete(this.outUri, null, null);
                        } catch (Throwable th2) {
                            Trace.swallow("ScreenRecorderService:165", th2);
                        }
                        if (str3 == null) {
                            str3 = "the file was empty";
                        }
                        last = "NOT saved (" + str3 + "). " + str;
                    } else {
                        lastUri = this.outUri;
                        last = "Saved: Movies/TAB/" + this.name + " (" + (statSize / 1024) + " KB, about " + jCurrentTimeMillis + " s). " + str;
                    }
                } catch (Throwable th3) {
                    if (parcelFileDescriptorOpenFileDescriptor != null) {
                        try {
                            parcelFileDescriptorOpenFileDescriptor.close();
                        } catch (Throwable th4) {
                            th3.addSuppressed(th4);
                        }
                    }
                    throw th3;
                }
            } catch (Throwable th5) {
                if (str3 == null) {
                    String simpleName2 = th5.getClass().getSimpleName();
                    if (th5.getMessage() != null) {
                        str4 = " - " + th5.getMessage();
                    }
                    str3 = "could not publish the file: " + simpleName2 + str4;
                }
            }
        }
        Activator.log("Screen recording: " + last);
        stopForegroundAndSelf();
    }

    private void cleanup(boolean z) {
        try {
            if (this.display != null) {
                this.display.release();
            }
        } catch (Throwable th) {
            Trace.swallow("ScreenRecorderService:174", th);
        }
        try {
            if (this.recorder != null) {
                this.recorder.release();
            }
        } catch (Throwable th2) {
            Trace.swallow("ScreenRecorderService:175", th2);
        }
        try {
            if (this.projection != null) {
                this.projection.stop();
            }
        } catch (Throwable th3) {
            Trace.swallow("ScreenRecorderService:176", th3);
        }
        try {
            if (this.outFd != null) {
                this.outFd.close();
            }
        } catch (Throwable th4) {
            Trace.swallow("ScreenRecorderService:177", th4);
        }
        if (z && this.outUri != null) {
            try {
                getContentResolver().delete(this.outUri, null, null);
            } catch (Throwable th5) {
                Trace.swallow("ScreenRecorderService:178", th5);
            }
        }
        this.display = null;
        this.recorder = null;
        this.projection = null;
        this.outFd = null;
    }

    private void stopForegroundAndSelf() {
        try {
            stopForeground(1);
        } catch (Throwable th) {
            Trace.swallow("ScreenRecorderService:183", th);
        }
        stopSelf();
    }

    @Override // android.app.Service
    public void onDestroy() {
        if (RECORDING) {
            stopRecording("The service was closed.");
        }
        super.onDestroy();
    }
}
