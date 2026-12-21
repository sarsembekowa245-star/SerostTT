#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -n ${JAVA_HOME:-} ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
node scripts/check-apk.mjs Tiktok.apk
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir -p dist "$work/ui" "$work/tool"
cp="$work/tool:.tools/dex/*:.tools/apksig-8.7.3.jar"
# Сборщик работает на ПК. В classes58.dex попадают только классы из каталога ui.
javac -encoding UTF-8 -cp "$cp" -d "$work/tool" patch/SettingsPatch.java patch/Repack.java scripts/Sign.java
javac --release 8 -encoding UTF-8 -cp .tools/android-4.1.1.4.jar -d "$work/ui" \
    patch/SettingsRow.java patch/Appearance.java patch/Glyph.java
java -cp .tools/dalvik-dx-14.0.0_r21.jar com.android.dx.command.Main --dex \
    --min-sdk-version=23 --output="$work/classes58.dex" "$work/ui"
# Имена DEX привязаны к 48.3.3. При смене версии проверь оба экрана и тест состава APK.
unzip -p Tiktok.apk classes32.dex > "$work/source.dex"
java -cp "$cp" SettingsPatch "$work/source.dex" "$work/classes32.dex"
unzip -p Tiktok.apk classes2.dex > "$work/classes2.dex"
java -cp "$cp" SettingsPatch "$work/classes2.dex" "$work/main.dex"
java -cp "$cp" Repack Tiktok.apk "$work/unsigned.apk" classes32.dex "$work/classes32.dex" \
    classes2.dex "$work/main.dex" classes58.dex "$work/classes58.dex" assets/serost/mascot.jpg serost.jpg
if [[ ! -f .serost.keystore ]]; then
    keytool -genkeypair -storetype PKCS12 -keystore .serost.keystore -alias debug \
        -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=Serost Local Test"
fi
java -cp "$cp" Sign .serost.keystore "$work/unsigned.apk" "$work/mod.apk"
.tools/aapt2 dump badging "$work/mod.apk" | grep -E '^package:|^launchable-activity:'
unzip -tq "$work/mod.apk"
unzip -p "$work/mod.apk" classes2.dex | cmp - "$work/main.dex"
for entry in classes32.dex classes58.dex; do
    unzip -p "$work/mod.apk" "$entry" | cmp - "$work/$entry"
done
unzip -lv Tiktok.apk > "$work/original.list"
unzip -lv "$work/mod.apk" > "$work/mod.list"
node tests/verify-patch.mjs "$work/original.list" "$work/mod.list"
mv "$work/mod.apk" dist/SerostTT-48.3.3-r3.apk
sha256sum dist/SerostTT-48.3.3-r3.apk
