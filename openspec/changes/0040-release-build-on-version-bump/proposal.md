# 0040 A version bump builds a signed APK

Ticket: [ticket.md](ticket.md) (TOM-127)
Status: agreed (Tomislav's decisions of 2026-12-22 and 2026-12-23; details decided by the agent
under Tomislav's standing instruction, 2026-12-22)

## Why

The Release workflow has never run, and makes a new debug key each time, so a new APK could never
install over the previous one. It also starts only from its button.

## What Changes

- Release builds in GitHub Actions are signed with one fixed key, from repository secrets. The
  workflow checks the finished APK's certificate and stops if it is another one.
- A version bump that reaches `main` builds and publishes that version. The button (patch, minor,
  major) still does the bump and the release in one go.
- A "check only" option builds and signs the same way, on any branch, and publishes nothing: the
  APK is an artifact of the run for 7 days.
- Nothing is committed, tagged or published until the tests, the build and the signature check
  have passed. Before, the tag was pushed first.
- Local builds are unchanged: without the key they are signed with the Mac's debug key.

## Decisions

| Decision | Choice |
|---|---|
| What counts as a bump | `VERSION_NAME` differs from before the push, and `vX.Y.Z` has no tag yet. Other edits to `version.properties` build nothing. |
| `application.properties` | From the optional secret `PEAK_ENV_PROD`. Without it the build has no food list address and no Open Food Facts contact, which matches the local prod file today. |
| Check only and the repository | The build job can only read the repository. Publishing is a second job, skipped in a check. |

Not decided here: Play Store signing (TOM-38's paused change 0015).

## Capabilities

None: nothing changes in the app.

## Impact

- `.github/workflows/release.yml`, the signing config in `app/build.gradle.kts`, `AGENTS.md`,
  `README.md`.
- An APK from GitHub can't update a copy built on the Mac, or the reverse: uninstall first, which
  deletes Peak's data (export before).
