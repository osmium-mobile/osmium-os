#!/bin/sh
# Usage: sh apps/build.sh home|gallery|camera|themes        Writes apps/out/<App>.apk
set -e
cd "$(dirname "$0")"
APP=$1; NAME=Osmium$(echo "$APP" | cut -c1 | tr a-z A-Z)$(echo "$APP" | cut -c2-)
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar; KEY=${OSMIUM_KEY:-$HOME/osmium-key}   # never inside this repo
B=$APP/build; rm -rf $B; mkdir -p $B/gen $B/stubs $B/classes out
aapt package -f -m -J $B/gen -M $APP/AndroidManifest.xml -S $APP/res -A common/assets -I "$JAR" -F $B/raw.apk
STUBS=$(find $APP/stubs common/stubs -name '*.java' 2>/dev/null || true)
[ -z "$STUBS" ] || javac -nowarn -source 8 -target 8 -bootclasspath "$JAR" -d $B/stubs $STUBS
javac -nowarn -Xlint:-options -source 8 -target 8 -bootclasspath "$JAR" -cp $B/stubs -d $B/classes $(find $APP/src common/src $B/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=$B/classes.dex $B/classes
(cd $B && aapt add raw.apk classes.dex >/dev/null)
zipalign -f -p 4 $B/raw.apk $B/aligned.apk
apksigner sign --ks $KEY/osmium-release.keystore --ks-key-alias osmium --ks-pass file:$KEY/password.txt --v4-signing-enabled false --out out/$NAME.apk $B/aligned.apk
apksigner verify --print-certs --min-sdk-version 29 out/$NAME.apk | grep 'SHA-256'
