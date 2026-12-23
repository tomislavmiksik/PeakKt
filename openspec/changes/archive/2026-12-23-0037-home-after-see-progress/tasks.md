# Tasks: 0037 Home opens Home after "See it on Progress"

## 1. App

- [x] 1.1 Reproduce it: the new flow fails on main
- [x] 1.2 See it on Progress leaves the import before it opens the tab

## 2. Flow

- [x] 2.1 `import-export/hevy-progress-then-home`

## 3. Changelog, checks and verification

- [x] 3.1 Changelog line
- [x] 3.2 Unit tests, detekt, lint, assembleProdRelease
- [x] 3.3 import-export flows, and the flows over the tabs, Progress and Home

## Notes

- 2026-12-23: on main the flow fails after the tap on Home: the Done screen "9 days imported"
  shows, with the Home tab selected.
- 2026-12-23: with the fix, 439 unit tests, detekt, lint and assembleProdRelease pass (JDK 21). On
  emulator-5558 (prodRelease) every flow in import-export, progress and shared-ui passes, and
  profile/navigation and nutrition/home-card: 47 flows, the new one twice. Report:
  `.agents/runs/0037-home-after-see-progress/report.md`.
