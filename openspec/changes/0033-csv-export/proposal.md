# 0033 Export to CSV files, and import Peak's own files back

Ticket: [ticket.md](ticket.md) (TOM-151, the export half of TOM-144; import from Hevy was TOM-150,
change 0027)
Status: agreed (design approved by Tomislav on 2026-12-21; scenarios and the open points below
decided by the agent under Tomislav's standing instruction (2026-12-22))

## Why

Peak keeps everything on the phone, with no backup yet. People want a copy of their weigh-ins,
measurements and food log that they can keep, open in a spreadsheet, or carry to another phone.
Change 0027 added Import and export with import from Hevy; this change adds the export half and
lets Peak read its own files back through the same preview and summary.

## What Changes

- **Import and export** (mock-ups 02, 07, 08):
  - the Import card gets a second row, **From a Peak export** ("A file you exported from Peak, on
    this phone or another"), which opens Android's file picker;
  - a new **Export** card under Import: "Save your data as CSV files to keep, or to open in a
    spreadsheet.", "last <date>" on its title line after the first export, two tiles to tick,
    both ticked at first: **Measurements** ("Weight, body fat, waist, chest, hips, arms, thighs ·
    N days") and **Food log** ("Everything you logged, with grams and macros · N days"); a ticked
    tile has its soft tint (`data.measurements`, `data.carbs`) and a filled check, an unticked one
    an outline and an empty circle; a pill button **Export 2 files** / **Export 1 file**, disabled
    ("Export") when nothing is ticked; and the line "Opens Android's share menu: save to Files or
    Drive, or send it.";
  - a kind with nothing logged shows a muted tile "Nothing logged yet" that can't be ticked;
  - a **What's in the files** card, when there is something to export, lists each file's name
    and columns.
- **Export** writes one file per ticked kind and opens Android's share menu with them:
  `peak-measurements-<yyyy-MM-dd>.csv` (one row per day) and `peak-food-log-<yyyy-MM-dd>.csv`
  (one row per entry), in the format in the ticket and design.md. The day of the export is kept,
  and the card then reads "last <today>".
- **Import a Peak export** (same screen as Import from Hevy, its title "Import a Peak export"):
  - a Peak measurements file shows the same preview, Days Peak already has, Health Connect switch
    and Done as a Hevy file, without the Arms and thighs card (Peak keeps one value) and without
    the note on what Hevy has that Peak doesn't;
  - a Peak food log shows the file card, In this file (Foods and Quick adds with their counts),
    Days Peak already has (days with any entry) with Keep Peak's or Overwrite with the file's,
    and Import N days; Done shows the days, the counts, the skipped days, **See it on Nutrition**
    and Done;
  - any other file: "Peak can't read this file" with Choose another file.
- On a day Peak already has, Overwrite with the file's replaces that day's whole food log with the
  file's entries.

## Out of Scope

- Photos and settings, date ranges, scheduled exports, Google Drive backup (ticket).
- Saved meals, the regimen and day types, and the daily targets: only the food log's entries.
- Hips on Progress: Peak's hips values are exported, but reading `hips_cm` back stays out, as in
  change 0027 (Progress doesn't show hips).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `import-export`: the Import and export screen gains From a Peak export and the Export card;
  new requirements for exporting and for importing Peak's own files.

## Impact

- **Screens:** Import and export (changed), Import from Hevy (also shows a Peak file; title by
  source), Nutrition opened from the food log's Done.
- **Navigation:** the import route gets the file's source (Hevy or Peak).
- **Data on the device:** no schema change. One new DataStore key, the day of the last export.
  Export files are written to the app's cache (`cacheDir/export/`, emptied before each export);
  nothing else is kept. Imported measurements are rows in `measurement` as in 0027 (with Health
  Connect off they get `sourceApp = "dev.coralforge.peak.csv"`); imported food entries are rows in
  `block_log`, linked to a food in Peak's `food` table when the name matches.
- **Permissions:** none new. Sharing uses a `FileProvider` (`androidx.core`, already a dependency)
  that grants the receiving app read access to the files for that share only. The file picker
  needs no permission (0027). Google Play's Data safety form: data leaves the phone only when the
  person shares the files themselves, which Play doesn't count as collection or sharing by the
  app; no change to the form.
- **Libraries:** none.
- **Flows:** `push-fixtures.sh` also writes `peak-measurements.csv` and `peak-food-log.csv`
  (made-up values). Android's share menu is a system screen: the flows check that it opens with
  Peak's files; what the files hold is covered by unit tests of the writer and a round trip
  (written, then read back) — see the scenarios.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22) unless marked otherwise.

### File format and sharing

- Decided by Tomislav (2026-12-21): one file per kind, shared together; no combined file, no ZIP;
  the columns in the ticket.

### Checking the share menu

- Options: 1) a flow taps Export and checks Android's share menu opens, file contents in unit
  tests; 2) a flow saves the files through the share menu to Files and reads them back with adb;
  3) everything manual.
- Decided: 1. The share menu's layout belongs to Android and differs between versions; saving
  through it would make the flows depend on another app. The writer's output, the file names and
  the round trip are unit tested.

### Food names that don't match

- Options: 1) quick add with the row's kcal and macros (ticket); 2) make a custom food from the
  row's values per 100 g.
- Decided: 1, as the ticket says. A row links to a food in Peak's own `food` table with exactly
  the same name, else to a built-in USDA food with exactly the same English name (copied into
  Peak's table, as logging it would); otherwise it is a quick add. Nutrition keeps one quick-add
  entry a day (its −, +½, +1 buttons change it), so a day's quick adds and unmatched foods are
  added up into that one entry, with the file's kcal.

### Imported measurements with Health Connect off

- Decided: saved with `sourceApp = "dev.coralforge.peak.csv"`, treated like Hevy's imports in
  0027 (never pushed, never deleted by the merge, matched and updated on a second import).

### When "last <date>" changes

- Decided: when the share menu opens with the files. Android doesn't tell an app whether the
  person then saved or sent them.

### Where the food log's Done leads

- Decided: **See it on Nutrition** opens the Nutrition tab (today), like See it on Progress.

## Assumptions

- **Values written:** `Locale.ROOT`, a dot for decimals, no thousands separator. Measurements with
  one or two decimals (`90.0`, `17.25`); food values with up to two decimals (`300`, `12.5`).
  Dates ISO (`2026-12-22`), times `HH:mm` in the phone's time zone.
- **Measurements file:** one row per day with any measurement, oldest first; per day and kind the
  day's latest entry from any source (Peak's, Health Connect's, imports), the rule of
  `WeightTrend.dailyValues`. Empty cells for kinds without a value. N days on the tile is the same
  count.
- **Food log file:** one row per entry, oldest first. A quick add (the buttons' entry) has food
  and grams empty; a food entry whose food was deleted keeps its grams and has food empty. N days
  on the tile is the days with any entry.
- **Quoting:** fields with a comma, a quote or a line break are quoted, quotes doubled. Files are
  UTF-8 without a BOM, LF line ends.
- **Recognising a file:** by its header, any column order, ignoring case. A measurements file has
  `date` and at least one value column and only the eight known columns; a food log has `date` and
  `kcal` and only its eight columns. Anything else: "Peak can't read this file".
- **Reading values:** as Hevy's (0027): empty, unreadable or out-of-range measurement cells are
  nothing logged; a row whose date can't be read is skipped and counted; future days are left out.
  A food row needs a readable `kcal` (0 to 10,000); empty macros read as 0, grams 0.1 to 10,000 or
  empty, a missing or unreadable time reads as noon.
- **Days Peak already has (food log):** days in the file where Peak has any entry. Keep Peak's
  skips those days whole; Overwrite deletes the day's entries and saves the file's. Days without
  entries are always imported. A day whose target isn't stored yet stores the plan's, as logging
  does.
- **Several files at once:** the picker picks one file; the two exported files are imported one
  after the other.
- **Croatian file names and columns:** the files' names and columns stay English in every
  language, so Peak can read them back.

## Open Questions

None.
