# Ticket

Source: https://linear.app/tomislav/issue/TOM-102/card-weekly-average-weight-calorie-recommendation
(TOM-102, copied 2026-12-23. The adaptive maintenance estimate was split into TOM-157 and isn't
part of this change.)

# Card: weekly average weight + calorie recommendation

Weight already comes from Health Connect (`WeightRecord` → `Measurement` WEIGHT).

**Rule:**

* Compare the 7-day average with last week.
* Losing **0.5–1%** a week → change nothing.
* **> 1%** a week, or strength dropping 2 weeks in a row → +1 carb block on training days.
* **< 0.5%** for 2–3 weeks in a row → first check weigh-ins and steps, then −0.5 to −1 block.

**Adaptive maintenance estimate (the main method once there's data)**

The formula from TOM-121 is only the starting guess. Once Peak has logged food and weigh-ins, it measures maintenance from them instead (the energy intake-balance method used in research as the practical alternative to doubly labeled water):

* Maintenance ≈ average logged kcal − (change in trend weight × 7,700) ÷ days.
* Use the smoothed trend weight, not single weigh-ins. Ignore the first 1–2 weeks of a new target (water and glycogen swings).
* Only count windows with at least 80% of days logged. Show the estimate after 14 days; it gets reliable around 28 days (Hall: about 4 weeks of frequent weigh-ins for ±300 kcal).
* Blend it with the formula: mostly formula at first, mostly measured once there are 4 weeks of data. Show which one is in use in “Why this number?”.
* The suggested change goes through the calculator (TOM-125); nothing changes without Save.
* Watch “burned” calories from Health Connect are **not** used for targets: wrist devices are off by 20% or more.

**Tasks:**

- [ ] Weekly average calculation (ignore days without a weigh-in, at least 4 weigh-ins a week)
- [ ] Card on Home or Nutrition with the trend and recommendation
- [ ] Unit tests for the rules
- [ ] Adaptive maintenance estimate from logged intake and trend weight, with unit tests (stable weight, losing, gaps in logging)
