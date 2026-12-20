#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
sdk="${ANDROID_HOME:?Set ANDROID_HOME}"
export PATH="$JAVA_HOME/bin:$sdk/build-tools/35.0.0:$PATH"
jar="$sdk/platforms/android-35/android.jar"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir "$tmp/assets" "$tmp/classes"
cp index.html game.css garage.png office.png icon.svg OFL.txt russo.ttf "$tmp/assets/"
cat android/legacy.css >> "$tmp/assets/game.css"
cp android/compat.js "$tmp/assets/"
sed -i '/src="frame.js"/i <script src="compat.js"></script>' "$tmp/assets/index.html"
sed -i 's/document.fullscreenEnabled ?/false ?/' "$tmp/assets/index.html"
esbuild art.js frame.js sim.js company.js market.js design.js lab.js game.js --target=chrome80 --outdir="$tmp/assets"
sed -i 's/document.fullscreenEnabled ?/false ?/' "$tmp/assets/game.js"
aapt2 compile --dir android/res -o "$tmp/resources.zip"
aapt2 link -I "$jar" --manifest android/AndroidManifest.xml -A "$tmp/assets" -o "$tmp/game.apk" "$tmp/resources.zip"
javac -source 8 -target 8 -bootclasspath "$jar" -d "$tmp/classes" android/GameActivity.java
d8 --lib "$jar" --min-api 26 --output "$tmp" "$tmp"/classes/games/mcutycoon/studio/*.class
(cd "$tmp" && zip -q game.apk classes.dex)
zipalign -f 4 "$tmp/game.apk" "$tmp/aligned.apk"
umask 077
keys="$HOME/.local/share/mcu-tycoon/signing"
mkdir -p "$keys"
if [[ ! -e "$keys/game.p12" ]]; then
  openssl rand -hex 32 > "$keys/pass"
  keytool -genkeypair -keystore "$keys/game.p12" -storepass:file "$keys/pass" -storetype PKCS12 -alias game -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=MCU Tycoon'
fi
apksigner sign --ks "$keys/game.p12" --ks-pass "file:$keys/pass" --v4-signing-enabled false --out MCU-Tycoon.apk "$tmp/aligned.apk"
apksigner verify --verbose MCU-Tycoon.apk
zipalign -c 4 MCU-Tycoon.apk
