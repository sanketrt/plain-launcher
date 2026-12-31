#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME="${JAVA_HOME_21:-$HOME/tools/jdk-21.0.13.1+2}"
export PATH="$JAVA_HOME/bin:$PATH"
sdk="${ANDROID_SDK:-$HOME/tools/android-sdk}"
tools="$sdk/build-tools/android-16"
api="$sdk/platforms/android-36/android.jar"
out=build
rm -rf "$out"
mkdir -p "$out"/{classes,test,dex}
javac -J-Xmx256m --release 17 -d "$out/test" src/com/sanketrt/plain/{Match,Tally,Art,Palette,ClockText,Slots}.java test/*.java
java -Xmx128m -cp "$out/test" com.sanketrt.plain.PlainTest
java -Xmx128m -cp "$out/test" com.sanketrt.plain.ClockTextTest
"$tools/aapt2" compile --dir res -o "$out/res.zip"
IFS=. read -r major minor patch < VERSION
"$tools/aapt2" link --version-code $((major*10000+minor*100+patch)) --version-name "$major.$minor.$patch" -o "$out/unsigned.apk" -I "$api" --manifest AndroidManifest.xml --min-sdk-version 31 --target-sdk-version 35 "$out/res.zip"
javac -J-Xmx512m -Xlint:all,-deprecation,-options,-this-escape,-serial --release 17 -classpath "$api" -d "$out/classes" src/com/sanketrt/plain/*.java
jar -J-Xmx128m --create --file "$out/classes.jar" -C "$out/classes" .
"$tools/d8" -JXmx768m --release --min-api 31 --lib "$api" --output "$out/dex" "$out/classes.jar"
(cd "$out/dex" && zip -q ../unsigned.apk classes.dex)
"$tools/zipalign" -f 4 "$out/unsigned.apk" "$out/aligned.apk"
keydir="${PLAIN_KEY_DIR:-$HOME/.config/plain-launcher}"
mkdir -p "$keydir"
chmod 700 "$keydir"
if [[ ! -f "$keydir/key.jks" ]]; then
    (umask 077
    od -An -N32 -tx1 /dev/urandom | tr -d ' \n' > "$keydir/password"
    keytool -J-Xmx256m -genkeypair -keystore "$keydir/key.jks" -alias plain -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=Plain' -storepass:file "$keydir/password")
fi
"$tools/apksigner" -JXmx256m sign --ks "$keydir/key.jks" --ks-key-alias plain --ks-pass "file:$keydir/password" --out "$out/plain.apk" "$out/aligned.apk"
echo "$PWD/$out/plain.apk"
