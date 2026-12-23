# Design: 0039 Recalculate from Profile, and new blocks after a new goal

## Screens and States

Boards: RecalcProfile, RecalcAbout, RecalcGoal, RecalcBlocks, RecalcSaved, RecalcGoalEdit, RecalcOffer
and their dark versions (canvas Peak v1, Profile page).

- **Rows:** "Goal and pace" last in Goals, "Recalculate from my goal" between My regimen and Tracking.
- **Steps opened again:** a back arrow, no progress bar or "Step n of 4". Next, Continue and Save; Your
  goal has Save when it is the last step.
- **Offer sheet:** Now in neutral chips, Suggested in the macros' soft tints, both day types; "Not set"
  when a day type has no blocks. A failed save keeps it open with a message.
- **Loading and errors** as in 0038: a failed read of the profile, the weight or the regimen is an error
  with Retry, never empty or default answers.

Test IDs: `profile-goal-pace`, `profile-goal-pace-value`, `profile-recalculate`, `offer-title`,
`offer-body`, `offer-<training|rest>-<now|suggested>-<protein|carb|fat|kcal>`, `offer-update`,
`offer-keep`, `offer-save-failed`, `goal-save-failed`; the steps keep onboarding's.

## Data and API

- `user.goalKcalIsOwn` (Room 11 → 12, `@AutoMigration`, default 0).
- `UserRepository.saveGoal` writes the goal, pace and calories only, so a height of 182.5 cm isn't
  rounded by saving a goal. Recalculate uses `saveEnergyProfile`, as onboarding does.
- Undo restores the profile read when the steps opened, with `UserRepository.restore`.

## Navigation

`CalculatorRoute.mode` picks the steps: `Blocks` (0038), `Recalculate` (About you → Your goal →
calculator) or `Goal` (Your goal, after About you if needed). Back goes one step back, or to Profile
from the first. The saved goal goes back through `CalculatorNotices`, and `BlockOfferViewModel` on
Profile works out the offer.

## Technical Choices

- The changes to About you and Your goal, and what they save, move from `OnboardingViewModel` into the
  functions both ViewModels share; the prefill moves to `AboutYouPrefill`. Onboarding's tests are
  unchanged.
- Health Connect gets 5 seconds to sync before About you opens with Peak's own copies.
- Recalculate writes the blocks, then the profile, then the weigh-in. If one fails, the message shows
  and Save can be tapped again; Undo still goes back to the first state.

## Risks

- The schema change: `MigrationTest` covers 11 → 12.
- Training and Rest get the same suggestion, so accepting raises a Rest day lowered by hand. As
  designed; Undo and the calculator's Rest tab are there for it.
