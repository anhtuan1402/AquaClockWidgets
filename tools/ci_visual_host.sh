#!/usr/bin/env bash
# Disposable API 30 host. Bound all adb operations, including the shutdown trap.
set -euo pipefail
mkdir -p studio-visual
if [ ! -c /dev/kvm ]; then
  echo 'NOT TESTED: runner has no KVM device' | tee studio-visual/status.txt
  exit 1
fi
if [ ! -w /dev/kvm ]; then sudo chown "$(id -u):$(id -g)" /dev/kvm; fi
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
image='system-images;android-30;google_apis;x86_64'
timeout 240 sdkmanager --sdk_root="$ANDROID_HOME" --install emulator "$image"
timeout 40 avdmanager --silent create avd --force --name aqua-api30 --device pixel_5 --package "$image" <<<no
adb start-server
emulator -avd aqua-api30 -no-window -no-audio -no-boot-anim -gpu software -no-snapshot -accel on -cores 2 -memory 2048 >studio-visual/emulator.log 2>&1 &
emulator_pid=$!
trap 'timeout 10 adb logcat -d >studio-visual/logcat.txt 2>&1 || true; kill "$emulator_pid" 2>/dev/null || true' EXIT
for i in $(seq 1 90); do
  if ! kill -0 "$emulator_pid"; then tail -80 studio-visual/emulator.log; exit 1; fi
  if timeout 4 adb shell getprop sys.boot_completed | tr -d '\r' | grep -qx 1; then break; fi
  sleep 2
done
timeout 10 adb shell getprop sys.boot_completed | tr -d '\r' | grep -qx 1
timeout 10 adb shell input keyevent 82
timeout 60 adb install -r app/build/outputs/apk/debug/app-debug.apk
timeout 60 adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
package=com.aqua.clockwidgets
timeout 15 adb shell am start -W -n "$package/.MainActivity"
sleep 6
timeout 15 adb exec-out screencap -p >studio-visual/home.png
run_tests() {
  local name=$1
  timeout 300 adb shell am instrument -w -e class "$2" "$package.test/androidx.test.runner.AndroidJUnitRunner" | tee "studio-visual/$name.txt"
  grep -Eq 'OK \([0-9]+ tests?\)' "studio-visual/$name.txt"
}
run_tests digital "$package.DigitalSheetTest"
timeout 20 adb exec-out run-as "$package" cat cache/digital.png >studio-visual/digital.png
run_tests gallery "$package.SheetTest"
for width in 68 144 145 296; do
  timeout 25 adb exec-out run-as "$package" cat "cache/sheet-$width.png" >"studio-visual/sheet-$width.png"
done
run_tests regression "$package.HostTest,$package.LifecycleOptionsTest,$package.StorageTest"
echo 'PASS: API 30 instrumentation; visual inspection still required' | tee studio-visual/status.txt
