# 0027 Import from Hevy, with Profile's Your data and Preferences cards

Ticket: [ticket.md](ticket.md) (TOM-150, the import half of TOM-144; export is TOM-151)
Status: agreed (Tomislav, 2026-12-21: scenarios, recommendations and assumptions accepted)

## Why

People who logged their weight, body fat and measurements in Hevy have years of history that
Peak can't see, so Progress starts empty for them. Hevy exports measurements as a CSV file;
Peak should read it, show what it will bring in, and add it without duplicating or quietly
replacing what Peak already has. Profile's Data card also needs a place for import (and later
export), and the review in TOM-143 left Profile's soft tints to this ticket.

## What Changes

- **Profile** (mock-up 01):
  - the Data card becomes two cards: **Your data** (Health Connect, the new **Import and
    export** row "CSV files, from Hevy or another phone", and Back up to Google Drive, still
    Coming soon) and **Preferences** (Units, Language);
  - every row in those two cards starts with a soft tinted circle icon: Health Connect a
    heart in `data.heart`, Import and export arrows in `data.measurements`, Backup a cloud in
    `data.goal`, Units a ruler and Language a translate icon in `data.weight`;
  - the header avatar becomes a circle in `data.weight.soft` with `onSoft` initials;
  - the title stays "Profile and settings"; Goals, Nutrition and About don't change.
- **Import and export** screen (mock-up 02, Import card only), opened from the new row: "Bring
  your history into Peak from a CSV file.", a **From Hevy** row ("Weight, body fat and
  measurements") and a note that imported days show on Progress like any weigh-in or
  measurement. From Hevy opens Android's file picker.
- **Import from Hevy** screen, after a file is picked:
  - **Preview** (mock-ups 03, 04): the file card (name, days, first and last day, Change);
    In this file, a tinted pill per kind with its count (Weight as weigh-ins; Body fat, Waist,
    Chest, Arms, Thighs as days; a muted "Measurements · none" without circumferences); a
    note that neck, shoulders, hips, forearms and calves aren't in Peak; Arms and thighs with Left,
    Right or Average each (Average first), only when the file has bicep or thigh values;
    Days Peak already has, with its count and Keep Peak's (first) or Overwrite with Hevy's;
    Also save to Health Connect, a switch that is on at first, only when Peak may write weight
    or body fat; and **Import N days**. Nothing is saved before Import.
  - **Done** (mock-up 05): "N days imported" with the first and last day, each kind with its
    count, the days skipped because Peak had them, "Also saved to Health Connect." when the
    switch was on, **See it on Progress** (Progress on the All range) and **Done** (back to
    Import and export).
  - **Wrong file** (mock-up 06): "Peak can't read this file" with **Choose another file**;
    nothing is imported.
- Imported weigh-ins, body fat and lengths show on Progress like any other entry.

## Out of Scope

- Export and importing Peak's own files (TOM-151): no Export card, no "From a Peak export" row.
- Hevy's workout export (it is recognised only to say it's the wrong file).
- Separate left and right values in Peak.
- Neck, shoulders, forearms, abdomen and calves.
- Undoing a whole import.
- Soft tints on Home, onboarding and the other screens (TOM-146, TOM-148), and radii (TOM-149):
  only the icon circles, pills and avatar circle this ticket names.

## Capabilities

### New Capabilities

- `import-export`: the Import and export screen and Import from Hevy (preview, saving rules,
  done and wrong-file states). Code in `ui/importexport/` and `core/data/importexport/`; flows
  in `.maestro/import-export/`.

### Modified Capabilities

- `profile`: the Data card becomes Your data and Preferences, with tinted row icons and the
  soft avatar; the overview scenario and the Health Connect row requirement name the new card.

## Impact

- **Screens:** Profile (changed), Import and export (new), Import from Hevy (new). Progress
  gains a way to be opened on the All range.
- **Navigation:** two new routes on top of Profile, in the Home tab like Profile.
- **Data on the device:** no schema change and no migration. Imported values are rows in the
  existing `measurement` table: Peak's own (`sourceApp` null) when they also go to Health
  Connect, `sourceApp = "com.hevy"` otherwise. Nothing else is stored; the picked file is read
  once and not kept or copied.
- **Permissions:** none new. The file picker (`ACTION_OPEN_DOCUMENT`) grants read access to the
  one file picked, without a storage permission. Writing to Health Connect uses the
  `WRITE_WEIGHT` and `WRITE_BODY_FAT` permissions already declared. Google Play's Data safety
  form already covers weight and body fat; nothing leaves the phone.
- **Libraries:** none. A small CSV reader of our own (quoted fields, BOM, CRLF).
- **Flows:** a fixture script, `.maestro/import-export/push-fixtures.sh`, writes made-up CSV
  files to the emulator's Download folder with `adb push`, because Maestro can't put a file
  on the device. It must run before the import flows. Never Tomislav's own export.

## Decisions

### Where import lives

- Options: a row in Profile that opens its own screen; a button on Progress.
- Decided: a row in Profile, Import and export, that opens its own screen (Tomislav,
  2026-12-21).

### Days Peak already has

- Options: always keep Peak's; always overwrite; let the person choose.
- Decided: the person chooses Keep Peak's (selected at first) or Overwrite with Hevy's
  (Tomislav, 2026-12-21). Per day and kind: nothing that day, insert; Peak's own entry, skip
  or update its value; another app's entry from Health Connect, skip or insert timed one
  minute after it, so Progress shows Hevy's.

### Health Connect

- Options: never write imports to Health Connect; always; a switch.
- Decided: a switch, on at first, shown only when Peak may write; no new permission
  (Tomislav, 2026-12-21). Only weight and body fat go to Health Connect.

### Arms and thighs

- Options: left; right; average; the person picks.
- Decided: Left, Right or Average for each, Average selected at first (Tomislav, 2026-12-21).

### Hips

Hevy has `hips_cm`, Peak's table has HIPS and the ticket lists a Hips pill, but Progress shows
only Waist, Chest, Arms and Thighs (`BODY_LENGTH_TYPES`) and the New measurement sheet has no
Hips field. Imported hips would be stored but never shown.

- Options:
  1. Leave hips out for now: no Hips pill, and the note names hips with neck, shoulders,
     forearms and calves. A later ticket that adds Hips to Progress also adds it to the import.
  2. Import hips and show the Hips pill; they stay invisible until Progress gets a Hips row
     (a follow-up ticket).
  3. Add a Hips row to Progress and a Hips field to the New measurement sheet in this change.
- Recommended: 1, because the preview then promises only what the person will see, and
  Progress and its sheet stay out of this change. Option 3 is a Progress change and belongs in
  its own ticket.
- Means: the note's English and Croatian name hips; `hips_cm` is read but not saved.
- Decided: 1, leave hips out and name them in the note (Tomislav, 2026-12-21).

## Assumptions

- **What counts as a day.** A file's day is a row with at least one value Peak keeps. The
  Import button's N is the days where at least one value will be saved under the chosen
  option; Done's "skipped" is the days with values where none was saved because Peak had
  them. A day whose weight is skipped but whose body fat is new counts as imported.
- **Days Peak already has** counts days where Peak has a value of a kind the file also has
  that day (any source), after the arms and thighs picks. The card is hidden when the count is
  0, and Overwrite then changes nothing.
- **Earlier Hevy imports** (`sourceApp = "com.hevy"`) count as Peak's own for the saving rules:
  Keep keeps them, Overwrite updates their value; they are never added again. Importing the
  same file twice with Overwrite leaves one entry per day and kind (a unit test checks it).
  Decided by Tomislav, 2026-12-21.
- **Overwriting a Peak entry with the switch off.** Peak's own entries always stay in step with
  Health Connect (change 0023). Overwriting one that is already there updates its Health
  Connect copy too, whatever the switch says; the switch decides only for new entries.
  Otherwise the next sync would put the old value back.
- **No write access, so no switch:** imports are saved as `com.hevy` and stay in Peak, also
  after Peak is later connected.
- **Health Connect write fails** after the import (best effort): the entries stay in Peak
  unlinked and the next sync pushes them. Done then says "Saved in Peak. Health Connect gets
  them at the next sync." instead of "Also saved to Health Connect."
- **Rows that can't be read** (a bad date) are skipped; the preview says how many ("2 rows
  couldn't be read and are left out.") only when there are some.
- **A Hevy file with no value Peak keeps** (only neck, calves, …) shows "Nothing to import"
  with Choose another file, like a wrong file.
- **Wrong files:** Hevy's workout export (it has `exercise_title`) gets "This looks like Hevy's
  workout export. Peak needs the measurements export, measurement_data.csv. Nothing was
  imported." Any other file gets "Peak needs Hevy's measurements export, measurement_data.csv.
  Nothing was imported."
- **Values out of Peak's ranges** (weight 30–300 kg, body fat 3–60 %, lengths as in the New
  measurement sheet) count as unreadable cells, so an export with a typo can't put 900 kg on
  the chart.
- **Several rows for the same day** in the file: the last one in the file wins.
- **Future days** in the file (a phone with a wrong clock) are left out, as Peak can't save
  measurements for a future day.
- **Cancelling the picker** leaves the person where they were (Import and export, or the
  preview they had). Back from the preview returns to Import and export and saves nothing.
- **Importing** shows a progress indicator on the button and keeps the screen from being left
  half-way; a Room failure shows the Import screen's error with Try again, and nothing is
  saved (one transaction).
- **Flows run with Health Connect denied** (`permissions: { all: deny }`) except the Health
  Connect scenario, so the switch is hidden and their runs never write to the emulator's
  Health Connect.
- **Croatian** "body fat" stays "Masno tkivo", as on Progress and the New measurement sheet,
  though the 0012 glossary says "postotak masti" (Tomislav, 2026-12-21).

## Open Questions

- emulator-5554's Health Connect is broken since 2026-12-21 (`launchApp` doesn't grant its
  permissions). The scenario "Also save to Health Connect" and Profile's overview (which checks
  "Connected") can't pass until it is fixed; Tomislav decides whether to wipe the emulator or
  make a new AVD before verification.
