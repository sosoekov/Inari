#!/usr/bin/env bash
# Build the unsigned production variant using the original SDK tools.
set -euo pipefail
cd "$(dirname "$0")"
sdk="${ANDROID_HOME:?Set ANDROID_HOME to Android SDK}"
export PATH="$JAVA_HOME/bin:$sdk/build-tools/35.0.0:$PATH"
platform="$sdk/platforms/android-35/android.jar"
src=app/src/main
out=build/sdk
mkdir -p "$out"
tmp=$(mktemp -d "$out/run.XXXXXXXX")
mkdir "$tmp/classes"
sed 's/ android:versionCode=/ package="app.local.koshelek" android:versionCode=/;s/${applicationId}/app.local.koshelek/g;s/${appLabel}/Inari/g' "$src/AndroidManifest.xml" > "$tmp/AndroidManifest.xml"
javac -encoding UTF-8 --release 8 -cp "$platform" -d "$tmp/classes" "$src"/java/app/local/koshelek/*.java
d8 --min-api 26 --lib "$platform" --output "$tmp" "$tmp"/classes/app/local/koshelek/*.class
aapt2 compile --dir "$src/res" -o "$tmp/resources.zip"
aapt2 link -A "$src/assets" -I "$platform" --manifest "$tmp/AndroidManifest.xml" -o "$tmp/base.apk" "$tmp/resources.zip"
zip -jq "$tmp/base.apk" "$tmp/classes.dex"
zipalign -f 4 "$tmp/base.apk" "$out/Inari-unsigned.apk"
