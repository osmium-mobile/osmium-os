#!/bin/sh
# Usage: sh apps/test.sh home|gallery|camera|themes|privacy     Build the app first. Writes apps/out/Test<App>.apk, run on a phone with:
#   adb install -t apps/out/TestHome.apk && adb shell am instrument -w os.osmium.home.test/os.osmium.home.Tests
set -e
cd "$(dirname "$0")"
APP=$1; NAME=Test$(echo "$APP" | cut -c1 | tr a-z A-Z)$(echo "$APP" | cut -c2-)
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar; KEY=${OSMIUM_KEY:-$HOME/osmium-key}
B=tests/build-$APP; mkdir -p $B/classes out
cat > $B/AndroidManifest.xml <<X
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="os.osmium.$APP.test" android:versionCode="1" android:versionName="1">
<uses-sdk android:minSdkVersion="29" android:targetSdkVersion="34"/><application android:hasCode="true" android:testOnly="false"/>
<instrumentation android:name="os.osmium.$APP.Tests" android:targetPackage="os.osmium.$APP"/></manifest>
X
aapt package -f -M $B/AndroidManifest.xml -I "$JAR" -F $B/raw.apk
javac -nowarn -Xlint:-options -source 8 -target 8 -bootclasspath "$JAR" -cp $APP/build/classes:$APP/build/stubs -d $B/classes $(find tests/common tests/$APP -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=$B/classes.dex $B/classes
(cd $B && aapt add raw.apk classes.dex >/dev/null)
zipalign -f 4 $B/raw.apk $B/aligned.apk
apksigner sign --ks $KEY/osmium-release.keystore --ks-key-alias osmium --ks-pass file:$KEY/password.txt --v4-signing-enabled false --out out/$NAME.apk $B/aligned.apk
echo built out/$NAME.apk
