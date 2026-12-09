# Design: 0001 Shared UI components

## Screens and States

Components live in `ui/base/components/` and are stateless: callers pass state and lambdas.

| Component | States (one `@PreviewLightDark` each) | Test IDs |
|---|---|---|
| `ScreenHeader` | avatar with initials, avatar without a name, settings icon; long title | `header-subtitle`, `header-title`, `header-avatar`, `header-settings` |
| `PeakTabs` (two-segment switch) | first selected, second selected | `<tag>-0`, `<tag>-1` (caller gives the prefix) |
| `PeakBottomNav` | each of the four tabs selected | `nav-home`, `nav-activity`, `nav-nutrition`, `nav-progress` |
| `PeakSnackbar` | neutral, success, loading, error; with and without action | `snackbar-message`, `snackbar-action`, `snackbar-icon-<tone>` |
| `PeakPullRefresh` | idle, refreshing | none (gesture on the screen) |
| `EmptyState` | title and body only; with illustration and both actions; error | `empty-state-title`, `empty-state-body`, `empty-state-primary`, `empty-state-secondary` |
| `Illustration` | the slot itself | none |

Screens changed: Home uses `ScreenHeader`, `PeakSnackbar` and `PeakPullRefresh`. Activity,
Progress, Profile, the new Nutrition screen and `PlaceholderScreen` use `EmptyState`.

## Navigation

- New `NutritionRoute` as a fourth top-level tab, with the same save/restore behaviour as the
  other tabs. Back from a tab root leaves the app (unchanged).
- `HomeDestination.Nutrition` switches to the Nutrition tab, like `HomeDestination.Activity`;
  `PlaceholderKind.Nutrition` goes away.

## Data and API

None.

## Technical Choices

- **Snackbar tone travels in `SnackbarVisuals`** (`ToneSnackbarVisuals`, moved from Home), so
  screens keep using `SnackbarHostState.showSnackbar` and the host renders `PeakSnackbar`.
- **Error icon on the snackbar:** the snackbar sits on `inverseSurface`, so the icon needs the
  error colour of the opposite theme. Added `inverseError` to `ExtendedColorScheme` (in
  `ui/theme`) instead of importing `errorDark` in a component, which was wrong in dark theme.
- **Two-segment switch is custom** (a `Row` with `selectableGroup` and `Role.Tab`), not M3's
  `SegmentedButton`, whose outlined look doesn't match the "segmented track" token.
- **Illustration slot takes a `Painter`**, so vector drawables (and their `drawable-night`
  copies, if chosen) work without Kotlin colour values.

## Risks

- Without the canvas, sizes and colours may differ from the design boards; a person should
  compare the previews with the boards.
- A fourth tab narrows each item; labels at the largest font scale are checked in the
  BottomNav font-scale preview and on the emulator.
