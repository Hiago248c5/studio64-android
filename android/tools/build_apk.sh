#!/bin/sh
# Builds the APK without Gradle, with only build-tools (aapt2, d8, zipalign, apksigner),
# an android.jar and a JDK.  Usage:
#   tools/build_apk.sh <build-tools dir> <android.jar> <keystore.jks> <storepass>
# Note: d8 from build-tools 34 crashes (NullPointerException) on classes with synthetic
# members when run on JDK 21, so the Java code avoids inner/anonymous classes and generic
# interface implementations (no bridge methods).
set -e
BT="$1"; AJ="$2"; KS="$3"; PASS="$4"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"; SRC="$ROOT/app/src/main"; B="$ROOT/build-apk"
rm -rf "$B"; mkdir -p "$B/classes" "$B/dex"
sed 's|<manifest xmlns:android="http://schemas.android.com/apk/res/android">|<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="net.studio64.player">|' "$SRC/AndroidManifest.xml" > "$B/AndroidManifest.xml"
"$BT/aapt2" compile --dir "$SRC/res" -o "$B/res.zip"
"$BT/aapt2" link -o "$B/unsigned.apk" -I "$AJ" --manifest "$B/AndroidManifest.xml" -A "$SRC/assets" \
  --min-sdk-version 24 --target-sdk-version 34 --version-code 2 --version-name 1.1 "$B/res.zip"
javac -source 8 -target 8 -bootclasspath "$AJ" -classpath "$AJ" -d "$B/classes" -Xlint:-options "$SRC"/java/net/studio64/player/*.java
java -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --release --min-api 24 --lib "$AJ" --output "$B/dex" $(find "$B/classes" -name '*.class')
(cd "$B/dex" && zip -q -X ../unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 "$B/unsigned.apk" "$B/aligned.apk"
java -jar "$BT/lib/apksigner.jar" sign --ks "$KS" --ks-pass "pass:$PASS" --out "$ROOT/Studio64-Player.apk" "$B/aligned.apk"
java -jar "$BT/lib/apksigner.jar" verify "$ROOT/Studio64-Player.apk" && echo "OK: $ROOT/Studio64-Player.apk"
