# Design: 0006 Nutrition today

Design source: the "Peak v1 design canvas" (linked on TOM-115), artboards
`NutritionBlocks`, `NutritionDayChips`, `NutritionLogged`, `NutritionQuickLog`,
`StanjeSnackbar` and `NutritionFlows`. Differences from the canvas are in the proposal's
Assumptions (no red over-goal pips, no regimen icon, no window chip).

## Screens and States

**Nutrition today** (`ui/nutrition/NutritionScreen.kt`, new `NutritionViewModel`), top to bottom:

1. Header: date subtitle, title "Nutrition".
2. Day chip: "Training day" / "Rest day" (`nutrition-day-chip`), and under it the
   moved-training notice when today's training was moved (`nutrition-moved-notice`).
3. Blocks today card: title, estimate (`nutrition-estimate`), and a row per macro `p|c|f`:
   label, "1 block = 25 g", pips, count "1 / 4" (`nutrition-<m>-count`), "3 to go"
   (`nutrition-<m>-left`), buttons `nutrition-<m>-minus`, `-half`, `-plus`.
4. Quick log: title and the empty text (`nutrition-quicklog-empty`).
5. Logged today: the "Added with buttons" row (`nutrition-logged-buttons`, its blocks in
   `nutrition-logged-buttons-blocks`) or the empty state (`nutrition-logged-empty`) with
   "Log first meal".
6. FAB "Add food" (`nutrition-add-food`).

States:

- **Loading:** until the first read of targets and logs, the card shows its layout with no
  numbers and the buttons disabled. Room answers in milliseconds, so this is a single frame.
- **Loaded:** as above. "Empty" (nothing logged) is a loaded state, not a separate screen.
- **Error:** if reading fails, the card is replaced by an error message with Retry
  (`nutrition-error`, `nutrition-retry`). A failed read is never shown as 0 blocks. A failed
  write shows an error snackbar, and the counts stay as they were.
- **No target:** if no day type was saved (onboarding interrupted in an old install), the
  card says "Set your block targets" with no buttons. This can't happen after onboarding, so
  it has a preview but no flow.

Snackbar: the shared `PeakSnackbar` (`snackbar-message`, `snackbar-action`).

Previews: the screen in today, first day, after a log, over goal, Rest, error and loading,
each `@PreviewLightDark`, plus `@PreviewFontScale` on the macro row. The Home card keeps its
previews and adds over-goal.

## Navigation

No new destinations. The FAB and "Log first meal" go to the existing `AddFood` placeholder.
Back from the Nutrition tab works as on the other tabs (to Home, then the exit confirmation).

## Data and API

No API. Reads and writes go through a new `NutritionRepository` (domain interface,
`core/data/nutrition/NutritionRepositoryImpl`) over the TOM-98 DAOs:

- `today: Flow<NutritionDay>`: today's date from the injected `Clock`, re-emitted at local
  midnight; combines `DailyTargetDao.observeByDate`, `BlockLogDao.observeEntries` and the
  block sizes.
- Today's `daily_target` row is written with `insertIfAbsent` the first time the day is read,
  with the day type `DayTypePlanner` gives. Past days are never written.
- `DayTypePlanner` (`core/domain`, pure, unit-tested) takes the week's plan (the
  `week_schedule` rows, or Monday/Wednesday/Friday/Sunday when there are none) and the stored
  day types of this week's earlier days. A past day with no stored row counts as missed (not done). Today is
  Training when the planned trainings from Monday through today outnumber the earlier days
  done as Training. The count restarts every Monday.
- `adjustButtons(macro, deltaBlocks)`: in one transaction, finds today's button entry
  (`quickAdd = true`, no food), adds `delta × block size` grams to the macro, clamps at 0,
  deletes the entry when all three reach 0, and returns the previous entry for Undo.
- `restore(previous)`: puts the entry back as it was (Undo).
- `setTodayDayType(id)` (decision 1): upserts today's target with that day type's
  blocks and the current sizes.

Needs `@Update` and a "today's button entry" query on `BlockLogDao`. No schema change, so no
migration.

Home: `HomeViewModel` maps `NutritionRepository.today` to the existing `NutritionToday`
model (`windowEnd = null`).

## Technical Choices

- **One button entry per day** (decision 2, option A): it keeps the list short and never
  stores negative grams. Its timestamp is the last change.
- **Clamping in the repository**, not the UI. The UI also disables − at 0, but two fast taps
  can't drive a macro below zero.
- **The day ticks over with a flow** keyed on `LocalDate.now(clock)`, re-checked at the next
  midnight, so a screen left open shows the new day. Tested with a fixed clock.
- **Formatting** (`½`, one decimal) and the estimate move to `core/domain` (`BlockFormat`,
  `BlockCalculator.estimateKcal`), shared by Home and Nutrition. Home's private
  `formatBlocks` goes.

## Risks

- Font scaling at 200% with three buttons per row: the buttons wrap under the count instead
  of shrinking below 48 dp.
- Rapid taps: each tap is its own transaction, applied in order on one dispatcher. Undo
  restores the entry it saved, so undoing an older snackbar after newer taps would roll
  those back too. Only the latest snackbar is shown, so only the latest tap can be undone.
