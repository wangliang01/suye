#!/usr/bin/env bash
# suye-verify.sh — 素页（SuYe）验证助手
# 通过 adb 驱动 suye_api33 模拟器（或任意在线设备）中的真实 APK。
# 用法：suye-verify.sh <command> [args]（无参数打印用法）
set -u

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../../.." && pwd)"
SDK="${ANDROID_HOME:-${LOCALAPPDATA:-$HOME/AppData/Local}/Android/Sdk}"
ADB="$SDK/platform-tools/adb.exe"
EMULATOR="$SDK/emulator/emulator.exe"
SERIAL="${SUYE_SERIAL:-emulator-5554}"
AVD="${SUYE_AVD:-suye_api33}"
PKG="top.wlv587.suye"
ACTIVITY="$PKG/.MainActivity"
APK="$ROOT/app/build/outputs/apk/debug/app-debug.apk"
EVIDENCE_DIR="$ROOT/verification/evidence"
UI_XML_REMOTE="/sdcard/suye_ui.xml"

# 普通 adb 命令（参数路径按 MSYS 默认规则转换）
a()   { "$ADB" -s "$SERIAL" "$@"; }
# adb shell（设备内路径如 /sdcard/... 不能被 Git Bash 转换）
ash() { MSYS_NO_PATHCONV=1 "$ADB" -s "$SERIAL" shell "$@"; }

cmd_doctor() {
  local fail=0 boot path ver focus shot_bytes avd
  echo "== suye doctor (serial=$SERIAL) =="

  if "$ADB" devices | grep -q "^$SERIAL[[:space:]]*device"; then
    echo "OK   device online: $SERIAL"
  else
    echo "FAIL device: $SERIAL not online — run: suye-verify.sh emulator-start"
    return 1
  fi

  avd=$(ash getprop ro.boot.qemu.avd_name | tr -d '\r')
  echo "INFO avd: ${avd:-unknown}"

  boot=$(ash getprop sys.boot_completed | tr -d '\r')
  if [ "$boot" = "1" ]; then echo "OK   boot_completed=1"; else echo "FAIL boot_completed=${boot:-empty}"; fail=1; fi

  path=$(ash pm path "$PKG" | tr -d '\r')
  if [ -n "$path" ]; then echo "OK   installed: $path"; else echo "FAIL package $PKG not installed — run: suye-verify.sh install"; fail=1; fi

  ver=$(ash dumpsys package "$PKG" | grep -m1 versionName | tr -d '\r' | sed 's/^ *//')
  echo "INFO ${ver:-versionName unknown}"

  focus=$(ash "dumpsys activity activities" | tr -d '\r' | grep -m1 -E "topResumedActivity|ResumedActivity")
  echo "INFO foreground: ${focus:-unknown}"

  shot_bytes=$("$ADB" -s "$SERIAL" exec-out screencap -p | wc -c)
  if [ "$shot_bytes" -gt 1000 ]; then echo "OK   screencap (${shot_bytes} bytes)"; else echo "FAIL screencap empty"; fail=1; fi

  if [ "$fail" = "0" ]; then echo "doctor: PASS"; else echo "doctor: FAIL"; fi
  return "$fail"
}

cmd_emulator_start() {
  if "$ADB" devices | grep -q "^$SERIAL[[:space:]]*device"; then
    echo "device $SERIAL already online"
    return 0
  fi
  echo "starting emulator $AVD (headless, serial $SERIAL)..."
  nohup "$EMULATOR" -avd "$AVD" -no-snapshot -no-boot-anim -no-audio -no-window -gpu swiftshader_indirect >/tmp/suye-emulator.log 2>&1 &
  "$ADB" -s "$SERIAL" wait-for-device
  local i b
  for i in $(seq 1 90); do
    b=$(ash getprop sys.boot_completed | tr -d '\r')
    if [ "$b" = "1" ]; then echo "booted after ~$((i * 2))s"; return 0; fi
    sleep 2
  done
  echo "FAIL: emulator did not reach sys.boot_completed=1 within 180s (log: /tmp/suye-emulator.log)"
  return 1
}

cmd_build() {
  (cd "$ROOT" && ./gradlew :app:assembleDebug --console=plain) || return 1
  ls -l "$APK"
}

cmd_install() {
  [ -f "$APK" ] || { echo "FAIL: APK not found at $APK — run: suye-verify.sh build"; return 1; }
  a install -r "$(cygpath -w "$APK")"
}

cmd_dump_ui() {
  ash uiautomator dump "$UI_XML_REMOTE" >/dev/null 2>&1
  ash cat "$UI_XML_REMOTE"
}

cmd_wait_ui() {
  local text="${1:?usage: wait-ui <text>}"
  local i
  for i in $(seq 1 15); do
    if cmd_dump_ui | grep -qF "text=\"$text\""; then
      echo "UI ready: $text"
      return 0
    fi
    sleep 1
  done
  echo "FAIL: UI text not found after 15s: $text"
  return 1
}

cmd_launch() {
  a shell am start -W -n "$ACTIVITY" || return 1
  cmd_wait_ui "素页"
}

cmd_screenshot() {
  local out="${1:?usage: screenshot <path>}"
  mkdir -p "$(dirname "$out")"
  a exec-out screencap -p > "$out"
  echo "saved $out ($(wc -c < "$out") bytes)"
}

# 从 UI 树 XML 中找第一个含给定属性的节点，点击其 bounds 中心
_tap_node() {
  local attr="$1" value="$2"
  local xml line bounds cx cy
  xml=$(cmd_dump_ui)
  line=$(printf '%s' "$xml" | grep -oE "<node[^>]*${attr}=\"${value}\"[^>]*>" | head -1)
  if [ -z "$line" ]; then
    echo "FAIL: no node with ${attr}=${value}"
    return 1
  fi
  bounds=$(printf '%s' "$line" | grep -oE 'bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' | grep -oE '[0-9]+')
  set -- $bounds
  cx=$(( ($1 + $3) / 2 ))
  cy=$(( ($2 + $4) / 2 ))
  echo "tap ${attr}=${value} at (${cx},${cy})"
  a shell input tap "$cx" "$cy"
}

cmd_tap_id()   { local id="${1:?usage: tap-id <resource-id>}"; _tap_node resource-id "$id"; }
cmd_tap_text() { local t="${1:?usage: tap-text <text>}"; _tap_node text "$t"; }
cmd_tap_desc() { local d="${1:?usage: tap-desc <content-desc>}"; _tap_node content-desc "$d"; }

cmd_toast_text() {
  local t
  t=$(ash "dumpsys notification --noredact" | tr -d '\r' | grep -oE 'TextToastRecord\{[^}]*\}' | grep -oE 'text=[^ ]+' | head -3)
  if [ -n "$t" ]; then
    echo "$t"
  else
    echo "(no toast visible — Toast 只显示约 2 秒，点击后立即运行本命令)"
    return 1
  fi
}

cmd_evidence() {
  local feature="${1:?usage: evidence <feature> <run-id>}"
  local run="${2:?usage: evidence <feature> <run-id>}"
  local dir="$EVIDENCE_DIR/$feature/$run"
  mkdir -p "$dir"
  a exec-out screencap -p > "$dir/screenshot.png"
  cmd_dump_ui > "$dir/ui.xml"
  a logcat -d -t 500 > "$dir/logcat.txt"
  {
    echo "# suye metrics — $(date '+%Y-%m-%d %H:%M:%S')"
    echo "serial=$SERIAL"
    echo "## apk"
    ls -l "$APK" 2>/dev/null || echo "(no apk)"
    echo "## versionName"
    ash dumpsys package "$PKG" | tr -d '\r' | grep -m1 versionName
    echo "## meminfo"
    ash dumpsys meminfo "$PKG" | tr -d '\r' | grep -E "TOTAL"
    echo "## gfxinfo"
    ash dumpsys gfxinfo "$PKG" | tr -d '\r' | grep -E "Total frames rendered|Janky frames|percentile"
  } > "$dir/metrics.txt"
  echo "evidence saved: $dir"
  ls -l "$dir"
}

cmd_cleanup() {
  if "$ADB" devices | grep -q "^$SERIAL[[:space:]]*device"; then
    a emu kill
    local i
    for i in $(seq 1 15); do
      "$ADB" devices | grep -q "^$SERIAL[[:space:]]" || break
      sleep 1
    done
    echo "emulator $SERIAL stopped"
  else
    echo "no device $SERIAL online — nothing to stop"
  fi
  echo "evidence kept at: $EVIDENCE_DIR"
}

usage() {
  cat <<'EOF'
usage: suye-verify.sh <command> [args]

  doctor                       只读健康检查（设备在线/boot/包已安装/前台/截图可用）
  emulator-start               启动 suye_api33 headless 并等待 boot（已在线则跳过）
  build                        ./gradlew :app:assembleDebug
  install                      adb install -r 最新 debug APK
  launch                       am start -W 冷启动 + 等待「素页」UI 就绪
  wait-ui <text>               轮询直到 UI 树出现 text
  dump-ui                      打印当前 UI 树 XML
  screenshot <path>            保存 PNG 截图
  tap-id <resource-id>         按 resource-id 点击节点中心
  tap-text <text>              按 text 点击节点中心
  tap-desc <content-desc>      按 content-desc 点击节点中心
  toast-text                   打印当前 Toast 文本（dumpsys notification）
  evidence <feature> <run-id>  采集截图/UI树/logcat/metrics 到 verification/evidence/
  cleanup                      adb emu kill 关闭本次模拟器；证据保留
EOF
}

case "${1:-}" in
  doctor)         cmd_doctor ;;
  emulator-start) cmd_emulator_start ;;
  build)          cmd_build ;;
  install)        cmd_install ;;
  launch)         cmd_launch ;;
  wait-ui)        shift; cmd_wait_ui "$@" ;;
  dump-ui)        cmd_dump_ui ;;
  screenshot)     shift; cmd_screenshot "$@" ;;
  tap-id)         shift; cmd_tap_id "$@" ;;
  tap-text)       shift; cmd_tap_text "$@" ;;
  tap-desc)       shift; cmd_tap_desc "$@" ;;
  toast-text)     cmd_toast_text ;;
  evidence)       shift; cmd_evidence "$@" ;;
  cleanup)        cmd_cleanup ;;
  *)              usage; exit 2 ;;
esac
