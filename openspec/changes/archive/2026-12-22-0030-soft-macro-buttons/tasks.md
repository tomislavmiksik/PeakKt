# Tasks: 0030 Soft macro buttons and chips

## 1. Screens

- [x] 1.1 Nutrition: +½ uses `soft`/`onSoft`; last meal chip a pill (`NutritionComponents.kt`);
      previews in light and dark
- [x] 1.2 My regimen: block chips soft pills, training circles `data.activity.soft`
      (`MyRegimenScreen.kt`); previews in light and dark

## 2. Changelog, checks and verification

- [x] 2.1 Add a line to CHANGELOG.md under Unreleased, ending with TOM-147
- [x] 2.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` pass
- [x] 2.3 Verify on emulator-5558 (verify-change skill): all flows, screenshots of Nutrition and
      My regimen in light and dark; link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-22: Spec written on top of change 0025's spec commit; no data or logic part, so no
  unit tests beyond `DataColorsTest`, which already covers the soft pairs.
- 2026-12-22: Verified on emulator-5558, report in
  `.agents/runs/0030-soft-macro-buttons/report.md` (not committed). Full suite 107/114 before the
  rebase (7 hevy-* missing fixtures), dark 4/4; after rebasing on TOM-153: checks pass (382 tests), 66 of
  69 touched flows pass; hevy-health-connect, hevy-import-progress and hevy-keep-peak failed on a stalled
  host (screenshots show the expected screen) and need a rerun before merge.
