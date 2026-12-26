# Tasks: 0061 App icon centred by eye

- [x] 1.1 Move the mark in the foreground and monochrome vectors
- [x] 1.2 Play Store picture with the mark in the same place
- [x] 1.3 CHANGELOG.md line under Unreleased, ending with TOM-176
- [x] 2.1 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 2.2 By hand on the emulator: launcher, app info, themed icon, splash; smoke flow; report under
  `.agents/runs/0061-app-icon-centred/`

## Notes

- 2026-12-26: no new strings and no Maestro flows: the scenario is about how an icon looks.
- 2026-12-26: all checks passed (665 unit tests), smoke flow 1 of 1 on emulator-5558. By hand: launcher, app info,
  splash in light and dark, themed icon in light. The rounded square was checked on a drawing, not on a device.
