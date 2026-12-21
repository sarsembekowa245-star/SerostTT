#!/usr/bin/env bash
# Windows-адаптация patch.sh: те же шаги, но пути для JVM в формате C:/... и ';' в classpath.
# Нужен JDK 21 (через JAVA_HOME или javac в PATH) и Node.js.
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -n ${JAVA_HOME:-} ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
command -v javac >/dev/null || { echo "Не найден javac: установите JDK 21 и задайте JAVA_HOME" >&2; exit 1; }
export PATH="$PWD/scripts/win:$PATH"
chmod +x scripts/win/unzip 2>/dev/null || true
mkdir -p .tools
if [[ ! -f .tools/aapt2.exe ]]; then
    echo "Скачиваю aapt2 для Windows..."
    curl --fail --location --retry 2 -o .tools/aapt2-windows.jar \
        https://dl.google.com/dl/android/maven2/com/android/tools/build/aapt2/8.7.3-12006047/aapt2-8.7.3-12006047-windows.jar
    (cd .tools && unzip -o aapt2-windows.jar aapt2.exe)
fi
node scripts/check-apk.mjs Tiktok.apk
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
W=$(cygpath -m "$work")
mkdir -p dist "$work/ui" "$work/tool"
cp="$W/tool;.tools/dex/*;.tools/apksig-8.7.3.jar"
# Сборщик работает на ПК. В classes58.dex попадают только классы из каталога ui.
javac -encoding UTF-8 -cp "$cp" -d "$W/tool" patch/SettingsPatch.java patch/Repack.java scripts/Sign.java
javac --release 8 -encoding UTF-8 -cp .tools/android-4.1.1.4.jar -d "$W/ui" \
    patch/SettingsRow.java patch/Appearance.java patch/Glyph.java
java -cp .tools/dalvik-dx-14.0.0_r21.jar com.android.dx.command.Main --dex \
    --min-sdk-version=23 "--output=$W/classes58.dex" "$W/ui"
unzip -p Tiktok.apk classes32.dex > "$work/source.dex"
java -cp "$cp" SettingsPatch "$W/source.dex" "$W/classes32.dex"
unzip -p Tiktok.apk classes2.dex > "$work/classes2.dex"
java -cp "$cp" SettingsPatch "$W/classes2.dex" "$W/main.dex"
java -cp "$cp" Repack Tiktok.apk "$W/unsigned.apk" classes32.dex "$W/classes32.dex" \
    classes2.dex "$W/main.dex" classes58.dex "$W/classes58.dex" assets/serost/mascot.jpg serost.jpg
if [[ ! -f .serost.keystore ]]; then
    keytool -genkeypair -storetype PKCS12 -keystore .serost.keystore -alias debug \
        -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=Serost Local Test"
fi
java -cp "$cp" Sign .serost.keystore "$W/unsigned.apk" "$W/mod.apk"
.tools/aapt2.exe dump badging "$W/mod.apk" | grep -E '^package:|^launchable-activity:'
unzip -tq "$W/mod.apk"
unzip -p "$W/mod.apk" classes2.dex | cmp - "$work/main.dex"
for entry in classes32.dex classes58.dex; do
    unzip -p "$W/mod.apk" "$entry" | cmp - "$work/$entry"
done
unzip -lv Tiktok.apk > "$work/original.list"
unzip -lv "$W/mod.apk" > "$work/mod.list"
node tests/verify-patch.mjs "$work/original.list" "$work/mod.list"
mv "$W/mod.apk" dist/SerostTT-48.3.3-r3.apk
sha256sum "dist/SerostTT-48.3.3-r3.apk"
