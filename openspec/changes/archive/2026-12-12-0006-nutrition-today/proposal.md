# 0006 Nutrition today

Ticket: [ticket.md](ticket.md)
Status: agreed

## Why

The Nutrition tab says "Coming soon", and Home's Nutrition card never shows blocks. People
on the block system need to count today's protein, carb and fat blocks against their target
somewhere. This change is step 1 of the Nutrition MVP: counting by hand, with no foods or
saved meals yet.

## What Changes

- The Nutrition tab shows **Nutrition today** instead of "Coming soon".
- **Day chip:** today's day type, "Training day" or "Rest day".
- **Blocks today:** one row each for Protein, Carbs and Fat. Each row has pips, "eaten / target",
  "x to go", "Goal reached" or "x over goal", and the buttons −, +½ and +1. Pips past the target
  are drawn striped in the macro's own colour, not in error red.
- **Day estimate** above the rows: "~kcal / target kcal · protein g", worked out from the
  grams logged today and the day's target.
- **Logged today:** what was added today, with its blocks per macro, or an empty state
  ("Nothing logged yet").
- **Snackbar with Undo** after each −, +½ or +1: "Logged: +½ P", or "Removed: ½ P" for −. Undo
  takes back that tap.
- **Quick log** shows only its empty state ("Save meals you eat often and log them here in one
  tap."). Its chips start working with TOM-117.
- **Home's Nutrition today card** shows today's real blocks and day type, and keeps its "Log
  first meal" state before anything is logged.
- A new day starts at 0 blocks at local midnight. Earlier days keep their logs.

## Out of Scope

- Add food, food search, the grams stepper and the seeded foods (TOM-99, TOM-116). The FAB
  and "Log first meal" keep opening the existing Add food placeholder.
- Saved meals and the working quick log chips, "All meals" (TOM-117).
- My regimen: block sizes, day types, the weekly schedule, the eating window, the "Last meal
  by" and "window closed" chips, and the header's My regimen icon (TOM-105, TOM-118).
- Picking the day type from Health Connect workouts (TOM-101).
- Editing or deleting a logged entry from the list (the design's edit sheet; no ticket yet).
- Onboarding's defaults (calories, block sizes, targets). They are being redesigned separately
  and stay open for refinement. This change reads whatever onboarding saved.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `nutrition`: adds Nutrition today (blocks, buttons, Undo, estimate, logged list, day type,
  Quick log's empty state) and Home's Nutrition card showing real blocks.
- `shared-ui`: the bottom navigation scenarios no longer expect "Coming soon" on the Nutrition tab.

## Impact

- Screens: Nutrition (new content in the existing tab), Home's Nutrition today card.
- API: none.
- Data on the device: logged grams in the existing `block_log` table and today's target in
  `daily_target` (both from TOM-98). No new tables, no database version change.
- Permissions, libraries and services: none.

## Decisions

### Which day type is today, until My regimen and Health Connect choose it?

Nothing sets the weekly schedule yet (TOM-118), and workouts don't pick the day type yet
(TOM-101). The day still needs a target.

- Options: **A.** Every unscheduled day is a Training day. The chip shows it, and tapping it
  does nothing. **B.** Unscheduled days start as Training, and tapping the chip switches today
  between Training and Rest. Today's target changes with it; logs stay. From TOM-118 the chip
  opens My regimen instead, as the design has it.
- Recommended: B, because anyone whose rest-day targets differ would otherwise count against
  the wrong target for every rest day until step 4.
- Means: a small temporary behaviour that step 4 replaces. Nothing new is stored: today's
  target row already has a day type.
- Decided: B, with a week plan (Tomislav, 2026-12-11). A day is Training while the week has
  planned trainings not yet done up to that day, otherwise Rest. A missed training moves to
  the next day, as the next in line, and nothing carries into the next week. With a schedule
  of Monday and Tuesday, the week is T, T, R, R, R, R, R. With Monday, Wednesday and Friday
  and Monday skipped, Tuesday becomes Training. With no schedule, days alternate T, R, T, R.
  Switching the chip to Rest counts as skipping that training.
  A past day the app was never opened on counts as missed, so its training moves on. When
  today is Training only because of a moved training, Nutrition today shows a notice
  ("Monday's training moved to today"). The chip switches it back to Rest if the person did
  train. Later, Health Connect workouts settle it automatically (TOM-101). (Tomislav,
  2026-12-11.)

### How are −, +½ and +1 kept, and how do they show under Logged today?

Logs are stored as grams (TOM-98). The buttons add or remove half a block or a whole block.

- Options: **A.** One entry per day, "Added with buttons", that the buttons change in place.
  It shows its blocks per macro ("1 P · ½ C"). − only takes back what the buttons added, so a
  macro can't go below 0. **B.** Each tap is its own entry ("+½ P 12:40"). − adds a negative
  entry.
- Recommended: A, because ten taps would otherwise fill the list, and negative entries would
  show up in history and averages.
- Means: with A, a macro's − is greyed out when the buttons have added nothing to it, even if
  foods logged later (TOM-116) have. Those are removed from their own entries.
- Decided: A (Tomislav, 2026-12-11)

## Assumptions

- Targets and block sizes come only from what onboarding saved (the `day_type` and `regimen`
  rows). The app never falls back to hard-coded block counts. Today's target is written the
  first time the day is opened, so later regimen changes don't alter past days (TOM-98).
- The flows set their own targets in onboarding through one helper,
  `.maestro/_peak/start-on-nutrition.yaml`: Training 1700 kcal (4 / 5 / 5 blocks), Rest
  1500 kcal (4 / 4 / 4 blocks), at 25 / 30 / 10 g per block. When the onboarding redesign
  changes those screens, only that helper changes.
- Over-goal pips are striped in the macro's colour, and "x over goal" uses `onSurfaceVariant`
  text. The design's error red is replaced, following the muted-colours decision of
  2026-12-10 (AGENTS.md): going over is not an error.
- Counts show halves as "½" ("1½"). Any other fraction (from foods later) shows with one
  decimal ("1.6"). The pips fill by the same fraction.
- The estimate uses the block calculator's formula: logged grams at 4 / 4 / 9 kcal per gram
  plus the 15% hidden share, rounded to 10 kcal. The target is the same formula over the
  day's target blocks. Protein is today's grams, rounded to whole grams.
- Each tap gets its own snackbar, replacing the previous one. Undo takes back only the tap its
  snackbar names.
- The header shows "Nutrition" with today's date as its subtitle, like Home. The My regimen
  icon is left out until TOM-118, because it would lead nowhere.
- The FAB "Add food" and the empty list's "Log first meal" open the existing Add food
  placeholder ("Coming soon"), as Home's "Log first meal" already does.
- The logged list's rows can't be tapped yet (the edit sheet has no ticket).
- The moved-training notice follows the muted-notice decision of 2026-12-10: a
  `surfaceContainerLow` surface, `Icons.Outlined.Info` in `onSurfaceVariant`, and text in
  `onSurface`. It has no dismiss button: it goes away when today's chip is switched, and on the
  next day.
- Week plan details: the plan counts from the first day the app stored a target (its first
  use), so a fresh install mid-week doesn't owe the trainings planned before it. Added
  2026-12-11 during implementation, pending Tomislav's OK.
- The week runs Monday to Sunday. "Done as Training" means a past day whose
  stored target was Training. The default alternation starts each Monday (Monday, Wednesday,
  Friday, Sunday).
- Flows can run on any weekday, so `start-on-nutrition.yaml` taps the chip once when today
  shows "Rest day". Every flow then starts on a Training day.
