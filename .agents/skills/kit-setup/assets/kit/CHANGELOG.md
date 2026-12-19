# Changelog

What changed in each kit version, for the developer updating an app. Decisions are in
`docs/decisions.md` (Dn).

## Unreleased

- **Several changes at once** (D39). `implement-change` has a section for running tickets
  in parallel: a lead hands out change numbers, branches, worktrees and the merge order
  first, names each agent after its ticket, and collects all decisions into one message.
  Each agent appends its stage lines to `.agents/runs/<change>/status.md`, so the
  developer follows every agent in a terminal pane without spending tokens.
- **A device lock** (D39). The `maestro` skill takes a lock on the emulator or simulator
  in the same command as the run, so agents, sessions and tools never run flows on one
  device at once. "Flaky flows" now starts by ruling out the device: another run, low
  memory, a stopped emulator.
- **`ticket-worker` subagent** with `--harness`, for Claude Code and opencode, next to
  `change-verifier`.
- **`verify-change`:** for a change with no behaviour, the developer may choose a smaller
  set of flows instead of all; the report names them and the reason.

## 0.7.0 (2026-12-14)

- **Pull requests sized for one review** (D37). One ticket is one change and one pull
  request; `write-change-spec` proposes splitting a ticket that needs more (new stored
  data and a new screen, or more than about eight scenarios), and a fix for something else
  gets its own pull request. Commits go in a fixed order by part (spec, data and logic,
  screens, flows, changelog, archive), `tasks.md` groups its tasks the same way, and the
  pull request's description lists the commits as a reading guide. `verify-change` names
  commits for another ticket under *Needs attention*.
- **Versions and the changelog** (D38). The version lives in one file
  (`version.properties`, `package.json` or `pubspec.yaml`); CI supplies the build number
  as `BUILD_NUMBER`. Every change adds a line under Unreleased in a Keep a Changelog
  `CHANGELOG.md`, which `verify-change` checks; agents never raise the version or tag
  unasked. Both templates now have `CHANGELOG.md`, and read the version and build number
  that way.
- **One-button releases** (D38): `ci/github/release-android-native.yml` and
  `ci/github/release-expo.yml` raise the version, roll the changelog, commit and tag on the
  default branch, build from scratch and publish a GitHub release. Release notes are
  written by Claude from the merged pull requests when the repository has an
  `ANTHROPIC_API_KEY` secret, and are GitHub's generated notes otherwise. The `kit-setup`
  skill now carries the CI templates.
- **Apps updating:** `kit-setup` puts "Versions and releases" to the developer: the kit's
  setup, only the changelog, or the team's own process. Copy the app's current version
  into the version file; never reset it. New changes' `tasks.md` gets the new groups; a
  change already in progress keeps its own.

## 0.6.0 (2026-12-10)

- **Optional harness extras for Claude Code and opencode** (`--harness`, D36). Read-only
  commands the skills run often (`git status`, `adb devices`, `xcrun simctl list`, OpenSpec's
  `show` and `validate`, and a few more) run without a prompt. A `change-verifier` subagent
  verifies a change with fresh context, and `implement-change` hands verification to it
  when it's there. Editing kit-managed files asks first. In Claude Code, a Stop hook sends
  a finished but unverified change back to verification once. Details:
  `.agents/kit/docs/harnesses.md`.
- `kit-setup` asks whether to add them. Nothing changes for apps that don't.
- **Apps updating:** to try the extras, run the installer with `--harness` and review the
  diff in `.claude/` and `opencode.json`; `--no-harness` removes them.

## 0.5.2 (2026-12-10)

- **The change is archived before its pull request opens, not after approval** (D35).
  After approving, a reviewer won't think to call an agent again, so the archive was
  getting forgotten. The pull request now shows the specs as they will be in
  `openspec/specs/`, and nothing is left to do after approval. Changes asked for in review
  go into `openspec/specs/` directly. Updated: the rules, `implement-change`, the OpenSpec
  schema and `tasks.md` template, `process.md`, `work-files.md`.
- New optional CI check, `ci/github/openspec-archived.yml`: fails a pull request that
  still has an unarchived change.
- **Apps updating:** finish any change waiting for approval the old way (archive it before
  merging), then follow the new order.

## 0.5.1 (2026-12-08)

- **The agent says where it is** (D34). Skills with stages announce each one in a fixed
  form, `[verify-change 3/5] Running 6 flows on emulator-5554`, and end it with a line of
  result. Before a slow command the agent says what it does and about how long it takes.
- **More check-ins** (D34): a ticket that can be read two ways is asked about before the
  spec is written; the scenarios, decisions and assumptions come in one message to
  confirm; after the first screen or component of a UI change, the agent shows it and
  asks before building the rest; the hand-over asks the developer to look at the
  screenshots; `kit-setup` confirms the pack and tools, and what it learned about the app.
  A non-interactive run takes the recommendations and lists them as open.
- `evals/watch` follows an unattended run's transcript: stage lines, tool calls, flow
  results and a summary.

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

- OpenSpec runs with `npx --no-install`, so npx never downloads the unrelated `openspec`
  package.
- Only a run's report, screenshots and `junit.xml` are shared, because Maestro's output
  records what the flows typed.

## 0.3.1

Fixes from the first independent eval:

- builds run one platform at a time;
- flows check saved values with `check-record.js`;
- an unattended run may build what the app already does while a decision stays open.

## 0.3.0

- Changes are OpenSpec changes (D16).

## 0.2.0

- No kit command-line tool: skills, the platforms' standard commands and a person's
  approval (D12 to D15). 0.1 had its own tool, `mak`, which built the app, ran the tests
  and computed a verdict.
