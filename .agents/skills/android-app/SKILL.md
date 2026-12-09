---
name: android-app
description: How to write code in this kit's native Android apps (Kotlin, Jetpack Compose, Material 3, Hilt, Navigation 3, Retrofit). Covers the project layout, screens with ViewModels and immutable UI state, repositories, networking, Room and DataStore, dependency injection, navigation with arguments, WorkManager, test tags for Maestro, accessibility and insets, adding a library safely (version catalog, KSP, what it adds to the manifest), and unit, Compose UI and screenshot tests. Use when adding or changing a screen or feature in a native Android app, before adding a dependency, or when writing its tests.
license: Proprietary, internal use only
metadata:
  kit: mobile-agent-kit
  kit-version: "0.5.1"
  pack: android-native
---

# Working in a native Android app

For a web developer, the pieces map roughly like this:

| Android | Like | What it does |
|---|---|---|
| Jetpack Compose | React | UI as functions (`@Composable`) of state; Compose redraws what changed |
| `ViewModel` | a component's state hook plus its data fetching, kept alive across screen rotations | Holds a screen's UI state as a `StateFlow`; survives configuration changes |
| `StateFlow`, coroutines | an observable value; `async`/`await` | State that screens collect; suspending functions that don't block the UI thread |
| Repository | a service layer | The single place a kind of data comes from (API, database, cache) |
| Hilt | a DI container | Builds ViewModels, repositories and API clients and passes them in |
| Navigation 3 | a router whose history is an array you own | A back stack of keys; add a key to open a screen, remove one to go back |
| Retrofit with kotlinx.serialization | a typed `fetch` client with JSON parsing | One interface per API, with an annotation per endpoint |
| Gradle, `libs.versions.toml` | `package.json` plus the lockfile's versions | Builds the app; every library version is in the catalog |

The architecture follows Google's guide to app architecture: a UI layer (screens and
ViewModels) and a data layer (repositories and their sources), with state flowing down
and events flowing up. [references/architecture.md](references/architecture.md) explains it.

## Project layout

The template's layout: one Gradle module, `:app`, with packages by layer and feature. An
app not made from the template keeps its own layout; follow it.

```
app/src/main/kotlin/<package>/
  MainActivity.kt              the only activity: edge-to-edge, theme, navigation
  MainApplication.kt           @HiltAndroidApp
  ui/navigation/AppNavigation.kt   navigation keys and the NavDisplay
  ui/<feature>/                Screen + Route composables and the screen's ViewModel
  ui/components/               shared UI: LoadingState, ErrorState, EmptyState
  ui/theme/                    colours, spacing, AppTheme
  data/<feature>/              the model, the Retrofit API, the repository
  di/                          Hilt modules: network, dispatchers, repository bindings
app/src/main/res/values/strings.xml   every text the user sees
app/src/test/                  unit and screenshot tests (JVM); screenshots/ holds reference images
app/src/androidTest/           Compose UI tests (on a device)
app/src/debug/, app/src/e2e/   build-type files: plain http to the mock API
gradle/libs.versions.toml      every dependency and plugin version
mock-api/                      json-server with seed.json (the kit's mock API)
.maestro/                      the end-to-end flows
```

Split into more Gradle modules only when the developer decides to (build times, a team
per feature, reuse): it is a structural change, not a refactor on the way.

## Adding a CRUD feature

Follow [references/crud-feature.md](references/crud-feature.md), which walks through the
sample app's items feature:

1. `data/<feature>/`: the `@Serializable` model, a Retrofit interface, and a repository
   interface with a network implementation that keeps a cache screens observe.
2. Bind the repository and provide the API in `di/`.
3. `ui/<feature>/`: a ViewModel per screen exposing one immutable UI state; a `…Route`
   composable that gets the ViewModel and collects its state; a stateless `…Screen`
   composable that takes the state and lambdas, with a `@Preview` for each state.
4. A navigation key per screen in `AppNavigation.kt`, with arguments as its fields.
5. Seed data in `mock-api/seed.json`, test tags on everything a flow touches, strings in
   `strings.xml`.
6. ViewModel tests with a fake repository; screenshot tests for the new screens.

## Screen checklist

- **State:** the ViewModel exposes `val uiState: StateFlow<…UiState>`; the screen reads it
  with `collectAsStateWithLifecycle()`. UI state is immutable (`data class`, sealed
  interface); the ViewModel replaces it, never mutates it.
- **Every state is shown:** loading, error with a retry, empty, loaded. An error is never
  shown as an empty list.
- **Previews:** see below. Required for every screen and component, for each state.
- **Stateless screens:** `ItemsScreen(uiState, onAdd, onOpen, …)` takes data and lambdas;
  only the `…Route` knows the ViewModel. That makes previews and tests trivial.
- **One-off results as state:** after a save, set `saved = true` in the UI state and let
  the route react in a `LaunchedEffect`, with `rememberUpdatedState` for the callback.
  Don't send events from the ViewModel through channels.
- **Text** from `stringResource(R.string.…)`; colours and type from `MaterialTheme`;
  spacing from `AppTheme.spacing`. No hard-coded strings, colours or sizes in screens.
- **Insets:** put content in a `Scaffold` and apply its padding; forms add `imePadding()`
  so the keyboard doesn't cover fields. Put a form's main action in the top bar.
- **Back:** let the system handle back and predictive back (Navigation 3 does). Use
  `BackHandler` only for a real reason, such as unsaved changes, and ask first.
- **Accessibility:** touch targets of at least 48dp (Material components already are);
  `contentDescription` on icons that do something; a text alternative for anything only
  drawn. A clickable row is one TalkBack element; give it a description that includes
  the values ("Cable ties, quantity 120").
- **Test tags:** see below.
- **Long lists:** `LazyColumn` with `items(list, key = { it.id })`, never `Column` with
  `forEach` for data that can grow.

More, with examples: [references/compose-ui.md](references/compose-ui.md).

## Previews

Required, not optional: a UI change isn't done until its previews are. They are how the
developer reviews UI without running the app, and what screenshot tests render.

- **Which:** every composable that draws UI, screens and shared components alike. A
  private helper composable used only inside one screen is covered by that screen's
  previews.
- **How many:** one per state or variant: loading, empty, error, loaded for screens;
  enabled and disabled, each tone, size or slot combination for components. Long and short
  text where layout could break.
- **How:** private, named after what they show (`ItemsLoadedPreview`), wrapped in the app's
  theme with dynamic colour off (`AppTheme(dynamicColor = false)` in the template), with
  sample data built in the preview, never from a ViewModel or repository.

  ```kotlin
  @PreviewLightDark
  @PreviewFontScale
  @Composable
  private fun ItemsLoadedPreview() {
      AppTheme(dynamicColor = false) {
          ItemsScreen(ItemsUiState.Loaded(sampleItems), onAdd = {}, onOpen = {}, onRefresh = {})
      }
  }
  ```

  `@PreviewLightDark` renders light and dark; `@PreviewFontScale` renders the font scales
  users can choose. Use `@PreviewFontScale` on previews that show text; one per screen is
  enough when the states share a layout.
- **Check before committing:** list the `@Composable` functions the change added or
  changed (`git diff --unified=0 | grep -A1 '@Composable'`) and confirm each, or the screen
  it belongs to, has its previews. Then build (`./gradlew compileDebugKotlin`): previews
  compile with the app. Name any missing preview in the hand-over rather than skipping it
  silently.
- **Screenshot tests** render previews' content for the main states (Roborazzi, see
  [references/testing.md](references/testing.md)); previews come first.

More: [references/compose-ui.md](references/compose-ui.md).

## Test tags for Maestro

- `Modifier.testTag("<screen>-<element>")` in kebab-case: `items-add`, `item-quantity`;
  for list rows add the record's ID: `items-row-42`.
- Maestro sees test tags only with `semantics { testTagsAsResourceId = true }` above them.
  The template sets it once in `MainActivity`. A `Dialog`, `AlertDialog` or bottom sheet is
  a separate window: set it again on the dialog's modifier.
- **Tag the `Text` that holds the value a flow checks,** not its container. Maestro reads
  text from the element that draws it: `id: items-row-1` has no text of its own, while
  `id: items-row-1-quantity` with `text: "120"` checks the value.
- Lazy lists only build the rows on screen; flows scroll to the row they check (the
  `maestro` skill).

## Data

- **Networking:** Retrofit interfaces in `data/<feature>/`, built in `di/NetworkModule.kt`
  with the base URL from `BuildConfig.API_URL`. Suspend functions; parse with
  kotlinx.serialization (`@Serializable`, `ignoreUnknownKeys = true`).
- **Errors:** catch `IOException`, `HttpException` and `SerializationException` where the
  UI state is made (the sample's `catchingIo`), and rethrow `CancellationException`.
  Never catch `Exception` without rethrowing cancellation.
- **Coroutines:** launch from `viewModelScope`; inject dispatchers (`@IoDispatcher`); run
  parallel calls in `coroutineScope { async { … } }`; one load per screen at a time
  (cancel the previous `Job`).
- **Storing data on the device** (Room for records, DataStore for settings, files) is the
  developer's decision: offline behaviour, what happens on conflicts, and the Data safety
  form. Put it to them first.

Room, DataStore, WorkManager and the details: [references/data-layer.md](references/data-layer.md).

## Dependency injection with Hilt

- `@HiltAndroidApp` on the application, `@AndroidEntryPoint` on the activity,
  `@HiltViewModel` with `@Inject constructor` on ViewModels.
- Bind interfaces in a module: `@Binds fun itemRepository(impl: NetworkItemRepository): ItemRepository`.
  Provide third-party objects with `@Provides` (Retrofit, OkHttp, `Json`).
- Repositories that keep a cache are `@Singleton`.
- Get a ViewModel in a route with `hiltViewModel()`. A ViewModel that needs a navigation
  argument uses assisted injection:

  ```kotlin
  @HiltViewModel(assistedFactory = ItemViewModel.Factory::class)
  class ItemViewModel @AssistedInject constructor(
      @Assisted private val id: Long,
      private val repository: ItemRepository,
  ) : ViewModel() {
      @AssistedFactory interface Factory { fun create(id: Long): ItemViewModel }
  }

  // in the route
  viewModel: ItemViewModel = hiltViewModel<ItemViewModel, ItemViewModel.Factory>(key = "item-$id") { it.create(id) }
  ```

## Navigation 3

- Each screen is a `@Serializable` key implementing `NavKey`; arguments are its fields:
  `data class ItemDetail(val id: Long) : NavKey`. Serializable keys let the back stack
  survive the app being killed in the background.
- `rememberNavBackStack(Items)` creates the stack; `backStack.add(ItemDetail(id))` opens a
  screen; `backStack.removeLastOrNull()` goes back.
- `NavDisplay(entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()))`
  gives every entry its own saved state and ViewModels, cleared when it leaves the stack.
- Screens get IDs, not objects: load the record from the repository. The process can be
  killed in the background and restored on the detail screen.
- Deep links (opening a screen from a URL) need a manifest intent filter and are visible to
  users and other apps: the developer decides.

## Background work

Work that must finish even if the user leaves the app (uploads, periodic sync) uses
WorkManager, with Hilt's `@HiltWorker`. It affects battery and may need the
`POST_NOTIFICATIONS` permission for a foreground notification: put it to the developer
first. Work that only matters while the screen is open stays in `viewModelScope`.
[references/data-layer.md](references/data-layer.md) has the setup.

## Adding a library

Decide before adding it:

1. **Is there a Jetpack library or one the app already uses?** Prefer it.
2. **Find its latest stable version** on its release page or Maven Central (no alpha, beta
   or RC unless the developer agrees), and its minimum `minSdk` and `compileSdk`.
3. **Add it to `gradle/libs.versions.toml`** (a version under `[versions]`, the library under
   `[libraries]`), then `implementation(libs.<name>)` in `app/build.gradle.kts`. Never a
   version number in a build file. Annotation processors use `ksp(…)`, never `kapt`.
4. **Build, then check what it brought into the app:**

   ```sh
   ./gradlew assembleDebug
   aa=$ANDROID_HOME/cmdline-tools/latest/bin/apkanalyzer
   $aa manifest permissions app/build/outputs/apk/debug/app-debug.apk
   less app/build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml
   ```

   A new permission, service, receiver, provider or `<queries>` entry is the developer's
   decision: it changes the prompts users see, Google Play's Data safety form, or
   both. Remove what isn't wanted with `tools:node="remove"` in the app's manifest, and
   say so.
5. **Native code** (`.so` files: `unzip -l <apk> | grep '\.so$'`) increases the app size and
   ties the library to CPU types. Mention it.
6. Run the checks (`./gradlew spotlessCheck lint testDebugUnitTest verifyRoborazziDebug`).

Libraries that bring a service (analytics, crash reporting, push notifications, maps,
sign-in) are always the developer's decision, in the `write-change-spec` skill's format.

## Permissions

Declare each permission in `AndroidManifest.xml` with a comment giving the reason. Prefer
an API that needs none: the Photo Picker instead of storage access, `ACTION_SEND` intents
instead of contacts access. Ask at the moment of use, explain why first when Android says
to (`shouldShowRequestPermissionRationale`), and handle "denied" as a normal state.
[references/permissions-and-play.md](references/permissions-and-play.md) covers runtime
requests and Google Play's forms.

## Tests

| What | Where | Run |
|---|---|---|
| ViewModels and repositories, with fakes | `app/src/test/` | `./gradlew testDebugUnitTest` |
| Screenshots of each UI state (Roborazzi) | `app/src/test/`, images in `app/src/test/screenshots/` | `./gradlew verifyRoborazziDebug`; `recordRoborazziDebug` after an intended UI change |
| Compose UI behaviour | `app/src/androidTest/` | `./gradlew connectedDebugAndroidTest` (a running emulator) |
| End to end, against the mock API | `.maestro/` | the `maestro` skill |

Write fakes, not mocks: a fake repository behaves like the real one and the test decides
what it returns (the sample's `FakeItemRepository`). The details, including two traps
(`isReturnDefaultValues`, and events collected in `backgroundScope`), are in
[references/testing.md](references/testing.md).

## Don't

- Don't add or change a screen or component without its previews.
- Don't call Retrofit or a database from a composable or a ViewModel directly: go through
  a repository.
- Don't use `GlobalScope`, `runBlocking` in app code, or `Thread.sleep`.
- Don't put API keys or secrets in the code, `BuildConfig` or resources: anything in the
  APK can be read. Ask the developer how secrets are handled.
- Don't hard-code an API address; use `BuildConfig.API_URL`.
- Don't add `android:usesCleartextTraffic="true"`; plain http is allowed only in the debug
  and e2e network security configs.
- Don't edit files under `build/` or `.gradle/`; they are generated.
