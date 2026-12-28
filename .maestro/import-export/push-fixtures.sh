#!/usr/bin/env bash
# Writes the made-up CSV files the import-export flows (changes 0027 and 0033, TOM-150 and
# TOM-151), the progress/advice-*.yaml flows (changes 0034 and 0068, TOM-102 and TOM-161) and the profile/measured-*.yaml
# flows (change 0041, TOM-157) pick, and copies them to the emulator's Download folder. Maestro can't put a file on the device, so run this before
# those flows:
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

# Peak's ISO date, "2026-12-22", for N days ago (macOS and GNU date).
iso_date() {
  local n="$1"
  if date -v-1d >/dev/null 2>&1; then
    date -v-"${n}"d '+%Y-%m-%d'
  else
    date -d "-${n} days" '+%Y-%m-%d'
  fi
}

# peak-measurements.csv (TOM-151): a Peak export, 5 days ending today, 91.0 kg on the 4 earlier
# days and 90.0 kg today, body fat 18.0 % two days ago, waist 84.0 cm today.
{
  echo "date,weight_kg,body_fat_percent,waist_cm,chest_cm,hips_cm,arms_cm,thighs_cm"
  for n in 4 3 2 1 0; do
    kg="91.0"; fat=""; waist=""
    [ "$n" = 0 ] && kg="90.0" && waist="84.0"
    [ "$n" = 2 ] && fat="18.0"
    echo "$(iso_date "$n"),$kg,$fat,$waist,,,,"
  done
} > "$out/peak-measurements.csv"

# peak-food-log.csv (TOM-151): a Peak export. Yesterday 200 g of a built-in chicken and a
# made-up soup that isn't a Peak food; today 250 g of the chicken (300 kcal) and a quick add
# (450 kcal), so Nutrition today reads 750 kcal.
chicken='"Chicken, breast, boneless, skinless, raw"'
{
  echo "date,time,food,grams,kcal,protein_g,carbs_g,fat_g"
  echo "$(iso_date 1),08:00,$chicken,200,240,45,0,5"
  echo "$(iso_date 1),13:00,\"Soup, homemade, with beans\",300,210,12,30,5"
  echo "$(iso_date 0),08:00,$chicken,250,300,56,0,7"
  echo "$(iso_date 0),19:00,,,450,30,50,14"
} > "$out/peak-food-log.csv"

# peak-weights-*.csv (TOM-102): Peak exports with weigh-ins only, for Progress's weekly advice.
# Onboarding saves today's 94.1 kg, so they start yesterday: 94.1 kg on days 1 to 6 (this week),
# then ${2} kg from day 7 on ${3} days (last week), then ${4} kg from day 14 on 7 days, if given.
weights_file() {
  local name="$1" last_week="$2" last_week_days="$3" week_before="${4:-}" n
  {
    echo "date,weight_kg,body_fat_percent,waist_cm,chest_cm,hips_cm,arms_cm,thighs_cm"
    for n in 1 2 3 4 5 6; do echo "$(iso_date "$n"),94.1,,,,,,"; done
    for ((n = 7; n < 7 + last_week_days; n++)); do echo "$(iso_date "$n"),$last_week,,,,,,"; done
    if [ -n "$week_before" ]; then
      for n in 14 15 16 17 18 19 20; do echo "$(iso_date "$n"),$week_before,,,,,,"; done
    fi
  } > "$out/peak-weights-$name.csv"
}
weights_file on-track 94.7 7           # 0.6 % lost this week
weights_file fast 95.5 7               # 1.5 %
weights_file slow 94.3 7 94.5          # 0.2 % in both weeks
weights_file few 95.5 3                # 1.5 %, from 3 weigh-ins last week
weights_file one-slow 94.3 7 95.2      # 0.2 % this week, 0.9 % the week before
# For the goals Maintain and Gain (change 0068, TOM-161).
weights_file losing 94.7 7 95.2        # 0.6 % and 0.5 % lost
weights_file gaining 93.5 7 92.9       # 0.6 % gained in both weeks
weights_file on-pace 93.8 7            # 0.3 % gained this week, about 0.25 kg

# measured-*.csv (TOM-157): Peak exports of made-up food and weigh-ins, both up to yesterday, for
# the maintenance Peak measures. Onboarding saves today's 94.1 kg, and today never counts.
# Food is one quick add a day.
food_file() { # name, days, kcal, and the kcal of every third day (default: the same)
  local name="$1" days="$2" kcal="$3" third="${4:-$3}" n eaten
  {
    echo "date,time,food,grams,kcal,protein_g,carbs_g,fat_g"
    for ((n = 1; n <= days; n++)); do
      eaten="$kcal"; [ $((n % 3)) = 0 ] && eaten="$third"
      echo "$(iso_date "$n"),12:00,,,$eaten,30,50,14"
    done
  } > "$out/measured-food-$name.csv"
}
food_file 35-days 35 2000
food_file 21-days 21 2000
food_file gaps 35 2000 300             # every third day only a breakfast

# A weight for each week, this week's first (days 1 to 7, then 8 to 14, …).
weekly_weights_file() {
  local name="$1" n week=0 kg; shift
  {
    echo "date,weight_kg,body_fat_percent,waist_cm,chest_cm,hips_cm,arms_cm,thighs_cm"
    for kg in "$@"; do
      for n in 1 2 3 4 5 6 7; do echo "$(iso_date $((week * 7 + n))),$kg,,,,,,"; done
      week=$((week + 1))
    done
  } > "$out/measured-weights-$name.csv"
}
weekly_weights_file 35-days 94.1 94.6 95.1 95.6 96.1   # 0.5 kg lost a week
weekly_weights_file 21-days 94.1 94.4 94.7             # 0.3 kg lost a week

# Every adb call gets a time limit, so a stuck device can't hold the emulator lock.
adb_limited() { perl -e 'alarm 60; exec @ARGV' adb "$@"; }

# The measured and advice files first: the picker lists the newest on top.
files="measured-food-35-days.csv measured-food-21-days.csv measured-food-gaps.csv \
  measured-weights-35-days.csv measured-weights-21-days.csv peak-weights-on-track.csv peak-weights-fast.csv peak-weights-slow.csv peak-weights-few.csv \
  peak-weights-one-slow.csv peak-weights-losing.csv peak-weights-gaining.csv peak-weights-on-pace.csv \
  hevy-measurements.csv hevy-arms-thighs.csv hevy-workouts.csv peak-measurements.csv peak-food-log.csv"
for file in $files; do
  adb_limited -s "$serial" push "$out/$file" "/sdcard/Download/$file" >/dev/null
  # So the file picker lists it right away.
  adb_limited -s "$serial" shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE \
    -d "file:///sdcard/Download/$file" >/dev/null 2>&1 || true
done
echo "Pushed $(echo $files | wc -w | tr -d ' ') fixtures to $serial:/sdcard/Download/"
