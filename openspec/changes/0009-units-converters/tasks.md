# Tasks: 0009 Units: metric and imperial

## 1. Data and logic

- [x] 1.1 `DistanceUnit` (KM, MI) next to `WeightUnit` and `LengthUnit`, and `UnitConverter`: kg ↔ lb, cm ↔ in, inches ↔ feet and inches (inches 0–11), km ↔ mi, with the exact factors; replaces `UnitExtensions.kt`. `UnitConverterTest`, including the 20.0–300.0 kg round trip
- [x] 1.2 `Units(weight, length, distance)`; `UserRepository.units` (a flow; kg, cm and km when there is no user or no distance setting), `setWeightUnit`, `setLengthUnit` (user table) and `setDistanceUnit` (`PeakPreferencesDataSource`, key `distance_unit`). `UserRepositoryImplTest` with a fake DAO, `PeakPreferencesDataSourceTest`. Unit changes go through `UserDao.update`, one transaction, so two quick changes can't overwrite each other
- [x] 1.3 `UnitFormat`: weight, height and distance as text in their units, with the rounding rules (halves up), using the phone's locale. `UnitFormatTest` covers the values in the scenarios

## 2. Screens

- [x] 2.1 Home: `HomeViewModel` reads the units; the weight card shows lb and the climb card mi when set (strings with the unit, not a hard-coded "kg"). `HomeViewModelTest`; lb and mi previews for the cards

## 3. Flows

- [x] 3.1 No new flow: no screen changes the units yet (TOM-114 adds the settings and their flows). Run the Home and shared-ui flows to check Metric is unchanged

## 4. Changelog, checks and verification

- [x] 4.1 Add a line to CHANGELOG.md under Unreleased, for the people who use the app, ending with the ticket ID
- [x] 4.2 Run the project's checks (`./gradlew testDevDebugUnitTest detekt`); they pass
- [x] 4.3 Verify on Android (verify-change skill); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-18: Every scenario is checked by unit tests for now: nothing on screen changes the units until Profile (TOM-114), and flows can't seed Health Connect weights or steps. TOM-114's flows change the units and check Profile.
- 2026-12-18: Tomislav chose three separate settings (weight, height, distance) instead of one Metric or Imperial switch. The API TOM-114 builds on is `Units`, `DistanceUnit`, `UserRepository.units`, `setWeightUnit`, `setLengthUnit`, `setDistanceUnit`, `UnitConverter` and `UnitFormat`; `UnitSystem` and `setUnitSystem` are gone.
- 2026-12-18: The old `UnitExtensions.kt` was unused and is removed. `UnitConverter` and `UnitFormat` live in `core/units/`. `UnitFormat` returns a `UnitText` (string resource and its numbers) that a composable turns into text with `asString()`, so unit labels stay in `strings.xml` (`unit_*`) and can be translated (TOM-138). Heights in feet and inches: `UnitConverter.cmToFeetAndInches` to show, `feetAndInchesToCm` (null for inches outside 0 to 11) to store.
- 2026-12-18: Verified on Android: 36 of 36 flows passed on emulator-5554, 120 unit tests and detekt pass. Report: `.agents/runs/20261218-1256-0009-units/report.md` (not committed; shared on the pull request). All 7 scenarios are manual (unit tests).
