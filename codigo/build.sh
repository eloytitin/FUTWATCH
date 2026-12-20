#!/bin/bash
# Compila Goles Futsal sin Gradle: aapt2 + javac + d8 + apksigner.
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-/opt/android/android-sdk}
BT=$SDK/build-tools/35.0.1
JAR=$SDK/platforms/android-35/android.jar
KS=${KEYSTORE:-keystore/goles.jks}
rm -rf build && mkdir -p build/res build/gen build/classes build/dex
$BT/aapt2 compile --dir res -o build/res/res.zip
$BT/aapt2 link -I $JAR --manifest AndroidManifest.xml -o build/base.apk --java build/gen build/res/res.zip
javac -nowarn -source 11 -target 11 -encoding UTF-8 -classpath $JAR -d build/classes \
  $(find src build/gen -name '*.java') 2>&1 | grep -v 'bootstrap classpath\|^1 warning\|source value 11\|target value 11\|suppress this warning' || true
$BT/d8 --release --min-api 30 --lib $JAR --output build/dex $(find build/classes -name '*.class')
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q ../unsigned.apk classes.dex)
$BT/zipalign -f -p 4 build/unsigned.apk build/aligned.apk
if [ ! -f "$KS" ]; then
  mkdir -p "$(dirname "$KS")"
  keytool -genkeypair -keystore "$KS" -storepass golesfutsal -keypass golesfutsal -alias goles \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Goles Futsal" >/dev/null 2>&1
fi
$BT/apksigner sign --ks "$KS" --ks-pass pass:golesfutsal --ks-key-alias goles --out build/GolesFutsal.apk build/aligned.apk
$BT/apksigner verify build/GolesFutsal.apk && echo "OK -> build/GolesFutsal.apk"
