#!/bin/sh
# Usage: sh stock/apply.sh camera|gallery|calendar <folder>   Fetches the stock app at a fixed version and adds the Osmium changes to it.
set -e
HERE=$(cd "$(dirname "$0")" && pwd); APP=$1; TO=$2
URL=$(sed -n 1p "$HERE/$APP/source"); AT=$(sed -n 2p "$HERE/$APP/source")
git init -q "$TO"; cd "$TO"; git fetch -q --depth 1 "$URL" "$AT"; git checkout -q FETCH_HEAD
# Our own app id, so it installs beside the stock app on any phone and updates with our key. The calendar's is in its patch.
sed -i 's/applicationId = "org.lineageos.[a-z]*"/applicationId = "os.osmium.stock.'"$APP"'"/' app/build.gradle.kts
# Line 3 of source, if there is one, is the versionCode. Raise it for every release.
CODE=$(sed -n 3p "$HERE/$APP/source")
if [ -n "$CODE" ]; then sed -i "s/versionCode = 1\$/versionCode = $CODE/" app/build.gradle.kts; fi
for p in "$HERE/$APP"/*.patch; do if [ -f "$p" ]; then git apply --whitespace=nowarn "$p"; fi; done
if [ -d "$HERE/$APP/files" ]; then cp -r "$HERE/$APP/files/." .; fi
# The calendar uses the same fonts as our own apps.
if [ "$APP" = calendar ]; then
  F="$HERE/../apps/common/assets"; R=app/src/main/res/font
  cp "$F/doto.ttf" "$R/doto.ttf"; cp "$F/geist-regular.ttf" "$R/geist_regular.ttf"; cp "$F/geist-semibold.ttf" "$R/geist_semibold.ttf"
fi
