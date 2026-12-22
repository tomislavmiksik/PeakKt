# Tasks: 0024 Food fixes: focus, chip padding, keyboard gap, instant search, product photo

## 1. Data and logic

- [ ] 1.1 Search without debounce in `AddFoodViewModel`; `AddFoodViewModelTest` checks every
      keystroke searches and a late older search never replaces a newer one
- [ ] 1.2 Photo address: `OpenFoodFactsClient` reads `image_front_small_url`/`image_small_url`,
      `FoodItem.imageUrl`, `FoodRepository.photoUrl(food)`; the sheet's state gets it when it
      opens on an Open Food Facts product; `OpenFoodFactsClientTest` and
      `AddFoodViewModelTest` cover found, none and offline

## 2. Screens

- [ ] 2.1 `Modifier.clearFocusOnTap()` in `ui/base`, applied at the root in `MainActivity` and
      inside the sheets with fields (food, new measurement, day type, edit profile)
- [ ] 2.2 Keyboard gap: the NavHost under the bottom bar consumes the bar's padding, so
      `imePadding` adds only what is left (Add food, My regimen)
- [ ] 2.3 Source chips with `PeakSpacing.sm` around their labels
- [ ] 2.4 The photo in `SelectedFoodContent` (Coil `AsyncImage`, a quarter of the width, 1:1,
      hidden without an address or on error), test tag `food-sheet-photo`, previews

## 3. Flows

- [ ] 3.1 `.maestro/food/search-instant.yaml`, `.maestro/food/sheet-photo.yaml`,
      `.maestro/food/sheet-photo-offline.yaml`, `.maestro/food/keyboard-gap.yaml`,
      `.maestro/shared-ui/tap-outside-clears-focus.yaml`

## 4. Changelog, checks and verification

- [ ] 4.1 Add a line to CHANGELOG.md under Unreleased, ending with TOM-153
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` pass
- [ ] 4.3 Verify on emulator-5554 (verify-change skill); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-22: Decisions taken on the agent's recommendation under Tomislav's standing
  instruction (proposal.md). Coil is already in the app, so no library decision was needed.
