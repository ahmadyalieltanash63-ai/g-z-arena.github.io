package com.tb.factoryreset;

import android.app.WallpaperManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.ParcelFileDescriptor;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Wallpaper {
    static final int HOME = 1;
    static final int LOCK = 2;
    static final String[] LABEL = {"Blue with the silver emblem", "Gold emblem"};
    static final String[] ASSET = {"wallpaper_home.jpg", "wallpaper_lock.jpg"};

    private Wallpaper() {
    }

    static SharedPreferences p(Context context) {
        return context.getSharedPreferences("wallpaper", 0);
    }

    static int pick(Context context, int i) {
        int i2 = i == 2 ? 1 : 0;
        int i3 = p(context).getInt(i == 2 ? "lock" : "home", i2);
        return (i3 == 0 || i3 == 1) ? i3 : i2;
    }

    static void setPick(Context context, int i, int i2) {
        p(context).edit().putInt(i == 2 ? "lock" : "home", i2 != 1 ? 0 : 1).commit();
    }

    static String slotName(int i) {
        return i == 2 ? "Lock screen" : "Home screen";
    }

    static File savedFile(Context context, int i) {
        return new File(context.getFilesDir(), i == 2 ? "wall_before_lock.png" : "wall_before_home.png");
    }

    static String unusable(byte[] bArr, String str) {
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            if (bArr != null) {
                BitmapFactory.decodeByteArray(bArr, 0, bArr.length, options);
            } else {
                BitmapFactory.decodeFile(str, options);
            }
            if (options.outWidth > 0 && options.outHeight > 0) {
                BitmapFactory.Options options2 = new BitmapFactory.Options();
                options2.inSampleSize = Math.max(1, Math.max(options.outWidth, options.outHeight) / 96);
                Bitmap bitmapDecodeByteArray = bArr != null ? BitmapFactory.decodeByteArray(bArr, 0, bArr.length, options2) : BitmapFactory.decodeFile(str, options2);
                if (bitmapDecodeByteArray == null) {
                    return "the decoder returned no picture";
                }
                int i = 0;
                for (int i2 = 0; i2 < bitmapDecodeByteArray.getHeight(); i2 += 2) {
                    for (int i3 = 0; i3 < bitmapDecodeByteArray.getWidth(); i3 += 2) {
                        int pixel = bitmapDecodeByteArray.getPixel(i3, i2);
                        int iMax = Math.max((pixel >> 16) & 0xff, Math.max((pixel >> 8) & 0xff, pixel & 0xff));
                        if (iMax > i) {
                            i = iMax;
                        }
                    }
                }
                bitmapDecodeByteArray.recycle();
                if (i < 12) {
                    return "the picture is entirely black (brightest sampled value " + i + " of 255)";
                }
                return null;
            }
            return "it does not decode as an image (width " + options.outWidth + ", height " + options.outHeight + ")";
        } catch (Throwable th) {
            return "checking it failed: " + th.getClass().getSimpleName();
        }
    }

    static String saveCurrent(Context context) {
        StringBuilder sb = new StringBuilder();
        int[] iArr = {1, 2};
        for (int i = 0; i < 2; i++) {
            int i2 = iArr[i];
            File fileSavedFile = savedFile(context, i2);
            if (fileSavedFile.isFile() && fileSavedFile.length() > 0 && unusable(null, fileSavedFile.getAbsolutePath()) != null) {
                sb.append(slotName(i2)).append(": an earlier saved copy was unusable (").append(unusable(null, fileSavedFile.getAbsolutePath())).append("), so it was deleted and will never be written back\n");
                fileSavedFile.delete();
            }
            if (fileSavedFile.isFile() && fileSavedFile.length() > 0) {
                sb.append(slotName(i2)).append(": the original is already saved (").append(fileSavedFile.length()).append(" bytes), left as it is");
                sb.append('\n');
            } else {
                sb.append(slotName(i2)).append(": ").append(copyCurrent(context, i2, fileSavedFile));
                sb.append('\n');
            }
        }
        return sb.toString().trim();
    }

    private static String copyCurrent(Context context, int i, File file) {
        String into = readInto(context, i, file);
        if (!into.startsWith("no access")) {
            return into;
        }
        return readInto(context, i, file) + " (all-files access: " + grantAllFiles(context) + ")";
    }

    /* JADX WARN: Code duplicated, block: B:54:0x00bb  */
    /* JADX WARN: Code duplicated, block: B:55:0x00be A[Catch: all -> 0x0123, TryCatch #1 {all -> 0x0123, blocks: (B:52:0x00ad, B:56:0x00d5, B:55:0x00be, B:64:0x00f8, B:68:0x0105, B:67:0x0101), top: B:84:0x0003 }] */
    /* JADX WARN: Code duplicated, block: B:66:0x00fe  */
    /* JADX WARN: Code duplicated, block: B:67:0x0101 A[Catch: all -> 0x0123, TryCatch #1 {all -> 0x0123, blocks: (B:52:0x00ad, B:56:0x00d5, B:55:0x00be, B:64:0x00f8, B:68:0x0105, B:67:0x0101), top: B:84:0x0003 }] */
    /* JADX WARN: Code duplicated, block: B:89:0x00ee A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:97:0x011a A[EXC_TOP_SPLITTER, SYNTHETIC] */
    private static String readInto(Context context, int i, File file) {
        String str;
        String message;
        Throwable th;
        ParcelFileDescriptor parcelFileDescriptor = null;
        try {
            try {
                ParcelFileDescriptor wallpaperFile = WallpaperManager.getInstance(context).getWallpaperFile(i);
                if (wallpaperFile == null) {
                    if (wallpaperFile != null) {
                        try {
                            wallpaperFile.close();
                        } catch (Throwable th2) {
                            Trace.swallow("Wallpaper:130", th2);
                        }
                    }
                    return "nothing custom is set, so there is nothing to save";
                }
                try {
                    ParcelFileDescriptor.AutoCloseInputStream autoCloseInputStream = new ParcelFileDescriptor.AutoCloseInputStream(wallpaperFile);
                    try {
                        FileOutputStream fileOutputStream = new FileOutputStream(file);
                        try {
                            try {
                                byte[] bArr = new byte[65536];
                                long j = 0;
                                while (true) {
                                    int i2 = autoCloseInputStream.read(bArr);
                                    if (i2 <= 0) {
                                        break;
                                    }
                                    fileOutputStream.write(bArr, 0, i2);
                                    j += (long) i2;
                                }
                                fileOutputStream.close();
                                autoCloseInputStream.close();
                                if (j <= 0) {
                                    file.delete();
                                    return "the phone returned an empty file, so nothing was saved";
                                }
                                String strUnusable = unusable(null, file.getAbsolutePath());
                                if (strUnusable == null) {
                                    return "saved, " + j + " bytes, checked: a real picture";
                                }
                                file.delete();
                                return "NOT saved: what the phone handed over is not a usable picture, " + strUnusable + ". Nothing will be restored for this slot, so the wallpaper is never replaced by it";
                            } catch (Throwable th3) {
                                try {
                                    fileOutputStream.close();
                                } catch (Throwable th4) {
                                    th3.addSuppressed(th4);
                                }
                                throw th3;
                            }
                        } catch (Throwable th5) {
                            th = th5;
                            try {
                                autoCloseInputStream.close();
                            } catch (Throwable th6) {
                                th.addSuppressed(th6);
                            }
                            throw th;
                        }
                    } catch (Throwable th7) {
                        parcelFileDescriptor = wallpaperFile;
                        th = th7;
                    }
                } catch (SecurityException e) {
                    e = e;
                    parcelFileDescriptor = wallpaperFile;
                    if (e.getMessage() == null) {
                        message = "SecurityException";
                    } else {
                        message = e.getMessage();
                    }
                    String str2 = "no access: " + message;
                    if (parcelFileDescriptor != null) {
                        try {
                            parcelFileDescriptor.close();
                        } catch (Throwable th8) {
                            Trace.swallow("Wallpaper:130", th8);
                        }
                    }
                    return str2;
                } catch (Throwable th9) {
                    th = th9;
                    parcelFileDescriptor = wallpaperFile;
                    String simpleName = th.getClass().getSimpleName();
                    if (th.getMessage() == null) {
                        str = BuildConfig.FLAVOR;
                    } else {
                        str = " - " + th.getMessage();
                    }
                    String str3 = "could not be read: " + simpleName + str;
                    if (parcelFileDescriptor != null) {
                        try {
                            parcelFileDescriptor.close();
                        } catch (Throwable th10) {
                            Trace.swallow("Wallpaper:130", th10);
                        }
                    }
                    return str3;
                }
            } catch (Throwable th11) {
                if (0 != 0) {
                    try {
                        parcelFileDescriptor.close();
                    } catch (Throwable th12) {
                        Trace.swallow("Wallpaper:130", th12);
                    }
                }
                throw th11;
            }
        } catch (SecurityException e2) {
            if (e2.getMessage() == null) {
                message = "SecurityException";
            } else {
                message = e2.getMessage();
            }
            String str4 = "no access: " + message;
            if (parcelFileDescriptor != null) {
                parcelFileDescriptor.close();
            }
            return str4;
        } catch (Throwable th13) {
            th = th13;
            String simpleName2 = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = " - " + th.getMessage();
            }
            String str5 = "could not be read: " + simpleName2 + str;
            if (parcelFileDescriptor != null) {
                parcelFileDescriptor.close();
            }
            return str5;
        }
    }

    static String grantAllFiles(Context context) {
        AdbManager adbManager = Adb.get(context);
        if (!Shell.ready(adbManager)) {
            return "no adb connection (" + Adb.lastError + ")";
        }
        try {
            Shell.run(adbManager, "appops set " + context.getPackageName() + " MANAGE_EXTERNAL_STORAGE allow", 20000L);
            String strRun = Shell.run(adbManager, "appops get " + context.getPackageName() + " MANAGE_EXTERNAL_STORAGE", 20000L);
            String strTrim = strRun == null ? BuildConfig.FLAVOR : strRun.trim();
            return strTrim.isEmpty() ? "asked, no answer" : strTrim.split("\n")[0];
        } catch (Throwable th) {
            return "the shell refused: " + th.getClass().getSimpleName();
        }
    }

    private static String md5(byte[] bArr) {
        try {
            byte[] bArrDigest = MessageDigest.getInstance("MD5").digest(bArr);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 4; i++) {
                sb.append(String.format("%02x", Byte.valueOf(bArrDigest[i])));
            }
            return sb.toString();
        } catch (Throwable th) {
            return "?";
        }
    }

    private static byte[] readAll(InputStream inputStream) throws Exception {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byte[] bArr = new byte[65536];
        while (true) {
            int i = inputStream.read(bArr);
            if (i <= 0) {
                return byteArrayOutputStream.toByteArray();
            }
            byteArrayOutputStream.write(bArr, 0, i);
        }
    }

    static int[] screenSize(Context context) {
        try {
            Rect bounds = ((WindowManager) context.getSystemService("window")).getMaximumWindowMetrics().getBounds();
            if (bounds.width() > 0 && bounds.height() > 0) {
                return new int[]{bounds.width(), bounds.height()};
            }
        } catch (Throwable th) {
            Trace.swallow("Wallpaper:171", th);
        }
        DisplayMetrics displayMetrics = context.getResources().getDisplayMetrics();
        return new int[]{displayMetrics.widthPixels, displayMetrics.heightPixels};
    }

    static int edgeColor(Bitmap bitmap, int i) {
        int i2;
        int i3;
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int i4 = 1;
        int iMax = Math.max(1, Math.min(width, height) / 50);
        long j = 0;
        long j2 = 0;
        long j3 = 0;
        int i5 = 0;
        int i6 = 0;
        while (true) {
            int i7 = 2;
            if (i5 >= (i < 2 ? height : width)) {
                long j4 = i6;
                return ((int) (j3 / j4)) | (((int) (j / j4)) << 16) | (-16777216) | (((int) (j2 / j4)) << 8);
            }
            int i8 = 0;
            while (i8 < iMax) {
                if (i == 0) {
                    i2 = i8;
                } else {
                    i2 = i == i4 ? (width - 1) - i8 : i5;
                }
                if (i == i7) {
                    i3 = i8;
                } else {
                    i3 = i == 3 ? (height - 1) - i8 : i5;
                }
                int pixel = bitmap.getPixel(i2, i3);
                j += (long) ((pixel >> 16) & 0xff);
                j2 += (long) ((pixel >> 8) & 0xff);
                j3 += (long) (pixel & 0xff);
                i6++;
                i8++;
                i = i;
                width = width;
                i4 = 1;
                i7 = 2;
            }
            i5 += 2;
            i4 = 1;
        }
    }

    static String compose(Bitmap bitmap, Bitmap bitmap2) {
        float f;
        String str;
        Canvas canvas = new Canvas(bitmap2);
        int width = bitmap2.getWidth();
        int height = bitmap2.getHeight();
        float f2 = width;
        float f3 = height;
        float fMin = Math.min(f2 / bitmap.getWidth(), f3 / bitmap.getHeight());
        int iRound = Math.round(bitmap.getWidth() * fMin);
        int iRound2 = Math.round(bitmap.getHeight() * fMin);
        int i = (width - iRound) / 2;
        int i2 = (height - iRound2) / 2;
        Paint paint = new Paint();
        if (i <= 0) {
            f = f2;
            str = "none (the image fills the screen exactly)";
        } else {
            int iEdgeColor = edgeColor(bitmap, 0);
            int iEdgeColor2 = edgeColor(bitmap, 1);
            paint.setColor(iEdgeColor);
            canvas.drawRect(0.0f, 0.0f, i, f3, paint);
            paint.setColor(iEdgeColor2);
            f = f2;
            canvas.drawRect(i + iRound, 0.0f, f, f3, paint);
            str = String.format("left band #%06X, right band #%06X, taken from the image's own left and right edge", Integer.valueOf(iEdgeColor & 16777215), Integer.valueOf(iEdgeColor2 & 16777215));
        }
        if (i2 > 0) {
            int iEdgeColor3 = edgeColor(bitmap, 2);
            int iEdgeColor4 = edgeColor(bitmap, 3);
            paint.setColor(iEdgeColor3);
            canvas.drawRect(0.0f, 0.0f, f, i2, paint);
            paint.setColor(iEdgeColor4);
            canvas.drawRect(0.0f, i2 + iRound2, f, f3, paint);
            str = String.format("top band #%06X, bottom band #%06X, taken from the image's own top and bottom edge", Integer.valueOf(iEdgeColor3 & 16777215), Integer.valueOf(iEdgeColor4 & 16777215));
        }
        canvas.drawBitmap(bitmap, (Rect) null, new Rect(i, i2, i + iRound, i2 + iRound2), new Paint(3));
        return str + "; image drawn at " + iRound + "x" + iRound2 + " at (" + i + "," + i2 + ")";
    }

    /* JADX WARN: Code duplicated, block: B:90:0x038b  */
    /* JADX WARN: Code duplicated, block: B:91:0x0390  */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r11v12 */
    /* JADX WARN: Type inference failed for: r11v2 */
    /* JADX WARN: Type inference failed for: r11v20 */
    /* JADX WARN: Type inference failed for: r11v21 */
    /* JADX WARN: Type inference failed for: r11v27 */
    /* JADX WARN: Type inference failed for: r11v28 */
    /* JADX WARN: Type inference failed for: r11v30 */
    /* JADX WARN: Type inference failed for: r11v32 */
    /* JADX WARN: Type inference failed for: r11v4 */
    /* JADX WARN: Type inference failed for: r11v5 */
    /* JADX WARN: Type inference failed for: r11v6 */
    /* JADX WARN: Type inference failed for: r36v1 */
    /* JADX WARN: Type inference failed for: r36v10 */
    /* JADX WARN: Type inference failed for: r36v11 */
    /* JADX WARN: Type inference failed for: r36v12 */
    /* JADX WARN: Type inference failed for: r36v2 */
    /* JADX WARN: Type inference failed for: r36v3 */
    /* JADX WARN: Type inference failed for: r36v4 */
    /* JADX WARN: Type inference failed for: r36v5 */
    /* JADX WARN: Type inference failed for: r36v6 */
    /* JADX WARN: Type inference failed for: r36v7 */
    /* JADX WARN: Type inference failed for: r36v8 */
    /* JADX WARN: Type inference failed for: r36v9 */
    /* JADX WARN: Type inference failed for: r6v0 */
    /* JADX WARN: Type inference failed for: r6v1 */
    /* JADX WARN: Type inference failed for: r6v3 */
    static String applyBundled(Context context, File file, File file2) {
        Throwable th = null;
        int i;
        byte[] all = null;
        int r36 = 0;
        Paint paint = null;
        int i2;
        Canvas canvas;
        String str;
        boolean z;
        int wallpaperId = 0;
        String str2;
        String str3 = " - ";
        WallpaperManager wallpaperManager = WallpaperManager.getInstance(context);
        StringBuilder sb = new StringBuilder();
        int r6 = 1;
        int i3 = 2;
        int[] iArr = {1, 2};
        int i4 = 0;
        int r37 = 0;
        while (i4 < i3) {
            int i5 = iArr[i4];
            int iPick = pick(context, i5);
            String str4 = LABEL[iPick] + " = " + ASSET[iPick];
            try {
                i = i3;
                try {
                    InputStream inputStreamOpen = context.getAssets().open(ASSET[iPick]);
                    try {
                        all = readAll(inputStreamOpen);
                        if (inputStreamOpen != null) {
                            inputStreamOpen.close();
                        }
                        r37 = r6;
                        try {
                            str4 = "assets/" + ASSET[iPick] + " (" + LABEL[iPick] + ")";
                            r36 = r37;
                        } catch (Throwable thc) {
                            all = null;
                            r36 = r37;
                        }
                    } catch (Throwable th2) {
                        r37 = r6;
                        if (inputStreamOpen != null) {
                            try {
                                inputStreamOpen.close();
                            } catch (Throwable th3) {
                                th2.addSuppressed(th3);
                            }
                        }
                        throw th2;
                    }
                } catch (Throwable th4) {
                    r37 = r6;
                }
            } catch (Throwable th5) {
                r37 = r6;
                i = i3;
            }
            if (all == null || all.length == 0) {
                sb.append(slotName(i5)).append(": the image file could not be read, left as it is\n");
            } else {
                String strUnusable = unusable(all, null);
                if (strUnusable != null) {
                    sb.append(slotName(i5)).append(": NOT written, ").append(strUnusable).append("; left as it is\n");
                    r36 = r36;
                    str3 = str3;
                    iArr = iArr;
                    i4 = i4;
                    sb = sb;
                    wallpaperManager = wallpaperManager;
                } else {
                    Bitmap bitmapDecodeByteArray = BitmapFactory.decodeByteArray(all, 0, all.length);
                    if (bitmapDecodeByteArray == null) {
                        sb.append(slotName(i5)).append(": NOT written, the image could not be decoded; left as it is\n");
                        r36 = r36;
                        str3 = str3;
                        iArr = iArr;
                        i4 = i4;
                        sb = sb;
                        wallpaperManager = wallpaperManager;
                    } else {
                        int[] iArrScreenSize = screenSize(context);
                        int i6 = iArrScreenSize[0];
                        int i7 = iArrScreenSize[r36];
                        int desiredMinimumWidth = wallpaperManager.getDesiredMinimumWidth();
                        int desiredMinimumHeight = wallpaperManager.getDesiredMinimumHeight();
                        iArr = iArr;
                        int iMax = Math.max(i6, desiredMinimumWidth);
                        i4 = i4;
                        int iMax2 = Math.max(i7, desiredMinimumHeight);
                        Bitmap bitmapCreateBitmap = Bitmap.createBitmap(i6, i7, Bitmap.Config.ARGB_8888);
                        str3 = str3;
                        try {
                            String strCompose = compose(bitmapDecodeByteArray, bitmapCreateBitmap);
                            sb = sb;
                            try {
                                Bitmap bitmapCreateBitmap2 = Bitmap.createBitmap(iMax, iMax2, Bitmap.Config.ARGB_8888);
                                Canvas canvas2 = new Canvas(bitmapCreateBitmap2);
                                int i8 = (iMax - i6) / 2;
                                int i9 = (iMax2 - i7) / 2;
                                WallpaperManager wallpaperManager2 = wallpaperManager;
                                try {
                                    Paint paint2 = new Paint();
                                    String str5 = "no extra bands (canvas equals the screen)";
                                    if (i8 > 0) {
                                        i2 = i5;
                                        try {
                                            int iEdgeColor = edgeColor(bitmapCreateBitmap, 0);
                                            int iEdgeColor2 = edgeColor(bitmapCreateBitmap, r36);
                                            paint2.setColor(iEdgeColor);
                                            float f = iMax2;
                                            canvas2.drawRect(0.0f, 0.0f, i8, f, paint2);
                                            paint = paint2;
                                            paint.setColor(iEdgeColor2);
                                            canvas2.drawRect(i8 + i6, 0.0f, iMax, f, paint);
                                            canvas2 = canvas2;
                                            str5 = String.format("extra left band #%06X and right band #%06X", Integer.valueOf(iEdgeColor & 16777215), Integer.valueOf(iEdgeColor2 & 16777215));
                                        } catch (Throwable th6) {
                                            th = th6;
                                            str3 = str3;
                                            sb = sb;
                                            wallpaperManager = wallpaperManager2;
                                            i5 = i2;
                                            r36 = 1;
                                            sb.append(slotName(i5)).append(": NOT written, composing failed: ").append(th.getClass().getName()).append(str3).append(th.getMessage()).append('\n');
                                        }
                                    } else {
                                        paint = paint2;
                                        i2 = i5;
                                    }
                                    if (i9 <= 0) {
                                        canvas = canvas2;
                                        str = str5;
                                    } else {
                                        int iEdgeColor3 = edgeColor(bitmapCreateBitmap, i);
                                        int iEdgeColor4 = edgeColor(bitmapCreateBitmap, 3);
                                        paint.setColor(iEdgeColor3);
                                        float f2 = iMax;
                                        Paint paint3 = paint;
                                        Canvas canvas3 = canvas2;
                                        canvas3.drawRect(0.0f, 0.0f, f2, i9, paint3);
                                        paint3.setColor(iEdgeColor4);
                                        canvas3.drawRect(0.0f, i9 + i7, f2, iMax2, paint3);
                                        canvas = canvas3;
                                        str = String.format("extra top band #%06X and bottom band #%06X (taken from the composition's own top and bottom edge)", Integer.valueOf(iEdgeColor3 & 16777215), Integer.valueOf(iEdgeColor4 & 16777215));
                                    }
                                    canvas.drawBitmap(bitmapCreateBitmap, i8, i9, (Paint) null);
                                    String str6 = "screen composition " + i6 + "x" + i7 + " placed at (" + i8 + "," + i9 + ") in the " + iMax + "x" + iMax2 + " canvas, " + str;
                                    String str7 = str4 + ", source " + bitmapDecodeByteArray.getWidth() + "x" + bitmapDecodeByteArray.getHeight() + ", " + all.length + " bytes, md5 " + md5(all) + "; screen " + i6 + "x" + i7 + " (" + (i6 > i7 ? "landscape" : "portrait") + "), Android's desired minimum wallpaper size " + desiredMinimumWidth + "x" + desiredMinimumHeight + ", canvas written " + iMax + "x" + iMax2 + "; inside the screen composition: whole image kept, aspect ratio kept, not cropped, fill " + strCompose + "; " + str6;
                                    int wallpaperId2 = -1;
                                    wallpaperManager = wallpaperManager2;
                                    int i10 = i2;
                                    try {
                                        wallpaperId = wallpaperManager.getWallpaperId(i10);
                                    } catch (Throwable th7) {
                                        try {
                                            Trace.swallow("Wallpaper:274", th7);
                                            wallpaperId = -1;
                                        } catch (Throwable th8) {
                                            th = th8;
                                            sb = sb;
                                            z = true;
                                            StringBuilder sbAppend = sb.append(slotName(i10)).append(": REFUSED by Android (").append(str7).append("): ").append(th.getClass().getName());
                                            if (th.getMessage() == null) {
                                                str2 = BuildConfig.FLAVOR;
                                                str3 = str3;
                                            } else {
                                                str3 = str3;
                                                str2 = str3 + th.getMessage();
                                            }
                                            sbAppend.append(str2);
                                            r36 = z ? 1 : 0;
                                            sb.append('\n');
                                            i4++;
                                            wallpaperManager = wallpaperManager;
                                            str3 = str3;
                                            sb = sb;
                                            r6 = r36;
                                            iArr = iArr;
                                            i3 = 2;
                                            r37 = r36;
                                        }
                                    }
                                    z = true;
                                    r36 = 1;
                                    z = true;
                                    try {
                                        wallpaperManager.setBitmap(bitmapCreateBitmap2, null, true, i10);
                                        try {
                                            wallpaperId2 = wallpaperManager.getWallpaperId(i10);
                                        } catch (Throwable th9) {
                                            Trace.swallow("Wallpaper:276", th9);
                                        }
                                        sb = sb;
                                        try {
                                            sb.append(slotName(i10)).append(": set (").append(str7).append("). Android's wallpaper id ").append(wallpaperId).append(" -> ").append(wallpaperId2).append((wallpaperId2 == wallpaperId || wallpaperId2 < 0) ? ": id did NOT change, so Android may not have applied it" : ": change taken");
                                            str3 = str3;
                                        } catch (Throwable th10) {
                                            th = th10;
                                            StringBuilder sbAppend2 = sb.append(slotName(i10)).append(": REFUSED by Android (").append(str7).append("): ").append(th.getClass().getName());
                                            if (th.getMessage() == null) {
                                                str2 = BuildConfig.FLAVOR;
                                                str3 = str3;
                                            } else {
                                                str3 = str3;
                                                str2 = str3 + th.getMessage();
                                            }
                                            sbAppend2.append(str2);
                                            r36 = z ? 1 : 0;
                                        }
                                    } catch (Throwable th11) {
                                        th = th11;
                                        sb = sb;
                                    }
                                    sb.append('\n');
                                } catch (Throwable th12) {
                                    th = th12;
                                    wallpaperManager = wallpaperManager2;
                                    r36 = r36;
                                    sb.append(slotName(i5)).append(": NOT written, composing failed: ").append(th.getClass().getName()).append(str3).append(th.getMessage()).append('\n');
                                    i4++;
                                    wallpaperManager = wallpaperManager;
                                    str3 = str3;
                                    sb = sb;
                                    r6 = r36;
                                    iArr = iArr;
                                    i3 = 2;
                                    r37 = r36;
                                }
                            } catch (Throwable th13) {
                                th = th13;
                                wallpaperManager = wallpaperManager;
                            }
                        } catch (Throwable th14) {
                            th = th14;
                            sb = sb;
                            i5 = i5;
                            str3 = str3;
                            r36 = r36;
                            wallpaperManager = wallpaperManager;
                        }
                    }
                }
            }
            i4++;
            wallpaperManager = wallpaperManager;
            str3 = str3;
            sb = sb;
            r6 = r36;
            iArr = iArr;
            i3 = 2;
            r37 = r36;
        }
        return sb.toString().trim();
    }

    static String restoreSaved(Context context) {
        String str;
        int wallpaperId;
        WallpaperManager wallpaperManager = WallpaperManager.getInstance(context);
        StringBuilder sb = new StringBuilder();
        boolean z = true;
        int[] iArr = {1, 2};
        int i = 0;
        while (i < 2) {
            int i2 = iArr[i];
            File fileSavedFile = savedFile(context, i2);
            if (!fileSavedFile.isFile() || fileSavedFile.length() == 0) {
                char c = '\n';
                sb.append(slotName(i2)).append(": no copy was saved, so it was left exactly as it is");
                sb.append(c);
            } else {
                String strUnusable = unusable(null, fileSavedFile.getAbsolutePath());
                if (strUnusable != null) {
                    fileSavedFile.delete();
                    sb.append(slotName(i2)).append(": REFUSED to write the saved copy back, ").append(strUnusable).append(". The copy was deleted and the slot was left exactly as it is\n");
                } else {
                    try {
                        BitmapFactory.Options options = new BitmapFactory.Options();
                        options.inJustDecodeBounds = z;
                        BitmapFactory.decodeFile(fileSavedFile.getAbsolutePath(), options);
                        int wallpaperId2 = -1;
                        try {
                            wallpaperId = wallpaperManager.getWallpaperId(i2);
                        } catch (Throwable th) {
                            Trace.swallow("Wallpaper:312", th);
                            wallpaperId = -1;
                        }
                        FileInputStream fileInputStream = new FileInputStream(fileSavedFile);
                        try {
                            wallpaperManager.setStream(fileInputStream, null, z, i2);
                            fileInputStream.close();
                            try {
                                wallpaperId2 = wallpaperManager.getWallpaperId(i2);
                            } catch (Throwable th2) {
                                Trace.swallow("Wallpaper:316", th2);
                            }
                            long length = fileSavedFile.length();
                            boolean z2 = (wallpaperId2 == wallpaperId || wallpaperId2 < 0) ? false : z;
                            if (z2) {
                                fileSavedFile.delete();
                            }
                            sb.append(slotName(i2)).append(": the saved image is back (").append(length).append(" bytes, ").append(options.outWidth).append("x").append(options.outHeight).append("; tablet is now ").append(context.getResources().getConfiguration().orientation == 2 ? "landscape" : "portrait").append("; Android's wallpaper id ").append(wallpaperId).append(" -> ").append(wallpaperId2).append(z2 ? ": change taken" : ": id did NOT change, so the copy was KEPT and nothing is confirmed").append(")");
                        } catch (Throwable th3) {
                            try {
                                fileInputStream.close();
                            } catch (Throwable th4) {
                                th3.addSuppressed(th4);
                            }
                            throw th3;
                        }
                    } catch (Throwable th5) {
                        StringBuilder sbAppend = sb.append(slotName(i2)).append(": could not be put back, ").append(th5.getClass().getSimpleName());
                        if (th5.getMessage() == null) {
                            str = BuildConfig.FLAVOR;
                        } else {
                            str = " - " + th5.getMessage();
                        }
                        sbAppend.append(str);
                    }
                    sb.append('\n');
                }
            }
            i++;
            z = true;
        }
        sb.append("The image itself is restored exactly. The zoom and the position on the home screen belong to the launcher: Android gives an ordinary app no call to set them (setWallpaperOffsets is system-only), so a launcher that re-centres on any wallpaper change shows it centred again.");
        return sb.toString().trim();
    }
}
