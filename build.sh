#!/bin/bash
set -e
# Builds and signs Mukarrar without Gradle.
# Needs JDK 17, Android SDK build-tools 34.0.0 and platforms/android-34.
#
# The release key is NOT part of this tree. Point the build at it from outside:
#   export MUKARRAR_KS=/path/to/mukarrar-release.keystore
#   export MUKARRAR_KS_PASS_FILE=/path/to/keystore-password.txt   (one line, the store password)
# The key itself lives in the password vault; see README.txt.
BT=${BT:-$HOME/sdk/build-tools/34.0.0}
AJ=${AJ:-$HOME/sdk/platforms/android-34/android.jar}
VC=${VC:-6}; VN=${VN:-1.5}
P=$(cd "$(dirname "$0")" && pwd); cd "$P"

if [ -z "$MUKARRAR_KS" ] || [ -z "$MUKARRAR_KS_PASS_FILE" ]; then
  echo "MUKARRAR_KS and MUKARRAR_KS_PASS_FILE must point at the release keystore and its password file." >&2
  exit 1
fi

rm -rf build; mkdir -p build/gen build/classes build/dex
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$AJ" --manifest AndroidManifest.xml -R build/res.zip --java build/gen --min-sdk-version 26 --target-sdk-version 34 --version-code $VC --version-name $VN --auto-add-overlay
find src build/gen -name '*.java' > build/sources.txt
javac -nowarn -encoding UTF-8 -source 11 -target 11 -classpath "$AJ" -d build/classes @build/sources.txt
find build/classes -name '*.class' > build/classes.txt
"$BT/d8" --lib "$AJ" --min-api 26 --output build/dex $(cat build/classes.txt)
cd build && cp base.apk unsigned.apk && zip -q -j unsigned.apk dex/classes.dex && cd ..
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk
"$BT/apksigner" sign --ks "$MUKARRAR_KS" --ks-key-alias mukarrar --ks-pass file:"$MUKARRAR_KS_PASS_FILE" --out build/signed.apk build/aligned.apk
"$BT/apksigner" verify --print-certs build/signed.apk | head -3
"$BT/aapt2" dump badging build/signed.apk | head -1
