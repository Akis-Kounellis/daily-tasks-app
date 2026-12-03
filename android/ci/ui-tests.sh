#!/bin/bash
# Runs the instrumented UI tests (androidTest) on the running emulator and pulls their screenshots to ../shots/android-ui.
# Exits non-zero if any test fails; the screenshots taken so far are still pulled.
set -uo pipefail
cd "$(dirname "$0")/.."
OUT=../shots/android-ui; mkdir -p "$OUT"
PKG=com.akiskounellis.dailytasks
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell settings put global sysui_demo_allowed 1 || true
adb shell am broadcast -a com.android.systemui.demo -e command enter >/dev/null || true
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0930 >/dev/null || true
adb shell rm -rf /sdcard/Android/data/$PKG/files/ui-screens /sdcard/Android/data/$PKG/files/capture-readiness.txt || true
adb shell am instrument -w $PKG.test/androidx.test.runner.AndroidJUnitRunner | tee "$OUT/instrument.txt"
adb pull /sdcard/Android/data/$PKG/files/ui-screens/. "$OUT/" || true
# On-screen readiness of captures taken with TestSupport.screenshotOnceOnScreen, printed so it is in the job log.
# Kept outside ui-screens, so it isn't among the captures the quality gate checks.
echo "Capture readiness:"; adb shell cat /sdcard/Android/data/$PKG/files/capture-readiness.txt 2>/dev/null || echo "(none recorded)"
echo "Status bar timing:"; cat "$OUT/status-bar-timing.txt" 2>/dev/null || echo "(none recorded)"
ls "$OUT"
grep -q "^OK (" "$OUT/instrument.txt"
