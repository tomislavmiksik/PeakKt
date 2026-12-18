# Tasks: 0013 Layout: content clear of the bottom bar, and no fixed sizes

## 1. Data and logic

- [x] 1.1 `FixedLayoutSize` detekt rule in `detekt-rules`, registered in `PeakRuleSetProvider` and `detekt.yml`; `FixedLayoutSizeTest` passes
- [x] 1.2 `ui/base/FabClearance.kt` (list padding and scroll-by from the FAB's top) with `FabClearanceTest`

## 2. Screens

- [ ] 2.1 Nutrition today: list padding and scroll from the measured Add food position
- [ ] 2.2 Shared helpers `iconSizedTo`, `squareOfText`, `heightOfText`, `squareToContent` (`ui/base/components/TextSized.kt`)
- [ ] 2.3 Shared components: avatar, snackbar icon, tabs pill, empty state illustration
- [ ] 2.4 Home: climb card, tiles, week chart, weight, recent activity, nutrition card
- [ ] 2.5 Nutrition: chips, pips, skeleton; My regimen schedule circle
- [ ] 2.6 Onboarding: illustrations, buttons, progress, permission icons, calculator fields and steppers
- [ ] 2.7 Delete unused dimens; `./gradlew detekt` passes with `FixedLayoutSize` on

## 3. Flows

- [ ] 3.1 `.maestro/nutrition/home-card.yaml` scrolls until "Log first meal" is centred (fix: it stopped on a 2 px sliver)
- [ ] 3.2 `.maestro/shared-ui/home-end-clear-of-bottom-bar.yaml`
- [ ] 3.3 `.maestro/nutrition/logged-clear-of-add-food.yaml`; fails on main's build

## 4. Changelog, checks and verification

- [ ] 4.1 Add a line to CHANGELOG.md under Unreleased (Fixed), ending with TOM-141
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt` and the detekt-rules tests pass
- [ ] 4.3 Verify on emulator-5554 (full suite), small screen and font scales 1.3 / 2.0 by hand, before/after screenshots; link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-18: Tomislav asked to fix it now (no check-in): every decision took the agent's recommendation.
- 2026-12-18: On device, Add food doesn't rise: Material 3 puts the Undo snackbar above it, over the list. The clearance counts the snackbar too, and the scenario "The line just logged isn't covered by Add food" now starts at the end of the list (where the bug is) and checks the line above both. Compose trims a covered node's bounds, so the flow checks the line's lowest text (its time) is visible; it fails on main's build.
