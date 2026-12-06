package com.tb.factoryreset;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Net {
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).followRedirects(true).followSslRedirects(true).retryOnConnectionFailure(true).build();
    static final String UA = "TAB-UNLOCKER-MDM";

    private Net() {
    }

    static String getText(String str, long j) throws Exception {
        checkTextLimit(j);
        Response responseExecute = CLIENT.newCall(new Request.Builder().url(str).header("User-Agent", UA).header("Accept", "*/*").build()).execute();
        try {
            if (!responseExecute.isSuccessful()) {
                throw new Exception("the server answered " + responseExecute.code());
            }
            ResponseBody responseBodyBody = responseExecute.body();
            if (responseBodyBody == null) {
                throw new Exception("the server sent no body");
            }
            String bounded = readBounded(responseBodyBody, j);
            if (responseExecute != null) {
                responseExecute.close();
            }
            return bounded;
        } catch (Throwable th) {
            if (responseExecute != null) {
                try {
                    responseExecute.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
            }
            throw th;
        }
    }

    static int status(String str) throws Exception {
        Response responseExecute = CLIENT.newCall(new Request.Builder().url(str).head().header("User-Agent", UA).build()).execute();
        try {
            int iCode = responseExecute.code();
            if (responseExecute != null) {
                responseExecute.close();
            }
            return iCode;
        } catch (Throwable th) {
            if (responseExecute != null) {
                try {
                    responseExecute.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
            }
            throw th;
        }
    }

    /* JADX WARN: Code duplicated, block: B:102:0x0112 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:120:? A[Catch: all -> 0x015f, SYNTHETIC, TryCatch #7 {all -> 0x015f, blocks: (B:26:0x007b, B:28:0x0081, B:30:0x0087, B:32:0x008f, B:47:0x00cd, B:71:0x011a, B:70:0x0117, B:72:0x011b, B:73:0x0139, B:74:0x013a, B:75:0x0141, B:76:0x0142, B:77:0x015e, B:67:0x0112, B:33:0x00a0, B:45:0x00c8, B:63:0x010d, B:62:0x010a, B:35:0x00a7, B:36:0x00a9, B:40:0x00b4, B:42:0x00bb, B:43:0x00c0, B:44:0x00c7, B:59:0x0105), top: B:110:0x007b, outer: #5, inners: #2, #6 }] */
    static String download(String str, File file, long j, String str2, String str3) throws Exception {
        Throwable th = null;
        Throwable th7 = null;
        long j2 = 0;
        if (j < 0) {
            throw new IllegalArgumentException("maxBytes must not be negative");
        }
        if (file == null || file.getName().isEmpty()) {
            throw new IllegalArgumentException("dest must name a file");
        }
        if (file.isDirectory()) {
            throw new IllegalArgumentException("dest must not be a directory");
        }
        File parentFile = file.getAbsoluteFile().getParentFile();
        if (parentFile == null || !parentFile.isDirectory()) {
            throw new IOException("the destination directory does not exist");
        }
        String name = file.getName();
        while (name.length() < 3) {
            name = name + "_";
        }
        File fileCreateTempFile = File.createTempFile(name, ".part", parentFile);
        try {
            Request.Builder builderHeader = new Request.Builder().url(str).header("User-Agent", str2 == null ? UA : str2);
            if (str3 != null) {
                builderHeader.header("Referer", str3);
            }
            Response responseExecute = CLIENT.newCall(builderHeader.build()).execute();
            try {
                if (!responseExecute.isSuccessful()) {
                    throw new Exception("the server answered " + responseExecute.code());
                }
                ResponseBody responseBodyBody = responseExecute.body();
                if (responseBodyBody == null) {
                    throw new Exception("the server sent no body");
                }
                long jContentLength = responseBodyBody.contentLength();
                if (jContentLength > j) {
                    throw new Exception("the answer says it is " + jContentLength + " bytes, over the limit");
                }
                String string = responseExecute.request().url().toString();
                InputStream inputStreamByteStream = responseBodyBody.byteStream();
                try {
                    FileOutputStream fileOutputStream = new FileOutputStream(fileCreateTempFile);
                    try {
                        byte[] bArr = new byte[65536];
                        while (true) {
                            int i = inputStreamByteStream.read(bArr);
                            if (i != -1) {
                                if (i != 0) {
                                    long j3 = i;
                                    if (j3 > j - j2) {
                                        throw new Exception("the file is larger than the limit");
                                    }
                                    fileOutputStream.write(bArr, 0, i);
                                    j2 += j3;
                                    if (inputStreamByteStream != null) {
                                        throw th;
                                    }
                                    try {
                                        inputStreamByteStream.close();
                                        throw th;
                                    } catch (Throwable thc) {
                                        thc.addSuppressed(thc);
                                        throw th;
                                    }
                                }
                            } else {
                                fileOutputStream.close();
                                if (inputStreamByteStream != null) {
                                    inputStreamByteStream.close();
                                }
                                if (responseExecute != null) {
                                    responseExecute.close();
                                }
                                try {
                                    Files.move(fileCreateTempFile.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                                } catch (AtomicMoveNotSupportedException e) {
                                    Files.move(fileCreateTempFile.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
                                }
                                return string;
                            }
                        }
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
                    if (inputStreamByteStream != null) {
                        throw th4;
                    }
                    inputStreamByteStream.close();
                    throw th4;
                    Files.deleteIfExists(fileCreateTempFile.toPath());
                    throw th;
                }
            } catch (Throwable th5) {
                if (responseExecute == null) {
                    throw th5;
                }
                try {
                    responseExecute.close();
                    throw th5;
                } catch (Throwable th6) {
                    th5.addSuppressed(th6);
                    throw th5;
                }
            }
        } catch (Throwable th7c) {
            Files.deleteIfExists(fileCreateTempFile.toPath());
            throw th7;
        }
        Files.deleteIfExists(fileCreateTempFile.toPath());
        throw th7;
    }

    static String postFile(String str, File file, String str2, String str3, Map<String, String> map, long j) throws Exception {
        checkTextLimit(j);
        MultipartBody.Builder type = new MultipartBody.Builder().setType(MultipartBody.FORM);
        type.addFormDataPart(str2, file.getName(), RequestBody.create(MediaType.parse(str3), file));
        if (map != null) {
            for (Map.Entry<String, String> entry : map.entrySet()) {
                type.addFormDataPart(entry.getKey(), entry.getValue());
            }
        }
        Response responseExecute = CLIENT.newCall(new Request.Builder().url(str).header("User-Agent", UA).header("Accept", "application/json").post(type.build()).build()).execute();
        try {
            ResponseBody responseBodyBody = responseExecute.body();
            String bounded = responseBodyBody == null ? BuildConfig.FLAVOR : readBounded(responseBodyBody, j);
            if (!responseExecute.isSuccessful()) {
                throw new Exception("HTTP " + responseExecute.code() + " " + responseExecute.message() + " - " + bounded);
            }
            if (responseExecute != null) {
                responseExecute.close();
            }
            return bounded;
        } catch (Throwable th) {
            if (responseExecute != null) {
                try {
                    responseExecute.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
            }
            throw th;
        }
    }

    private static void checkTextLimit(long j) {
        if (j < 0) {
            throw new IllegalArgumentException("maxBytes must not be negative");
        }
        if (j > 2147483639) {
            throw new IllegalArgumentException("maxBytes is larger than the maximum in-memory response");
        }
    }

    private static String readBounded(ResponseBody responseBody, long j) throws Exception {
        long jContentLength = responseBody.contentLength();
        if (jContentLength > j) {
            throw new Exception("the answer says it is " + jContentLength + " bytes, over the limit");
        }
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream((int) Math.min(j, 32768L));
        InputStream inputStreamByteStream = responseBody.byteStream();
        try {
            byte[] bArr = new byte[32768];
            long j2 = 0;
            while (true) {
                int i = inputStreamByteStream.read(bArr);
                if (i != -1) {
                    if (i != 0) {
                        long j3 = i;
                        if (j3 > j - j2) {
                            throw new Exception("the answer is larger than the limit");
                        }
                        byteArrayOutputStream.write(bArr, 0, i);
                        j2 += j3;
                    }
                } else {
                    if (inputStreamByteStream != null) {
                        inputStreamByteStream.close();
                    }
                    return new String(byteArrayOutputStream.toByteArray(), StandardCharsets.UTF_8);
                }
            }
        } catch (Throwable th) {
            if (inputStreamByteStream != null) {
                try {
                    inputStreamByteStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
            }
            throw th;
        }
    }
}
