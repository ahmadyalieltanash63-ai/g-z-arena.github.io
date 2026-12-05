package com.tb.factoryreset;

import android.content.Context;
import android.os.Build;
import io.github.muntashirakon.adb.AbsAdbConnectionManager;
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
import java.security.spec.PKCS8EncodedKeySpec;

/** Talks to this phone's own adbd over Wireless debugging. Uses libadb-android (Apache-2.0 option). */
final class AdbManager extends AbsAdbConnectionManager {
  private static AdbManager instance;
  private final PrivateKey key;
  private final Certificate cert;

  static synchronized AdbManager get(Context c) throws Exception {
    if (instance == null) instance = new AdbManager(c.getApplicationContext());
    return instance;
  }

  private static byte[] read(File f) throws IOException {
    try (FileInputStream in = new FileInputStream(f)) {
      byte[] b = new byte[(int) f.length()]; int o = 0;
      while (o < b.length) { int n = in.read(b, o, b.length - o); if (n < 0) break; o += n; }
      return b;
    }
  }
  private static void write(File f, byte[] b) throws IOException {
    try (FileOutputStream out = new FileOutputStream(f)) { out.write(b); }
  }

  private AdbManager(Context c) throws Exception {
    setApi(Build.VERSION.SDK_INT);
    File kf = new File(c.getFilesDir(), "adbkey.pk8"), cf = new File(c.getFilesDir(), "adbkey.crt");
    PrivateKey k = null; Certificate ce = null;
    if (kf.exists() && cf.exists()) {
      try {
        k = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(read(kf)));
        ce = CertificateFactory.getInstance("X.509").generateCertificate(new java.io.ByteArrayInputStream(read(cf)));
      } catch (Exception e) { k = null; ce = null; }
    }
    if (k == null) {
      KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
      g.initialize(2048);
      KeyPair kp = g.generateKeyPair();
      ce = SelfCert.create(kp, "TAB UNLOCKER MDM");
      k = kp.getPrivate();
      write(kf, k.getEncoded()); write(cf, ce.getEncoded());
    }
    key = k; cert = ce;
  }

  @Override protected PrivateKey getPrivateKey() { return key; }
  @Override protected Certificate getCertificate() { return cert; }
  @Override protected String getDeviceName() { return "TAB UNLOCKER MDM"; }
}
