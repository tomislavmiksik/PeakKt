# Testing

Every change is checked end to end on each platform the app ships on (the kit settings
in `AGENTS.md` name them): an Android emulator, an iOS simulator, or both.

- Maestro flows are the hard check: a failing flow blocks the change.
- The agent writes up what happened in a short report, with screenshots.
- A person reads the report and approves the change, or sends it back.

## The spine: Maestro

[Maestro](https://docs.maestro.dev) runs end-to-end tests written as YAML "flows". A flow
drives the app the way a user does: it taps, types, scrolls and checks that something is
visible. It works at the UI level, so the same approach covers native iOS, native
Android, Flutter and React Native apps.

Maestro talks to Android emulators through `adb` and to iOS simulators through Xcode's
tools. `maestro mcp` exposes the same abilities to agents as MCP tools.

```yaml
appId: ${APP_ID}
tags: [items]
---
# Creating an item adds it to the list
- runScript: ../_shared/reset-api.js     # start from the seed data
- launchApp:
    clearState: true
- tapOn:
    id: items-add                        # testID="items-add" in the app
- tapOn:
    id: item-form-name
- inputText: Hex keys
- tapOn:
    id: item-form-save
- extendedWaitUntil:                     # wait for a condition, never a fixed time
    visible: "Hex keys.*"
    timeout: 10000
- takeScreenshot: item-created
```

If a project already tests with another framework, such as Patrol (common in Flutter
apps) or Detox (React Native), the agent uses that one instead. The same rules apply:
known data, waits on conditions, and screenshots as evidence.

## Tests below the flows

Packs add faster tests that catch mistakes before a device build. They are advisory to
the change, like the agent's exploration, but a project's own rules can make them block a
commit:

| Pack | Tests |
|---|---|
| Expo | TypeScript, ESLint and `expo install --check` (`npm run check`) |
| Native Android | Android Lint, Spotless with ktlint and compose-rules, unit tests of ViewModels with fake repositories, Roborazzi screenshot tests on the JVM, Compose UI tests on the emulator (`./gradlew spotlessCheck lint testDebugUnitTest verifyRoborazziDebug`) |

A screenshot test proves only that a screen still looks like its reference image; the
flows prove the app works against the backend.

## Who decides

| Who | Role |
|---|---|
| **The flows** | The hard check. They are the YAML files committed in `.maestro/`, and they run the same way every time. Maestro's exit code says whether they all passed on a platform. A failing flow blocks the change |
| **The agent** | Decides nothing. It makes the builds, runs the flows, collects the evidence and writes the report. It may explore the app and add advisory notes |
| **A person** | Reads the report and the code, and approves the pull request or sends it back |

- **The agent's exploration is advisory.** The agent may poke around the app (through
  `maestro mcp`, screenshots or similar tools) to find things the flows don't cover:
  - odd layouts;
  - unclear copy;
  - dark mode or large-text problems;
  - edge cases.

  Its findings go into the report's advisory section. They can lead to a new flow or a
  new ticket, but they never pass or fail the change.
- **Only a person can override a failing flow.** They must write down the reason and
  open a ticket to fix the flow. Nobody deletes or weakens a flow to get a change through.

This split keeps the hard check deterministic: a model having a bad day can't merge a
broken change, and can't block a good one. The judgement that remains is whether the
change does what the ticket asked. That judgement stays with a person, who sees evidence
(exit codes and screenshots) rather than the agent's claims.

## What a check does

The `verify-change` skill walks the agent through these steps. Each step uses the
platform's standard tools. With the kit's harness extras, Claude Code and opencode run it
in a separate `change-verifier` subagent: it starts without the reasoning of the agent
that wrote the change, so it reads the screenshots against the scenarios as a reviewer
would ([harnesses.md](harnesses.md#harness-extras---harness)).

1. **Make test builds.** A test build is a release build for the simulator and the
   emulator, so no dev server is involved. In the Expo pack, these are
   `npx expo run:ios --configuration Release` and `npx expo run:android --variant release`
   with `APP_VARIANT=test` (the `expo-build-and-run` skill). In the native Android pack it
   is `./gradlew installE2e`: the release build with R8, signed with the debug key and
   calling the mock API (the `android-build-and-run` skill).
2. **Start the backend** the flows need, usually the app's mock API (`npm run api`), and
   check that it answers.
3. **Boot the devices**: an Android emulator, an iOS simulator, or both (the `maestro`
   skill). A platform the app doesn't ship on has no build, no run and no report column.
   The Android build calls the backend at `10.0.2.2`, which is how the emulator reaches
   the computer it runs on. The iOS simulator uses `localhost`.
4. **Run every flow** on each platform with JUnit output and screenshots:

   ```sh
   maestro test --udid <device> -e APP_ID=<app id> --format junit \
     --output <run>/<platform>/junit.xml --test-output-dir <run>/<platform> .maestro
   ```

   The exit code is the hard check for that platform. The run folder also records what
   the flows typed, test passwords included, so only the report, its screenshots and
   `junit.xml` ever leave the machine.
5. **Read the results.** The agent sorts each failure into one of three kinds:
   - an app bug;
   - a flow bug;
   - an environment problem.

   It fixes environment problems, such as a dropped device or a stale build, and reruns.
   It changes nothing in the app or its flows while verifying.
6. **Check the evidence.** A passing flow proves only what it asserts. The agent holds
   each scenario's screenshots against the scenario and the test data: are the values
   right, does anything sit under the status bar, do before and after differ? A
   contradiction goes to the top of the report for the reviewer.
7. **Explore the changed screens** as an advisor.
8. **Write the report** from the skill's template, in `.agents/runs/<run>/report.md`.

The check runs against a commit, and the builds must leave the working tree unchanged,
so the report names exactly what was tested.

## The report

The report is meant to be reviewed in two minutes. In order, it has:

1. **A header** with each platform's flow count and exit code. It also says that the
   decision is waiting for review.
2. **Needs attention.** Failing flows, screenshots that contradict their scenario,
   scenarios checked by hand (with the steps for the reviewer), scenarios without a flow,
   a platform that didn't run, a rerun after a dropped device, and files the build
   changed. If there is nothing, it says "Nothing."
3. **Scenarios.** One row per scenario in the change's specs (its acceptance criteria),
   with the flows on its VERIFY line, a status for each platform, and links to the
   screenshots those flows took.
4. **Failures.** For each one: the failing step, the error, the failure screenshot, and
   the agent's diagnosis.
5. **Flow files changed** in the change, so the reviewer can check that no assertion was
   weakened.
6. **The agent's advisory notes.** The expected outcome in its own words, findings with a
   severity, gaps between the ticket and the diff, and suggested follow-ups.
7. **Run details**: devices, OS versions and build commands.

A scenario's status on each platform is one of these:

| Status | Meaning |
|---|---|
| passed | Every flow on its VERIFY line passed on that platform in this run |
| failed | One of those flows failed |
| not run | It names no flow, or the platform or flow didn't run (no device, a failed build) |
| manual | A person checks it on a device; the reason is given |

An example from a real run is in [examples/verification-report/](examples/verification-report/report.md):
INV-1 with kit 0.2.0, with the screenshots it links (downscaled) and without the logs.
It predates OpenSpec changes, so it has acceptance criteria numbered `AC-1` and so on
where reports now have scenarios.

## Writing good flows

The `maestro` skill has the details. In short:

- **Select by test ID** (`id:`), which maps to `testID` in React Native. Use visible text
  only for assertions about copy.
- **Check values, not just presence.** A flow that only asserts that elements exist
  passes when they show the wrong numbers. Check what the scenario's THEN promises;
  against a live backend, ask the backend for the expected value while the flow runs.
- **Start from a known state.** Reset the backend with a `runScript` call, and launch
  with `clearState: true`.
- **Wait for conditions**, never for fixed times: `extendedWaitUntil` with a timeout.
- **Take a screenshot** where each scenario's THEN is checked, named after the flow
  file. That screenshot is the evidence in the report.
- **One flow per scenario or per user journey**, named after what it checks.
- **Never use `optional: true`** to hide a failing step, and never delete an assertion to
  make a run pass.

## Devices: emulators, simulators and phones

Flows run on emulators and simulators. CI can create them from scratch, and they behave
the same every time.

Some checks still need real phones:

- camera;
- Bluetooth;
- push notifications;
- performance;
- real network conditions.

Those scenarios end with `- **VERIFY** manual (<reason>)` in the spec, and the report
lists them as manual, with the steps for the reviewer. See [mobile-primer.md](mobile-primer.md) for the
differences.

Offline behaviour is in between: Maestro can switch on airplane mode on an Android
emulator, but iOS simulators share the computer's network. Offline scenarios get a flow
tagged `android-only` and are manual on iOS.

## Runners

- **iOS simulators** need macOS.
- **Android emulators** need Linux with KVM (hardware virtualisation), or a Mac.

The CI plan has two runners:

- a container image with the command-line tools, on Linux, for Android;
- a macOS runner (a Mac mini) for iOS.

Both run the same commands as above (see [../ci/README.md](../ci/README.md)). Only two
operations depend on the git host: reading the ticket, and posting the report and a
status to the PR.
