# Design: 0011 Tracking: kcal and macros instead of blocks

See [proposal.md](proposal.md) for the behaviour and the proposed layout, and the specs for
the scenarios.

## Screens and States

- **Tracking dialog** (new component, `ui/profile/components/TrackingDialog.kt`): as the
  canvas artboard `TrackingDialog` (page "Profile"): title "Tracking", two radio rows with a
  title and a one-line description, the note "Your logs stay the same. Only how Peak shows
  them changes.", Cancel and OK. Opens with the saved choice selected. No loading or error
  state: it opens with the value Profile already shows. A failed save shows Profile's
  "Couldn't save. Try again." snackbar and keeps the old value. Test IDs:
  `tracking-dialog`, `tracking-option-blocks`, `tracking-option-macros`, `tracking-ok`,
  `tracking-cancel`; `testTagsAsResourceId` inside the dialog.
- **Profile's Tracking row** (TOM-114's screen): value "Blocks" or "Calories and macros";
  tapping opens the dialog. Test IDs `profile-tracking` and `profile-tracking-value`, or
  the ones TOM-114 already uses (align at task 2.4).
- **Nutrition today:** loading, error and no-target states are unchanged. Loaded in
  Calories and macros: the kcal summary (`nutrition-kcal`, `nutrition-kcal-to-go`), rows
  `nutrition-row-<macro>` with `-count`, `-status` and the three buttons (same tags as
  Blocks, new labels), title `nutrition-section-title`.
- **Home's Nutrition card:** same states; in Calories and macros the column values carry
  "g" and a `home-nutrition-kcal` line replaces the per-column block size.
- **My regimen:** day type chips read "100 g P"; a note under Block size
  (`regimen-block-note-macros`).

Every changed composable gets previews for Blocks and Calories and macros, light and dark,
and font scale where it shows text.

## Navigation

No new screens. Home's avatar opens Profile (TOM-114); the Tracking row opens the dialog,
which closes on Cancel, OK, Back or a tap outside. Back from Profile returns to Home.

## Data and API

- `NutritionTracking` enum (`Blocks`, `Macros`) in `core/domain/model`.
- `PeakPreferencesDataSource`: key `nutrition_tracking` (string, the enum's name),
  `trackingFlow` (missing or unknown reads as `Blocks`) and `setTracking(...)`. Kept apart
  from TOM-136's `distance_unit` key and functions; expect a small merge conflict in that
  file's companion object and imports.
- Nutrition, Home and My regimen view models combine `trackingFlow` with their existing
  flows; a failed preferences read falls back to Blocks (it's a display preference, not
  data), while failed Room reads keep their error states.
- No API. No Room change: logs are already grams; targets stay block counts.

## Technical Choices

- DataStore, not Room (decided by Tomislav, 2026-12-18): a single display preference, and
  TOM-114 adds a Room migration in parallel.
- Grams and kcal are derived in the view models from what the screens already load (block
  targets, block sizes, eaten grams) through `BlockCalculator`; nothing new is stored.
- The buttons send the same grams as today (option A of the decision), so the repository
  and Undo don't change.

## Risks

- The flows for Calories and macros need Profile from TOM-114; until it is on main they
  can't run. Merge order: 0009 (TOM-136), 0010 (TOM-114), then this.
- Gram labels ("+12.5 g" vs "+13 g") and longer values ("125 / 100 g") at large font
  scale on Home's three columns: check the font-scale previews.
