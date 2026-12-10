# Tasks: 0002 Onboarding: welcome, Health Connect and block calculator

## 1. Data: regimen and day types in Room

- [x] 1.1 Export Room schemas (`room.schemaLocation`), and commit version 3's schema as
      built from `main` before any entity changes
- [x] 1.2 `Regimen` and `DayType` entities, `RegimenDao`, database version 4,
      `MIGRATION_3_4`; the exported 4.json matches the migration's SQL
- [x] 1.3 Migration test (version 3 data with a user and a measurement survives 3 → 4);
      runs with `connectedDevDebugAndroidTest` on emulator-5554
- [x] 1.4 `RegimenRepository` (domain) and its Room implementation, bound in Hilt; unit test
      of the save and the defaults
- [x] 1.5 `BlockCalculator.suggest` with unit tests: canvas (7/5/2, ~1700), protein 200
      (8/5/2, ~1800), rest 1500 (7/4/2, ~1600), 9000 kcal (warning, 44 and 20 blocks),
      protein over calories and empty calories (errors)

## 2. Health Connect permissions

- [x] 2.1 Manifest: `WRITE_WEIGHT`, `READ_BODY_FAT`, `WRITE_BODY_FAT`, each with a comment
      giving the reason; add them to `HealthConnectClientWrapper.PERMISSIONS`
- [x] 2.2 Check that Home's "connected" still needs only steps (unit test or existing test)

## 3. Onboarding screens

- [x] 3.1 `OnboardingState` and `OnboardingViewModel` with steps, Back, Connect, Later,
      the permission result, the inputs per tab, warnings, Save and start and Manual; unit
      tests for each action
- [x] 3.2 Welcome step, as on the canvas, with its previews (light/dark, font scale)
- [x] 3.3 Health Connect step (`illustration_connect`), with previews (including
      Connect disabled while waiting)
- [x] 3.4 Calculator step (`illustration_blocks`), with previews (training, rest,
      error, warning)
- [x] 3.5 `PlaceholderKind.MyRegimen`, and opening it on top of Home after Manual
- [x] 3.6 Test IDs from design.md; first screen built: screenshot to the developer
- [x] 3.7 Step 1 without Health Connect ("Get Health Connect"), once that decision is made

## 4. Flows

- [x] 4.1 Update `.maestro/smoke/app-starts.yaml` (Welcome's new title) and
      `.maestro/_peak/start-on-home.yaml` (Next, Later, Save and start), because the
      behaviour they walk through changed; in their own commit saying so
- [x] 4.2 `.maestro/onboarding/welcome-to-step-one.yaml`
- [x] 4.3 `.maestro/onboarding/health-connect-allow.yaml`, `health-connect-deny.yaml`,
      `health-connect-later.yaml` (each starts with `permissions: { all: deny }`; see Notes)
- [x] 4.4 `.maestro/onboarding/calculator-suggestion.yaml`, `calculator-invalid.yaml`,
      `calculator-warning.yaml`
- [x] 4.5 `.maestro/onboarding/calculator-manual.yaml`, `back-between-steps.yaml`
- [x] 4.6 Each new flow passes, and fails against the current `main` build

- [x] 4.7 Back on Welcome and Home asks before leaving (decided 2026-12-09): handler, flows
      `.maestro/onboarding/back-to-exit.yaml` and `.maestro/shared-ui/back-to-exit-home.yaml`

## 5. Checks and verification

- [x] 5.1 `./gradlew testDevDebugUnitTest detekt` passes
- [x] 5.2 Verify on Android, emulator-5554 (verify-change skill), including the manual
      update check; link the report under Notes
- [x] 5.3 TOM-98: comment that `regimen` and `day_type` exist in Room and that it extends
      them; TOM-104: comment that the weight and body fat write permissions are requested
- [ ] 5.4 Before the next release: update Google Play's Health Connect declaration for the
      three new permissions (developer)

## Workflow follow-up

- When every task is ticked and a person has approved the verification report, archive the change (implement-change skill).

## Notes

- 2026-12-09: Spec drafted from TOM-111 and the canvas. Decisions made by Tomislav the
  same day (Room, write weight + body fat, placeholder for Manual, calculator method with
  stored block sizes, hiker illustrations for now). Open: step 1 without Health Connect.
- 2026-12-09: The migration test doesn't use `MigrationTestHelper`: room-testing 2.8.5 needs
  kotlinx.serialization 1.8.1+, and the app pins 1.7.3 (AbstractMethodError at runtime). It
  builds version 3 from `app/schemas/…/3.json` and lets Room validate the tables on open;
  checked that it fails when the migration leaves out a column. Run it with
  `ANDROID_SERIAL=emulator-5554 ./gradlew connectedDevDebugAndroidTest`.
- 2026-12-09: 2.2 checked by reading: `isConnected` is still `STEPS_PERMISSION in granted`,
  unchanged by this change; a JVM test would need a mocked Context for one line. The allow
  and deny flows cover it end to end.
- 2026-12-09: Screens shown to Tomislav on emulator-5554 (dev debug build); waiting for his
  go-ahead before the flows. If `installDevDebug` fails in `kspDevDebugKotlin` with "Number
  of loaded files in snapshots differs", rerun once with `-Pksp.incremental=false` (stale
  KSP cache, not the code).
- 2026-12-09: Missing Health Connect decided as (b). The Play Store helper moved from Home to
  `ui/base/HealthConnectInstall.kt`, so both screens use the same link. The scenario stays
  manual: emulator-5554 is Android 14+, where Health Connect is part of the system.
- 2026-12-09: Maestro's `launchApp` grants every permission the app declares unless told
  otherwise, Health Connect's included, so revoking them from the shell beforehand does
  nothing. The Health Connect flows launch with `permissions: { all: deny }` instead.
  AGENTS.md updated to match.
- 2026-12-09: Full run on emulator-5554 (prodRelease): 14 of 14 flows passed, about 3.5 min
  (`.agents/runs/20261209-1406-0002/`). Against `main`'s build all 9 onboarding flows fail
  (8 at `onboarding-next`, which main doesn't have; `welcome-to-step-one` at the new title).
  With a wrong expected value, `calculator-suggestion` (6 protein blocks) and
  `health-connect-deny` ("Today's climb") fail at that check.
- 2026-12-09: Tomislav's review on the emulator: the step progress bar is pinned above the
  scrolling content; onboarding no longer pads for the system bars twice (MainActivity's
  Scaffold consumes its insets); `PeakTabs`' pill slides between segments.
- 2026-12-09: Verification report: `.agents/runs/20261209-1438-0002-verify/report.md` (commit 5d3783a; 14/14 flows, 2 manual
  scenarios checked on the emulator, missing Health Connect still manual).
- 2026-12-09: After the report: status bar icons follow the theme (39f4778), and Back on
  Welcome and Home asks before leaving (4ae4fad, decided by Tomislav). Full suite again:
  16 of 16 flows passed. Both Back flows fail on the build without the change.
- 2026-12-09: Report follow-ups done. Calculator fields select the number on tap and fit at
  200% text (7cae941); calculator-invalid now checks the field is really empty (896377a);
  scenario 5 has a flow on the Android 13 emulator peak_api33 (520bf2c). Final run
  (`.agents/runs/20261209-1522-0002-final/`): emulator-5556 1 of 1; emulator-5554 16 of 16
  on the rerun. The first emulator-5554 run broke off (DeviceServerDiedException, then the
  emulator crashed) while both emulators and a build ran at once: run one emulator at a time.
- 2026-12-09: Tomislav's review: step 1's Connect and Later are one row at the end of the page
  (32e6f35). Carb and fat blocks are set with − and + inside their tiles, and the carbs/fat
  slider is gone, so there are two kinds of input, not three; the suggestion card is a calm
  grey instead of mint. New flow `calculator-adjust`. Back from Home was checked and never
  shows onboarding: what looked like it was the dev build's task coming forward when the
  release build closed.
- 2026-12-10: Tomislav's review: the calculator takes only calories. It splits them
  30 / 40 / 30 after the 15% hidden share (1700 kcal → 4 / 5 / 5), every tile has − and +, and
  the calories field takes the blocks' total (to the nearest 10). The protein field and
  Reset are gone. Scenarios 6 to 9 rewritten, with their flows; 8 was renamed "Empty calories
  disable Save and start", since protein over calories can no longer happen.
- 2026-12-10: Verification for the PR: `.agents/runs/20261210-1124-0002-pr/report.md` (commit d1b6d29). emulator-5554
  17 of 17 flows, emulator-5556 1 of 1, unit tests 43 of 43, detekt passed. Waiting for
  Tomislav's review.
- 2026-12-10: Archived before opening the PR (new rule, see AGENTS.md). 5.4 stays open on
  purpose: it's Tomislav's form on Google Play, due before the next release, not part of
  the code.
