# Tasks: 0006 Nutrition today

## 1. Data

- [x] 1.1 `BlockLogDao`: today's button entry query and `@Update`; instrumented tests in `NutritionDaoTest`
- [x] 1.2 `NutritionRepository` + `NutritionRepositoryImpl` (today flow with midnight tick, today's target written once, `adjustButtons` with clamping, `restore`, `setTodayDayType`); Hilt binding; unit tests with a fixed clock
- [x] 1.3 `DayTypePlanner` in `core/domain`, with `DayTypePlannerTest` covering the week-plan scenarios, a day the app wasn't opened on included
- [x] 1.4 `BlockFormat` (½ and one decimal) and `BlockCalculator.estimateKcal` in `core/domain`; unit tests for 0, ½, 1½, 1.6, 1670 and 1430 kcal

## 2. Nutrition today screen

- [x] 2.1 `NutritionViewModel`: one `StateFlow` UI state (loading, loaded, no target, error), events for −/+½/+1, Undo, chip; unit tests (`NutritionTodayViewModelTest`, midnight included)
- [x] 2.2 Composables: day chip, moved-training notice, macro row with pips (striped over goal), estimate, Quick log empty, Logged today (row and empty), FAB; strings in `strings.xml`; theme tokens only (detekt `HardcodedDesignValue`)
- [x] 2.3 Snackbar with Undo for each tap; error snackbar on a failed write
- [x] 2.4 Previews for every composable and state (`@PreviewLightDark`, `@PreviewFontScale` on the row)
- [x] 2.5 Test IDs from design.md
- [x] 2.6 Helper `.maestro/_peak/start-on-nutrition.yaml` (Training 1700, Rest 1500 kcal, then the Nutrition tab; taps the chip once if today shows "Rest day")
- [x] 2.7 Flows `.maestro/nutrition/first-day.yaml`, `log-blocks.yaml`, `minus.yaml`, `over-goal.yaml`, `undo.yaml`, `restart-keeps-blocks.yaml`, `day-type-switch.yaml`; each passes, and fails without the change

## 3. Home card

- [x] 3.1 `HomeViewModel` maps `NutritionRepository.today` to `NutritionToday`; Home's card uses `BlockFormat`; over-goal preview
- [x] 3.2 Flow `.maestro/nutrition/home-card.yaml`
- [x] 3.3 Update `.maestro/shared-ui/bottom-nav-tabs.yaml` for the modified scenarios (Nutrition shows "Blocks today"), in its own commit saying why

## 4. Checks and verification

- [x] 4.1 `./gradlew testDevDebugUnitTest detekt` and the instrumented `NutritionDaoTest` pass (JDK 21)
- [x] 4.2 Verify on Android with the verify-change skill (`prodRelease` on emulator-5554); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).

## Notes

- 2026-12-11: Onboarding's defaults are being redesigned (goal and body-data steps, handled in the design chat). Nothing here depends on them: the app reads saved targets, and the flows set theirs in `start-on-nutrition.yaml`, the only file to update when onboarding changes.
- 2026-12-11: Both decisions are decided (the week plan; one button entry per day) and the scenarios are agreed. The nightly Health Connect check is proposed on TOM-101.
- 2026-12-11: The button entry is the day's quick add with no food (`BlockLogDao.findButtonEntry`). TOM-117 must log saved meals' quick adds so they can't be taken for it (a meal id or source column). Writes go through a small `Transactor` so repository tests run without Room.
- 2026-12-11: `BlockCalculator.estimateKcal` works in whole percent: 100 kcal × 1.15 in doubles is 114.999…, which rounded to 110 instead of 120.
- 2026-12-11: On the emulator a fresh Friday install said "Monday's training moved to today": days before the first use counted as missed. The plan now starts at the first stored target (`DailyTargetDao.observeFirstDate`). New scenario "Days before the app was first used don't count" added, pending the developer's OK.
- 2026-12-11: Home's Nutrition card uses the same pips and macro colours as Nutrition today (striped past the goal), and both screens say "1 block = 25 g" (Tomislav: "follow as much of the design as possible").
- 2026-12-11: Verified on Android at 7205adc: 27/27 flows passed (emulator-5554 and, for no-health-connect, emulator-5556). Report: `.agents/runs/20261211-1536-0006/report.md` (not committed). Advisory: the Add food button covers the end of the Logged today row until the list is scrolled to the end.
