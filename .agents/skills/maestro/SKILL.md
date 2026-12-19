---
name: maestro
description: Writes and runs Maestro end-to-end tests (YAML flows in .maestro/) on Android emulators and iOS simulators. Covers test IDs and selectors, lazy lists, starting from known data, checking values against a live backend, offline checks, the shared helpers, finding and booting devices, running flows with JUnit output and screenshots, reading failures, and fixing flaky flows. Use when a spec scenario (an acceptance criterion) needs a test, when adding, changing or running end-to-end tests, or when a flow fails.
license: Proprietary, internal use only
metadata:
  kit: mobile-agent-kit
  kit-version: "0.7.0"
---

# Maestro end-to-end tests

[Maestro](https://docs.maestro.dev) tests an app the way a person uses it: it taps,
types and checks what is on the screen. Tests are YAML files called flows, kept in
`.maestro/`, and the same flow runs on an Android emulator and an iOS simulator.

Flows are the hard check in this kit: when one fails, the change isn't ready. A person
still looks at the evidence and approves the change (the `verify-change` skill).

**Another framework already in use?** If the project tests with Patrol (common in
Flutter apps) or Detox (React Native), use that one and its conventions, and don't add
Maestro next to it without asking. The rules below about known data, waits and
evidence still apply.

## Before you start

- `maestro --version` prints 2.x. Not installed? Ask the developer before installing it
  (docs.maestro.dev has the install command).
- An Android emulator and an iOS simulator are running ([Devices](#devices)), or only
  the one the app needs: the kit settings in `AGENTS.md` list the app's platforms. In
  an app on one platform, skip everything below about the other.
- The app under test is installed on them, built as the pack's build skill describes.
- The backend the flows use is running: in apps from the kit's template, `npm run api`;
  otherwise the project's own test backend.

## Where flows live

```
.maestro/
  config.yaml                    runs every flow in the subfolders and skips helpers
  _shared/                       helpers installed by the kit
  smoke/app-starts.yaml          the app opens
  items/quantity-increase.yaml   one file per scenario or user journey
```

- Name flows `.maestro/<feature>/<what-it-checks>.yaml`. File names must be unique
  across `.maestro/`; reports refer to flows by name.
- The scenario's `**VERIFY**` line in the change's spec names the flow file, and the
  flow's first comment names the scenario.
- `config.yaml` makes `maestro test .maestro` include the subfolders. YAML helpers are
  tagged `helper`, which `config.yaml` excludes; without the tag a helper would run as a
  test of its own:

  ```yaml
  flows:
    - "**"
  excludeTags:
    - helper
  ```

| Helper | What it does |
|---|---|
| `_shared/reset-api.js` | Restores the mock API's seed data; every flow starts with it |
| `_shared/create-record.js` | Creates a record and puts its ID in `${output.recordId}` |
| `_shared/check-record.js` | Reads a record back through the API and checks one field, to prove a change was saved |
| `_shared/fail-requests.js` | Makes the next matching API requests fail, to test error states |
| `_shared/go-back.yaml` | Goes back one screen: system back on Android, the navigation bar's back button on iOS |

The four `.js` helpers work with the kit's mock API, and the installer adds them only
when the kit settings say the app uses it (`--mock-api`). If the app uses its own
backend, they aren't there and don't apply. How the flows get known test data (a
seeded local server, a test account, a reset script) is then the developer's decision:
put it to them as the `write-change-spec` skill describes, write the answer in the
change's `design.md`, and use it in the flows. `go-back.yaml` works in any app.

**When the backend's data can change under the flow** (a shared test server, live
data), don't hard-code the expected numbers. Ask the backend in a `runScript` while the
flow runs, then check the screen against its answer:

```yaml
- runScript:
    file: expected-low-stock.js   # asks the API with the test account, sets output.lowStock
- extendedWaitUntil:
    visible: { id: home-low-stock-count, text: "${output.lowStock}" }
    timeout: 10000
```

Work the expected value out from the scenario's own definition, with the backend's
filters where it has them. Don't copy the app's code into the script: a check that
repeats the app's logic repeats its mistakes.

## Shape of a flow

Start from [assets/flow.yaml](assets/flow.yaml):

```yaml
appId: ${APP_ID}
tags: [items]
---
# Scenario: Tapping + raises the quantity and saves it (items)
- runScript: ../_shared/reset-api.js
- runScript:
    file: ../_shared/create-record.js
    env:
      COLLECTION: items
      BODY: '{"name": "Cable ties", "quantity": 3}'
- launchApp:
    clearState: true
- tapOn:
    id: items-row-${output.recordId}
- tapOn:
    id: item-qty-increase
- extendedWaitUntil:
    visible:
      id: item-quantity
      text: "4"
    timeout: 10000
- takeScreenshot: quantity-increase-4
- runScript:
    file: ../_shared/check-record.js
    env:
      COLLECTION: items
      ID: ${output.recordId}
      FIELD: quantity
      EXPECTED: "4"
```

- `APP_ID` is the app's ID (the Android package and the iOS bundle ID in the app's
  config). Pass it when you run flows: `-e APP_ID=com.example.inventory`.
- The helpers call the mock API at `http://localhost:4000`. Flow scripts run on the
  computer, not on the device, so `localhost` is right for both platforms. Pass
  `-e API_URL=…` if the API runs somewhere else.
- No `name:` in the header: the file name identifies the flow.
- First line after `---`: a comment naming the scenario the flow checks and its
  capability, `# Scenario: <name> (<capability>)`, one line per scenario.

## Rules

1. **Start from a known state.** Reset the backend with `../_shared/reset-api.js` (or the
   project's own way; see the helpers above), create the records the scenario needs
   with `../_shared/create-record.js`, and launch with
   `clearState: true`. Never depend on data another flow created.
2. **Select by test ID** (`id:`). In React Native, `id` matches the `testID` prop; in
   Compose, `Modifier.testTag(...)` with `testTagsAsResourceId = true` on the screen;
   in Android views, the view's resource ID. Use `text:` for assertions about copy the
   user sees. Never use screen coordinates or `index:`.
3. **Wait for conditions, not time.** Use `extendedWaitUntil` with a `timeout` after
   anything that hits the network. Never use fixed sleeps.
4. **Check what the scenario promises, not only that the screen is there.**
   `assertVisible: { id: items-list }` proves that the list rendered, not that it shows
   the right items. Check the values, labels and states the scenario's THEN names,
   and persistence where it matters: go back, reopen, check again. When the scenario
   saves something, also check that the backend has it, with
   `../_shared/check-record.js`. A screen can show a value the app never saved, for
   example when the app updates the screen before the server answers. When the
   scenario is about something updating (pull to refresh, sync), change the data
   behind the screen first, through the API, then refresh and check for the new value.
5. **Screenshot the evidence.** Add `takeScreenshot: <flow file name>-<what>` right
   after the assertion that proves the scenario, for example `quantity-increase-4` in
   `quantity-increase.yaml`. Flow file names are unique, so the screenshot names are
   too. The report shows them next to the scenario.
6. **Cover both platforms in one flow.** Where they differ, use
   `runFlow: { when: { platform: iOS }, … }`; see
   [references/maestro-cheatsheet.md](references/maestro-cheatsheet.md).
7. **No `optional: true`** to get past a failing step, and never delete or weaken an
   assertion to make a run pass. If a flow is wrong, say so and fix it in its own commit.
8. **One scenario or one user journey per flow.** Long flows hide which part failed.
9. **Tag flows that can run on one platform only** `android-only` or `ios-only`; the
   other platform's run skips them ([Run flows](#run-flows)). The report shows that
   platform as manual, with the reason. In an app on one platform, no tag is needed.
10. **Scroll to the element you check, not to its section.** Lazy lists (Compose
    `LazyColumn`, `RecyclerView`, React Native's `FlatList`) only build the rows on
    screen, so an element further down isn't in the element tree yet, and a section
    title on screen says nothing about the rows below it. Use
    `scrollUntilVisible: { element: { id: items-row-42 } }` on the element the flow
    asserts on.

## Offline

On an Android emulator, `setAirplaneMode: enabled` takes the device offline. iOS
simulators share the computer's network and have no airplane mode, so offline scenarios
are checked by hand on iOS. Tag the flow `android-only`, and end the scenario in the spec
with this VERIFY line:

```markdown
- **VERIFY** flow `.maestro/items/offline-banner.yaml` on Android; manual on iOS (simulators have no airplane mode)
```

Switch the network back on even when the flow fails:

```yaml
appId: ${APP_ID}
tags: [items, android-only]
onFlowComplete:
  - setAirplaneMode: disabled
---
# Scenario: The list stays readable offline, with a banner (items)
- setAirplaneMode: disabled
- runScript: ../_shared/reset-api.js
- launchApp:
    clearState: true
- extendedWaitUntil:
    visible: { id: items-row-1 }
    timeout: 10000
- setAirplaneMode: enabled
# … reopen the screen, then check the cached rows and the banner
```

## Devices

Pass a device ID to every Maestro command. With more than one device connected, Maestro
asks which to use, and an agent can't answer.

| | Android emulator | iOS simulator |
|---|---|---|
| Running devices and their IDs | `adb devices` (for example `emulator-5554`) | `xcrun simctl list devices booted` (a UUID) |
| Devices you can start | `emulator -list-avds` | `xcrun simctl list devices available` |
| Start one | `emulator -avd <name> -no-snapshot-save > /dev/null 2>&1 &`, then wait until `adb -s emulator-5554 shell getprop sys.boot_completed` prints `1` | `xcrun simctl boot <UUID>`; `open -a Simulator` shows it |
| Install a build | `adb -s emulator-5554 install -r app.apk` | `xcrun simctl install <UUID> MyApp.app` |
| Open the app from the shell | `adb -s emulator-5554 shell am start -W -n <package>/<activity>`, for example `com.example.inventory/.MainActivity`. `-W` waits until it has started. Not `monkey`: it sends random events and its exit code says nothing about the launch | `xcrun simctl launch <UUID> <bundle ID>` |

- Nothing set up yet? `maestro start-device --platform android` (or `ios`) creates and
  starts one. On Android it downloads a system image the first time: ask first.
  Details, plus dark mode, text size and screenshots:
  [references/devices.md](references/devices.md).
- `adb devices` also lists phones that are plugged in or paired over Wi-Fi. Don't run
  tests on someone's phone unless they ask, and don't restart the adb server
  (`adb kill-server`) while a phone is connected: that disconnects it.

## Run flows

Keep each verification's output in a run folder, `.agents/runs/<date>-<change>/`, which
git ignores. Run the platforms one after the other:

```sh
run=.agents/runs/$(date +%Y%m%d-%H%M)-0001
mkdir -p "$run/android" "$run/ios"

maestro test --udid emulator-5554 -e APP_ID=com.example.inventory \
  --exclude-tags ios-only \
  --format junit --output "$run/android/junit.xml" --test-output-dir "$run/android" \
  .maestro > "$run/android/maestro.log" 2>&1
echo "android: exit $?"

maestro test --udid <simulator UUID> -e APP_ID=com.example.inventory \
  --exclude-tags android-only \
  --format junit --output "$run/ios/junit.xml" --test-output-dir "$run/ios" \
  .maestro > "$run/ios/maestro.log" 2>&1
echo "ios: exit $?"
```

- An app on one platform runs only that platform's command, and needs no
  `--exclude-tags`.
- **One run per device at a time.** Two Maestro runs on one emulator or simulator break
  each other: both fail with `DeviceServerDiedException` or lose elements mid-flow. When
  other agents, sessions or tools may use the same device, take its lock in the same
  shell command as the run, so the lock goes when the run ends, failed or not:

  ```sh
  lock="$HOME/.cache/mobile-agent-kit/locks/emulator-5554"; mkdir -p "${lock%/*}"
  until mkdir "$lock" 2>/dev/null; do
    pid=$(cut -d' ' -f1 "$lock/owner" 2>/dev/null)
    if [ -n "$pid" ] && ! kill -0 "$pid" 2>/dev/null; then rm -rf "$lock"; continue; fi
    echo "emulator-5554 is busy: $(cat "$lock/owner" 2>/dev/null)"; sleep 60
  done
  echo "$$ 0001-quantity-stepper" > "$lock/owner"; trap 'rm -rf "$lock"' EXIT
  maestro test --udid emulator-5554 … .maestro > "$run/android/maestro.log" 2>&1
  ```

  The owner line names the change, so a waiting agent can say who it waits for. A lock
  whose process has gone is stale and is taken over. Use the same lock folder for every
  app and every tool on the computer. Installing a build (`adb install`) doesn't need it.
- To run a single flow, give its path instead of `.maestro`.
- Check new or edited flows first: `maestro check-syntax .maestro/items/x.yaml`.
- `--exclude-tags` adds to the `excludeTags` in `config.yaml`, so helpers stay skipped.
- **Run folders hold what the flows typed.** Maestro records every step with the values
  it used, `${…}` filled in. So a password passed with `-e` is stored as plain text
  under `<run>/<platform>/<timestamp>/`: in each flow's `commands.json` and `logs/`,
  and on iOS in the XCTest logs. Flows use test accounts only. `.agents/runs/` stays
  out of git. Only the report, its screenshots and `junit.xml` are ever shared (a pull
  request, a chat, CI artifacts), never the run folder itself or its logs.

## Read the results

- **Exit code 0** means every flow passed on that platform. Anything else means at least
  one flow failed or didn't run.
- `junit.xml` has one `<testcase>` per flow, with its `file` and, when it failed, the
  error message.
- Each flow's screenshots and logs are in `<run>/<platform>/<timestamp>/<flow>/`:
  `takeScreenshot/quantity-increase-4.png` for the evidence, and a screenshot of the
  failing step when a flow fails. `find "$run" -name '*.png'` lists them all.
- Decide for each failure whether it is an **app bug**, a **flow bug** or an
  **environment problem** (device, build, backend), and write that down for the report.
- `device offline` or `DeviceServerDiedException` in `maestro.log` means the connection
  to the emulator dropped; it says nothing about the app. Wait for the device
  (`adb -s emulator-5554 wait-for-device`), run that platform once more, and mention it
  in the report. If it happens again, stop and report it.
- **Every Android flow fails, the smoke flow too,** and either the failure screenshots
  show a "System UI isn't responding" dialog or `maestro.log` says `Can't find service:
  package`. The emulator was overloaded, usually by a build running at the same time;
  it says nothing about the app.
  1. Tap **Wait** on the dialog, never *Close app*.
  2. Wait until the emulator is idle: the first number from
     `adb -s emulator-5554 shell cat /proc/loadavg` is below the number from
     `adb -s emulator-5554 shell nproc`.
  3. Run that platform again, and mention the failed run in the report.

## Prove a new flow works

1. Run it on one platform, then the other.
2. Check that it fails when the scenario isn't met: against a build without the
   change, or by temporarily changing the expected value. A flow that only checks that
   elements exist can't fail when they show the wrong thing, so it proves nothing.
3. If a step can't find an element, print the screen's element tree with
   `maestro --udid <ID> hierarchy` (or the Maestro MCP tool `inspect_screen`), then fix
   the test ID in the app or the selector in the flow.

## Flaky flows

A flow that sometimes fails is a bug. Find the cause; don't add retries.

First rule out the device. Many flows failing at once, or failing within milliseconds,
with `DeviceServerDiedException`, `UNAVAILABLE` or the device missing from `adb devices`,
is the environment, not the app:

- another Maestro run on the same device (`pgrep -fl maestro`, and see the lock in
  [Run flows](#run-flows));
- the computer short of memory: an emulator needs about 8 GB, and a Gradle or Xcode build
  3 to 5 GB more (`top -o mem` on macOS). Stop build daemons you started
  (`./gradlew --stop`), and run one emulator at a time;
- the emulator stopped: start it again and rerun the failed flows.

Rerun only the failed flows, and say in the report how many were rerun and why.

- Missing wait after a network call: add `extendedWaitUntil`.
- Animation still running: wait for the final element, not the transition.
- Keyboard covering a button: `hideKeyboard`, or scroll the button into view. If
  `hideKeyboard` leaves the iOS keyboard open, tap its return key (`tapOn: return`;
  some fields label it `done`, `next` or `go`).
- Characters left over in a field the app filled in (Android): clearing prefilled text
  can leave a few characters behind, whatever `eraseText` count you use. Make test
  builds start with empty fields (the pack's build skill shows how).
- Data from an earlier flow: reset and create the data inside this flow.
- A permission that `clearState: true` didn't reset. It clears the app's data, and
  `launchApp`'s `permissions:` sets ordinary runtime permissions, but neither touches
  permissions that a system service holds for the app, such as Health Connect's. A
  flow can't run shell commands, so set them from the shell before `maestro test`:
  `adb -s <serial> shell pm grant <package> <permission>` (or `pm revoke`). Say in the
  flow's first comment which state it expects, and in the report how it was set.

## More

- [references/maestro-cheatsheet.md](references/maestro-cheatsheet.md): the commands
  flows use most, and the differences between Android and iOS.
- [references/devices.md](references/devices.md): creating emulators and simulators,
  network addresses, dark mode, text size, screenshots.
