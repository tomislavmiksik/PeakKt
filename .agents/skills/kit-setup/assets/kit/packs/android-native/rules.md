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
