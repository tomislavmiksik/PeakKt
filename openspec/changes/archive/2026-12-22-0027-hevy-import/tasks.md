# Tasks: 0027 Import from Hevy, with Profile's Your data and Preferences cards

<!-- Groups follow the commit order (implement-change skill): data, screens, flows, then the
     changelog and checks. -->

## 1. Data and logic

- [x] 1.1 `core/data/importexport/CsvReader.kt` with unit tests (quotes, doubled quotes, BOM, CRLF, empty lines)
- [x] 1.2 `HevyMeasurementsParser.kt` with unit tests (Hevy header in any order, workout header, other files, dates, empty/0/bad/out-of-range cells, unreadable rows, duplicate and future days)
- [x] 1.3 `HevyImportPlanner.kt` with unit tests for every cell of the saving table, earlier `com.hevy` rows, day counts and the arms and thighs picks
- [x] 1.4 `MeasurementDao` range query and `MeasurementRepository.importHevy` (one transaction, best-effort push, Written/Refused) with repository tests against fakes
- [x] 1.5 `ProgressRangeRequests` and its use in `ProgressViewModel`, with a ViewModel test

## 2. Screens

- [x] 2.1 Profile: Your data and Preferences cards, tinted row icons, soft avatar, Import and export row; previews light/dark/font scale updated
- [x] 2.2 Import and export screen with the file picker and its previews
- [x] 2.3 Import from Hevy screen and ViewModel (Reading, Preview, Importing, Done, CantRead, SaveFailed), previews for each state, test IDs from design.md
- [x] 2.4 Routes in `MainNavigation.kt` and `MainScreen`; See it on Progress opens the All range
- [x] 2.5 Strings in `values` and `values-hr` (plurals with one/few/other); list them for Tomislav's review under Notes

## 3. Flows

- [x] 3.1 `.maestro/import-export/push-fixtures.sh` (made-up values only) and `.maestro/_peak/pick-download-file.yaml`; AGENTS.md Flows line on running the script first
- [x] 3.2 `open-from-profile.yaml`, `hevy-preview.yaml`, `hevy-wrong-file.yaml`, `hevy-import-progress.yaml`
- [x] 3.3 `hevy-keep-peak.yaml`, `hevy-overwrite.yaml`, `hevy-arms-thighs.yaml`, `hevy-health-connect.yaml`
- [x] 3.4 Update `.maestro/profile/overview.yaml` for Your data and Preferences

## 4. Changelog, checks and verification

- [x] 4.1 Add a line to CHANGELOG.md under Unreleased (Added), ending with TOM-150
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` on JDK 21 passes; `./gradlew --stop`
- [x] 4.3 Verify on emulator-5554 under the shared lock (verify-change skill), after Tomislav decides how to fix its Health Connect; link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-21: Spec written by the TOM-150 agent; waiting for Tomislav on the scenarios and the
  Hips decision. Mock-up code in `~/Developer/PeakKt-tom144` is reference only, never copied.
  Never use `~/Downloads/measurement_data.csv`.
- 2026-12-21: Tomislav agreed to the scenarios and the recommendations: Hips left out (named in
  the note), earlier `com.hevy` rows matched and never added again (unit test), "Masno tkivo".
- 2026-12-21: Corrected the GIVEN data of "The preview counts what's in the file", "A wrong
  file imports nothing", "Imported weigh-ins show on Progress" and "Also save to Health
  Connect": onboarding saves About you's weigh-in (94.1 kg today) as Peak's own, so a fresh
  install already has today and Keep Peak's imports 9 of the fixture's 10 days. Scenario names
  and what they check are unchanged; the numbers follow the app. Fixture weights are 91.0 kg
  on the 9 earlier days and 90.0 kg today.
- 2026-12-22: Built and verified. Checks after the rebase on origin/main 6156bb7: 366 unit
  tests, detekt and lint pass. Flows on emulator-5554: all 110 (not tagged `no-health-connect`)
  passed across the full run and its reruns; `profile/health-connect-missing` not run (needs
  emulator-5556). `hevy-health-connect` left its data in Health Connect, which changed later
  onboarding flows; with Tomislav's OK the data was deleted and the flow now deletes it when it
  ends (`_peak/delete-health-connect-data.yaml`). The real Hevy export's header matches the 17
  columns (checked once on the emulator, never committed). Report:
  `.agents/runs/0027-hevy-import/report.md` (not committed).
- 2026-12-22: New strings for Tomislav's review (English and Croatian):

| Key | English | Croatian |
|---|---|---|
| `profile_your_data` | Your data | Tvoji podaci |
| `profile_preferences` | Preferences | Postavke |
| `profile_import_export` | Import and export | Uvoz i izvoz |
| `profile_import_export_sub` | CSV files, from Hevy or another phone | CSV datoteke, iz Hevyja ili s drugog mobitela |
| `import_export_title` | Import and export | Uvoz i izvoz |
| `import_export_import` | Import | Uvoz |
| `import_export_import_body` | Bring your history into Peak from a CSV file. | Prenesi svoju povijest u Peak iz CSV datoteke. |
| `import_export_hevy` | From Hevy | Iz Hevyja |
| `import_export_hevy_sub` | Weight, body fat and measurements | Težina, masno tkivo i mjere |
| `import_export_note` | Days imported from Hevy show up on Progress like any weigh-in or measurement. | Dani uvezeni iz Hevyja vide se na Napretku kao svako vaganje ili mjerenje. |
| `hevy_title` | Import from Hevy | Uvoz iz Hevyja |
| `hevy_change` | Change | Promijeni |
| `hevy_in_file` | In this file | U ovoj datoteci |
| `hevy_kind_weight` | Weight | Težina |
| `hevy_kind_body_fat` | Body fat | Masno tkivo |
| `hevy_kind_waist` | Waist | Struk |
| `hevy_kind_chest` | Chest | Prsa |
| `hevy_kind_arms` | Arms | Ruke |
| `hevy_kind_thighs` | Thighs | Bedra |
| `hevy_kind_measurements` | Measurements | Mjere |
| `hevy_none` | none | nema |
| `hevy_left_out_note` | Neck, shoulders, hips, forearms and calves aren’t in Peak yet, so they stay out. | Vrat, ramena, bokovi, podlaktice i listovi još nisu u Peaku pa ostaju izvan. |
| `hevy_limbs_title` | Arms and thighs | Ruke i bedra |
| `hevy_limbs_body` | Hevy keeps left and right. Peak keeps one value for each. | Hevy bilježi lijevu i desnu stranu. Peak čuva jednu vrijednost za svaku mjeru. |
| `hevy_left` | Left | Lijevo |
| `hevy_right` | Right | Desno |
| `hevy_average` | Average | Prosjek |
| `hevy_existing_title` | Days Peak already has | Dani koje Peak već ima |
| `hevy_existing_body` | On these days Peak already has a value, from Health Connect or typed in. | Za ove dane Peak već ima vrijednost, iz Health Connecta ili upisanu. |
| `hevy_keep_peak` | Keep Peak’s | Zadrži Peakove |
| `hevy_overwrite` | Overwrite with Hevy’s | Zamijeni Hevyjevima |
| `hevy_health_connect` | Also save to Health Connect | Spremi i u Health Connect |
| `hevy_health_connect_sub` | Weigh-ins and body fat, so other apps see them too | Vaganja i masno tkivo, da ih vide i druge aplikacije |
| `hevy_import_nothing` | Nothing new to import | Nema ničeg novog za uvoz |
| `hevy_save_failed` | Couldn’t save the import. Nothing was changed. | Uvoz nije spremljen. Ništa nije promijenjeno. |
| `hevy_try_again` | Try again | Pokušaj ponovno |
| `hevy_skipped` | Skipped | Preskočeno |
| `hevy_done_health_connect` | Also saved to Health Connect. | Spremljeno i u Health Connect. |
| `hevy_done_health_connect_later` | Saved in Peak. Health Connect gets them at the next sync. | Spremljeno u Peaku. Health Connect ih dobiva pri sljedećoj sinkronizaciji. |
| `hevy_see_progress` | See it on Progress | Pogledaj na Napretku |
| `hevy_done` | Done | Gotovo |
| `hevy_not_measurements` | Not a measurement file | Nije datoteka s mjerama |
| `hevy_cant_read_title` | Peak can’t read this file | Peak ne može pročitati ovu datoteku |
| `hevy_cant_read_workouts` | This looks like Hevy’s workout export. Peak needs the measurements export, measurement_data.csv. Nothing was imported. | Ovo izgleda kao Hevyjev izvoz treninga. Peaku treba izvoz mjera, measurement_data.csv. Ništa nije uvezeno. |
| `hevy_cant_read_other` | Peak needs Hevy’s measurements export, measurement_data.csv. Nothing was imported. | Peaku treba Hevyjev izvoz mjera, measurement_data.csv. Ništa nije uvezeno. |
| `hevy_nothing_title` | Nothing to import | Nema ničega za uvoz |
| `hevy_nothing_body` | This file has no weight, body fat or measurements Peak keeps. Nothing was imported. | Ova datoteka nema težinu, masno tkivo ni mjere koje Peak čuva. Ništa nije uvezeno. |
| `hevy_choose_another` | Choose another file | Odaberi drugu datoteku |
| `hevy_file_days` | one: %1$d day · %2$s – %3$s / other: %1$d days · %2$s – %3$s | one: %1$d dan · %2$s – %3$s / few: %1$d dana · %2$s – %3$s / other: %1$d dana · %2$s – %3$s |
| `hevy_weigh_ins` | one: %d weigh-in / other: %d weigh-ins | one: %d vaganje / few: %d vaganja / other: %d vaganja |
| `hevy_days` | one: %d day / other: %d days | one: %d dan / few: %d dana / other: %d dana |
| `hevy_unreadable` | one: %d row couldn’t be read and is left out. / other: %d rows couldn’t be read and are left out. | one: %d redak nije čitljiv pa je izostavljen. / few: %d retka nisu čitljiva pa su izostavljena. / other: %d redaka nije čitljivo pa su izostavljeni. |
| `hevy_import_days` | one: Import %d day / other: Import %d days | one: Uvezi %d dan / few: Uvezi %d dana / other: Uvezi %d dana |
| `hevy_done_title` | one: %d day imported / other: %d days imported | one: Uvezen %d dan / few: Uvezena %d dana / other: Uvezeno %d dana |
| `hevy_skipped_days` | one: %d day Peak had / other: %d days Peak had | one: %d dan koji je Peak imao / few: %d dana koja je Peak imao / other: %d dana koje je Peak imao |

