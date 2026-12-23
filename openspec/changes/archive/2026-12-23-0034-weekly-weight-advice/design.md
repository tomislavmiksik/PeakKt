# Design: 0034 Weekly weight advice on Progress

## Screens and States

Progress (canvas Peak v1, boards Napredak and ProgressStatus): the banner is its own list item
between the weight card and the measurements card, full width inside the screen margins, `large`
corners, icon left, text right. The first words are bold; it is one text, so TalkBack reads it in
one go. It has no button (Adjust comes with TOM-125).

| Verdict | Fill and text | Icon |
|---|---|---|
| On track | `extendedColors.positiveSoft`, `onPositiveSoft` (new) | `Outlined.CheckCircle` |
| Losing fast | `surfaceContainerLowest`, `onSurface` | `Outlined.Info`, `onSurfaceVariant` |
| Little or no weight loss | the same | the same |

- Loading: nothing, as the rest of the screen. A failed read of the weigh-ins, the goal or the
  regimen shows Progress's error with Retry, never a screen that looks like "no advice".
- No verdict: no item, and no empty gap.
- Test IDs: `progress-advice-<on-track|losing-fast|stalled>` on the text.

## Data and API

`WeightAdvisor` (core/domain, pure Kotlin) takes the days' weigh-ins, the day, the goal, pace and
goal weight, the block sizes and the day types, and returns a `WeightAdvice` or null.

- Averages come from `WeightTrend`, which gets a minimum number of days with a weigh-in.
- `LosingFast` and `Stalled` carry a `BlockChange`: the day type, the macro, the change in blocks
  (+1 or −1) and the day type's resulting `DayTargets`. TOM-125 opens the calculator with those
  exact blocks. A kcal alone would be split again: 2,000 kcal gives 5/6/6, not 6/5/6. The
  resulting targets have no calculator inputs, as after a change by hand in My regimen.
- `Stalled` without a change means rest days are already low.
- The floor of 1,200 kcal is `EnergyConfig.minimumKcal`, checked against the lower of the blocks'
  kcal and the day type's saved kcal after the change, because Blocks shows the first and
  Calories and macros the second.
- `ProgressViewModel` also reads the regimen and the tracking setting. Nothing is stored.

## Technical Choices

- Rounding to a tenth of a percent before comparing also removes the noise of weights stored as
  floats, so a loss of exactly 0.5% or 1% never falls on the wrong side.
- The advice is computed in the ViewModel with the other numbers of the day, not in the banner.

## Risks

- The person's water weight can drop more than 1% in the first week of a new target. "Consider"
  keeps it a suggestion; TOM-157 deals with new targets.
- Long Croatian text at large font sizes: the banner wraps and grows (previews).
