# Tasks: 0024 Food fixes: focus, chip padding, keyboard gap, instant search, product photo

## 1. Data and logic

- [x] 1.1 Search without debounce in `AddFoodViewModel`; `AddFoodViewModelTest` checks every
      keystroke searches and a late older search never replaces a newer one
- [x] 1.3 Catalogue queries that stop when their search is replaced: `CatalogSearchQueries`
      (a `CancellationSignal` per page) and `CatalogPagingSource`, with `CatalogPagingSourceTest`
- [x] 1.2 Photo address: `OpenFoodFactsClient` reads `image_front_small_url`/`image_small_url`,
      `FoodItem.imageUrl`, `FoodRepository.photoUrl(food)`; the sheet's state gets it when it
      opens on an Open Food Facts product; `OpenFoodFactsClientTest` and
      `AddFoodViewModelTest` cover found, none and offline

## 2. Screens

- [x] 2.1 `Modifier.clearFocusOnTap()` in `ui/base`, applied at the root in `MainActivity` and
      inside the sheets with fields (food, new measurement, day type, edit profile)
- [x] 2.2 Keyboard gap: the NavHost under the bottom bar consumes the bar's padding, so
      `imePadding` adds only what is left (Add food, My regimen)
- [x] 2.3 Source chips with `PeakSpacing.sm` around their labels
- [x] 2.4 The photo in `SelectedFoodContent` (Coil `AsyncImage`, a quarter of the width, 1:1,
      hidden without an address or on error), test tag `food-sheet-photo`, previews

## 3. Flows

- [x] 3.1 `.maestro/food/search-instant.yaml`, `.maestro/food/sheet-photo.yaml`,
      `.maestro/food/sheet-photo-offline.yaml`, `.maestro/food/keyboard-gap.yaml`,
      `.maestro/shared-ui/tap-outside-clears-focus.yaml`

## 4. Changelog, checks and verification

- [x] 4.1 Add a line to CHANGELOG.md under Unreleased, ending with TOM-153
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` pass
- [x] 4.3 Verify on emulator-5554 (verify-change skill); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-22: Decisions taken on the agent's recommendation under Tomislav's standing
  instruction (proposal.md). Coil is already in the app, so no library decision was needed.
- 2026-12-22: Without the debounce, Room's paging source ran every letter's query to the end
  (a started query can't be stopped), and on the loaded emulator each took 3 to 6 s (logcat
  "Long db operation"), so the list followed the typing 10 s or more late (run6: search-words,
  search-croatian, search-instant failed). A one-query-at-a-time gate made it worse (run7). The
  catalogue's search now runs through `CatalogSearchQueries`, whose queries are cancelled with
  the search (run8: every food flow passes).
- 2026-12-22: `choose-croatian.yaml` scrolls up to `profile-back` instead of `profile-title`:
  with TOM-150's longer Profile, stopping at the title can leave the back button just off the
  top (separate test commit).
- 2026-12-22: `search-instant.yaml` waited for "Bananas, raw", a row the catalogue hides; it
  now waits for "Bananas, ripe and slightly ripe, raw". `add-to-past-day.yaml` (TOM-152)
  scrolls back up to the protein count on today; it failed the same way on main's build.
  Separate test commits.
- 2026-12-22: `progress/log-weight` and `progress/measurement-chart` fail on main's build
  fbfacc4 too (the saved value doesn't show); not this change, needs its own ticket.
- 2026-12-22: Verification report: `.agents/runs/0024-food-fixes/report.md`.
