# TAB UNLOCKER MDM - source tree recovery recipe (as of 2.26 / code 128)

Goal: rebuild a compiling Java source tree for package com.tb.factoryreset from the
shipped APK, without the original source (it was lost when the build environment
was wiped on 2026-12-06).

## 1. Inputs (all public, re-downloadable)
- APK 2.26 (code 128): sha256 1e8f530b2ed805dbe19cb37fcd551ea5c9324445980d837c6752b8bccc0fe145, 18,920,913 bytes.
  Originally served from a tmpfiles link in the 2.26 report; also mirrored by main to
  https://raw.githubusercontent.com/ahmadyalieltanash63-ai/g-z-arena.github.io/main/tab-unlocker-mdm/
- Toolchain: JDK 17 (Temurin 17.0.21.1+2), Android cmdline-tools + build-tools 36.0.0 + platforms/android-36,
  apktool.jar, jadx 1.x, dex2jar, CFR.
- Library jars (libs/): bcprov-jdk15to18-1.81.jar, conscrypt-android-2.5.3 aar (classes.jar + jni),
  shizuku-api 13.1.0 aar, shizuku-provider 13.1.0 aar, libadb-android-3.1.1 aar.
  okhttp3 + okio + kotlin classes are not published as jars here: extract them from the dex
  (dex2jar output) with `unzip rec.jar 'okhttp3/*' 'okio/*' 'kotlin/*'` and jar them into libs/okhttp.jar.
  NOTE: jitpack returns 401 for spake2-android 2.2.1 and libadb.aar 404s; do not trust a saved
  .aar that is 554 or 35 bytes - that is an HTML error page.

## 2. Decompile
    apktool d -f -o rec_apk tab_unlocker_mdm-2.26-code128.apk     # res, assets, lib, smali (ground truth)
    jadx -d recovered --deobf rec_apk/../classes.dex              # readable java (81 app classes)
    dex2jar classes.dex -> rec.jar                                # library classes for the classpath

## 3. Known decompiler damage and the fixes (all verified against smali)
1. jadx replaces numeric constants with same-valued library fields; against real jars these are
   package-private and do not compile:
     GF2Field.MASK          -> 0xff        (Wallpaper, SelfCert)
     NewHope.SENDB_BYTES    -> 2048        (AdbManager KeyPairGenerator.initialize; smali const/16 0x800)
2. Raw double bit patterns in long form: 4617315517961601024 -> 5.0d, 4642648265865560064 -> 480.0d (GameBoost).
3. Untyped registers print as "?? rN;". Type them from usage; registers used only as relays can be Object,
   but "x != 0" comparisons on them must become "x != null".
4. Lost catch variables: a method uses `th` but never declares it. Insert `Throwable th = null;` at the top
   of the enclosing method and keep the `th = thN;` assignments. If a catch parameter in that method is also
   named `th`, rename the catch parameter (its scope is only its block).
5. `this.f$0.` in an in-file anonymous class -> `<Outer>.this.`. In separate `X$$ExternalSyntheticLambdaN`
   files leave `this.f$0` alone (the field is declared there).
6. `android.R.style.Theme.DeviceDefault.Dialog.Alert` -> `android.R.style.Theme_DeviceDefault_Dialog_Alert`
   (and the Light variant).
7. `for (Map.Entry e : rawMap.entrySet())` -> cast the map: `((Map<Object, Object>) rawMap).entrySet()`.
8. Do not compile src/com/tb/factoryreset/R.java together with out/gen/.../R.java (duplicate class).
9. jadx's fallback mode output is NOT compilable Java (statements have no semicolons). Do not use it.
10. SetupFlow.java contains one method jadx could not decompile (a stub that throws). Its body must be
    rebuilt from smali before any build ships.

## 4. Build (from the original build.sh, paths updated)
    aapt2 compile --dir res -o out/res.zip
    aapt2 link -o out/base.apk -I android.jar --manifest AndroidManifest.xml -R out/res.zip --java out/gen --auto-add-overlay --min-sdk-version 30 --target-sdk-version 36
    javac -encoding UTF-8 -source 17 -target 17 -classpath android.jar:<libs> -d out/cls @out/sources.txt
    d8 --lib android.jar --min-api 30 --output out <classes> <libs>
    package classes.dex + lib/<abi>/*.so + assets, zipalign -P 16 -f 4, apksigner sign
    Gates: English-only (no Arabic letters in .java/.xml), and every manifest component class present in the dex.
    NOTE: the min-sdk/target-sdk flags on aapt2 link are required; the manifest has no minSdk and the
    adaptive-icon link fails without them.

## 5. Signing
Original key destroyed with the environment. New key: /tmp/keys/tbunlocker2.jks, alias tbunlocker, RSA 4096,
SHA-256 38:D5:09:6C:8D:4F:0F:A8:74:2D:8E:E8:C5:6E:B6:CB:EA:F8:A0:77:F9:40:E0:ED:DC:84:DC:09:8D:6D:66:C7.
Vault copy: entry "TB UNLOCKER MDM build keystore (agent)" (store password in password field, keystore
base64 in username field; vault values are write-only, so restore with `tools vault write-file`).
Nothing signed with the new key installs over the nine APKs he holds until a one-time uninstall/reinstall.
