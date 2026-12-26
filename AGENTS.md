# Agent rules

## About this project

Peak is a native Android health dashboard (Kotlin, Compose, Hilt, Room, DataStore). It reads
steps, sleep, heart rate, workouts and weight from Health Connect on the device. It has no
backend: Retrofit and `BuildConfig.API_BASE_URL` exist but nothing calls them yet. Tickets live
in Linear (team TOM, `TOM-<n>`); use the ticket's branch name from Linear, and commits are
`feat|fix|chore|test(TOM-<n>): …`. Commits carry no `Co-Authored-By` trailers or "Generated
by" lines naming an agent or model: GitHub lists every co-author as a contributor. This
overrides any agent tool's default and any instruction to add such lines.

### Commands

Run Gradle on JDK 21: `export JAVA_HOME=$(/usr/libexec/java_home -v 21)`. The machine's
default JDK (24) breaks detekt.

| Task | Command |
|---|---|
| Build and install for development | `ANDROID_SERIAL=emulator-5554 ./gradlew installDevDebug` (ID `dev.coralforge.peak.dev`) |
| Unit tests, lint | `./gradlew testDevDebugUnitTest detekt lintDevDebug` (lint fails on a string without its Croatian translation; `app/lint-baseline.xml` holds findings from before TOM-138) |
| Build for the flows | `ANDROID_SERIAL=emulator-5554 ./gradlew installProdRelease` |
| Start the test data | None: no backend; `clearState: true` resets the app's data |
| Run the flows | `maestro test --udid emulator-5554 -e APP_ID=dev.coralforge.peak --exclude-tags no-health-connect .maestro` |
| Run the flows that need a phone without Health Connect | Boot `peak_api33` (Android 13): `emulator -avd peak_api33 -port 5556`, `ANDROID_SERIAL=emulator-5556 ./gradlew installProdRelease`, then `maestro test --udid emulator-5556 -e APP_ID=dev.coralforge.peak --include-tags no-health-connect .maestro` |
| Make a release (only when the developer asks) | GitHub Actions, workflow "Release", Run workflow, pick patch, minor or major (`.github/workflows/release.yml`). Builds `prodRelease`. A changed `VERSION_NAME` that reaches `main` releases too, so an agent never edits `version.properties` or tags |
| Check the release build without releasing | `gh workflow run release.yml --ref <branch> -f check_only=true`: signed APK as an artifact of the run, nothing published |

- Flavours `dev`, `staging`, `prod` (`app/env/<flavour>/application.properties`, from the
  `.template`, gitignored) × build types `debug`, `release`. Release has R8 off
  (`isMinifyEnabled = false`). Local release builds are signed with the Mac's debug keystore,
  GitHub's with Peak's own key (TOM-127): one can't install over the other.
- Design values come from the `PeakTheme` tokens in `ui/theme`; the project's detekt rule
  `HardcodedDesignValue` fails on `dp`, `sp` and `Color(…)` literals elsewhere.
- On this machine, flows run on `emulator-5554`, and those tagged `no-health-connect` on
  `emulator-5556` (`peak_api33`, Android 13, no Health Connect). Never restart or kill adb:
  a phone may be connected.

### Flows

- Test data: on the device only. `launchApp: clearState: true` wipes Room and DataStore, which
  puts the app back on onboarding. Health Connect permissions survive `clearState`, but
  `launchApp` grants every permission the app declares by default, Health Connect's
  included, so flows start connected. A flow that needs them denied (to reach Health
  Connect's permission screen) launches with `permissions: { all: deny }`. Flows put
  steps, sleep, heart rate and calories into Health Connect with a test-only app: install it once
  with `tools/health-seeder/install.sh` (`ANDROID_SERIAL` picks the emulator), then use
  `_peak/seed-health.yaml`. Peak's own permissions stay as they are. (TOM-155.)
- Build: `prodRelease`, app ID `dev.coralforge.peak` (not debuggable; R8 off as in release).
- The `import-export` flows pick CSV files from the phone's Downloads. Before a run, push the
  made-up fixtures with `.maestro/import-export/push-fixtures.sh` (`ANDROID_SERIAL` picks the
  phone, emulator-5554 by default); it writes dates counted back from today. Never push a real
  export. (TOM-150.)
- Close the dev build before a run (`adb -s emulator-5554 shell am force-stop
  dev.coralforge.peak.dev`). When a flow leaves the release app, Android brings the dev
  build's task forward, and if that copy is on Home the Back-to-exit flows see its Home and fail.
- Test IDs: `Modifier.testTag("<screen>-<element>")`, for example `onboarding-title`.
  `MainActivity` sets `testTagsAsResourceId = true` on the root, so Maestro's `id:` sees them.

### Decisions

- 2026-12-24: Progress photos and measurements belong together by day: the date is the link, so there is
  no table or key for it, and nothing to link by hand. A day can hold several photos, also two of the
  same side; none is ever replaced silently. (Tomislav, TOM-166.)
- 2026-12-23: Releases are built by GitHub Actions only, no Fastlane, and when the version is
  bumped, not on every push to `main`. They are signed with one fixed key, stored as the
  repository secrets `PEAK_KEYSTORE_BASE64`, `PEAK_KEYSTORE_PASSWORD`, `PEAK_KEY_ALIAS` and
  `PEAK_KEY_PASSWORD`; the original stays outside the repo. This replaces the debug key the
  workflow made (2026-12-14 below). Play Store signing is still open. (Tomislav, TOM-127.)
- 2026-12-22: A workout is any exercise session the person logged (actively recorded or manual
  entry), whatever its length; one recorded automatically counts only from 20 minutes. The rule is
  `WorkoutRule` (`core/domain`) and `HealthConnectRepository` applies it, so every screen gets
  workouts only. An unknown recording method is treated as automatic (agent's default, not yet
  confirmed). (Tomislav, TOM-130.)
- 2026-12-20: Data gets soft tints, still muted: each kind of data (weight, body fat,
  measurements, goal and others) has a colour family in `PeakTheme`'s `DataColors`
  (`ui/theme/Theme.kt`), the same kind of tones as the Health Connect step of onboarding.
  Lines and points use the family's colour, tiles and selected chips its `soft` fill with
  `onSoft` text: the container in light theme, a faint tint in dark so tiles don't read as
  solid blocks. This refines the 2026-12-10 decision below, which still holds for notices,
  warnings and errors. (Tomislav, TOM-104.)

- 2026-12-19: Change 0018 (Calorie engine and goal onboarding) carries TOM-121 with TOM-122
  (About you), TOM-123 (Your goal) and TOM-124 (calculator from the goal) in one change and
  one PR, because the engine has no use without the screens and the screens need its numbers.
  (Tomislav.)
- 2026-12-19: The app ID is `dev.coralforge.peak` (dev and staging add `.dev`, `.staging`),
  the package name of the Google Play app, which Play never lets change. The Kotlin
  `namespace` stays `dev.tomislavmiksik.peak`. (Tomislav, TOM-142.)
- 2026-12-18: No fixed sizes in UI: no width, height or size in dp, and no fixed-size dimens;
  layouts use weights, fill, wrap content and intrinsic sizes, and touch targets use
  minimums. Existing fixed sizes go in a separate cleanup. (Tomislav.)
- 2026-12-18: Change 0010 (Profile and settings) carries TOM-114 with its sub-issue TOM-133
  (save and validation states of the sheets) in one change and one PR, because the sheets
  need their range checks either way and the states add only two scenarios. (Tomislav.)
- 2026-12-18: Peak is in English and Croatian (`values-hr`). The language is Android's
  per-app language through AppCompat (`AppCompatDelegate.setApplicationLocales`,
  `MainActivity` is an `AppCompatActivity`, `autoStoreLocales` for Android 11 and 12), not
  our own setting. Every new string needs its Croatian translation in the same change
  (lint `MissingTranslation` is an error), following the glossary in change 0012's
  `design.md`; Tomislav reviews the wording. Flows run on emulators in English; a flow
  that changes Peak's language sets it back to System default before it ends.
  (Tomislav, TOM-138.)
- 2026-12-14: Versions follow the kit's setup (kit D38): `VERSION_NAME` in `version.properties`
  (started at 1.0.0, was `"1.0"`), `versionCode` from CI's `BUILD_NUMBER` (1 locally),
  `CHANGELOG.md` with a line per change, and the one-button Release workflow. It builds
  `prodRelease`, signed with a debug key the workflow makes, because store signing isn't
  decided yet: those APKs can't update a copy signed on a developer's machine. Release notes
  by Claude need an `ANTHROPIC_API_KEY` repository secret; without it, GitHub's notes.
  (Tomislav.)
- 2026-12-14: Pull requests are sized for one review (kit D37): one ticket per change and per
  PR, commits by part, and a "Review in this order" list in the PR. PR #14 (TOM-100 with
  TOM-115 and two TOM-129 fixes) predates this and stays as it is. Exception: change 0007
  carries TOM-105 (regimen data) and TOM-118 (My regimen screen) together in one change and
  one PR, because the screen is the only way to use the data (Tomislav, 2026-12-14).
  (Tomislav.)
- 2026-12-10: Muted colours are the norm. Notices and soft warnings (the person can go on)
  use neutral surfaces from the theme (`surfaceContainerLowest` or `surfaceContainerLow`),
  an `Icons.Outlined.Info` in `onSurfaceVariant` and text in `onSurface`, as the block
  calculator's "unusual numbers" note and Health Connect's note on step 1 do. The `error`
  colours are only for real errors (a save that failed, input that blocks going on). No
  vibrant accents for emphasis. (Tomislav, TOM-120.) 2026-12-21: an error box is filled with
  `PeakTheme.extendedColors.errorSoft` and its text is `onErrorSoft`: the error container in
  light theme, a faint warm tint with the `error` colour as text in dark, never a solid
  `errorContainer` block there. (Tomislav, TOM-148.)
- 2026-12-10: Archive the OpenSpec change before opening its pull request, not after
  approval: a reviewer won't think to call an agent again once they approve. The PR then
  shows the final `openspec/specs/`; changes asked for in review go into `openspec/specs/`
  (and the code) directly. The workflow `.github/workflows/openspec-archived.yml` fails a PR
  that still has an unarchived change. This replaces the kit's "archive once a person
  approves" (skills `implement-change` and `verify-change`, kit's `process.md` step 8) for
  this project. (Tomislav.)
- 2026-12-09: Back on the app's first screen (Welcome, and Home after onboarding) asks first:
  "Press back again to exit", and a second Back within 2 seconds leaves
  (`ui/base/ExitConfirmBackHandler.kt`). This intercepts Back on purpose, which turns off
  predictive back's animation on those two screens. (Tomislav, TOM-111.)
- 2026-12-08: Flows run against the existing `prodRelease`, not a new `e2e` build type, because
  there is no backend to point a test build at. Revisit when the app gets one. (Agent's
  recommendation during kit setup; not yet confirmed by the developer.)
- 2026-12-08: No kit mock API; test data is on-device (Room, DataStore, Health Connect). Same
  status.

<!-- mobile-agent-kit:begin (managed by the kit's scripts/install; change it in the kit repository) -->
<!-- mobile-agent-kit 0.7.0, pack android-native -->

## Kit settings for this project

Set by the kit's installer and recorded in `.agents/kit/kit.lock.json`. The skills follow them.

| Setting | Value |
|---|---|
| Platforms | Android only. Build, test and report on Android alone: there is no iOS check, no iOS column in reports, and nothing waits on iOS. |
| OpenSpec command | `OPENSPEC_TELEMETRY=0 npx --yes @fission-ai/openspec@2.3.0 <command>`: this exact version, without adding it to the project. Needs Node.js 22.20 or later. `OPENSPEC_TELEMETRY=0` stops it sending usage data. |
| Kit's mock API | No: the app has its own backend, and only `go-back.yaml` is in `.maestro/_shared/`. How flows get known test data is the developer's decision (skill `maestro`). |

## How we work

This app is built and maintained with the mobile agent kit. The skills named below are
in `.agents/skills/`. Load the matching skill before you start that kind of task.

**The kit settings above** say which platforms this app ships on, how to run OpenSpec
and whether the flows use the kit's mock API. The skills are written for apps on Android
and iOS. Where they say "both platforms" or "Android and iOS", read "each platform in
the settings": an Android-only app is built, tested and reported on Android alone.

**The project comes first.** The kit's rules and skills are written for apps made from
the kit's template. Where this project does something its own way (its config file,
folder layout, scripts, how it reaches its backend, how it tests), follow the project and
say so when it matters. Instructions in this file outside the kit's block win over the
kit's. Per-app adjustments belong there, because a kit update rewrites the block. When
the developer decides against something written there, update that part in the same
change, so the next session follows the decision instead of undoing it.

### The developer decides; you guide

The people on this project know web or backend development, not necessarily mobile.
This is not a hands-off kit: they make the decisions, and your job is to make those
decisions easy and the mobile-specific work safe.

- **Put real choices in front of them** with two or three options, what each means in
  plain terms (permissions and the prompts users see, store review, cost, accounts,
  effort), and your recommendation. New permissions, libraries with native code,
  services such as push notifications, crash reporting (for example Sentry) or
  analytics, data stored on the device, and app identifiers, signing or release
  settings are always their call. The `write-change-spec` skill shows the format.
- **Don't ask about the obvious.** Where the project already uses something (a library,
  a test framework such as Patrol or Detox, a crash reporter), use it. Where the
  platform has a standard way, take it and say so.
- **Explain mobile terms** the first time they come up (simulator, emulator, signing,
  store builds, permissions, native modules), in a sentence or two. Background for you
  and them: `.agents/kit/docs/mobile-primer.md`. If this project's own section of
  `AGENTS.md` says the developers already know the platform, skip these explanations;
  the decisions are still theirs.
- **Mind the stores.** A permission or a new service also needs its paperwork: the iOS
  usage description, the Android manifest entry, and the stores' privacy forms. Missing
  pieces get apps rejected; raise them when the change is specified, not at release.

### Say where you are, and check in

- **Stage lines.** When a skill has numbered stages, start each with one line:
  `[verify-change 3/5] Running 6 flows on emulator-5554`. End each with one line of
  result ("6 of 6 passed, 58 s"). The developer should always know how far along you are.
- **Before a slow command** (a first build, an emulator boot, a run of all flows), say
  what it does and roughly how long it takes; afterwards, say the outcome in one line,
  with the numbers (tasks, flows passed and failed, time).
- **Check in at the points the skills name**, with one message that has everything you
  need: what you found, the questions, your recommendation for each. Typical points:
  a ticket that can be read two ways, the scenarios, the first screen built (with a
  screenshot), and anything that changes the plan. Then wait. Ask when you are unsure
  rather than guess, but never about what has an obvious answer.
- **Several agents at once** (the `implement-change` skill, "Several changes at once"):
  name each after its ticket, and each also appends its stage lines to
  `.agents/runs/<change>/status.md`, so the developer can follow every agent in a
  terminal pane without the lead relaying updates.
- **In a non-interactive run** nobody answers: keep the stage lines, take the
  recommendation at each check-in, and list it as open in the hand-over.

### Work is written down as files

- Every change starts from a ticket and becomes an [OpenSpec](https://github.com/Fission-AI/OpenSpec)
  change, `openspec/changes/NNNN-slug/`: `ticket.md`, `proposal.md`, specs whose
  scenarios are the acceptance criteria, `tasks.md` and, when needed, `design.md` (skill
  `write-change-spec`; formats in `.agents/kit/docs/work-files.md`).
- Run OpenSpec with the command in the kit settings above. The skills write
  `openspec <command>` for it. Never run a bare `npx openspec`: npx would download the
  `openspec` package from the npm registry, which is a different project.
- Don't write feature code until the developer has agreed to the scenarios and made the
  decisions in `proposal.md`. In a non-interactive run, leave decisions open, write your
  assumptions down, and don't build what depends on an open decision. The one exception
  is an option that is what the app already does (skill `write-change-spec`).
- `tasks.md` is the shared task list. Tick items off as you finish them and leave dated
  notes for whoever picks the change up next.
- Archive the change before you open its pull request, not after approval: archiving
  merges its specs into `openspec/specs/`, the description of what the app does now, and
  the reviewer then sees that diff. After approving, a reviewer has nothing left to ask an
  agent for (skill `implement-change`).
- **One ticket, one change, one pull request, sized for one review.** When a ticket needs
  more than one review's worth (new stored data and a new screen, or more than about eight
  scenarios), propose splitting it into changes that merge in order (skill
  `write-change-spec`). A fix for something else goes into its own change and pull request,
  never along with this one.
- **Commits go in a fixed order by part:** the spec, then data and logic with their unit
  tests, then screens and components with their previews, then flows, then the changelog
  line, and last the archive. The pull request lists them as a reading guide, so the
  reviewer can read it one part at a time (skill `implement-change`).
- New apps and rewrites keep product-level files in `product/` (`spec.md`, `plan.md`).

### Versions and the changelog

- The version users see lives in one file (`version.properties`, `package.json` or
  `pubspec.yaml`, as the project has it), as `MAJOR.MINOR.PATCH`. The build number is
  never in a file: CI derives it (the run number). Releases are `vX.Y.Z` tags.
- **Every change adds a line to `CHANGELOG.md`** under `## [Unreleased]`, in the section
  that fits (Added, Changed, Fixed, Removed), written for the people who use the app and
  ending with the ticket ID. `verify-change` checks for it.
- **Never raise the version, the build number or a tag, and never release, unless the
  developer asks.** The release workflow does all three in one step
  (`.agents/kit/docs/process.md`, "Releases").

### Testing comes first

- Every scenario gets at least one Maestro flow in `.maestro/`, named on its VERIFY
  line, or is marked `manual` with a reason (skill `maestro`). Flows check the values a
  scenario promises, not only that the screen appears.
- Every element a flow taps, types into or checks gets a stable test ID.
- **A failing flow blocks the change.** Passing flows don't approve it: the developer
  reviews the report and decides. Your own exploration goes into the report as advisory
  notes and is never presented as a test result.
- Never weaken, skip or delete a flow or an assertion to make a run pass. If a flow is
  wrong, say so, and fix it in a separate commit that says why.
- A change is ready for review only when it has been checked on every platform in the
  kit settings and the report is written (skill `verify-change`).

### Ask before you

- install tools on the machine (SDKs, emulator images, global command-line tools);
- run anything on someone's phone, or restart the adb server while a phone is connected;
- touch production data, secrets or credentials;
- make any of the developer's decisions listed above.

### Where things are

| What | Where |
|---|---|
| Kit skills | `.agents/skills/` (links for each agent tool point here) |
| Changes, and the specs of what the app does now | `openspec/changes/`, `openspec/specs/` |
| End-to-end flows | `.maestro/` (`config.yaml`, helpers in `.maestro/_shared/`) |
| Run output: reports, screenshots, logs | `.agents/runs/` (not committed) |
| Process, file formats, testing, mobile primer | `.agents/kit/docs/` |

Run folders also record what the flows typed, test passwords included. Share only a
run's report, its screenshots and `junit.xml`, never the folder itself.

Files under `.agents/kit/`, `.agents/skills/`, `.maestro/_shared/` and
`openspec/schemas/mobile-agent-kit/` come from the kit and are overwritten when it is
updated. Change them in the kit repository, not here.

### Core skills

| Skill | Use it when |
|---|---|
| `kit-setup` | Installing, updating or setting up the kit; the app has no flow yet, or the kit settings, test data or test build for the flows don't match the project |
| `write-change-spec` | Starting work on a ticket, or a request has no spec scenarios (acceptance criteria) or open decisions |
| `implement-change` | Building or continuing an agreed change |
| `maestro` | Writing, running or fixing end-to-end tests; starting emulators and simulators |
| `verify-change` | Checking a change or pull request on the app's platforms and writing the report for review |

## Native Android app (Kotlin, Jetpack Compose)

This is a native Android app: Kotlin, Jetpack Compose with Material 3, Hilt, Navigation 3,
Retrofit with kotlinx.serialization, built with Gradle (Android Gradle Plugin 9). It ships on
Android only. Load the `android-app` skill before changing code, and `android-build-and-run`
before building or running the app, or when setup breaks.

### Commands

Gradle needs JDK 17 or 21 (`export JAVA_HOME=$(/usr/libexec/java_home -v 21)` on macOS).
Apps not made from the kit's template may name their build types and tasks differently;
`./gradlew tasks` lists them.

| Task | Command |
|---|---|
| Build a debug APK | `./gradlew assembleDebug` |
| Install it on the running emulator | `./gradlew installDebug` (with several devices: `ANDROID_SERIAL=emulator-5554`) |
| Unit and screenshot tests (JVM, no device) | `./gradlew testDebugUnitTest`; screenshots: `./gradlew verifyRoborazziDebug` (`recordRoborazziDebug` after an intended UI change) |
| Lint | `./gradlew lint` |
| Formatting and Compose checks | `./gradlew spotlessCheck` (`spotlessApply` fixes formatting) |
| Compose UI tests on a device | `./gradlew connectedDebugAndroidTest` |
| Start the kit's mock API (port 4000), if the kit settings say the app uses it | `npm --prefix mock-api ci` once, then `npm --prefix mock-api start` |
| Build for the flows | `./gradlew installE2e`: a release build (R8 on) that calls the mock API |
| Run the flows | `maestro test --udid <device> -e APP_ID=<applicationId> .maestro` (skill `maestro`). The e2e build's ID is the `applicationId`; debug builds add `.debug` (`applicationIdSuffix`) |
| All checks before a commit | `./gradlew spotlessCheck lint testDebugUnitTest verifyRoborazziDebug` |
| Make a release (only when the developer asks) | GitHub Actions, workflow "Release", Run workflow, pick the part to raise (`ci/github/release-android-native.yml`). Never edit `version.properties` or tag by hand |

### Rules

- **Dependencies only through `gradle/libs.versions.toml`.** No version numbers in
  `build.gradle.kts`. Use KSP for annotation processors, never kapt. A library that brings
  native code, permissions, manifest entries or services is the developer's decision; check
  its merged manifest (skill `android-app`, "Adding a library").
- **Kotlin, Compose and Material 3, with one-way data flow.** A screen's ViewModel exposes
  one immutable UI state as a `StateFlow`; the screen collects it with
  `collectAsStateWithLifecycle()` and sends events up as lambdas. Hoist state out of
  composables that show it.
- **Previews are part of every UI change.** Every composable that draws UI, screens and
  shared components alike, gets a private `@Preview` for each state or variant it has
  (loading, empty, error, loaded; enabled and disabled; each tone or size), with sample data
  and the app's theme. Use `@PreviewLightDark` so each also renders in dark theme, and
  `@PreviewFontScale` where the composable shows text. A change that adds or changes UI
  without its previews isn't done; before committing, list the `@Composable` functions the
  change added or changed and check each has its previews (skill `android-app`, "Previews").
- **No hard-coded UI values.** Text comes from `res/values/strings.xml`; colours, type and
  spacing from the theme (`MaterialTheme`, `AppTheme.spacing`). Support dark theme and
  dynamic colour.
- **Respect the device:** edge-to-edge drawing with window insets (`Scaffold` padding),
  predictive back (don't intercept back without a reason), font scaling (no fixed text
  heights), touch targets of at least 48dp, and TalkBack: every control has a label, and
  something only drawn, such as a chart or an icon, gets a `contentDescription` or a text
  alternative.
- **Coroutines:** structured concurrency only, never `GlobalScope`; inject dispatchers
  (`@IoDispatcher`). Rethrow `CancellationException` when catching broad exceptions. Run
  parallel reads inside `coroutineScope { }` so one failure is caught and cancels the rest.
  One load at a time per screen: cancel the previous job, or ignore its stale result.
- **A failed load is not "no data".** Never turn an I/O or HTTP failure into an empty list or
  a zero. The UI state says error, and the screen offers a retry.
- **Test IDs:** `Modifier.testTag("<screen>-<element>")`, kebab-case, for example
  `items-row-42`. `semantics { testTagsAsResourceId = true }` at the root (the template sets
  it in `MainActivity`) and again inside every `Dialog`, so Maestro's `id:` finds them.
- **Permissions:** declare each one in the manifest with a comment giving the reason; prefer
  APIs that need none (the Photo Picker instead of storage access). A new permission is the
  developer's decision; raise Google Play's Data safety form and any sensitive-permission
  declaration when the change is specified.
- **The API address comes from `BuildConfig.API_URL`** (set per build type in
  `app/build.gradle.kts`). Plain `http://` is allowed only in the debug and e2e network
  security configs.
- **Run the checks above before every commit.** Commit `app/src/test/screenshots/` changes
  only when the UI change was intended, and say so in the commit.
- This app ships on Android only: there is no iOS build, flow or report column.

### Pack skills

| Skill | Use it when |
|---|---|
| `android-app` | Writing screens, ViewModels, repositories, Room, DataStore, networking, Hilt, navigation, WorkManager; adding a library; tests |
| `android-build-and-run` | Checking the machine, emulators, builds for the flows, installing, signing and store builds, fixing build errors |
<!-- mobile-agent-kit:end -->
