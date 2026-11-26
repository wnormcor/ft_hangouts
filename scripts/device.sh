#!/usr/bin/env bash
# make emulator | make run | make sms
set -euo pipefail

die() { echo "ERROR: $*" >&2; exit 1; }

ADB="$ANDROID_HOME/platform-tools/adb"
APP=com.wnormcor.fthangouts
[ -x "$ADB" ] || die "adb not found, run: make install"

# первое готовое устройство; с аргументом emulator- только эмулятор
online() { "$ADB" devices | awk -v p="^${1:-}" 'NR>1 && $2=="device" && $1~p {print $1; exit}'; }

# виртуальный телефон с теми же параметрами, что на Mac
create_avd() {
  local avdmanager="$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager" abi=x86_64
  case "$(uname -m)" in arm64|aarch64) abi=arm64-v8a ;; esac
  local dir="${ANDROID_AVD_HOME:-$HOME/.android/avd}"
  local cfg="$dir/$AVD.avd/config.ini"
  if [ ! -f "$cfg" ]; then
    [ -d "$ANDROID_HOME/system-images/android-$API/$IMAGE_TAG/$abi" ] || die "system image is missing, run: make install"
    mkdir -p "$dir"
    echo "creating virtual device '$AVD' ($DEVICE, API $API, $IMAGE_TAG)"
    echo no | "$avdmanager" create avd -n "$AVD" -d "$DEVICE" \
      -k "system-images;android-$API;$IMAGE_TAG;$abi" >/dev/null
    [ -f "$cfg" ] || die "the virtual device was not created in $dir"
    # hw.keyboard=yes: можно печатать с клавиатуры компьютера; остальное: экран и память как на Mac
    set_cfg "$cfg" hw.keyboard=yes hw.ramSize=2048 hw.lcd.width=1080 hw.lcd.height=2400 \
      hw.lcd.density=420 skin.name=1080x2400 skin.path=1080x2400 skin.dynamic=yes \
      hw.initialOrientation=portrait showDeviceFrame=yes
  fi
}

# заменяет или добавляет строки ключ=значение в config.ini
set_cfg() {
  local file=$1 pair tmp; shift
  for pair in "$@"; do
    tmp=$(mktemp)
    awk -F= -v k="${pair%%=*}" '{key=$1; gsub(/ /,"",key)} key!=k' "$file" > "$tmp"
    echo "$pair" >> "$tmp"
    cat "$tmp" > "$file"; rm -f "$tmp"
  done
}

start_emulator() {
  local dev pid log="${TMPDIR:-/tmp}/ft_hangouts-emulator-$(id -u).log"
  dev=$(online emulator-)
  if [ -z "$dev" ]; then
    [ -x "$ANDROID_HOME/emulator/emulator" ] || die "emulator is not installed, run: make install"
    create_avd
    echo "starting emulator '$AVD' (log: $log)"
    nohup "$ANDROID_HOME/emulator/emulator" -avd "$AVD" >"$log" 2>&1 &
    pid=$!
    for _ in $(seq 1 100); do
      dev=$(online emulator-); [ -n "$dev" ] && break
      kill -0 "$pid" 2>/dev/null || { tail -n 15 "$log" >&2; die "the emulator exited"; }
      sleep 3
    done
    [ -n "$dev" ] || die "the emulator did not show up in adb"
  fi
  for _ in $(seq 1 100); do
    if [ "$("$ADB" -s "$dev" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; then
      # показывать и экранную клавиатуру, хотя включена физическая
      "$ADB" -s "$dev" shell settings put secure show_ime_with_hard_keyboard 1
      echo "emulator ready: $dev"
      return 0
    fi
    sleep 3
  done
  die "Android did not finish booting"
}

case "${1:-}" in
  emulator)
    start_emulator ;;
  run)
    # ANDROID_SERIAL выбирает устройство, если их несколько
    dev=${ANDROID_SERIAL:-$(online)}
    if [ -z "$dev" ]; then start_emulator; dev=$(online emulator-); fi
    export ANDROID_SERIAL="$dev"
    ./gradlew installDebug
    "$ADB" shell am start -n "$APP/.MainActivity" ;;
  sms)
    dev=$(online emulator-)
    [ -n "$dev" ] || die "no running emulator (make emulator)"
    "$ADB" -s "$dev" emu sms send "${NUM:-5551234}" "${TEXT:-Hello from make}" ;;
  *)
    die "usage: $0 emulator|run|sms" ;;
esac
