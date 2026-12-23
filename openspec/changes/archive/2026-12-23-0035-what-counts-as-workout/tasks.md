# Tasks: 0035 What counts as a workout

## 1. Data and logic

- [x] 1.1 `WorkoutRule` in `core/domain`: the one rule, with its unit tests
- [x] 1.2 `HealthConnectRepositoryImpl` applies it to today's totals and to the session list;
  unit tests on the repository and on Home's state with a fake Health Connect
- [x] 1.3 The rule in AGENTS.md's Decisions

## 2. Changelog, checks and verification

- [x] 2.1 Changelog line
- [x] 2.2 Unit tests, detekt, lint, assembleProdRelease
- [x] 2.3 Flows over Home on emulator-5558, and the report

## Notes

- 2026-12-23: no flows for the scenarios: a flow can't put exercise sessions into Health Connect,
  and Peak must not get a write permission for it. They are `manual`, covered by 13 unit tests, two
  of them from Health Connect's records to Home's state.
- 2026-12-23: 439 unit tests, detekt, lint and assembleProdRelease pass (JDK 21). On emulator-5558
  (prodRelease) smoke, shared-ui, nutrition/home-card, nutrition/home-card-macros and
  profile/navigation pass, 11 of 11.
- 2026-12-23: checked by hand on emulator-5558 with a small throwaway app that wrote made-up
  sessions to Health Connect (not in the repository, removed afterwards). Detected walks of 8 and
  12 min: Active shows 0 min, "No workouts today", Recent activity its empty text. With detected
  19:59 and 20:00, recorded 6 min, typed-in 10 min and unknown 15 min added: 36 min, "3 workouts
  today", and the list has the 20, 6 and 10 minute ones. Unknown from 20 minutes was not on the
  device check, only in the unit tests. Report: `.agents/runs/0035-what-counts-as-workout/report.md`.
- Open, Tomislav's: look on his phone at which recording method his apps write (the ticket's
  spike). An app that marks a short workout automatic or unknown has it left out.
- Open, Tomislav's: whether such a seeding app should join the repository so flows can use it.
