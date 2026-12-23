# Tasks: 0035 What counts as a workout

## 1. Data and logic

- [ ] 1.1 `WorkoutRule` in `core/domain`: the one rule, with its unit tests
- [ ] 1.2 `HealthConnectRepositoryImpl` applies it to today's totals and to the session list;
  unit tests on the repository and on Home's state with a fake Health Connect
- [ ] 1.3 The rule in AGENTS.md's Decisions

## 2. Changelog, checks and verification

- [ ] 2.1 Changelog line
- [ ] 2.2 Unit tests, detekt, lint, assembleProdRelease
- [ ] 2.3 Flows over Home on emulator-5558, and the report

## Notes

- 2026-12-23: no flows: exercise sessions can't be put into Health Connect from a flow, and Peak
  must not get a write permission for it.
