#!/bin/bash
# Build APK w/o Gradle: aapt2 -> javac -> d8 -> zipalign -> apksigner
set -e
cd "$(dirname "$0")"
export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@21}"
export PATH="$JAVA_HOME/bin:$PATH"

SDK="${SDK:-$HOME/.android-sdk-dsh}"
if [ -z "$BT" ]; then
  if [ -x "$SDK/build-tools/36.0.0/aapt2" ]; then
    BT="$SDK/build-tools/36.0.0"
  elif [ -x /tmp/android-sdk/bt36tmp/android-16/aapt2 ]; then
    BT=/tmp/android-sdk/bt36tmp/android-16
  else
    echo "No build-tools found. Run ./setup_sdk.sh"; exit 1
  fi
fi
if [ -z "$AJ" ]; then
  if [ -f "$SDK/platforms/android-28/android.jar" ]; then
    AJ="$SDK/platforms/android-28/android.jar"
  elif [ -f /tmp/android-sdk/platform-tmp/android-9/android.jar ]; then
    AJ=/tmp/android-sdk/platform-tmp/android-9/android.jar
  else
    echo "No android.jar found. Run ./setup_sdk.sh"; exit 1
  fi
fi

OUT=build
rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "== aapt2 compile"
"$BT/aapt2" compile --dir res -o "$OUT/res.zip"

cp AndroidManifest.xml "$OUT/AndroidManifest.xml"
sed -i '' \
  "s/android:versionName=\"[^\"]*\"/android:versionName=\"$VERSION\"/" \
  "$OUT/AndroidManifest.xml"

echo "== aapt2 link"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$AJ" \
    --manifest "$OUT/AndroidManifest.xml" \
    --java "$OUT/gen" \
    --min-sdk-version 28 --target-sdk-version 28 \
    "$OUT/res.zip"

echo "== javac"
javac -source 8 -target 8 -bootclasspath "$AJ" -encoding UTF-8 -d "$OUT/classes" \
    $(find java "$OUT/gen" -name '*.java')

echo "== d8"
"$BT/d8" --release --min-api 28 --lib "$AJ" --output "$OUT/dex" \
    $(find "$OUT/classes" -name '*.class')

echo "== package"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
( cd "$OUT" && zip -q -j unsigned.apk dex/classes.dex )

"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

if [ ! -f debug.keystore ]; then
    keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
        -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
fi

"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android \
    --ks-key-alias androiddebugkey --out "$OUT/home.apk" "$OUT/aligned.apk"

"$BT/apksigner" verify "$OUT/home.apk"
echo "== OK: $OUT/home.apk"
ls -lh "$OUT/home.apk"
