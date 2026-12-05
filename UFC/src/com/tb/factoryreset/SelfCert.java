package com.tb.factoryreset;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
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

/** Minimal self-signed X.509 certificate writer (RSA, SHA-256). Original code, no third-party dependency. */
final class SelfCert {
  private SelfCert() {}

  private static byte[] tlv(int tag, byte[]... parts) {
    ByteArrayOutputStream body = new ByteArrayOutputStream();
    for (byte[] p : parts) body.write(p, 0, p.length);
    byte[] b = body.toByteArray();
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    out.write(tag);
    if (b.length < 128) out.write(b.length);
    else if (b.length < 256) { out.write(0x81); out.write(b.length); }
    else if (b.length < 65536) { out.write(0x82); out.write(b.length >> 8); out.write(b.length & 0xff); }
    else { out.write(0x83); out.write(b.length >> 16); out.write((b.length >> 8) & 0xff); out.write(b.length & 0xff); }
    out.write(b, 0, b.length);
    return out.toByteArray();
  }

  private static byte[] utcTime(Date d) {
    SimpleDateFormat f = new SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US);
    f.setTimeZone(TimeZone.getTimeZone("UTC"));
    return tlv(0x17, f.format(d).getBytes());
  }

  private static byte[] name(String cn) {
    byte[] oidCn = new byte[] {0x06, 0x03, 0x55, 0x04, 0x03};
    byte[] atv = tlv(0x30, oidCn, tlv(0x0C, cn.getBytes(java.nio.charset.Charset.forName("UTF-8"))));
    return tlv(0x30, tlv(0x31, atv));
  }

  static X509Certificate create(KeyPair kp, String cn) throws Exception {
    PrivateKey priv = kp.getPrivate();
    PublicKey pub = kp.getPublic();
    // sha256WithRSAEncryption 1.2.840.113549.1.1.11
    byte[] sigAlg = tlv(0x30, new byte[] {0x06, 0x09, 0x2A, (byte) 0x86, 0x48, (byte) 0x86, (byte) 0xF7, 0x0D, 0x01, 0x01, 0x0B}, new byte[] {0x05, 0x00});
    byte[] serial = new BigInteger(63, new SecureRandom()).add(BigInteger.ONE).toByteArray();
    long now = System.currentTimeMillis();
    Date from = new Date(now - 24L * 3600 * 1000), to = new Date(now + 20L * 365 * 24 * 3600 * 1000);
    byte[] tbs = tlv(0x30,
        tlv(0xA0, tlv(0x02, new byte[] {0x02})),
        tlv(0x02, serial),
        sigAlg,
        name(cn),
        tlv(0x30, utcTime(from), utcTime(to)),
        name(cn),
        pub.getEncoded());
    Signature s = Signature.getInstance("SHA256withRSA");
    s.initSign(priv);
    s.update(tbs);
    byte[] sig = s.sign();
    byte[] bitString = new byte[sig.length + 1];
    System.arraycopy(sig, 0, bitString, 1, sig.length);
    byte[] cert = tlv(0x30, tbs, sigAlg, tlv(0x03, bitString));
    return (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(cert));
  }
}
