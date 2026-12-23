# Design: 0041 Maintenance measured from your food log and weigh-ins

## Screens and States

No board. "Why this number?" (`WhySheet`), on Your goal opened from Profile only:

| Maintenance from | Line (`goal-why-source`) | Row after activity |
|---|---|---|
| Formula | This number comes from the formula. Log food and weigh-ins for a few weeks and Peak measures it instead. | none |
| Under half measured | Mostly from the formula, partly measured from N days of your food log and weigh-ins. | With your food log and weigh-ins, N kcal |
| Half or more measured | Mostly measured from N days of your food log and weigh-ins, partly from the formula. | the same |

- The line replaces "It's a starting point: …", which is only true of the formula, when measured.
- Loading and errors: as the rest of Your goal. A failed read of the food log or the weigh-ins is an
  error with Retry, never the formula's number passed off as all there is.
- Onboarding shows neither the line nor the row, and its numbers are the formula's: it has no
  history, and `OnboardingViewModel` doesn't read one.

## Data and API

Nothing new is stored. Read: `block_log.kcal` summed per date (new query), the weigh-ins
(`MeasurementRepository.measurementsBetween`), `RegimenRepository.targetsChangedOn`.

`MaintenanceMeter` (core/domain/energy, pure Kotlin) takes the last 56 days and the formula's
maintenance, and returns the measured kcal, the window's days and the blend, or null.
`EnergyCalculator.calculate` takes the result in place of the formula's maintenance.

### The formula

    measured = mean kcal of the logged days − (last week's trend − first week's trend) × 7,700 ÷ (days − 7)

The trend is `WeightTrend`'s 7-day average, as on Progress and in the weekly advice, with weigh-ins on
at least 4 of the 7 days. The two averages sit in the middle of their weeks, so `days − 7` days lie
between them; dividing by all the days would understate the change.

### Which days

- **Window:** the longest one of 14 to 28 days that ends yesterday and passes the rules. Today is
  incomplete and never counts, for food or weight.
- **Logged:** the kcal stored with each entry, whether the person counts blocks or macros. A day under
  half of the formula's maintenance, at most 1,000 kcal, counts as not logged, and so against the
  80%. Counting half-logged days pulls maintenance down and would tell someone who skipped logging
  dinner to eat less. Every goal Peak suggests is 1,200 kcal or more, so a full day on it counts, also
  when a little under.
- **80%:** of the window's days, after the rule above.
- **New target:** the 7 days from `targetsChangedOn` don't count. That date is null while the first
  targets are in use, so they start on the first logged day of the 56 read, which also covers someone
  who comes back after weeks without logging.
- **Until the new target has 7 + 14 days** (21 in all), the window ends the day before the change
  instead. What a person burns doesn't depend on the target, and otherwise the number would jump back
  to the formula the day after Save and offer to undo it. After 21 days without a good window, the
  formula is used. A change date in the future (the phone's clock was moved) is ignored.

### Blend and limits

- Share of the measured number: `20% + 60% × (days − 14) ÷ 14`, so 20% at 14 days, 50% at 21 and 80%
  at 28. At 14 days the averages are a week apart and 0.1 kg of noise is 110 kcal, so 20% keeps that
  to about 20 kcal. At 28 days it is 37 kcal, and the measured number is the better one.
- The measured number is limited to 30% either side of the formula's before blending. That leaves room
  for hard training, which the formula doesn't count, and for a slow metabolism, while a typing error
  or weeks of poor logging can move the result by at most 24%.
- The goal's pace is taken off or added after the blend; the floor of 1,200 kcal applies last, as now.

## Technical Choices

- **Own number:** `EnergyCalculator.withOwnTarget` puts it over the estimate, as before.
- **With the weekly advice (TOM-102):** the two can't push one correction twice. The advice is
  relative (a block less than now); the measured goal is absolute (maintenance minus pace), so saving
  it replaces a correction already made by the advice instead of adding to it. Either save sets
  `targetsChangedOn`, which silences the advice for 14 days, and until day 21 the measured number
  still comes from before the change, so it doesn't react to it either.
- **Burned calories** are not read.
- The limit for logged days depends on the formula's maintenance, which changes while About you is
  edited, so the meter runs with the results on Your goal, not once on loading.

## Navigation

Unchanged.

## Risks

- Only the last change of targets is stored. With two changes within a month, the days before the
  second can include the first one's water swing. The blend and the limits keep the error small.
- Someone who logs everything 20% too low gets a maintenance 20% too low. That is right for them: the
  target is counted with the same log.
- Nothing tells the person a better number is waiting; they see it when they open Goal and pace.
