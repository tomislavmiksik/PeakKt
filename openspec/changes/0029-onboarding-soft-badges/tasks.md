# Tasks: 0029 Onboarding: soft Health Connect badges and a calmer calculator error

## 1. Tokens and logic

- [x] 1.1 `errorSoftDark` (#332B28) in `Color.kt`; an `errorSoft` / `onErrorSoft` pair in
      `ExtendedColorScheme` (`Theme.kt`): dark #332B28 with `errorDark`, light `errorContainerLight`
      with `onErrorContainerLight`
- [x] 1.2 `DataColorsTest`: the soft error tint's contrast, dark darker than `errorContainerDark`,
      light equal to the error container
- [x] 1.3 Row colours as a function of `DataColors` (steps and workouts activity, sleep sleep,
      heart heart, body `bodyFat`); `HealthConnectRowColorsTest` checks each row and
      that none is the scheme's error colours

## 2. Screens

- [x] 2.1 `HealthConnectStep.kt`: badges use the row's `soft` / `onSoft` and `CircleShape`, same
      size (reuse TOM-146's badge if change 0028 added a shared one); previews in light and dark
      still render
- [x] 2.2 `CalculatorStep.kt`: the invalid suggestion card uses `errorSoft` with `onErrorSoft`
      text; the existing `CalculatorMissingCaloriesPreview` (light and dark) shows it

## 3. Flows

- [x] 3.1 No new flows (Maestro can't check colour or shape); `welcome-to-step-one.yaml` and
      `calculator-invalid.yaml` pass unchanged

## 4. Changelog, checks and verification

- [x] 4.1 CHANGELOG.md line under Unreleased (Changed), ending with TOM-148
- [x] 4.2 AGENTS.md: add to the 2026-12-10 decision that error boxes use the soft error tint in
      dark theme (TOM-148)
- [x] 4.3 `./gradlew testDevDebugUnitTest detekt lintDevDebug` pass (JDK 21), then
      `./gradlew --stop`
- [x] 4.4 Verify on emulator-5554 (verify-change skill), under `~/Developer/.peak-emulator-lock`;
      screenshots of step 1 and the invalid calculator in light and dark for the manual checks;
      link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-21: spec written and agreed; the body badge uses `data.bodyFat`. Merge
  order is 0028 (TOM-146), then this, then 0027 (TOM-150): rebase on 0028 before building the
  badges.
- 2026-12-21: emulator-5554's Health Connect is broken, but neither flow here needs it connected
  (step 1 shows before any permission request; the calculator helper goes through Later).
- 2026-12-22: verified at `afe89dc`: unit tests 324/324, detekt and lint pass; flows 90/102 on
  emulator-5554, 10 known Health Connect failures and 2 `online` barcode flows failing on the
  emulator's broken DNS; all onboarding flows pass, both of this change's flows also in dark
  theme. Report: `.agents/runs/0029-onboarding-soft-badges/report.md` (not committed). The
  `no-health-connect` flows were skipped: they check the missing notice, which this change
  doesn't touch.
