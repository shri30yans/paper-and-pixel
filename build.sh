#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
if [ -n "${JAVA_HOME:-}" ]; then
    export PATH="$JAVA_HOME/bin:$PATH"
elif [ -x "$HOME/Library/Android/jdk/Contents/Home/bin/java" ]; then
    export JAVA_HOME="$HOME/Library/Android/jdk/Contents/Home"
    export PATH="$JAVA_HOME/bin:$PATH"
fi
if [ -n "${ANDROID_HOME:-}" ]; then SDK="$ANDROID_HOME"
elif [ -n "${ANDROID_SDK_ROOT:-}" ]; then SDK="$ANDROID_SDK_ROOT"
elif [ -d "$HOME/Android/sdk" ]; then SDK="$HOME/Android/sdk"
else SDK="$HOME/Library/Android/sdk"
fi
BT="$SDK/build-tools/35.0.0"
PLATFORM="$SDK/platforms/android-36/android.jar"
case "$(uname -s)" in
    Darwin) HOST_TAG=darwin-x86_64 ;;
    Linux) HOST_TAG=linux-x86_64 ;;
    *) echo "Unsupported build host: $(uname -s)" >&2; exit 1 ;;
esac
NDK="$SDK/ndk/27.2.12479018/toolchains/llvm/prebuilt/$HOST_TAG/bin"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$NDK/aarch64-linux-android26-clang"
cargo build --release --target aarch64-linux-android
mkdir -p build/classes build/dex build/apk/lib/arm64-v8a
javac -source 8 -target 8 -Xlint:-options -classpath "$PLATFORM" -d build/classes android/src/com/photonotes/*.java
"$BT/d8" --lib "$PLATFORM" --output build/dex build/classes/com/photonotes/*.class
"$BT/aapt" package -f -M android/AndroidManifest.xml -I "$PLATFORM" -F build/unsigned.apk
cp target/aarch64-linux-android/release/libphoto_notes.so build/apk/lib/arm64-v8a/
cp build/dex/classes.dex build/apk/
(cd build/apk && zip -qr ../unsigned.apk classes.dex lib)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
if [ ! -f build/debug.keystore ]; then keytool -genkeypair -keystore build/debug.keystore -storepass android -keypass android -alias androiddebugkey -dname 'CN=Android Debug' -keyalg RSA -validity 10000 >/dev/null 2>&1; fi
"$BT/apksigner" sign --ks build/debug.keystore --ks-pass pass:android --key-pass pass:android --out build/PdfMaker.apk build/aligned.apk
printf 'Built %s/build/PdfMaker.apk\n' "$PWD"
