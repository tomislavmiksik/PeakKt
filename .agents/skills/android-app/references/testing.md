# Testing a native Android app

Four kinds of test, from fastest to slowest. The Maestro flows are the hard check for a
change (the `maestro` and `verify-change` skills); the others catch mistakes before a
build gets that far.

## Unit tests (JVM)

`app/src/test/`, run with `./gradlew testDebugUnitTest`. Test ViewModels and repositories.

- **Fakes, not mocks.** A fake implements the same interface as the real class and keeps
  its data in memory (the sample's `FakeItemRepository`). The test sets it up, calls the
  ViewModel, and checks the state. Mocks test which calls were made; fakes test what the
  user would see. Google's architecture recommendations and Now in Android both use fakes.
- **`MainDispatcherRule`** (in the template) replaces `Dispatchers.Main`, which
  `viewModelScope` uses, with a test dispatcher.
- **`runTest`** from `kotlinx-coroutines-test` runs suspending code with virtual time:
  `delay(5_000)` takes no real time.
- **Turbine** reads a `Flow` item by item:

  ```kotlin
  viewModel.uiState.test {
      assertEquals(ItemsUiState.Loading, awaitItem())
      repository.next.complete(listOf(item))
      assertEquals(ItemsUiState.Loaded(listOf(item)), awaitItem())
  }
  ```

  A `StateFlow` with `stateIn(…, WhileSubscribed(…), …)` only starts when collected, so
  collect it (with Turbine) before checking `value`.
- **Inject dispatchers** (`@IoDispatcher`) so tests can pass the test dispatcher; code that
  calls `Dispatchers.IO` directly escapes virtual time.

### Two traps

- **`unitTests.isReturnDefaultValues`.** JVM unit tests run against a stub `android.jar`
  whose methods throw `Method … not mocked`. Setting `isReturnDefaultValues = true` makes
  them return 0, `false` or `null` instead. That hides real behaviour: `TextUtils.isEmpty("")`
  returns `false`, `Uri.parse` returns `null`. The template leaves it `false`. When a test
  hits Android code, move that code behind an interface and fake it, or make it a
  Robolectric test.
- **Events collected in `backgroundScope`.** A collector started with
  `backgroundScope.launch { viewModel.events.collect { … } }` runs on the test's standard
  dispatcher, and `advanceUntilIdle()` doesn't run work in `backgroundScope`, so the
  collector never sees the event. Start the collector on an unconfined dispatcher that
  shares the test's clock:

  ```kotlin
  backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.events.collect { seen += it }
  }
  ```

  (Checked on 2026-12-07 with kotlinx-coroutines 1.11.0: without it the list stayed empty.)
  Better still, keep one-off results in the UI state (`saved = true`) instead of a
  channel, as the sample does.

## Screenshot tests (Roborazzi)

`app/src/test/`, on the JVM through Robolectric, no emulator. Each test renders one
stateless screen in one state and compares it with a reference image in
`app/src/test/screenshots/`.

- `./gradlew verifyRoborazziDebug` fails when an image differs. The task writes the
  differences to `app/build/outputs/roborazzi/`.
- After an intended UI change, `./gradlew recordRoborazziDebug` rewrites the references.
  Commit them with the change, and look at each one first: a screenshot test only proves
  the screen looks like the reference, not that the reference is right.
- Render with `AppTheme(dynamicColor = false)`, so the images don't depend on a wallpaper,
  and cover dark theme for at least the main screens.
- Fonts render slightly differently on macOS and Linux. Record the references on the
  machine type CI uses, or compare with a small tolerance, and say which.
- `@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")` fixes the API level and
  screen size; Robolectric needs to support the `sdk` you pick.

## Compose UI tests

`app/src/androidTest/`, on an emulator: `./gradlew connectedDebugAndroidTest`. Use them
for behaviour inside one screen that a flow would check awkwardly: validation messages, a
button enabled or not, a lambda called with the right ID.

```kotlin
composeRule.setContent { AppTheme { ItemsScreen(ItemsUiState.Loaded(items), {}, { opened = it }, {}) } }
composeRule.onNodeWithTag("items-row-1-quantity", useUnmergedTree = true).assertTextEquals("120")
composeRule.onNodeWithTag("items-row-1").performClick()
```

A clickable row merges its children for accessibility; pass `useUnmergedTree = true` to
reach a child's tag.

## End-to-end flows

The `maestro` skill. Flows run against the e2e build (`./gradlew installE2e`) and the mock
API, with test tags exposed as resource IDs.
