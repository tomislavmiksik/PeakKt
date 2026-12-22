#!/usr/bin/env bash
# Writes the made-up CSV files the import-export flows pick (change 0027, TOM-150) and copies
# them to the emulator's Download folder. Maestro can't put a file on the device, so run this
# before those flows:
#   .maestro/import-export/push-fixtures.sh            (emulator-5554)
#   ANDROID_SERIAL=emulator-5556 .maestro/import-export/push-fixtures.sh
# Dates count back from today, so the files always end today. Every value is made up; never put
# a real export here.
set -euo pipefail

serial="${ANDROID_SERIAL:-emulator-5554}"
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT

header="date,weight_kg,fat_percent,neck_cm,shoulder_cm,chest_cm,left_bicep_cm,right_bicep_cm,left_forearm_cm,right_forearm_cm,abdomen_cm,waist_cm,hips_cm,left_thigh_cm,right_thigh_cm,left_calf_cm,right_calf_cm"

# Hevy's date, "28 Mar 2024, 00:00", for N days ago (macOS and GNU date).
hevy_date() {
  local n="$1" day
  if date -v-1d >/dev/null 2>&1; then
    day="$(LC_ALL=C date -v-"${n}"d '+%d %b %Y')"
  else
    day="$(LC_ALL=C date -d "-${n} days" '+%d %b %Y')"
  fi
  echo "\"${day#0}, 00:00\""
}

# hevy-measurements.csv: 10 days ending today, 91.0 kg on the 9 earlier days and 90.0 kg today,
# body fat 18.0, 17.8 and 17.5 % on 8, 4 and 1 days ago, no circumferences, and one row whose
# date can't be read.
{
  echo "$header"
  for n in 0 1 2 3 4 5 6 7 8 9; do
    kg="91.0"; fat=""
    [ "$n" = 0 ] && kg="90.0"
    [ "$n" = 8 ] && fat="18.0"
    [ "$n" = 4 ] && fat="17.8"
    [ "$n" = 1 ] && fat="17.5"
    echo "$(hevy_date "$n"),$kg,$fat,,,,,,,,,,,,,,"
  done
  echo "\"not a date\",90.0,,,,,,,,,,,,,,,"
} > "$out/hevy-measurements.csv"

# hevy-arms-thighs.csv: one row today, biceps 36 and 38 cm, thighs 60 and 62 cm, neck 40 cm.
{
  echo "$header"
  echo "$(hevy_date 0),,,40,,,36,38,,,,,,60,62,,"
} > "$out/hevy-arms-thighs.csv"

# hevy-workouts.csv: a made-up Hevy workout export, the wrong file.
{
  echo "title,start_time,end_time,description,exercise_title,superset_id,exercise_notes,set_index,set_type,weight_kg,reps,distance_km,duration_seconds,rpe"
  echo "Push day,$(hevy_date 1),$(hevy_date 1),,Bench Press (Barbell),,,0,normal,80,5,,,"
  echo "Push day,$(hevy_date 1),$(hevy_date 1),,Bench Press (Barbell),,,1,normal,80,5,,,"
} > "$out/hevy-workouts.csv"

# Every adb call gets a time limit, so a stuck device can't hold the emulator lock.
adb_limited() { perl -e 'alarm 60; exec @ARGV' adb "$@"; }

for file in hevy-measurements.csv hevy-arms-thighs.csv hevy-workouts.csv; do
  adb_limited -s "$serial" push "$out/$file" "/sdcard/Download/$file" >/dev/null
  # So the file picker lists it right away.
  adb_limited -s "$serial" shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE \
    -d "file:///sdcard/Download/$file" >/dev/null 2>&1 || true
done
echo "Pushed 3 fixtures to $serial:/sdcard/Download/"
