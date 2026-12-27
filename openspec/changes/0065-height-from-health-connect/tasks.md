# Tasks: 0065 Height from Health Connect

- [x] 1.1 `READ_HEIGHT`, the newest height, and height left out of what "connected" means; unit tests
- [x] 1.2 Prefill in About you and Edit profile; unit tests
- [x] 2.1 "From Health Connect" shared by both screens; height in the Health Connect step; texts in English and Croatian; previews
- [x] 3.1 The test data app writes heights
- [x] 3.2 Flows the VERIFY lines name
- [x] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-140
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21; merged manifest compared
- [x] 4.3 Flows on emulator-5558; an update over main's build with everything allowed; light, dark and large font by hand;
  report under `.agents/runs/0065-height-from-health-connect/`

## Notes

- 2026-12-27: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed, with 691 unit tests.
- 2026-12-27: flows on emulator-5558, prodRelease, commit 8f70781: 136 of 136 passed: onboarding 25, profile 28,
  health-details 13, progress 49, language 4, shared-ui 16, smoke 1. The emulator froze during the first profile run and was
  restarted, and all of profile ran again. `health-connect-connect` had failed in that first run, because Health Connect was
  still open on a page left by a check by hand; it passed in the rerun. Not run: the other folders, and `no-health-connect`.
- By hand: light, dark, font size 2.0 and Croatian. Not tried: TalkBack.
- Report: `.agents/runs/0065-height-from-health-connect/report.md` (not committed).
- Merged manifest: `READ_HEIGHT` is the only new permission, and there is no `WRITE_HEIGHT`.
- `hasAllPermissions()`, which compared granted with all asked for, had no callers and is gone: with height in the list it
  would have called everyone who connected earlier not connected.
- Update by hand: Peak 1.0.0 (built 2026-12-26) with everything allowed, then this build over it. Android left only
  `READ_HEIGHT` off. Home showed the 12,400 steps, Profile "Connected" without Connect, and nothing asked. Height turned on
  from Profile's Health Connect row filled in 183 in Edit profile.
- A row of its own for height pushed Connect and Later below the screen's edge: the flows failed, so it shares a row.
- Known, as for weight: after Later, going Back to connect doesn't fill in About you again.
- For Google Play: the Health apps declaration has to list reading height before a release with it goes to Play. The
  repository has no copy of that declaration.

### Strings for review

| Key | English | Croatian |
|---|---|---|
| `onboarding_hc_body_measurements` | Weight, body fat and height | Težina, % masti i visina |
| `onboarding_hc_body_measurements_use` | Progress. Height is only read. | Napredak. Visina se samo čita. |
| `sources_health_connect_sub` | Peak reads steps, distance, floors, calories, workouts, sleep, heart rate, height, weight and body fat. It writes weight and body fat. | Peak čita korake, udaljenost, katove, kalorije, treninge, san, puls, visinu, težinu i masno tkivo. Upisuje težinu i masno tkivo. |
| `health_permissions_rationale` | Peak displays your health data from Health Connect to help you track your fitness progress with rich visualizations, and uses your height to estimate calories. | Peak prikazuje tvoje zdravstvene podatke iz Health Connecta kako bi ti pomogao pratiti napredak u kondiciji uz pregledne grafikone, a visinu koristi za procjenu kalorija. |
| `onboarding_about_from_hc` (existing, now under height too) | From Health Connect | Iz Health Connecta |
