# Ticket

Source: https://linear.app/tomislav/issue/TOM-151/export-to-csv-files-and-import-peaks-own-files-back
(TOM-151, the export half of TOM-144; builds on TOM-150, change 0027. Copied 2026-12-22.)

# Export to CSV files, and import Peak's own files back

Design approved by Tomislav on 2026-12-21 (mock-ups 02, 07 and 08).

## Export card

Sits under Import. "Save your data as CSV files to keep, or to open in a spreadsheet." After the
first export it also shows "last <date>". Two tiles to tick, both ticked at first:

- Measurements "Weight, body fat, waist, chest, hips, arms, thighs · 205 days"
- Food log "Everything you logged, with grams and macros · 48 days"

Ticked tile: its soft tint (`data.measurements`, `data.carbs`) and a filled check; unticked:
outline and empty circle. One pill button "Export 2 files" / "Export 1 file" opens Android's share
menu with the files. With nothing logged both tiles say "Nothing logged yet" and Export is
disabled. A "What's in the files" card lists each file's name and columns.

## Files

- `peak-measurements-<yyyy-MM-dd>.csv`, one row per day, columns `date, weight_kg,
  body_fat_percent, waist_cm, chest_cm, hips_cm, arms_cm, thighs_cm`; ISO dates; always kg and cm.
- `peak-food-log-<yyyy-MM-dd>.csv`, one row per entry, columns `date, time, food, grams, kcal,
  protein_g, carbs_g, fat_g`; quick adds leave food and grams empty.

## From a Peak export

A second row in the Import card, "A file you exported from Peak, on this phone or another"; same
preview and summary as Hevy's, for either file. For the food log, "Days Peak already has" means
days with any entry; Overwrite replaces that day's entries.

## Decisions (Tomislav, 2026-12-21)

One file per kind, shared together, no combined file, no ZIP; the format above.

## Out of scope

Photos and settings, date ranges, scheduled exports, Google Drive backup.

>>> Agent notes

- Write to `cacheDir/export/`, emptied before each export; share via FileProvider
  (`${applicationId}.export`, `res/xml/export_paths.xml`), `ACTION_SEND_MULTIPLE` or
  `ACTION_SEND`, type `text/csv`, `FLAG_GRANT_READ_URI_PERMISSION`, in a chooser. No new
  permission or library (FileProvider is androidx.core).
- Keep the day of the last export in DataStore.
- Write values with `Locale.ROOT`; per day and kind, the day's latest entry (same rule as
  `WeightTrend.dailyValues`). Quote fields containing a comma or quote.
- Recognise either file by its header, any column order.
- Food rows link to a catalogue food with the exact same name; otherwise a quick add with the
  same kcal and macros.
- Fixtures: add `peak-measurements.csv` and `peak-food-log.csv` to `push-fixtures.sh` (made-up
  values).

Scenarios drafted:

1. Exporting both shares two files and the card then reads "last <today>".
2. Unticking one leaves "Export 1 file", unticking both disables Export.
3. Nothing logged: Export disabled.
4. A Peak measurements file comes back in lb: 90.0 kg reads 198.4 lb.
5. A Peak food log comes back on Nutrition with Tracking set to Calories and macros: 300 + 450 kcal.

>>>
