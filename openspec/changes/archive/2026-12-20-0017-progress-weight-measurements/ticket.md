# Ticket

Source: Linear, read 2026-12-19. Main ticket TOM-104, with TOM-113 (its screen) and TOM-102
(considered, see the proposal's Decision 1). Asked in chat by Tomislav, 2026-12-19: "TOM-104 and
TOM-113 (Progress screen, weight from Health Connect also feeding Home's header, measurements,
photos). Add TOM-102 if it fits one review, else propose it next."

## TOM-104: Progress tab: finish measurements, photos and Health Connect weight sync

https://linear.app/tomislav/issue/TOM-104/progress-tab-finish-measurements-photos-and-health-connect-weight-sync

Room setup for Progress is done (`Measurement`, `ProgressPhoto` and DAOs, commit `99fafe2`), but `ProgressScreen` still needs UI and sync.

- [ ] Log and show measurements (weight, BF %, circumferences) with a chart over time
- [ ] Progress photos (`Pictures/Peak`) with before and after comparison
- [ ] Two-way sync of weight and BF % with Health Connect (`healthConnectId`)
- [ ] Split this issue into smaller ones when work starts, if needed

Comment by Tomislav Mikšik, 2026-12-09:

> TOM-111 already asks Health Connect for permission to write weight, and to read and write body fat. They're declared in the manifest and requested in onboarding. This ticket only needs to do the writing. Google Play's Health Connect declaration still has to list these permissions before release.

## TOM-113: UI: Progress screen (weight, pace banner, measurements, photos)

https://linear.app/tomislav/issue/TOM-113/ui-progress-screen-weight-pace-banner-measurements-photos

Replace the Progress placeholder. Design: canvas pages "Core" (Progress) and "Progress · features".

## Components

* **Header + Measurements/Photos tabs.**
* **Weight:** weekly average, change since start, 8-week chart with goal line, This week / To goal / Body fat chips. States: default, empty (Log weight).
* **Pace banner:** onTrack, tooFast, stalled. Advice is in blocks and links to My regimen.
* **Measurements:** waist, chest, arms, thighs with change. States: default, empty.
* **Photo comparison:** first vs latest. States: default, empty.
* **FAB:** New measurement.

## States

* **First day:** full-screen empty state (climber) with Log first weigh-in.
* **Photos tab empty:** illustration slot ("selfie"), Take first photo, Choose from gallery.

## Done when

* Goal weight and pace range come from user settings.
* New measurement sheet and photo grid are design gaps; stub them.

## TOM-102: Card: weekly average weight + calorie recommendation

https://linear.app/tomislav/issue/TOM-102/card-weekly-average-weight-calorie-recommendation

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
* Blend it with the formula: mostly formula at first, mostly measured once there are 4 weeks of data. Show which one is in use in "Why this number?".
* The suggested change goes through the calculator (TOM-125); nothing changes without Save.
* Watch "burned" calories from Health Connect are **not** used for targets: wrist devices are off by 20% or more.

**Tasks:**

- [ ] Weekly average calculation (ignore days without a weigh-in, at least 4 weigh-ins a week)
- [ ] Card on Home or Nutrition with the trend and recommendation
- [ ] Unit tests for the rules
- [ ] Adaptive maintenance estimate from logged intake and trend weight, with unit tests (stable weight, losing, gaps in logging)
