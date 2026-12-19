# Tasks: 0014 App ID: dev.coralforge.peak

## 1. Build settings

- [x] 1.1 `applicationId = "dev.coralforge.peak"` in `app/build.gradle.kts`; `ExampleInstrumentedTest` checks the new ID
- [x] 1.2 Built APKs carry the IDs: prod `dev.coralforge.peak`, dev `.dev`, staging `.staging` (`aapt2 dump badging`)

## 2. Docs

- [x] 2.1 AGENTS.md: commands and notes use the new IDs

## 3. Changelog, checks and verification

- [x] 3.1 CHANGELOG.md under Unreleased (Changed)
- [x] 3.2 `./gradlew testDevDebugUnitTest detekt` passes (JDK 21)
- [x] 3.3 Verify on Android: 6 flows with `APP_ID=dev.coralforge.peak` on emulator-5554 (Tomislav chose these over the full suite: only the ID changed); report linked under Notes

## Notes
- 2026-12-19: 6/6 flows passed at 2a8c8b2; report `.agents/runs/20261219-tom142-app-id/report.md` (not committed). Tomislav chose the 6 flows over the full suite and to merge without a separate review.
