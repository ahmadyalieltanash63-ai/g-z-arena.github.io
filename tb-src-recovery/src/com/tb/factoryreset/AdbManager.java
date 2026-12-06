package com.tb.factoryreset;

import android.content.Context;
import android.os.Build;
import io.github.muntashirakon.adb.AbsAdbConnectionManager;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;

/* JADX INFO: loaded from: classes.dex */
final class AdbManager extends AbsAdbConnectionManager {
    private static AdbManager instance;
    private final Certificate cert;
    private final PrivateKey key;

    static synchronized AdbManager get(Context context) throws Exception {
        if (instance == null) {
            instance = new AdbManager(context.getApplicationContext());
        }
        return instance;
    }

    private static byte[] read(File file) throws IOException {
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            int length = (int) file.length();
            byte[] bArr = new byte[length];
            int i = 0;
            while (i < length) {
                int i2 = fileInputStream.read(bArr, i, length - i);
                if (i2 < 0) {
                    break;
                }
                i += i2;
            }
            fileInputStream.close();
            return bArr;
        } catch (Throwable th) {
            try {
                fileInputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    private static void write(File file, byte[] bArr) throws IOException {
        FileOutputStream fileOutputStream = new FileOutputStream(file);
        try {
            fileOutputStream.write(bArr);
            fileOutputStream.close();
        } catch (Throwable th) {
            try {
                fileOutputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    private AdbManager(Context context) throws Exception {
        Certificate certificateGenerateCertificate;
        setApi(Build.VERSION.SDK_INT);
        File file = new File(context.getFilesDir(), "adbkey.pk8");
        File file2 = new File(context.getFilesDir(), "adbkey.crt");
        PrivateKey privateKeyGeneratePrivate = null;
        if (file.exists() && file2.exists()) {
            try {
                privateKeyGeneratePrivate = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(read(file)));
                certificateGenerateCertificate = CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(read(file2)));
            } catch (Exception e) {
                certificateGenerateCertificate = null;
            }
        } else {
            certificateGenerateCertificate = null;
        }
        if (privateKeyGeneratePrivate == null) {
            KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
            keyPairGenerator.initialize(2048);
            KeyPair keyPairGenerateKeyPair = keyPairGenerator.generateKeyPair();
            X509Certificate x509CertificateCreate = SelfCert.create(keyPairGenerateKeyPair, "TAB UNLOCKER MDM");
            privateKeyGeneratePrivate = keyPairGenerateKeyPair.getPrivate();
            write(file, privateKeyGeneratePrivate.getEncoded());
            write(file2, x509CertificateCreate.getEncoded());
            certificateGenerateCertificate = x509CertificateCreate;
        }
        this.key = privateKeyGeneratePrivate;
        this.cert = certificateGenerateCertificate;
    }

    @Override // io.github.muntashirakon.adb.AbsAdbConnectionManager
    protected PrivateKey getPrivateKey() {
        return this.key;
    }

    @Override // io.github.muntashirakon.adb.AbsAdbConnectionManager
    protected Certificate getCertificate() {
        return this.cert;
    }

    @Override // io.github.muntashirakon.adb.AbsAdbConnectionManager
    protected String getDeviceName() {
        return "TAB UNLOCKER MDM";
    }
}
