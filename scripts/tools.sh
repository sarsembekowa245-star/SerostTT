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
