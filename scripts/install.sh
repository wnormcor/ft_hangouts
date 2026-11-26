#!/usr/bin/env bash
# make install: скачивает только то, чего не хватает. Повторный запуск безопасен.
set -euo pipefail

CLT_ZIP=commandlinetools-linux-15859902_latest.zip
CLT_SHA256=4e4c464f145a7512b57d088ac6c278c03c9eea610886b35a5e0804e74eedf583
JDK_URL=https://api.adoptium.net/v3/binary/latest/21/ga/linux/x64/jdk/hotspot/normal/eclipse

die() { echo "ERROR: $*" >&2; exit 1; }
fetch() { curl -fL --retry 3 -# -o "$2" "$1"; }

OS=$(uname -s)
case "$(uname -m)" in
  x86_64) ABI=x86_64 ;;
  arm64|aarch64) ABI=arm64-v8a ;;
  *) die "unsupported CPU: $(uname -m)" ;;
esac

# эмулятор нужен, только если он сможет работать (на Linux для этого нужен KVM)
EMULATOR=${EMULATOR:-1}
if [ "$OS" = Linux ] && [ "$EMULATOR" = 1 ] && ! { [ -r /dev/kvm ] && [ -w /dev/kvm ]; }; then
  echo "warning: /dev/kvm is not usable, skipping the emulator (use a phone)"
  EMULATOR=0
fi

SDKMANAGER="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"

if [ "$OS" = Linux ]; then
  for tool in curl unzip tar sha256sum; do
    command -v "$tool" >/dev/null || die "'$tool' is not installed"
  done
  [ "$ABI" = x86_64 ] || die "the Linux downloads here are x86_64 only"
  mkdir -p "$GOINFRE"
  tmp=$(mktemp -d "$GOINFRE/tmp.XXXXXX")
  trap 'rm -rf "$tmp"' EXIT

  # JDK: подходит системный с javac версии 17-25, иначе ставим локальный JDK 21
  javac="${JAVA_HOME:+$JAVA_HOME/bin/}javac"
  ver=$("$javac" -version 2>/dev/null | sed -n 's/^javac \([0-9]*\).*/\1/p' || true)
  if [ -n "$ver" ] && [ "$ver" -ge 17 ] && [ "$ver" -le 25 ]; then
    echo "ok: JDK $ver"
  else
    echo "downloading JDK 21..."
    fetch "$JDK_URL" "$tmp/jdk.tar.gz"
    rm -rf "$GOINFRE/jdk" && mkdir -p "$GOINFRE/jdk"
    tar -xzf "$tmp/jdk.tar.gz" -C "$GOINFRE/jdk" --strip-components=1
    export JAVA_HOME="$GOINFRE/jdk"
  fi

  if [ ! -x "$SDKMANAGER" ]; then
    echo "downloading Android command-line tools..."
    fetch "https://dl.google.com/android/repository/$CLT_ZIP" "$tmp/clt.zip"
    echo "$CLT_SHA256  $tmp/clt.zip" | sha256sum -c --quiet || die "checksum mismatch"
    unzip -q "$tmp/clt.zip" -d "$tmp"
    mkdir -p "$ANDROID_HOME/cmdline-tools"
    rm -rf "$ANDROID_HOME/cmdline-tools/latest"
    mv "$tmp/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
  fi
fi

# собираем список недостающих пакетов
missing=()
need() { [ -e "$ANDROID_HOME/$2" ] || missing+=("$1"); }
need "platform-tools"                    "platform-tools/adb"
need "platforms;android-$COMPILE_API"    "platforms/android-$COMPILE_API/android.jar"
need "build-tools;$BUILD_TOOLS"          "build-tools/$BUILD_TOOLS/aapt"
if [ "$EMULATOR" = 1 ]; then
  need "emulator" "emulator/emulator"
  need "system-images;android-$API;$IMAGE_TAG;$ABI" "system-images/android-$API/$IMAGE_TAG/$ABI/system.img"
fi

if [ ${#missing[@]} -eq 0 ]; then
  echo "ok: all Android packages are installed in $ANDROID_HOME"
else
  [ -x "$SDKMANAGER" ] || die "sdkmanager not found (macOS: Android Studio > SDK Manager > SDK Tools > Command-line Tools)"
  echo "to install: ${missing[*]}"
  echo "Read the Android licenses and answer y to accept them:"
  "$SDKMANAGER" --licenses
  "$SDKMANAGER" "${missing[@]}"
fi
echo "done. Next: make run"
