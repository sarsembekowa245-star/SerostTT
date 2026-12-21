#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -n ${JAVA_HOME:-} ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
tools=${SEROST_TOOLS:-.tools}
sdk="$tools/android-4.1.1.4.jar"
sig="$tools/apksig-8.7.3.jar"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir -p "$work/res/drawable-nodpi" "$work/src" "$work/classes" dist
cp serost.jpg "$work/res/drawable-nodpi/serost.jpg"
"$tools/aapt2" compile --dir "$work/res" -o "$work/res.zip"
"$tools/aapt2" link -I "$sdk" --manifest android/AndroidManifest.xml --java "$work/src" \
    -o "$work/base.apk" "$work/res.zip"
javac --release 8 -encoding UTF-8 -cp "$sdk" -d "$work/classes" \
    android/src/ru/serost/panel/*.java "$work/src/ru/serost/panel/R.java"
javac -cp "$work/classes:$sig" -d "$work/test" tests/CatalogTest.java scripts/Sign.java scripts/Package.java
java -ea -cp "$work/classes:$work/test" ru.serost.panel.CatalogTest
java -cp "$tools/dalvik-dx-14.0.0_r21.jar" com.android.dx.command.Main --dex \
    --min-sdk-version=23 --output="$work/classes.dex" "$work/classes"
java -cp "$work/test" Package "$work/base.apk" "$work/classes.dex" "$work/aligned.apk"
if [[ ! -f .debug.keystore ]]; then
    keytool -genkeypair -storetype PKCS12 -keystore .debug.keystore -alias debug \
        -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=Serost Local Debug"
fi
java -cp "$work/test:$sig" Sign .debug.keystore "$work/aligned.apk" "$work/SerostTT.apk"
"$tools/aapt2" dump badging "$work/SerostTT.apk" | grep -E '^package:|^launchable-activity:'
unzip -tq "$work/SerostTT.apk"
cp "$work/SerostTT.apk" dist/SerostTT.apk
sha256sum dist/SerostTT.apk
