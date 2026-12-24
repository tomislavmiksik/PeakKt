#!/usr/bin/env bash
# Builds the test-only app that puts made-up records into Health Connect (TOM-155), and installs it on
# the emulator. Peak itself can't write steps, sleep, heart rate or calories, and must not ask to. Run it once
# before the flows in .maestro/health-details; the first of them lets the app write, on Health Connect's own
# screen (_peak/seed-health.yaml):
#   tools/health-seeder/install.sh            (emulator-5554)
#   ANDROID_SERIAL=emulator-5558 tools/health-seeder/install.sh
# It also lets Peak read Health Connect, when Peak is installed: launchApp doesn't on every emulator.
# Only for emulators, never someone's phone.
set -euo pipefail

serial="${ANDROID_SERIAL:-emulator-5554}"
case "$serial" in emulator-*) ;; *) echo "Not an emulator: $serial" >&2; exit 1 ;; esac
here="$(cd "$(dirname "$0")" && pwd)"
# Every adb call gets a time limit, so a stuck device can't hold the emulator lock.
adb_limited() { perl -e 'alarm 60; exec @ARGV' adb -s "$serial" "$@"; }

"$here/../../gradlew" -p "$here" assembleDebug
adb_limited install -r "$here/build/outputs/apk/debug/health-seeder-debug.apk"
peak=dev.coralforge.peak
if adb_limited shell pm path "$peak" >/dev/null; then
  adb_limited shell dumpsys package "$peak" | grep -oE 'android\.permission\.health\.[A-Z_]+' | sort -u |
    while read -r permission; do adb_limited shell pm grant "$peak" "$permission" </dev/null; done
fi
echo "Installed on $serial"
