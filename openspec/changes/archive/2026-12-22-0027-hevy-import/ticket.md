# Ticket

Source: https://linear.app/tomislav/issue/TOM-150/import-from-hevy-with-profiles-your-data-and-preferences-cards
(TOM-150, sub-issue of TOM-144; copied 2026-12-21. Linked issues are written as their IDs.)

# Import from Hevy, with Profile's Your data and Preferences cards

The import half of TOM-144. Tomislav approved the design on 2026-12-21. Mock-ups 01 to 06 (light and dark) are attached.

## Profile (mock-up 01)

* The Data card splits in two:
  * **Your data**: Health Connect, the new **Import and export** row ("CSV files, from Hevy or another phone") and Backup (still Coming soon).
  * **Preferences**: Units and Language.
* Every row in both cards starts with a soft tinted circle icon:
  * Health Connect: a heart, in `data.heart`.
  * Import and export: arrows, in `data.measurements`.
  * Backup: a cloud, in `data.goal`.
  * Units: a ruler, in `data.weight`.
  * Language: a translate icon, in `data.weight`.
* The avatar becomes a circle in `data.weight.soft` / `onSoft`.
* Goals, Nutrition and About stay as they are.
* TOM-143 leaves Profile out because this ticket reworks it.
* The screen's title stays "Profile and settings".

## Import and export screen (mock-up 02, Import card only)

* Opened from the Import and export row in Profile.
* The Import card reads "Bring your history into Peak from a CSV file."
* It has a **From Hevy** row ("Weight, body fat and measurements") and a note that imported days show on Progress like any weigh-in.
* The Export card and "From a Peak export" come in the export sub-issue.
* From Hevy opens Android's file picker (`OpenDocument`), which needs no storage permission.

## Import from Hevy

**Preview (mock-ups 03 and 04).** Nothing is saved until the person taps Import. The preview shows:

* **File card:** the file's name, its number of days, its first and last day, and **Change** to pick another file.
* **In this file:** a tinted pill for each kind that has values, with its count:
  * Weight, as weigh-ins.
  * Body fat, Waist, Chest, Hips, Arms and Thighs, as days.
  * A muted "Measurements · none" when the file has no circumferences.
* **A note** that neck, shoulders, forearms and calves aren't in Peak.
* **Arms and thighs:** only when the file has bicep or thigh values. The person picks **Left**, **Right** or **Average** for each, with Average selected at first.
* **Days Peak already has:** the count of days where the file and Peak both have the same kind. The person picks **Keep Peak's** (selected at first) or **Overwrite with Hevy's**.
* **Also save to Health Connect:** a switch, on at first. It shows only when Peak may write weight and body fat.
* **The button:** **Import N days**, where N is the days that will change.

**Done (mock-up 05)** shows:

* "N days imported", with the first and last day.
* Each kind with its count.
* The days skipped because Peak already had them.
* "Also saved to Health Connect", when the switch was on.
* **See it on Progress**, which opens Progress with the All range.
* **Done**, which goes back to Import and export.

**Wrong file (mock-up 06).** Picking, for example, `workout_data.csv` shows "Peak can't read this file" and **Choose another file**. Nothing is imported.

## Decisions (Tomislav, 2026-12-21)

* **Where import lives:** a row in Profile that opens its own screen.
* **Days Peak already has:** the person chooses between Keep Peak's (the default) and Overwrite with Hevy's.
* **Health Connect:** a switch that is on at first. No new permission is needed, because `WRITE_WEIGHT` and `WRITE_BODY_FAT` are already declared.
* **Arms and thighs:** Left, Right or Average for each, with Average as the default.

## Out of scope

* Export and Peak's own files: the export sub-issue.
* Hevy's workout export.
* Separate left and right values in Peak.
* Neck, shoulders, forearms, abdomen and calves.
* Undoing a whole import.

>>> Agent notes

**Design work done so far.** This is not committed. It is in `~/Developer/PeakKt-tom144`, on branch `tomislavmiksik/tom-144-import-and-export-with-csv-files-hevy`, which is based on the TOM-104 branch tip because it needs `DataColors.soft`.

* Mock-ups are rendered by `app/src/test/.../mockup/ImportExportMockupTest.kt` and the `MOCKUP-ONLY` lines in `app/build.gradle.kts`. Never commit either.

**Parsing**

* A header counts as Hevy's when it has `date` and `weight_kg` and only Hevy's 17 column names, in any order.
* Dates look like `"28 Mar 2024, 00:00"`. Parse them with `Locale.ENGLISH` and ignore the time.
* Empty cells, `0` and unreadable values mean nothing was logged. Rows that can't be read are skipped and counted.
* Weight is in kg and lengths in cm, whatever Peak's units.
* Column mapping:
  * `weight_kg` → weight, `fat_percent` → body fat.
  * `waist_cm`, `chest_cm`, `hips_cm` → waist, chest, hips. Peak has HIPS too.
  * Bicep and thigh columns → arms and thighs, by the person's pick.
* Use a small CSV reader of our own: quoted fields, BOM, CRLF. No library.

**Saving**

This applies per day and kind, against everything Room has that day.

| Peak has that day | Keep Peak's | Overwrite with Hevy's |
| -- | -- | -- |
| Nothing | Insert | Insert |
| Peak's own entry (`sourceApp` null) | Skip | Update its value |
| Another app's entry from Health Connect | Skip | Insert, timed 1 minute after it |

* New entries are timed at noon of their day.
* **With Health Connect on:** save them as Peak's own (`sourceApp` null). The existing push of unlinked entries writes them with Peak's `clientRecordId` for that day and kind, so a second import never duplicates them. Only weight and body fat go to Health Connect.
* **With Health Connect off:** save them with `sourceApp = "com.hevy"`. `getUnlinked` never pushes them, and the merge never deletes them, because it only removes linked entries.
* Do all of it in one Room transaction, and push afterwards, best effort.

**Flows.** Maestro can't put a file on the device. Add `.maestro/import-export/push-fixtures.sh`, which writes made-up fixtures with dates counted back from today and copies them to `/sdcard/Download/` with `adb push`:

* `hevy-measurements.csv`: 10 days ending today, today 90.0 kg, body fat on 3 days.
* `hevy-arms-thighs.csv`: biceps 36/38 and thighs 60/62.
* `hevy-workouts.csv`.

Never commit Tomislav's own `~/Downloads/measurement_data.csv`. His file has 205 weigh-ins and 33 days of body fat, and no circumferences.

**Scenarios drafted for the spec**

1. Import and export opens from Profile, and Back returns.
2. The preview counts what's in the file.
3. A wrong file imports nothing.
4. Imported weigh-ins show on Progress.
5. Keep Peak's leaves a day Peak already has.
6. Overwrite with Hevy's replaces it.
7. Left, Right or Average for arms and thighs.
8. Also save to Health Connect writes the weigh-ins there. The Health Connect data screen is checked manually.

Also update Profile's overview flow for Your data and Preferences.

>>>
