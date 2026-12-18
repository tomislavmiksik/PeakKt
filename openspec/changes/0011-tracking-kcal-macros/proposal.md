# 0011 Tracking: kcal and macros instead of blocks

Ticket: [ticket.md](ticket.md)
Status: agreed

## Why

Blocks suit people who follow a regimen, but many people count calories and grams (as in
MyFitnessPal). Profile's Tracking row lets them pick how Peak shows their nutrition; today
only blocks exist.

## What Changes

- Profile's Tracking row opens the Tracking dialog (as designed on the canvas page
  "Profile"): Blocks, or Calories and macros, with Cancel and OK. The row shows the current
  choice. Blocks is the default.
- In Calories and macros, Nutrition today, Home's Nutrition card and My regimen show grams
  and kcal instead of blocks (layout below, not on the canvas yet).
- The quick-log buttons keep working in Calories and macros (see the decision below).
- Nothing logged changes: logs are already stored in grams, and switching back to Blocks
  shows the same day in blocks.

### Proposed layout in Calories and macros (not designed yet)

Same screens, same order, same colours and components; only the numbers and a few labels
change. Screenshots come at build time for Tomislav to approve before the flows.

- **Nutrition today:** the section title "Blocks today" becomes "Macros today". The kcal
  line moves to the top of the section and leads: "~180 / 1670 kcal" with a thin progress
  bar in the primary colour and "1490 kcal to go". Then one row per macro: "Protein", eaten
  against target in grams ("25 / 100 g"), "75 g to go", "Goal reached" or "25 g over goal",
  and a thin progress bar in the macro's colour in place of the pips (past the goal, the
  bar is full and the extra shows as the same striped, muted pattern the pips use, never
  red). The "1 block = 25 g" line is hidden. The − / + buttons stay at the row's end.
  Logged today shows "Added with buttons" with "25 g P · 15 g C". The snackbar says
  "Logged: +25 g protein".
- **Home's Nutrition card:** the same three columns, each "25 / 100 g" with "g"; the
  "1 block = 25 g" line under each column is replaced by the kcal line under the columns,
  "~180 / 1670 kcal". The empty state ("Log first meal") is unchanged.
- **My regimen:** day type cards show grams instead of blocks ("100 g P", "150 g C",
  "50 g F") with the same "~1670 kcal". Block size stays, with a note "Day type targets are
  counted in blocks of these sizes." The Edit day type sheet is unchanged (its steppers
  already show grams next to the blocks).

## Out of Scope

- Setting targets directly in grams or kcal (targets stay block counts; see the decision).
- Food search, saved meals and Add food (not built yet in either mode).
- Changing Blocks mode in any way.
- Profile's other rows and dialogs (TOM-114).

## Capabilities

### New Capabilities

- None.

### Modified Capabilities

- `nutrition`: adds the Tracking choice and the Calories and macros view of Nutrition today
  and Home's card; the existing block requirements are unchanged.
- `regimen`: adds the Calories and macros view of My regimen's day type cards.

Later, after rebasing on TOM-114 (change 0010): its `profile` capability's Tracking row
requirement ("Blocks" and "Coming soon") gets a MODIFIED copy here, so the row opens the
dialog (task 2.4). Until then the Tracking choice is specified under `nutrition`; the
scenarios already describe the result.

## Impact

- Screens: Profile (Tracking row and dialog), Nutrition today, Home's Nutrition card,
  My regimen.
- API: none.
- Data on the device: one DataStore preference, `nutrition_tracking` (`BLOCKS` or
  `MACROS`), in `PeakPreferencesDataSource`; missing or unknown reads as Blocks. No Room
  change (TOM-114 adds a Room migration in parallel). Cleared with the app's data like the
  other preferences.
- Permissions, libraries and services: none.

## Decisions

### What the −, +½ and +1 buttons do in Calories and macros

- Options:
  - A. Same amounts as in Blocks (half a block and one block of that macro), labelled in
    grams of the person's block size: Protein at 25 g shows "−", "+13 g", "+25 g" (half of
    25 g is 12.5 g, shown rounded; the exact 12.5 g is stored). Undo and the snackbar work
    as today, in grams.
  - B. Fixed gram steps for every macro, for example "−5 g", "+5 g", "+10 g": simple, but
    150 g of carbs takes 15 taps and the steps no longer match Blocks mode.
  - C. No buttons in Calories and macros; logging only through Add food. Add food isn't
    built, so this mode couldn't log anything until it is.
- Recommended: A, because the buttons stay one tap per portion, the logs are exactly the
  same in both modes (the dialog promises "Your logs stay the same"), and it reuses what
  the app already does.
- Means: no new data; only the labels, content descriptions and snackbar text change.
- Decided: A, same half-block and one-block amounts labelled in grams (Tomislav, 2026-12-18)

### How grams and kcal targets come from the block targets

- Options:
  - A. Grams = blocks × block size (Training 4 / 5 / 5 at 25 / 30 / 10 g is 100 g P, 150 g C,
    50 g F); kcal = the number Peak already shows ("~1670 kcal", which adds the 15 % share
    for hidden macros), and eaten kcal is the existing estimate.
  - B. Grams as in A; kcal = plain 4 / 4 / 9 kcal per gram (1450 kcal), with no hidden
    share, as calorie counters do.
- Recommended: A, because switching modes then never changes a number Peak already shows
  (My regimen, onboarding's calculator and Nutrition today all say ~1670), and eating
  exactly the gram targets reaches the kcal target in both.
- Means: B would make the kcal on My regimen and the calculator differ between modes, or
  change them in Blocks too.
- Decided: A, grams = blocks × block size and the ~1670 kcal Peak already shows (Tomislav, 2026-12-18)

### The kcal layout for Nutrition today, Home's card and My regimen

- Options: A. the layout under "Proposed layout" above; B. draw it on the canvas first
  (a design pass before building).
- Recommended: A, with screenshots of the three screens at the first check-in during the
  build (implement-change), because it reuses the existing components and only swaps
  numbers and labels.
- Means: B delays the build until the canvas has the artboards.
- Decided: A, build as proposed and show screenshots of the three screens before the flows (Tomislav, 2026-12-18)

## Assumptions

Confirmed by Tomislav, 2026-12-18.


- The choice is saved when OK is tapped; Cancel and Back close the dialog without saving.
  Tapping a radio alone doesn't save (as the canvas' dialog has Cancel and OK).
- Profile's Tracking row shows "Blocks" or "Calories and macros" as its value.
- Grams display as whole grams, rounded half up ("13 / 100 g" for 12.5 g); stored grams
  stay exact.
- In Calories and macros, "Goal reached" means the eaten grams round to the target's grams.
- Onboarding's block calculator stays in blocks in both modes (onboarding comes before
  Profile, so the choice is always Blocks there).
- The choice is a preference, not tied to a regimen: it is kept until changed and cleared
  with the app's data.
- Flows for Calories and macros switch modes through Profile's dialog, so they need
  TOM-114's Profile on main (merge order 0009, 0010, then this).

## Open Questions

- None beyond the decisions above.
