# Tasks: 0067 Measurement history with only photos

## 1. Data and logic

- [x] 1.1 `LengthsSummary` says whether there is a history to open, from the body measurements and the photo days; unit
      tests for photos only, measurements only, both, neither and the last photo deleted

## 2. Screens

- [x] 2.1 `MeasurementsCard` shows Measurement history on the empty card too; previews with a photo

## 3. Flows

- [x] 3.1 The flow the VERIFY lines name

## 4. Changelog, checks and verification

- [x] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-178
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558, and the card by hand in dark, large text and Croatian; report under
      `.agents/runs/0067-photo-days-history-button/`

## Notes

- 2026-12-28: no new strings.
- 2026-12-28: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed, 699 unit tests.
- 2026-12-28: flows on emulator-5558, prodRelease at a803cac: 92 of 92 passed at the first run: progress 52, progress-photos 20,
  shared-ui 15, language 4, smoke 1. Not run: food, health-details, import-export, local-data, nutrition, onboarding,
  profile, regimen.
- By hand: the card in dark, at font size 2.0 and in Croatian; nothing cut off.
- Not changed: with only photos, Measurement history's date bar reads "Today" on All, because All counts from the first
  body measurement. The photo days are listed all the same.
- Report: `.agents/runs/0067-photo-days-history-button/report.md` (not committed).
