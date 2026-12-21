#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p .tools
cd .tools
fetch() {
    local url="$1" file="${1##*/}"
    if [[ ! -f "$file" ]]; then
        curl --fail --location --retry 2 -o "$file.part" "$url"
        mv "$file.part" "$file"
    fi
    echo "$2  $file" | sha256sum -c -
}
google=https://dl.google.com/dl/android/maven2/com/android/tools/build
maven=https://repo.maven.apache.org/maven2/com
fetch "$google/aapt2/8.7.3-12006047/aapt2-8.7.3-12006047-linux.jar" 028916a040b58f34c9c89984e1bc48f8da6581662014f2b66391860def8b9c36
fetch "$google/apksig/8.7.3/apksig-8.7.3.jar" c070ed1394629d74641aa0906f60b2ffa1ee77e6366a1f93437f59717b1aeb89
fetch "$maven/jakewharton/android/repackaged/dalvik-dx/14.0.0_r21/dalvik-dx-14.0.0_r21.jar" 9b13bc80bf86f193f8de9c959f52a8ff83fc85a1cc552f5126f1140da9b85a36
fetch "$maven/google/android/android/4.1.1.4/android-4.1.1.4.jar" 84072541cbb711eff89f7277100ff854929a446dba7ceb1b195c340e0b4fd3cb
unzip -o aapt2-8.7.3-12006047-linux.jar aapt2
chmod +x aapt2
mkdir -p dex
cd dex
central=https://repo.maven.apache.org/maven2
fetch "$central/org/smali/dexlib2/2.5.2/dexlib2-2.5.2.jar" 5a5c8982d8bd7d6e3bb1a0713049e3c78b719ec32b20f6b619885cec30a0dd61
fetch "$central/com/google/guava/guava/27.1-android/guava-27.1-android.jar" 686404f2d1d4d221911f96bd627ff60dac2226a5dfa6fb8ba517073eb97ec0ef
fetch "$central/com/google/code/findbugs/jsr305/3.0.2/jsr305-3.0.2.jar" 766ad2a0783f2687962c8ad74ceecc38a28b9f72a2d085ee438b7813e928d0c7
