#!/usr/bin/env bash
# Runs on the emulator: installs the game, plays it with real taps,
# restarts the process to prove the score survives, and keeps the evidence.
set -uo pipefail

APP=out/debug/app-debug.apk
TEST=out/androidTest/debug/app-debug-androidTest.apk

adb install -r "$APP" || exit 1
adb install -r "$TEST" || exit 1

mkdir -p shots

adb shell am instrument -w -e class com.moaz.kalemat.WordGameTest \
  com.moaz.kalemat.test/androidx.test.runner.AndroidJUnitRunner > run1.txt 2>&1
echo "----- WordGameTest -----"
cat run1.txt

adb shell am force-stop com.moaz.kalemat
sleep 2

adb shell am instrument -w -e class com.moaz.kalemat.PersistenceTest \
  com.moaz.kalemat.test/androidx.test.runner.AndroidJUnitRunner > run2.txt 2>&1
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
