# 0014 App ID: dev.coralforge.peak

Ticket: [ticket.md](ticket.md)
Status: agreed

## Why

The app on Google Play is `dev.coralforge.peak`, a package name Play never lets change. Play
accepts only uploads with that exact ID, so Peak's build has to carry it.

## What Changes

- `applicationId` in `app/build.gradle.kts` becomes `dev.coralforge.peak`. The flavours keep
  their suffixes: `dev.coralforge.peak.dev`, `dev.coralforge.peak.staging`.
- AGENTS.md's commands and notes name the new IDs (flows get the ID from `APP_ID`).
- The example instrumented test checks the new ID.
- No behaviour changes, so the change has no spec (`skip_specs: true`); every flow runs
  against the new ID.

## Decisions

### App ID

- Options:
  - A. `dev.coralforge.peak`, the package name of the Play Console app.
  - B. Keep `dev.tomislavmiksik.peak` and create the Play app with that.
- Recommendation: A, if coralforge is the publisher name.
- What it means: Android treats a new ID as a different app. A copy installed with the old
  ID stays on the phone beside the new one, and the new one starts with empty data and asks
  for Health Connect access again. Nobody but the developer has it installed.
- Decided: A (Tomislav, 2026-12-19).

## Assumptions

- `namespace` (the Kotlin package and the generated `R` and `BuildConfig` classes) stays
  `dev.tomislavmiksik.peak`: users and Play never see it, and renaming 150 files would bury
  the one line that matters.
- The detekt rules module keeps its package.
