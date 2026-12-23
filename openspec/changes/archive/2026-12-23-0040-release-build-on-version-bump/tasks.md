# Tasks: 0040 A version bump builds a signed APK

- [x] 1.1 Gradle signs release builds with the key from the environment, else the debug key
- [x] 1.2 Release workflow: version bump trigger, fixed key, certificate check, check only
- [x] 1.3 AGENTS.md, README and changelog
- [x] 1.4 Local checks: with the key, without it, and with part of it missing
- [x] 1.5 A check-only run on GitHub, and its APK's certificate

## Notes
- 2026-12-23: local builds: with the key the APK carries its certificate, without it the Mac's debug
  certificate, and with part of the key missing the build stops and names what is missing. Unit
  tests, detekt and lint pass.
- 2026-12-23: check-only run 51316377487 on this branch. The first attempt failed before building:
  the Hilt plugin, which is on Maven Central, couldn't be downloaded. The second passed in full.
  Its APK (1.0.1) carries the key's certificate, and nothing was tagged or published.
- 2026-12-23: that APK installed on emulator-5558, installed again over itself, and passed the
  local-data and language flows (5 of 5). Android refused it over a Mac-signed copy, as expected.
- Not exercised: the publish job (commit, tag, GitHub release) and the start from a version bump on
  `main`. Both only happen in a real release, which is Tomislav's to start.
