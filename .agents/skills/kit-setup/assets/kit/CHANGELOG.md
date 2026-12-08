# Changelog

What changed in each kit version, for the developer updating an app. Decisions are in
`docs/decisions.md` (Dn).

## 0.5.0 (2026-12-08)

- **Install and update with `npx skills`** (D32). Apps get the kit's skills from a tagged
  release of the kit repository with the open `skills` CLI, which records the version in
  `skills-lock.json` and restores it for teammates and CI. No kit checkout is needed.
- **New `kit-setup` skill** (D33). It installs the pack's other skills, applies the
  `AGENTS.md` block, the Maestro helpers and the OpenSpec schema with the installer it
  carries, and makes an existing app ready for its first flow: it checks the machine, puts
  the test-data and test-build decisions to the developer, writes the project's section
  of `AGENTS.md`, and ends with a smoke flow that passes and can fail.
- **Edits to the kit's skills don't survive an update or a restore.** Per-app adjustments
  go in the project's own section of `AGENTS.md`. `npx skills check` reports skills that
  were edited.
- **Native Android: previews are required.** Every composable that draws UI gets a
  private preview per state or variant, with `@PreviewLightDark` and, where it shows text,
  `@PreviewFontScale`; a UI change without them isn't done. The template's shared state
  components now have theirs.
- `scripts/install` (for kit development, `new-app` and the evals): reruns need only
  `--project`; files the kit copied and the project edited are kept unless
  `--replace-edited`; dropping `claude` from `--tools` removes its skill links.

## 0.4.0 (2026-12-07)

- **Native Android pack** `android-native`: Kotlin, Jetpack Compose, Hilt, Navigation 3,
  Retrofit; a template and an inventory sample app (D23 to D31).
- **The kit follows the app's platforms.** The installer records them, and an
  Android-only app has no iOS checks, tasks or report column (D17).
- OpenSpec runs without a `package.json` through a pinned `npx --yes` (D18).
- The mock API's flow helpers are installed only for apps that use the mock API (D19).
- The installer explains Claude Code's `CLAUDE.md` lookup (D20).
- `maestro`: lazy lists, permissions held by system services, opening the app from the
  shell (D21).

## 0.3.2

- OpenSpec runs with `npx --no-install`; only a run's report, screenshots and
  `junit.xml` are shared.

## 0.3.1

- Builds run one platform at a time; flows check saved values with `check-record.js`.

## 0.3.0

- Changes are OpenSpec changes (D16).

## 0.2.0

- No kit command-line tool: skills plus the platforms' standard commands (D12 to D15).
