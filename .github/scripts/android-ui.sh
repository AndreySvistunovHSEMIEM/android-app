#!/usr/bin/env bash
set -euo pipefail

adb shell input keyevent KEYCODE_MENU
adb shell settings put global animator_duration_scale 0
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
mkdir -p build/acceptance-screenshots
adb shell am instrument -w ru.orbita.calendar.test/androidx.test.runner.AndroidJUnitRunner > build/acceptance-screenshots/instrumentation.txt || :
cat build/acceptance-screenshots/instrumentation.txt
for name in 01-calendar.png 02-validation.png 03-after-relaunch.png failure.png; do
  if ! adb exec-out run-as ru.orbita.calendar cat "files/$name" > "build/acceptance-screenshots/$name" || [ ! -s "build/acceptance-screenshots/$name" ]; then
    rm -f "build/acceptance-screenshots/$name"
  fi
done
if ! grep -Fq 'OK (2 tests)' build/acceptance-screenshots/instrumentation.txt; then
  adb logcat -d -s AndroidRuntime
  exit 1
fi
for name in 01-calendar.png 02-validation.png 03-after-relaunch.png; do test -s "build/acceptance-screenshots/$name"; done
