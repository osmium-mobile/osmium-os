#!/bin/sh
# Usage: sh stock/test.sh camera     Writes stock/out/TestStockCamera.apk, run on a phone that has the app with:
#   adb install -t stock/out/TestStockCamera.apk && adb shell am instrument -w os.osmium.stock.camera.test/os.osmium.stock.camera.Tests
# Needs ANDROID_HOME with a platform and build-tools.
set -e
cd "$(dirname "$0")"
APP=$1; NAME=TestStock$(echo "$APP" | cut -c1 | tr a-z A-Z)$(echo "$APP" | cut -c2-); KEY=${OSMIUM_KEY:-$HOME/osmium-key}
JAR=$(ls "$ANDROID_HOME"/platforms/*/android.jar | tail -1); BIN=$(ls -d "$ANDROID_HOME"/build-tools/* | tail -1)
B=$(mktemp -d); mkdir -p "$B/classes" out
cat > "$B/AndroidManifest.xml" <<X
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="os.osmium.stock.$APP.test" android:versionCode="1" android:versionName="1">
<uses-sdk android:minSdkVersion="29" android:targetSdkVersion="34"/><application android:hasCode="true"/>
<instrumentation android:name="os.osmium.stock.$APP.Tests" android:targetPackage="os.osmium.stock.$APP"/></manifest>
X
"$BIN/aapt2" link --manifest "$B/AndroidManifest.xml" -I "$JAR" -o "$B/raw.apk"
javac -nowarn -Xlint:-options -source 8 -target 8 -cp "$JAR" -d "$B/classes" $(find ../apps/tests/common "$APP/tests" -name '*.java')
"$BIN/d8" --min-api 29 --lib "$JAR" --output "$B" $(find "$B/classes" -name '*.class')
(cd "$B" && zip -q raw.apk classes.dex)
"$BIN/zipalign" -f 4 "$B/raw.apk" "$B/aligned.apk"
"$BIN/apksigner" sign --ks "$KEY/osmium-release.keystore" --ks-key-alias osmium --ks-pass "file:$KEY/password.txt" --v4-signing-enabled false --out "out/$NAME.apk" "$B/aligned.apk"
rm -r "$B"
echo "built out/$NAME.apk"
