---
name: kit-setup
description: Installs, updates and sets up the mobile agent kit in an app. Adds the pack's skills with the open `skills` CLI (npx skills) from a tagged kit release, applies the kit's AGENTS.md block, Maestro helpers and OpenSpec schema with the installer this skill carries, and makes an existing app ready for its first Maestro flow - checks the machine without installing anything, puts the test-data and test-build decisions to the developer, writes the project's section of AGENTS.md, and ends with a smoke flow that passes and can fail. Use when asked to install, set up, update or upgrade the kit, right after kit-setup itself was added, or when the kit settings or the flows' setup don't match the project.
license: Proprietary, internal use only
metadata:
  kit: mobile-agent-kit
  kit-version: "0.7.0"
---

# Install, update and set up the kit

The kit is a set of skills plus a block of rules in `AGENTS.md`. Skills come from the kit's
repository through the open `skills` CLI (`npx skills`), which pins the version in
`skills-lock.json`. This skill carries `scripts/install`, which applies everything else.
Commit all of it: everyone on the app, and CI, then works with the same kit version.

Always set `DISABLE_TELEMETRY=1` for `npx skills`: it otherwise sends usage data and asks a
public audit service about the skills.

Announce each step with a stage line, for example
`[kit-setup 3/6] Putting the setup decisions to you` (the kit's rules, which this skill
installs, explain them under "Say where you are, and check in").

Which part to do:

| The developer asked | Do |
|---|---|
| "Install" or "set up the kit", and `AGENTS.md` has no kit block | [Install](#install), then [Make the app ready](#make-the-app-ready-for-flows) |
| "Update the kit" | [Update](#update) |
| The kit is installed, but the app has no flow yet, or the flows' setup doesn't match | [Make the app ready](#make-the-app-ready-for-flows) |

## Install

kit-setup itself is already here (that is how this skill was loaded). Read its source and
version from `skills-lock.json` (`skills.kit-setup.source` and `.ref`); below,
`<source>#<ref>` stands for them, for example
`git@github.com:comsysto/mobile-agent-kit.git#v0.5.1`.

1. **Find the pack and the agent tools.** Native Android (Kotlin, Gradle, no iOS app):
   `android-native`. Expo (`expo` in `package.json`): `react-native-expo`. Anything else:
   stop and tell the developer which packs exist. Agent tools: ask which ones the team
   uses, if the project doesn't show it (`.claude/`, `CLAUDE.md`, `opencode.json`,
   `.cursor/`). The `skills` agent names are `claude-code`, `opencode`, `codex`,
   `github-copilot` and `cursor`. Say which pack and tools you will use, in one line,
   and let the developer correct it before you apply anything.
   If the team uses Claude Code or opencode, ask in the same message whether to add the
   **harness extras** (`--harness`): read-only commands such as `git status` and
   `adb devices` run without a prompt, a `change-verifier` subagent verifies changes with
   fresh eyes, editing kit-managed files asks first, and (Claude Code only) a hook sends a
   finished but unverified change back to verification. They change the tools' own
   settings files, so it is the developer's choice; recommend yes. Details are in
   `.agents/kit/docs/harnesses.md`.
2. **Apply the kit:**

   ```sh
   python3 .agents/skills/kit-setup/scripts/install --project . --pack <pack> --tools <tools> --dry-run
   python3 .agents/skills/kit-setup/scripts/install --project . --pack <pack> --tools <tools>
   ```

   `--tools` takes `opencode,claude,codex,copilot,cursor`; add `--harness` if the
   developer chose the extras. It writes the kit's block in
   `AGENTS.md` (with the kit settings), `CLAUDE.md` for Claude Code, the Maestro helpers,
   the OpenSpec schema, the kit's docs in `.agents/kit/`, and `.agents/kit/kit.lock.json`
   with the settings. Its output names any of the pack's skills that are missing, with the
   exact `npx skills add` command. Run that command, then run the installer once more:
   it should name nothing missing. Agent tools load skills when a session starts, so skills
   added during this session may not be offered as skills yet: read their `SKILL.md`
   files directly until the next session.
3. **Check the settings** it wrote at the top of the kit's block: platforms, the OpenSpec
   command, and whether the flows use the kit's mock API. Wrong? Rerun with `--platforms`,
   `--mock-api` or `--no-mock-api`. Never edit the kit's block by hand.
4. **Show the developer the diff and commit it** when they agree: `AGENTS.md`,
   `CLAUDE.md`, `.agents/`, `.claude/`, `.maestro/_shared/`, `openspec/`, `.gitignore`
   and `skills-lock.json`; with the extras also `.opencode/` and `opencode.json`.

## Update

1. Ask which version, or find the latest tag:
   `git ls-remote --tags <source> | grep -o 'v[0-9.]*$' | sort -V | tail -1`.
2. Check for skills edited in the app: `DISABLE_TELEMETRY=1 npx skills check`. An update
   **overwrites** them. Move each edit into the project's section of `AGENTS.md` first, or
   tell the developer it will be lost.
3. Add every kit skill again from the new tag. Use the names in `skills-lock.json`
   whose source is the kit, and the same agents as before:

   ```sh
   DISABLE_TELEMETRY=1 npx skills add <source>#<new tag> -s kit-setup -s <each kit skill> -a <agent> ... -y
   ```

4. Apply the kit again: `python3 .agents/skills/kit-setup/scripts/install --project .`
   (the settings come from the lock). Add any skill it names as missing, and remove kit
   skills that are no longer in the pack (`npx skills remove <name>`).
5. Tell the developer what changed: read `.agents/skills/kit-setup/assets/kit/CHANGELOG.md`
   from the old version to the new one, and show the diff. Commit when they agree.
6. **Coming from a version before 0.7.0**, the app may have no `CHANGELOG.md`, version file
   or release workflow yet. Put decision 4 below ("Versions and releases") to the developer,
   and set up what they choose in its own commit.

## Make the app ready for flows

The end point is concrete: **one smoke flow passes on each platform in the kit settings,
and fails when its expected value is wrong.** Steps 1 and 2 only read; nothing in the app
changes before the developer has made the decisions in step 3.

### 1. Check the machine

Run the checks in the "Check the machine" section of the pack's build skill
(`android-build-and-run` or `expo-build-and-run`), and `maestro --version`. List what is
there and what is missing, with the command that would install each missing piece.
**Install nothing without the developer's yes**: SDKs, emulator images, JDKs and global
tools change their machine.

### 2. Learn the app

Read, don't change. Write down what you find; it goes into `AGENTS.md` in step 4.

- **Build:** the build system and its commands; build types, flavours or variants; how a
  release build differs from debug (code shrinking, signing).
- **Identity:** the application ID or bundle identifier of each build. Never change it.
- **Backend:** where the API address comes from (`BuildConfig`, an env file, the app
  config); whether plain `http://` is allowed, and in which builds; how a developer runs
  a backend today (a local server, Docker, a shared test server, production only).
- **Tests:** unit and UI tests and how they run; an end-to-end framework already in use
  (if there is one, the kit uses it instead, see `maestro`); test IDs already in the code
  (`testTag`, `testID`, resource IDs), and whether Maestro can see them (in Compose,
  `testTagsAsResourceId`).
- **Checks:** lint, formatting and static analysis the project runs, and CI.
- **The first screen:** what it shows that comes from the backend or from stored data.
  That is what the smoke flow will check.

### 3. Put the setup decisions to the developer

Use the format in the `write-change-spec` skill: options, what each means in plain terms,
a recommendation. Skip a question the project already answers. Start the message with
what you learned in step 2, in five or six lines, so the developer can correct a wrong
reading of their app before it ends up in `AGENTS.md`. Ask all the questions in that one
message, and wait.

1. **Where the flows' test data comes from.** Flows need known data: a flow that checks
   "120 cable ties" needs a backend that has them.
   - **The kit's mock API**: json-server with a `seed.json`, copied from the pack's
     template, then rerun the installer with `--mock-api`. Fast and repeatable; the flows
     can reset data, check saved values and make requests fail. Needs a plain REST API that
     a mock can imitate, kept in step with the real one.
   - **The app's own backend run locally with seed data** (for example in Docker). Tests
     the real API; needs a way to reset the data before each flow.
   - **A shared test server with a test account.** Least setup; data can change under the
     flows, so they ask the backend for expected values instead of hard-coding them
     (`maestro`, "When the backend's data can change").
   - **No backend yet** (the app keeps its data on the device): seed it through the app or
     a debug-only entry point, and reset it with `clearState: true`.

   Recommend the mock API for CRUD apps whose API is REST and changes rarely; otherwise the
   backend the team already runs.
2. **A build for the flows.** Flows run against a build as close to release as possible
   (code shrinking on, not debuggable) that reaches the test data. Use an existing build
   type if one fits; otherwise propose adding one as the pack's build skill shows (`e2e` in
   native Android, `APP_VARIANT=test` in Expo). Plain `http://` may be allowed in that build
   only, never in release.
3. **Who reads the explanations.** If the developers already know the platform, the
   project's section says so, and agents stop explaining mobile terms.
4. **Versions and releases** (D38). Every change adds a line to `CHANGELOG.md`, and
   agents never raise the version on their own. How the version is kept and released:
   - **The kit's setup (recommended):** the version in one file (`version.properties`
     read by `app/build.gradle.kts` in native Android, `"version"` in `package.json` read
     by `app.config.ts` in Expo, `pubspec.yaml` in Flutter), the build number from CI's
     `BUILD_NUMBER`, a Keep a Changelog `CHANGELOG.md` with an Unreleased section, and the
     one-button release workflow: copy
     `.agents/skills/kit-setup/assets/kit/ci/github/release-<pack>.yml` to
     `.github/workflows/release.yml` and `assets/kit/ci/github/release/release.py` to
     `.github/scripts/release.py`. It commits the new version to the default branch and
     tags it, so a protected branch needs a bypass for GitHub Actions. Release notes come
     from Claude when the repository has an `ANTHROPIC_API_KEY` secret (a paid API
     account), otherwise from GitHub.
   - **Only the changelog:** `CHANGELOG.md` and the agents' changelog line, while
     releases stay as the team does them now.
   - **The team's own process,** if it has one (for example EAS's automatic build
     numbers): write it into the project's section of `AGENTS.md`, so agents follow it.

   Copy the version the app has now into the version file; never reset it. Store signing
   stays out of this: it is its own decision (the pack's build skill).

Running without anyone to ask: take the recommendations, build with them, and list each
one as open in the hand-over.

### 4. Write the project's section of `AGENTS.md`

Above the kit's block, never inside it. Keep it short and factual; it is loaded in every
session. This is also where per-app adjustments to the kit's behaviour go: edits to the
kit's skills are lost on the next update.

```markdown
## About this project

<What the app does and who uses it, in two sentences.>

### Commands

| Task | Command |
|---|---|
| Build and install for development | ... |
| Unit tests, lint | ... |
| Build for the flows | ... |
| Start the test data | ... |
| Run the flows | `maestro test --udid <device> -e APP_ID=<id> .maestro` |

### Flows

- Test data: <the decision from step 3, and how to reset it>.
- Build: <build type or variant>, app ID `<id>`.
- Test IDs: <the project's convention, e.g. testTag "<screen>-<element>">.

### Decisions

- <date>: <decision>, <why>.
```

### 5. Make the first flow pass

Work on a branch (`kit-setup`), in small commits: the build for the flows, then test IDs,
then the flow.

1. Add what the decisions call for: the build type or variant, the mock API, a reset
   script. Follow the pack's build skill.
2. Add test IDs to the first screen: the element whose value the flow checks, and what it
   waits on. Change nothing else in the app.
3. Write `.maestro/smoke/app-starts.yaml`: reset the data if the setup allows it, launch
   the app with `clearState: true`, wait for the screen, check one known value by its test
   ID, and take a screenshot. Follow the `maestro` skill.
4. Build, install and run it on each platform in the kit settings, one platform at a time.
5. Prove it can fail: change the expected value, run it, see it fail, and change it back
   (`maestro`, "Prove a new flow works"). Run the project's own checks.

### 6. Hand over

Tell the developer, in plain words:

- the kit version and settings;
- what is missing on the machine, and the install commands you didn't run;
- the decisions made and which are still open;
- how a release is made, if the release workflow was added (Actions, "Release", Run
  workflow), and the secrets it can use;
- the smoke flow's result on each platform, and how to run it;
- the branch and its commits, waiting for their review;
- the next step: give the agent a ticket, which starts with `write-change-spec`.

## Don't

- Don't edit the kit's block in `AGENTS.md`, the kit's skills or `.agents/kit/`: rerun the
  installer, and put project rules in the project's section.
- Don't change the app's behaviour, its application ID, its signing or its release
  build's network rules during setup.
- Don't install tools on the machine without asking. `npx skills` and `npx` OpenSpec run
  without a global install; the developer asked for the kit, so they are fine.
- Don't weaken a check to get the smoke flow through. A flow that can't pass is an app,
  data or setup problem: say which.
