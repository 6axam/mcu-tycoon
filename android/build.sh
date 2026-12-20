#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
sdk="${ANDROID_HOME:?Set ANDROID_HOME}"
export PATH="$JAVA_HOME/bin:$sdk/build-tools/35.0.0:$PATH"
jar="$sdk/platforms/android-35/android.jar"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir "$tmp/assets" "$tmp/classes"
cache="${XDG_CACHE_HOME:-$HOME/.cache}/mcu-android"
mkdir -p "$cache" "$tmp/lib"
fetch() {
  local dest="$cache/${1##*/}"
  if [[ ! -s "$dest" ]]; then
    curl --retry 3 -fsSL "https://repo.maven.apache.org/maven2/$1" -o "$dest.part"
    mv "$dest.part" "$dest"
  fi
  echo "$dest"
}
v=1.12.1
gdx() { fetch "com/badlogicgames/gdx/$1/$v/$1-$v$2"; }
cp "$(gdx gdx .jar)" "$tmp/core.jar"
cp "$(gdx gdx-freetype .jar)" "$tmp/font.jar"
cp "$(fetch com/badlogicgames/gdx/gdx-jnigen-loader/2.5.2/gdx-jnigen-loader-2.5.2.jar)" "$tmp/loader.jar"
unzip -p "$(gdx gdx-backend-android .aar)" classes.jar > "$tmp/android.jar"
quick=$(fetch app/cash/quickjs/quickjs-android/0.9.2/quickjs-android-0.9.2.aar)
unzip -p "$quick" classes.jar > "$tmp/quick.jar"
for abi in arm64-v8a armeabi-v7a x86_64 x86; do
  target="$tmp/lib/$abi"
  mkdir -p "$target"
  unzip -p "$quick" "jni/$abi/libquickjs.so" > "$target/libquickjs.so"
  for dep in gdx-platform gdx-freetype-platform; do
    unzip -qj "$(gdx "$dep" "-natives-$abi.jar")" '*.so' -d "$target"
  done
done
cp garage.png office.png OFL.txt russo.ttf "$tmp/assets/"
cp -r android/icons "$tmp/assets/"
cat android/compat.js sim.js company.js market.js design.js lab.js game.js > "$tmp/assets/tycoon.js"
aapt2 compile --dir android/res -o "$tmp/resources.zip"
aapt2 link -I "$jar" --manifest android/AndroidManifest.xml -A "$tmp/assets" -o "$tmp/game.apk" "$tmp/resources.zip"
javac --release 8 -classpath "$jar:$tmp/*" -d "$tmp/classes" android/*.java
d8 --lib "$jar" --min-api 26 --output "$tmp" "$tmp"/*.jar "$tmp"/classes/games/mcutycoon/studio/*.class
(cd "$tmp" && zip -qr game.apk classes.dex lib)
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
