# Compose UI and accessibility

## Route and screen

```kotlin
@Composable
fun ItemsRoute(onAdd: () -> Unit, onOpen: (Long) -> Unit, modifier: Modifier = Modifier,
               viewModel: ItemsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ItemsScreen(uiState, onAdd = onAdd, onOpen = onOpen, onRefresh = viewModel::refresh, modifier = modifier)
}

@Composable
fun ItemsScreen(uiState: ItemsUiState, onAdd: () -> Unit, onOpen: (Long) -> Unit,
                onRefresh: () -> Unit, modifier: Modifier = Modifier) { … }
```

- The route is the only place that knows the ViewModel. The screen is stateless, so it has
  previews and screenshot tests for every state.
- Every public composable takes `modifier: Modifier = Modifier` and applies it to its root.
  The compose-rules checks (`spotlessCheck`) enforce this and other conventions.
- `collectAsStateWithLifecycle()` stops collecting while the app is in the background;
  `collectAsState()` doesn't.

## Previews

Every composable that draws UI has previews: one per state or variant, private, wrapped in
`AppTheme(dynamicColor = false)`, with sample data. The multipreview annotations in
`androidx.compose.ui.tooling.preview` (Compose 1.6 and later) save repeating parameters:

| Annotation | Renders |
|---|---|
| `@PreviewLightDark` | Light and dark theme |
| `@PreviewFontScale` | Each font scale users can choose, up to 200% |
| `@PreviewScreenSizes` | Phone, foldable, tablet and desktop sizes, for screens with adaptive layouts |
| `@PreviewDynamicColors` | Several wallpapers' dynamic colours |

A shared component with variants shows them all in one preview when they are small:

```kotlin
@PreviewLightDark
@Composable
private fun StatusChipPreview() {
    AppTheme(dynamicColor = false) {
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
            StatusChip(StatusTone.Neutral, "Draft")
            StatusChip(StatusTone.Success, "Saved")
            StatusChip(StatusTone.Error, "Failed")
        }
    }
}
```

For many states of one screen, `@PreviewParameter` with a `PreviewParameterProvider` that
lists the UI states gives one preview per state from one function. Previews are also what
screenshot tests render.

## Theme

- `ui/theme/Color.kt` holds colour tokens; `Theme.kt` maps them to Material 3 light and dark
  colour schemes. Screens read `MaterialTheme.colorScheme.primary`, never a token.
- Dynamic colour (Android 12 and later) takes the colours from the wallpaper; the app's own
  colours are the fallback. Turning it off is a product decision.
- Spacing: `AppTheme.spacing.md`. Type: `MaterialTheme.typography.titleMedium`.
- Text sizes are in `sp` and scale with the user's font size. Never give text a fixed
  height; let it wrap.

## Edge to edge and insets

From targetSdk 35, Android 15 draws every app behind the status and navigation bars. The
template calls `enableEdgeToEdge()` in `MainActivity`, and every screen puts its content
in a `Scaffold`, whose content lambda gets the padding to apply:

```kotlin
Scaffold(topBar = { TopAppBar(…) }) { padding ->
    LazyColumn(contentPadding = padding) { … }   // or Modifier.padding(padding)
}
```

Forms add `Modifier.imePadding()` so the keyboard pushes content up. A screen without a
`Scaffold` uses `Modifier.windowInsetsPadding(WindowInsets.safeDrawing)`. Check
screenshots for text under the status bar or behind the navigation bar.

## Predictive back

With targetSdk 36, the back gesture shows a preview of the screen behind before the user
lets go. Navigation 3's `NavDisplay` supports it. Don't intercept back with `BackHandler`
except for a reason the developer agreed to (unsaved changes), and then only while that
reason holds (`BackHandler(enabled = hasUnsavedChanges)`).

## TalkBack

- Material components have roles and 48dp touch targets. A custom clickable element needs
  `Modifier.clickable(onClickLabel = …)` and at least `Modifier.minimumInteractiveComponentSize()`.
- Icons that do something: `contentDescription = stringResource(R.string.back)`. Decorative
  icons: `contentDescription = null`.
- A row that is one action: `Modifier.clickable { … }` merges its children; add
  `semantics { contentDescription = "Cable ties, quantity 120" }` when the order of the
  children doesn't read well.
- Something only drawn (a chart, a progress ring, a colour-coded status) gets a text
  alternative: `semantics { contentDescription = "Stock 8 of 20" }`, or a visible label.
- Status that changes (a saved message, an error) can be announced with
  `semantics { liveRegion = LiveRegionMode.Polite }`.
- Check with TalkBack on the emulator, or `adb -s <serial> shell settings put secure enabled_accessibility_services …` (ask first; put it back).

## Test tags

See the skill's "Test tags for Maestro". In short: `testTag` in kebab-case on the element
a flow taps or reads, `testTagsAsResourceId = true` at the root and in each dialog, and the
tag on the `Text` whose value is checked.

## Lists

`LazyColumn` builds only the rows on screen. Give items a stable `key` (the record's ID) so
state and animations follow the right row. Pull to refresh: `PullToRefreshBox(isRefreshing, onRefresh)`.
