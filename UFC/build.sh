#!/bin/bash
# Build TAB UNLOCKER MDM from source. No Gradle: aapt2 + javac + d8 + apksigner.
set -e
cd "$(dirname "$0")"
JH=$(ls -d ~/jdk-17* | head -1)
BT=~/sdk/build-tools/36.0.0
AJ=~/sdk/platforms/android-36/android.jar
LIBCP=$(ls ~/libs/x/*/classes.jar | tr '\n' ':')$(ls ~/libs/*.jar | tr '\n' ':')

# English only: the build stops if any Arabic letter reaches the app's own text. Arabic lives in
# what is written to him in chat, never in the build.
python3 - <<'GATE'
import io, os, re, sys
bad = []
pat = re.compile('[\u0600-\u06FF\u0750-\u077F\uFB50-\uFDFF\uFE70-\uFEFF]')
for root, dirs, files in os.walk('.'):
    if './out' in root: continue
    for f in files:
        if f.endswith(('.java', '.xml')):
            p = os.path.join(root, f)
            for n, line in enumerate(io.open(p, encoding='utf-8', errors='ignore'), 1):
                if pat.search(line): bad.append("%s:%d" % (p, n))
if bad:
    print("BUILD STOPPED: Arabic letters in the app (English only): " + ", ".join(bad)); sys.exit(1)
print("English only: no Arabic letters in the source or the resources.")
GATE

rm -rf out
mkdir -p out/gen out/cls out/pk/lib/arm64-v8a out/pk/lib/armeabi-v7a

echo "[1/7] aapt2 compile"
$BT/aapt2 compile --dir res -o out/res.zip

echo "[2/7] aapt2 link"
$BT/aapt2 link -o out/base.apk -I "$AJ" --manifest AndroidManifest.xml \
  -R out/res.zip --java out/gen --auto-add-overlay

echo "[3/7] javac"
find src out/gen -name '*.java' > out/sources.txt
$JH/bin/javac -encoding UTF-8 -source 17 -target 17 -classpath "$AJ:$LIBCP" -d out/cls @out/sources.txt 2>&1 | tee out/javac.log
grep -q "error:" out/javac.log && { echo "JAVAC FAILED"; exit 1; }
test -f out/cls/com/tb/factoryreset/MainActivity.class

echo "[4/7] d8"
find out/cls -name '*.class' > out/classes.txt
$BT/d8 --lib "$AJ" --min-api 30 --output out $(cat out/classes.txt) $(ls ~/libs/x/*/classes.jar) $(ls ~/libs/*.jar)

echo "[5/7] native libs + package"
cp ~/libs/x/conscrypt-android-2.5.3/jni/arm64-v8a/libconscrypt_jni.so out/pk/lib/arm64-v8a/
cp ~/libs/x/conscrypt-android-2.5.3/jni/armeabi-v7a/libconscrypt_jni.so out/pk/lib/armeabi-v7a/
cp ~/libs/x/spake2-android-2.2.1/jni/arm64-v8a/libspake2.so out/pk/lib/arm64-v8a/
cp ~/libs/x/spake2-android-2.2.1/jni/armeabi-v7a/libspake2.so out/pk/lib/armeabi-v7a/
cp out/base.apk out/app.apk
(cd out && zip -q app.apk classes.dex && cp -r pk/lib lib && zip -qr app.apk lib)
zip -q out/app.apk assets/wallpaper_home.jpg assets/wallpaper_lock.jpg
# The set-up audio is added only when the file is actually there; nothing is invented.
for f in assets/setup_audio.*; do [ -e "$f" ] && zip -q out/app.apk "$f"; done
true

echo "[6/7] zipalign"
$BT/zipalign -P 16 -f 4 out/app.apk out/aligned.apk

echo "[7/7] sign"
KS_PASS="${TB_KS_PASS:-CHANGE_ME}"
KEY_PASS="${TB_KEY_PASS:-$KS_PASS}"
$BT/apksigner sign --ks ~/tb.jks --ks-pass "pass:$KS_PASS" --ks-key-alias tb --key-pass "pass:$KEY_PASS" \
  --out out/TAB_UNLOCKER_MDM.apk out/aligned.apk
$BT/apksigner verify --print-certs out/TAB_UNLOCKER_MDM.apk | head -5
# Every class a manifest component names, plus the Shizuku AIDL stub the provider needs at start-up,
# must be in the dex. 1.90 shipped a provider whose stub was missing and the app died at launch.
python3 - <<'DEXGATE'
import io, re, sys, zipfile
man = io.open('AndroidManifest.xml', encoding='utf-8').read()
names = set(re.findall(r'<(?:activity|service|receiver|provider|application)[^>]*android:name="([^"]+)"', man))
need = set()
for n in names:
    if n.startswith('.'):
        need.add('com/tb/factoryreset/' + n[1:])
    elif n.startswith('com.tb.factoryreset.') or n.startswith('rikka.shizuku.'):
        need.add(n.replace('.', '/'))
need.add('moe/shizuku/server/IShizukuApplication$Stub')
dex = zipfile.ZipFile('out/TAB_UNLOCKER_MDM.apk').read('classes.dex')
missing = [c for c in sorted(need) if ('L' + c + ';').encode() not in dex]
if missing:
    print("BUILD STOPPED: named in the manifest or needed at start-up, missing from the dex: " + ", ".join(missing))
    sys.exit(1)
print("Start-up classes: %d manifest components and the Shizuku AIDL stub are all in the dex." % len(names))
DEXGATE

echo "BUILD OK: out/TAB_UNLOCKER_MDM.apk"
