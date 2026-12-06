package com.tb.factoryreset;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Environment;
import io.github.muntashirakon.adb.PairingConnectionCtx;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class GgPull {
    static final String UPLOAD = "https://tmpfiles.org/api/v1/upload";
    static String lastLink = BuildConfig.FLAVOR;
    static String lastPage = BuildConfig.FLAVOR;
    static String lastZip = BuildConfig.FLAVOR;

    private GgPull() {
    }

    static List<String[]> candidates(Context context) {
        String strValueOf;
        ArrayList arrayList = new ArrayList();
        PackageManager packageManager = context.getPackageManager();
        if (packageManager == null) {
            return arrayList;
        }
        try {
            for (ApplicationInfo applicationInfo : packageManager.getInstalledApplications(0)) {
                if (applicationInfo != null && applicationInfo.packageName != null) {
                    String lowerCase = applicationInfo.packageName.toLowerCase(Locale.US);
                    if (lowerCase.contains("zjx") || lowerCase.contains("ggmouse") || lowerCase.contains("gg_mouse") || lowerCase.contains("ztezscreenshot") || lowerCase.contains("ggmousepro")) {
                        try {
                            strValueOf = String.valueOf(applicationInfo.loadLabel(packageManager));
                        } catch (Throwable th) {
                            Trace.swallow("GgPull:62", th);
                            strValueOf = BuildConfig.FLAVOR;
                        }
                        arrayList.add(new String[]{applicationInfo.packageName, strValueOf});
                    }
                }
            }
            return arrayList;
        } catch (Throwable th2) {
            return arrayList;
        }
    }

    static String survey(Context context) {
        String strValueOf;
        PackageManager packageManager = context.getPackageManager();
        if (packageManager == null) {
            return "The package list could not be read at all.";
        }
        try {
            List<ApplicationInfo> installedApplications = packageManager.getInstalledApplications(0);
            StringBuilder sb = new StringBuilder("It looked at " + installedApplications.size() + " installed packages.");
            StringBuilder sb2 = new StringBuilder();
            for (ApplicationInfo applicationInfo : installedApplications) {
                if (applicationInfo != null && applicationInfo.packageName != null) {
                    String lowerCase = applicationInfo.packageName.toLowerCase(Locale.US);
                    try {
                        strValueOf = String.valueOf(applicationInfo.loadLabel(packageManager));
                    } catch (Throwable th) {
                        Trace.swallow("GgPull.survey", th);
                        strValueOf = BuildConfig.FLAVOR;
                    }
                    String str = lowerCase + " " + strValueOf.toLowerCase(Locale.US);
                    if (str.contains("mouse") || str.contains("gg") || str.contains("touch") || str.contains("clicker") || str.contains("zte") || str.contains("auto") || str.contains("key")) {
                        if (sb2.length() > 0) {
                            sb2.append(", ");
                        }
                        sb2.append(applicationInfo.packageName);
                        if (sb2.length() > 260) {
                            sb2.append(", ...");
                            break;
                        }
                    }
                }
            }
            sb.append(sb2.length() == 0 ? " Nothing on it looks like a mouse or touch tool." : " Close names it did see: " + String.valueOf(sb2) + ".");
            return sb.toString();
        } catch (Throwable th2) {
            return "The package list could not be read: " + th2.getClass().getSimpleName();
        }
    }

    static String[] pathsFor(Context context, String str) {
        LinkedHashSet<String> linkedHashSet = new LinkedHashSet();
        try {
            ApplicationInfo applicationInfo = context.getPackageManager().getPackageInfo(str, 0).applicationInfo;
            if (applicationInfo != null) {
                if (applicationInfo.sourceDir != null) {
                    linkedHashSet.add(applicationInfo.sourceDir);
                }
                if (applicationInfo.publicSourceDir != null) {
                    linkedHashSet.add(applicationInfo.publicSourceDir);
                }
                if (applicationInfo.splitSourceDirs != null) {
                    for (String str2 : applicationInfo.splitSourceDirs) {
                        if (str2 != null) {
                            linkedHashSet.add(str2);
                        }
                    }
                }
                if (applicationInfo.splitPublicSourceDirs != null) {
                    for (String str3 : applicationInfo.splitPublicSourceDirs) {
                        if (str3 != null) {
                            linkedHashSet.add(str3);
                        }
                    }
                }
            }
        } catch (Throwable th) {
            Trace.swallow("GgPull:83", th);
        }
        ArrayList arrayList = new ArrayList();
        for (String str4 : linkedHashSet) {
            if (new File(str4).isFile()) {
                arrayList.add(str4);
            }
        }
        return (String[]) arrayList.toArray(new String[0]);
    }

    static String pull(Context context, String str, Consumer<String> consumer) {
        Throwable th = null;
        String str2;
        String str3;
        String str4;
        String strSha256;
        String str5 = BuildConfig.FLAVOR;
        lastLink = BuildConfig.FLAVOR;
        lastPage = BuildConfig.FLAVOR;
        lastZip = BuildConfig.FLAVOR;
        StringBuilder sb = new StringBuilder();
        sb.append("GG Mouse package: ").append(str).append('\n');
        consumer.accept("Package: " + str);
        String[] strArrPathsFor = pathsFor(context, str);
        if (strArrPathsFor.length == 0) {
            return String.valueOf(sb) + "This package returned no APK file this app can read, so nothing was zipped and nothing was uploaded.";
        }
        sb.append("APK files in it: ").append(strArrPathsFor.length).append('\n');
        File externalFilesDir = context.getExternalFilesDir(null);
        if (externalFilesDir == null) {
            externalFilesDir = context.getFilesDir();
        }
        File file = new File(externalFilesDir, "ggpull/" + str);
        try {
            file.mkdirs();
            File[] fileArrListFiles = file.listFiles();
            if (fileArrListFiles != null) {
                int length = fileArrListFiles.length;
                int i = 0;
                while (i < length) {
                    File file2 = fileArrListFiles[i];
                    if (file2.delete()) {
                        str2 = str5;
                    } else {
                        str2 = str5;
                        try {
                            Trace.swallow("GgPull:117", new IOException("could not delete " + String.valueOf(file2)));
                        } catch (Throwable thc) {
                            thc = thc;
                            String strValueOf = String.valueOf(sb);
                            String simpleName = th.getClass().getSimpleName();
                            if (th.getMessage() == null) {
                                str3 = str2;
                            } else {
                                str3 = ": " + th.getMessage();
                            }
                            return strValueOf + "Could not copy the APK files: " + simpleName + str3 + ". Nothing was uploaded.";
                        }
                    }
                    i++;
                    fileArrListFiles = fileArrListFiles;
                    str5 = str2;
                }
            }
            str2 = str5;
            int length2 = strArrPathsFor.length;
            long j = 0;
            int i2 = 0;
            while (i2 < length2) {
                String str6 = strArrPathsFor[i2];
                File file3 = new File(str6);
                int i3 = length2;
                int i4 = i2;
                File file4 = new File(file, file3.getName());
                copyFile(file3, file4);
                long length3 = j + file4.length();
                sb.append("  ").append(str6).append("  ").append(file4.length()).append(" bytes\n");
                consumer.accept("Read " + file3.getName() + " (" + file4.length() + " bytes)");
                i2 = i4 + 1;
                length2 = i3;
                j = length3;
            }
            consumer.accept("Copied " + j + " bytes in " + strArrPathsFor.length + " file(s)");
            File file5 = new File(externalFilesDir, str + ".zip");
            try {
                makeZip(file, file5);
                consumer.accept("Zipped: " + file5.getAbsolutePath());
                String absolutePath = file5.getAbsolutePath();
                File file6 = new File(Environment.getExternalStorageDirectory(), "Download");
                try {
                    if (Environment.isExternalStorageManager()) {
                        file6.mkdirs();
                        File file7 = new File(file6, file5.getName());
                        copyFile(file5, file7);
                        absolutePath = file7.getAbsolutePath();
                    } else {
                        AdbManager adbManager = Adb.get(context);
                        if (Shell.ready(adbManager)) {
                            String strRun = Shell.run(adbManager, "mkdir -p /sdcard/Download; cp -f '" + file5.getAbsolutePath() + "' '/sdcard/Download/" + file5.getName() + "' 2>&1; ls -l '/sdcard/Download/" + file5.getName() + "' 2>&1");
                            if (strRun != null && strRun.contains(file5.getName())) {
                                absolutePath = "/sdcard/Download/" + file5.getName();
                            }
                        }
                    }
                } catch (Throwable th2) {
                    Trace.swallow("GgPull:152", th2);
                }
                lastZip = absolutePath;
                try {
                    strSha256 = sha256(file5);
                } catch (Throwable th3) {
                    strSha256 = "could not be read: " + th3.getClass().getSimpleName();
                }
                sb.append("Zip: ").append(absolutePath).append('\n').append("Size: ").append(file5.length()).append(" bytes\n").append("SHA-256: ").append(strSha256).append('\n');
                consumer.accept("Uploading " + file5.length() + " bytes to tmpfiles.org");
                String strUpload = upload(file5);
                if (strUpload == null) {
                    sb.append("Link: ").append(lastLink).append('\n').append("Page: ").append(lastPage).append('\n').append("The host keeps the file for 48 hours. Press Copy the link, then send that link.");
                } else {
                    sb.append(strUpload).append('\n').append("The zip is still on this phone at ").append(absolutePath).append('\n').append("Nothing else was sent anywhere.");
                }
                return sb.toString();
            } catch (Throwable th4) {
                String strValueOf2 = String.valueOf(sb);
                String simpleName2 = th4.getClass().getSimpleName();
                if (th4.getMessage() == null) {
                    str4 = str2;
                } else {
                    str4 = ": " + th4.getMessage();
                }
                return strValueOf2 + "Could not write the zip: " + simpleName2 + str4 + ". Nothing was uploaded.";
            }
        } catch (Throwable th5) {
            th = th5;
            str2 = str5;
        }
    }

    private static String upload(File file) {
        String str;
        try {
            LinkedHashMap linkedHashMap = new LinkedHashMap();
            linkedHashMap.put("expire", "172800");
            String strPostFile = Net.postFile(UPLOAD, file, "file", "application/zip", linkedHashMap, 8388608L);
            Matcher matcher = Pattern.compile("\"url\"\\s*:\\s*\"([^\"]+)\"").matcher(strPostFile);
            if (!matcher.find()) {
                return "Upload answered with no link in it: " + cut(strPostFile);
            }
            String strReplace = matcher.group(1).replace("\\/", "/");
            lastPage = strReplace;
            if (!strReplace.contains("/dl/")) {
                strReplace = strReplace.replaceFirst("tmpfiles\\.org/", "tmpfiles.org/dl/");
            }
            lastLink = strReplace;
            return null;
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str = BuildConfig.FLAVOR;
            } else {
                str = ": " + th.getMessage();
            }
            return "Upload failed: " + simpleName + str;
        }
    }

    private static String cut(String str) {
        if (str == null) {
            return "(no answer body)";
        }
        String strTrim = str.replace('\n', ' ').replace('\r', ' ').trim();
        if (strTrim.length() <= 220) {
            return strTrim;
        }
        return strTrim.substring(0, 220) + "...";
    }

    private static void makeZip(File file, File file2) throws Exception {
        File[] fileArrListFiles = file.listFiles();
        if (fileArrListFiles == null || fileArrListFiles.length == 0) {
            throw new IOException("the staging folder is empty");
        }
        ZipOutputStream zipOutputStream = new ZipOutputStream(new FileOutputStream(file2));
        try {
            Arrays.sort(fileArrListFiles);
            for (File file3 : fileArrListFiles) {
                if (file3.isFile()) {
                    ZipEntry zipEntry = new ZipEntry(file3.getName());
                    zipEntry.setTime(file3.lastModified());
                    zipOutputStream.putNextEntry(zipEntry);
                    copyFile(file3, zipOutputStream);
                    zipOutputStream.closeEntry();
                }
            }
            zipOutputStream.close();
        } catch (Throwable th) {
            zipOutputStream.close();
            throw th;
        }
    }

    static String sha256(File file) throws Exception {
        int i;
        MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            byte[] bArr = new byte[65536];
            while (true) {
                int i2 = fileInputStream.read(bArr);
                if (i2 <= 0) {
                    break;
                }
                messageDigest.update(bArr, 0, i2);
            }
            fileInputStream.close();
            StringBuilder sb = new StringBuilder();
            for (byte b : messageDigest.digest()) {
                sb.append(String.format(Locale.US, "%02x", Byte.valueOf(b)));
            }
            return sb.toString();
        } catch (Throwable th) {
            fileInputStream.close();
            throw th;
        }
    }

    private static String readAll(InputStream inputStream) throws Exception {
        if (inputStream == null) {
            return BuildConfig.FLAVOR;
        }
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byte[] bArr = new byte[PairingConnectionCtx.PeerInfo.MAX_PEER_INFO_SIZE];
        while (true) {
            int i = inputStream.read(bArr);
            if (i <= 0) {
                inputStream.close();
                return new String(byteArrayOutputStream.toByteArray(), "UTF-8");
            }
            byteArrayOutputStream.write(bArr, 0, i);
        }
    }

    private static void copyFile(File file, File file2) throws Exception {
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            FileOutputStream fileOutputStream = new FileOutputStream(file2);
            try {
                copyFile(fileInputStream, fileOutputStream);
                fileOutputStream.close();
                fileInputStream.close();
            } catch (Throwable th) {
                fileOutputStream.close();
                throw th;
            }
        } catch (Throwable th2) {
            fileInputStream.close();
            throw th2;
        }
    }

    private static void copyFile(File file, OutputStream outputStream) throws Exception {
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            copyFile(fileInputStream, outputStream);
        } finally {
            fileInputStream.close();
        }
    }

    private static void copyFile(InputStream inputStream, OutputStream outputStream) throws Exception {
        byte[] bArr = new byte[65536];
        while (true) {
            int i = inputStream.read(bArr);
            if (i <= 0) {
                return;
            } else {
                outputStream.write(bArr, 0, i);
            }
        }
    }
}
