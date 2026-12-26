# Tasks: 0058 App icon

- [x] 1.1 Foreground, background and monochrome vectors; both adaptive icons use them
- [x] 1.2 New Play Store picture; old bitmaps and lint baseline entries removed
- [x] 1.3 CHANGELOG.md line under Unreleased, ending with TOM-172
- [x] 2.1 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 2.2 By hand on the emulator: launcher, app switcher, app info, round and rounded square, themed icon, splash
  in light and dark; smoke flows; report under `.agents/runs/0058-app-icon/`

## Notes

- 2026-12-26: no new strings and no Maestro flows: every scenario is about how an icon looks.
- 2026-12-26: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed (646 unit tests).
- 2026-12-26: smoke flow 1 of 1 on emulator-5558 (prodRelease). By hand: launcher, app switcher, app info, splash and
  themed icon in light and dark. Report: `.agents/runs/0058-app-icon/report.md` (not committed).
- The rounded-square shape was checked on a drawing made from the Play Store picture, not on a device: the emulator
  has no icon shape setting.
