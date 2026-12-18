#!/usr/bin/env bash
# Builds and signs projector-ip.apk with the plain Android SDK tools (no Gradle).
set -euo pipefail
cd "$(dirname "$0")"

SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
BT="$SDK/build-tools/35.0.0"
JAR="$SDK/platforms/android-35/android.jar"
OUT=build

rm -rf "$OUT" && mkdir -p "$OUT/res" "$OUT/classes" "$OUT/gen"

python3 make_images.py res/drawable

"$BT/aapt2" compile --dir res -o "$OUT/res/compiled.zip"
"$BT/aapt2" link -o "$OUT/unsigned.apk" -I "$JAR" \
    --manifest AndroidManifest.xml --java "$OUT/gen" "$OUT/res/compiled.zip"

javac -nowarn -source 8 -target 8 -bootclasspath "$JAR" -d "$OUT/classes" \
    $(find src "$OUT/gen" -name '*.java') 2>&1 | grep -v 'warning: \[options\]' || true

"$BT/d8" --release --min-api 28 --lib "$JAR" --output "$OUT" $(find "$OUT/classes" -name '*.class')
(cd "$OUT" && zip -q -j unsigned.apk classes.dex)

"$BT/zipalign" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
"$BT/apksigner" sign --ks "$HOME/.android/debug.keystore" \
    --ks-pass pass:android --key-pass pass:android \
    --out projector-ip.apk "$OUT/aligned.apk"

echo "Built $(pwd)/projector-ip.apk"
