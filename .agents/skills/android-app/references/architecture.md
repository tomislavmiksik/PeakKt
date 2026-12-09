# Architecture

The kit's Android apps follow Google's guide to app architecture
(developer.android.com/topic/architecture) and its recommendations page, as checked on
2026-12-07. In short:

## Layers

- **UI layer:** composables draw the UI state; a ViewModel per screen holds that state and
  handles the user's actions.
- **Data layer:** a repository per kind of data (items, settings) is the single source of
  truth for it. It talks to the API, a database or both, and exposes the data as `Flow`s
  and suspending functions.
- **Domain layer** (use cases): optional, for logic several ViewModels share. CRUD apps
  rarely need one; add it when the same logic appears in two ViewModels.

The UI never calls the API or the database directly; it calls the repository through the
ViewModel.

## Unidirectional data flow

```
repository ──Flow──► ViewModel ──StateFlow<UiState>──► Screen
    ▲                    │  ▲                             │
    └──suspend calls─────┘  └──────── lambdas (events) ───┘
```

- State flows down: the screen gets one immutable `UiState` and draws it.
- Events flow up: the screen calls lambdas (`onSave`, `onRefresh`); the ViewModel calls
  the repository and produces a new state.
- The repository's cache is what screens observe. After a change, the repository updates
  or reloads it, and every screen showing that data updates. In the sample, saving an item
  on the edit screen updates the detail screen and the list without either reloading.

## UI state

- A sealed interface for screens that load something (`Loading`, `Error`, `Loaded`), or a
  data class with flags for forms.
- Derive it with `combine(repository.items, status) { … }.stateIn(viewModelScope,
  SharingStarted.WhileSubscribed(5_000), Loading)`: the five seconds keep it alive through
  a screen rotation without keeping it running when the app is in the background.
- Keep it small and immutable. Lists are `List`, not `MutableList`.

## Configuration changes and process death

Rotating the screen, changing the language or dark mode recreates the activity; the
ViewModel survives. When the app is in the background, Android may kill the process; when
the user comes back, the back stack is restored (its keys are `@Serializable`), but the
ViewModels and repositories start empty. So screens load by ID from the repository, and
text being typed into a form that must survive goes in `rememberSaveable` or a
`SavedStateHandle`.

Check it: "Don't keep activities" in the emulator's developer options, or
`adb -s <serial> shell am kill <package>` while the app is in the background.

## Modules

The template is one `:app` module, which Google's modularization guide calls fine for small
apps. Splitting into feature and core modules (as Now in Android does, with convention
plugins in `build-logic/`) pays off with several teams or long build times. It is the
developer's decision and a change of its own.
