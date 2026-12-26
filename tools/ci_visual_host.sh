#!/usr/bin/env bash
# Disposable API 30 host; explicit lack-of-KVM status instead of fabricated results.
set -euo pipefail
mkdir -p studio-visual
if [ ! -c /dev/kvm ]; then
  printf 'NOT TESTED: runner has no KVM device\n' | tee studio-visual/status.txt
  exit 0
fi
if [ ! -w /dev/kvm ]; then
  sudo chown "$(id -u):$(id -g)" /dev/kvm
fi
sdkmanager --sdk_root="$ANDROID_HOME" --install emulator "system-images;android-30;google_apis;x86_64"
echo no | avdmanager --silent create avd --force --name aqua-api30 --package "system-images;android-30;google_apis;x86_64"
"$ANDROID_HOME/emulator/emulator" -avd aqua-api30 -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect -no-snapshot -accel on >studio-visual/emulator.log 2>&1 &
emulator_pid=$!
adb="$ANDROID_HOME/platform-tools/adb"
trap '"$adb" logcat -d > studio-visual/logcat.txt 2>&1 || true; kill "$emulator_pid" 2>/dev/null || true' EXIT
timeout 360 "$adb" wait-for-device
for i in $(seq 1 120); do
  if [ "$("$adb" shell getprop sys.boot_completed | tr -d '\r')" = "1" ]; then break; fi
  sleep 3
done
test "$("$adb" shell getprop sys.boot_completed | tr -d '\r')" = 1
"$adb" shell input keyevent 82
"$adb" install -r app/build/outputs/apk/debug/app-debug.apk
"$adb" install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
set +e
timeout 600 "$adb" shell am instrument -w -r com.aqua.clockwidgets.test/androidx.test.runner.AndroidJUnitRunner | tee studio-visual/instrumentation.txt
instrument_status=${PIPESTATUS[0]}
set -e
for width in 68 144 145 296; do
  "$adb" exec-out run-as com.aqua.clockwidgets cat "cache/sheet-$width.png" >"studio-visual/sheet-$width.png" || rm -f "studio-visual/sheet-$width.png"
done
"$adb" shell am start -n com.aqua.clockwidgets/.MainActivity
sleep 8
"$adb" exec-out screencap -p > studio-visual/home.png
if [ "$instrument_status" = 0 ] && grep -Eq 'OK \([0-9]+ tests?\)' studio-visual/instrumentation.txt && ! grep -qi 'FAILURES!!!' studio-visual/instrumentation.txt; then
  printf 'PASS: API 30 instrumentation; visual inspection still required\n' | tee studio-visual/status.txt
else
  printf 'FAIL: API 30 instrumentation; inspect logs\n' | tee studio-visual/status.txt
  exit 1
fi
