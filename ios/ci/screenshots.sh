#!/bin/bash
# Builds the debug app, runs it in the iOS Simulator with demo data and saves screenshots to ../shots/ios.
set -euo pipefail
cd "$(dirname "$0")/.."
SIM=$(xcrun simctl list devices available | grep -E "iPhone [0-9]+ Pro Max" | tail -1 | sed -E 's/^ *(iPhone [^(]+) \(.*/\1/' | xargs)
echo "Simulator: $SIM"
xcodebuild -project DailyTasks.xcodeproj -scheme DailyTasks -configuration Debug \
  -destination "platform=iOS Simulator,name=$SIM" -derivedDataPath build CODE_SIGNING_ALLOWED=NO build -quiet
APP=build/Build/Products/Debug-iphonesimulator/DailyTasks.app
xcrun simctl boot "$SIM" || true
xcrun simctl bootstatus "$SIM" -b
xcrun simctl status_bar booted override --time 9:41 --batteryState charged --batteryLevel 100 --cellularBars 4 --wifiBars 3 || true
xcrun simctl install booted "$APP"
# Skip the keyboard's first-use tips so they don't cover the New Task sheet.
xcrun simctl spawn booted defaults write com.apple.keyboard.preferences DidShowContinuousPathIntroduction -bool true || true
xcrun simctl spawn booted defaults write com.apple.keyboard.preferences DidShowGestureKeyboardIntroduction -bool true || true
OUT=../shots/ios; mkdir -p "$OUT"
BID=com.akiskounellis.dailytasks
shot() {
  local name=$1 appearance=$2; shift 2
  xcrun simctl ui booted appearance "$appearance"
  xcrun simctl terminate booted $BID 2>/dev/null || true
  xcrun simctl launch booted $BID "$@" >/dev/null
  sleep 8
  xcrun simctl io booted screenshot "$OUT/$name.png" >/dev/null
  echo "saved $name"
}
shot 1-welcome        light -onboarded NO -themePreference light
shot 2-today          light -demo -onboarded YES -themePreference light
shot 3-detail         light -demo -onboarded YES -themePreference light -openDetail
shot 4-new-task       light -demo -onboarded YES -themePreference light -openNew
shot 5-today-dark     dark  -demo -onboarded YES -themePreference dark
shot 6-detail-dark    dark  -demo -onboarded YES -themePreference dark -openDetail
shot 7-empty          light -onboarded YES -themePreference light
shot 8-today-largetext light -demo -onboarded YES -themePreference light -UIPreferredContentSizeCategoryName UICTContentSizeCategoryAccessibilityL
