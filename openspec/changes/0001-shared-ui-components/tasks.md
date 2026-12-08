# Tasks: 0001 Shared UI components

## 1. Theme

- [x] 1.1 Add `inverseError` to `ExtendedColorScheme` and the component dimens; detekt passes

## 2. Components (`ui/base/components`)

- [x] 2.1 `ScreenHeader` with avatar and settings variants, test IDs and previews
- [x] 2.2 `PeakTabs` two-segment switch with previews
- [x] 2.3 `PeakBottomNav` with Home, Activity, Nutrition, Progress, test IDs and previews
- [x] 2.4 `PeakSnackbar` with neutral, success, loading and error tones, action, test IDs and previews
- [x] 2.5 `PeakPullRefresh` with idle and refreshing previews
- [x] 2.6 `Illustration` slot and `EmptyState` with test IDs and previews

## 3. Screens

- [x] 3.1 Home uses `ScreenHeader`, `PeakSnackbar`, `PeakPullRefresh`; remove `HomeHeader` and `HomeSnackbar`
- [x] 3.2 Nutrition tab (`NutritionRoute`, `NutritionScreen`); Home's nutrition card switches to it
- [x] 3.3 Activity, Progress, Profile and `PlaceholderScreen` use `EmptyState`
- [x] 3.4 Write `.maestro/shared-ui/bottom-nav-tabs.yaml`, `header-avatar-profile.yaml`, `pull-refresh-snackbar.yaml`, `empty-state-placeholder.yaml`; each passes, and fails without the change

## 4. Checks and verification

- [x] 4.1 `./gradlew testDevDebugUnitTest detekt` pass; `lintDevDebug` has only errors that were already there (see Notes); no `dp`/`sp`/`Color(` literals outside `ui/theme`
- [x] 4.2 Every new `@Composable` has a preview per state
- [x] 4.3 Verify on Android (verify-change skill); link the report under Notes

## Workflow follow-up

- When every task is ticked and a person has approved the verification report, archive the change (implement-change skill).

## Notes

- 2026-12-08: Written in a non-interactive run. Status stays `draft`; the illustration decision is open, and nothing built depends on it.
- 2026-12-08: `./gradlew lintDevDebug` fails on 6 errors that were already on the base commit (7 there: NewApi in `HealthConnectRepositoryImpl`, NonObservableLocale in `RecentActivityCard` and `WeekChartCard`, LocalContextGetResourceValueCall in `HomeScreen`'s snackbar text). The one in `HomeHeader` went away with the move to `ScreenHeader`. The rest are out of scope here; worth a ticket.
- 2026-12-08: `detekt.yml` now treats `@PreviewLightDark` and `@PreviewFontScale` previews like `@Preview` for UnusedPrivateMember, because AGENTS.md asks for those annotations.
- 2026-12-08: The four new flows fail against the pre-change build (`1ede849`), but all at their first step: the shared helper `.maestro/_peak/start-on-home.yaml` waits for `header-avatar`, which didn't exist before. The later assertions were checked to pass on this build only.
- 2026-12-08: Verified on Android (emulator-5554, API 36) at `2e8b5db`: 5/5 flows passed. Report: `.agents/runs/20261208-1508-0001/report.md` (run folders aren't committed). The first run was dropped when the emulator exited; the same AVD was rebooted and every flow rerun.
