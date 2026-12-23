# Ticket

Source: https://linear.app/tomislav/issue/TOM-125/reusable-calorie-and-block-calculator-in-profile-and-my-regimen
(TOM-125, copied 2026-12-23, with its comments. The ticket is two changes: 0038, archived, for My
regimen and the weight advice, and this one for the entry points in Profile.)

# Reusable calorie and block calculator in Profile and My regimen (alternative to custom inputs)

The onboarding calculator (About you → Your goal → blocks) should also be reachable later, as an
alternative to typing your own numbers.

## Entry points

* **Profile → Nutrition:** "Recalculate from my goal". Opens About you (pre-filled with saved values
  and the latest Health Connect weight) → Your goal → Block calculator.
* **My regimen:** next to manual block counts per day type, "Calculate blocks from calories" opens
  the Block calculator directly with the current target.
* **Profile → Goals:** changing goal or pace re-runs TOM-121 and offers to update the blocks.

## Behaviour

* One shared implementation (same composables and ViewModels as onboarding), launched with a
  different start step and a different "done" destination: back to where it came from, not Home.
* Manual entry always wins. The calculator only suggests; nothing changes until the person taps Save.
* Saving creates new targets from today. Past days keep their snapshot (TOM-105, section 4).
* When the weekly weight trend (TOM-102) suggests a change, its "Adjust" action opens this
  calculator with the new kcal.

## Design

Not on the canvas yet: the entry rows in Profile and My regimen and the "return to" variant of the
calculator's buttons ("Save" instead of "Save and start"). Add these to the Profile and My regimen
pages first.

## Done when

- [ ] Calculator flow launchable from Profile and My regimen with a start step and a result callback.
- [ ] Save writes new day-type targets from today only. Unit test covers history being kept.

## Comments

2026-12-22: Designed on the Peak v1 canvas, 14 boards titled "TOM-125 · Calculator, reopened". They
get built as is, and Tomislav reviews them afterwards. To check in review:

* Profile gets a new Goals row, "Goal and pace", because nothing in Profile changes them today.
* Training and Rest get the same suggested blocks, so accepting raises a Rest day that was lowered
  by hand.
* Own day types, such as Refeed, stay manual.
* The snackbar's Undo restores the previous blocks and goal, but keeps a weight typed on the way as
  a weigh-in.

2026-12-23: From TOM-102 (merged 2026-12-23, PR #44), for this ticket to pick up:

* The weekly weight advice on Progress has no "Adjust" button yet. This ticket adds it.
  `WeightAdvisor` (`core/domain/WeightAdvice.kt`) already returns the exact blocks to open the
  calculator with, so don't pass only kcal.
* After someone changes their blocks, the weigh-ins still show the old pace for up to two weeks, so
  the same advice stays on screen and could be followed twice. Hold the advice for a while after a
  change.
