# Tasks: 0014 App ID: dev.coralforge.peak

## 1. Build settings

- [ ] 1.1 `applicationId = "dev.coralforge.peak"` in `app/build.gradle.kts`; `ExampleInstrumentedTest` checks the new ID
- [ ] 1.2 Built APKs carry the IDs: prod `dev.coralforge.peak`, dev `.dev`, staging `.staging` (`aapt2 dump badging`)

## 2. Docs

- [ ] 2.1 AGENTS.md: commands and notes use the new IDs

## 3. Changelog, checks and verification

- [ ] 3.1 CHANGELOG.md under Unreleased (Changed)
- [ ] 3.2 `./gradlew testDevDebugUnitTest detekt` passes (JDK 21)
- [ ] 3.3 Verify on Android with the verify-change skill: every flow with `APP_ID=dev.coralforge.peak` on emulator-5554; link the report under Notes

## Notes
