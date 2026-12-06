package com.tb.factoryreset;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.nio.charset.Charset;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/* JADX INFO: loaded from: classes.dex */
final class SelfCert {
    private SelfCert() {
    }

    private static byte[] tlv(int i, byte[]... bArr) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        for (byte[] bArr2 : bArr) {
            byteArrayOutputStream.write(bArr2, 0, bArr2.length);
        }
        byte[] byteArray = byteArrayOutputStream.toByteArray();
        ByteArrayOutputStream byteArrayOutputStream2 = new ByteArrayOutputStream();
        byteArrayOutputStream2.write(i);
        if (byteArray.length < 128) {
            byteArrayOutputStream2.write(byteArray.length);
        } else if (byteArray.length < 256) {
            byteArrayOutputStream2.write(129);
            byteArrayOutputStream2.write(byteArray.length);
        } else if (byteArray.length < 65536) {
            byteArrayOutputStream2.write(130);
            byteArrayOutputStream2.write(byteArray.length >> 8);
            byteArrayOutputStream2.write(byteArray.length & 0xff);
        } else {
            byteArrayOutputStream2.write(131);
            byteArrayOutputStream2.write(byteArray.length >> 16);
            byteArrayOutputStream2.write((byteArray.length >> 8) & 0xff);
            byteArrayOutputStream2.write(byteArray.length & 0xff);
        }
        byteArrayOutputStream2.write(byteArray, 0, byteArray.length);
        return byteArrayOutputStream2.toByteArray();
    }

    private static byte[] utcTime(Date date) {
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US);
        simpleDateFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
        return tlv(23, simpleDateFormat.format(date).getBytes());
    }

    private static byte[] name(String str) {
        return tlv(48, tlv(49, tlv(48, new byte[]{6, 3, 85, 4, 3}, tlv(12, str.getBytes(Charset.forName("UTF-8"))))));
    }

    static X509Certificate create(KeyPair keyPair, String str) throws Exception {
        PrivateKey privateKey = keyPair.getPrivate();
        PublicKey publicKey = keyPair.getPublic();
        byte[] bArrTlv = tlv(48, new byte[]{6, 9, 42, -122, 72, -122, -9, 13, 1, 1, 11}, new byte[]{5, 0});
        byte[] byteArray = new BigInteger(63, new SecureRandom()).add(BigInteger.ONE).toByteArray();
        long jCurrentTimeMillis = System.currentTimeMillis();
        byte[] bArrTlv2 = tlv(48, tlv(160, tlv(2, new byte[]{2})), tlv(2, byteArray), bArrTlv, name(str), tlv(48, utcTime(new Date(jCurrentTimeMillis - 86400000)), utcTime(new Date(jCurrentTimeMillis + 630720000000L))), name(str), publicKey.getEncoded());
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(privateKey);
        signature.update(bArrTlv2);
        byte[] bArrSign = signature.sign();
        byte[] bArr = new byte[bArrSign.length + 1];
        System.arraycopy(bArrSign, 0, bArr, 1, bArrSign.length);
        return (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(tlv(48, bArrTlv2, bArrTlv, tlv(3, bArr))));
    }
}
