# Tasks: 0067 Measurement history with only photos

## 1. Data and logic

- [ ] 1.1 `LengthsSummary` says whether there is a history to open, from the body measurements and the photo days; unit
      tests for photos only, measurements only, both, neither and the last photo deleted

## 2. Screens

- [ ] 2.1 `MeasurementsCard` shows Measurement history on the empty card too; previews with a photo

## 3. Flows

- [ ] 3.1 The flow the VERIFY lines name

## 4. Changelog, checks and verification

- [ ] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-178
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [ ] 4.3 Flows on emulator-5558, and the card by hand in dark, large text and Croatian; report under
      `.agents/runs/0067-photo-days-history-button/`

## Notes

- 2026-12-28: no new strings.
