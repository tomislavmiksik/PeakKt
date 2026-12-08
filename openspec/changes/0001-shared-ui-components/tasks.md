# Tasks: 0001 Shared UI components

## 1. Theme

- [ ] 1.1 Add `inverseError` to `ExtendedColorScheme` and the component dimens; detekt passes

## 2. Components (`ui/base/components`)

- [ ] 2.1 `ScreenHeader` with avatar and settings variants, test IDs and previews
- [ ] 2.2 `PeakTabs` two-segment switch with previews
- [ ] 2.3 `PeakBottomNav` with Home, Activity, Nutrition, Progress, test IDs and previews
- [ ] 2.4 `PeakSnackbar` with neutral, success, loading and error tones, action, test IDs and previews
- [ ] 2.5 `PeakPullRefresh` with idle and refreshing previews
- [ ] 2.6 `Illustration` slot and `EmptyState` with test IDs and previews

## 3. Screens

- [ ] 3.1 Home uses `ScreenHeader`, `PeakSnackbar`, `PeakPullRefresh`; remove `HomeHeader` and `HomeSnackbar`
- [ ] 3.2 Nutrition tab (`NutritionRoute`, `NutritionScreen`); Home's nutrition card switches to it
- [ ] 3.3 Activity, Progress, Profile and `PlaceholderScreen` use `EmptyState`
- [ ] 3.4 Write `.maestro/shared-ui/bottom-nav-tabs.yaml`, `header-avatar-profile.yaml`, `pull-refresh-snackbar.yaml`, `empty-state-placeholder.yaml`; each passes, and fails without the change

## 4. Checks and verification

- [ ] 4.1 `./gradlew testDevDebugUnitTest detekt lint` pass; no `dp`/`sp`/`Color(` literals outside `ui/theme`
- [ ] 4.2 Every new `@Composable` has a preview per state
- [ ] 4.3 Verify on Android (verify-change skill); link the report under Notes

## Workflow follow-up

- When every task is ticked and a person has approved the verification report, archive the change (implement-change skill).

## Notes

- 2026-12-08: Written in a non-interactive run. Status stays `draft`; the illustration decision is open, and nothing built depends on it.
