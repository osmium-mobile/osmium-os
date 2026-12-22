#!/bin/sh
set -e
cd "$(dirname "$0")"
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar; KEY=${OSMIUM_KEY:-$HOME/osmium-key}   # never inside this repo
rm -rf build; mkdir -p build/gen build/stubs build/classes
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -I "$JAR" -F build/raw.apk
javac -nowarn -source 8 -target 8 -bootclasspath "$JAR" -d build/stubs $(find stubs -name '*.java')
javac -nowarn -source 8 -target 8 -bootclasspath "$JAR" -cp build/stubs -d build/classes $(find src build/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/classes
(cd build && aapt add raw.apk classes.dex >/dev/null)
zipalign -f -p 4 build/raw.apk build/aligned.apk
apksigner sign --ks $KEY/osmium-release.keystore --ks-key-alias osmium --ks-pass file:$KEY/password.txt --v4-signing-enabled false --out OsmiumPrivacy.apk build/aligned.apk
apksigner verify --print-certs --min-sdk-version 29 OsmiumPrivacy.apk
