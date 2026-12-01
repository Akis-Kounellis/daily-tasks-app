#!/bin/bash
# Installs the debug APK on the running emulator, opens demo screens and saves screenshots to ../shots/android.
set -euo pipefail
cd "$(dirname "$0")/.."
OUT=../shots/android; mkdir -p "$OUT"
# The emulator can drop offline briefly after the UI tests; wait until it is back and booted.
timeout 180 adb wait-for-device
timeout 180 adb shell 'while [ "$(getprop sys.boot_completed)" != "1" ]; do sleep 1; done'
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell settings put global sysui_demo_allowed 1 || true
adb shell am broadcast -a com.android.systemui.demo -e command enter >/dev/null || true
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0930 >/dev/null || true
CMP=com.akiskounellis.dailytasks/.MainActivity
shot() {
  local name=$1 night=$2; shift 2
  adb shell cmd uimode night "$night" >/dev/null || true
  adb shell am force-stop com.akiskounellis.dailytasks
  adb shell am start -W -n $CMP "$@" >/dev/null
  sleep 5
  adb exec-out screencap -p > "$OUT/$name.png"
  echo "saved $name"
}
shot 1-welcome   no  --ez demo true --es screen welcome --es theme light
shot 2-today     no  --ez demo true --es screen today --es theme light
shot 3-detail    no  --ez demo true --es screen detail --es theme light
shot 4-new-task  no  --ez demo true --es screen new --es theme light
shot 5-today-dark yes --ez demo true --es screen today --es theme dark
shot 6-detail-dark yes --ez demo true --es screen detail --es theme dark
adb shell pm clear com.akiskounellis.dailytasks >/dev/null
adb shell am start -W -n $CMP >/dev/null; sleep 4
adb exec-out screencap -p > "$OUT/7-fresh-install.png"
adb shell settings put system font_scale 2.0
shot 8-today-largefont no --ez demo true --es screen today --es theme light
shot 9-welcome-largefont no --ez demo true --es screen welcome --es theme light
adb shell settings put system font_scale 1.0
# Tablet-size window (1280 x 800 dp): content stays at most 640 dp wide.
adb shell wm size 2560x1600
adb shell wm density 320
shot 10-today-wide   no --ez demo true --es screen today --es theme light
shot 11-detail-wide  no --ez demo true --es screen detail --es theme light
shot 12-welcome-wide no --ez demo true --es screen welcome --es theme light
shot 13-new-task-wide no --ez demo true --es screen new --es theme light
adb shell wm size reset
adb shell wm density reset
