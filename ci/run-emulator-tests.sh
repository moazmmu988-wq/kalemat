#!/usr/bin/env bash
# Runs on the emulator: installs the game, plays it with real taps,
# restarts the process to prove the score survives, and keeps the evidence.
set -uo pipefail

APP=out/debug/app-debug.apk
TEST=out/androidTest/debug/app-debug-androidTest.apk

adb install -r "$APP" || exit 1
adb install -r "$TEST" || exit 1

mkdir -p shots

run_class () {
  local cls="$1" out="$2" clear="$3"
  local attempt=1
  while [ $attempt -le 3 ]; do
    adb shell am instrument -w -e class "$cls" \
      com.moaz.kalemat.test/androidx.test.runner.AndroidJUnitRunner > "$out" 2>&1
    if grep -q 'OK (1 test)' "$out"; then
      return 0
    fi
    echo "attempt $attempt for $cls did not pass; restarting the app and retrying"
    cat "$out"
    adb shell am force-stop com.moaz.kalemat
    if [ "$clear" = "1" ]; then
      adb shell pm clear com.moaz.kalemat > /dev/null 2>&1 || true
    fi
    sleep 8
    attempt=$((attempt + 1))
  done
  return 1
}

run_class com.moaz.kalemat.WordGameTest run1.txt 1
echo "----- WordGameTest -----"
cat run1.txt

adb shell am force-stop com.moaz.kalemat
sleep 2

run_class com.moaz.kalemat.PersistenceTest run2.txt 0
echo "----- PersistenceTest (after force-stop) -----"
cat run2.txt

adb pull /sdcard/Android/data/com.moaz.kalemat/files/shots ./shots || true
adb logcat -d > logcat.txt || true

FAIL=0
grep -q 'OK (1 test)' run1.txt || { echo "FAILED: the game test did not pass"; FAIL=1; }
grep -q 'OK (1 test)' run2.txt || { echo "FAILED: the persistence test did not pass"; FAIL=1; }
if grep -E 'FATAL EXCEPTION|ANR in com.moaz.kalemat' logcat.txt; then
  echo "FAILED: crash or ANR in logcat"
  FAIL=1
fi

echo "----- screenshots -----"
ls -l shots || true

exit $FAIL
