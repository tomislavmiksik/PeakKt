# 0038 Block calculator from My regimen and the weight advice

Ticket: [ticket.md](ticket.md) (TOM-125, first of two changes)
Status: agreed (scenarios and decisions taken by the agent under Tomislav's standing instruction
(2026-12-22); the split and scope set by the lead on 2026-12-23)

## Why

After onboarding, the only way to change blocks is one by one on each day type's sheet. The
calculator that turns calories into blocks is gone, and Progress suggests a block more or less
without a way to follow it.

## What Changes

- My regimen has "Calculate blocks from calories" under "New day type". It opens onboarding's block
  calculator with the blocks as they are now. New calories suggest new blocks; − and + change them
  one by one. Save writes Training and Rest from today and returns to My regimen, where a snackbar
  offers Undo.
- Progress's weekly weight advice has "Adjust" when it suggests a block more or less. It opens the
  same calculator with exactly that change made, and returns to Progress.
- For 14 days after Training or Rest change, Progress gives no advice to change them again.
- In Calories and macros, the calculator, its button and its snackbar speak of grams and targets
  instead of blocks.

## Out of Scope

- Everything opened from Profile: "Recalculate from my goal", "Goal and pace", and the offer to
  update the blocks after a goal change. Change 0039, built on this one.
- Own day types such as Refeed: the calculator never changes them.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regimen`: the calculator opened from My regimen.
- `progress`: Adjust on the weight advice, and the 14 days without advice after a change.

## Impact

- Screens: the calculator (onboarding's step 4, now also opened later), My regimen, Progress.
- API: none.
- Data on the device: one new date, when Training or Rest last changed (Room version 11, added
  automatically; nothing already stored changes).
- Permissions, libraries and services: none new.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### How long is the advice held after a change?

- Options: 1) until 14 days after Training or Rest last changed; 2) until three full new weeks,
  the most the advice looks at; 3) only after following the advice.
- Decided: 1. After 14 days both weeks that are compared were eaten on the new blocks. A change by
  hand moves the weight just as much as one from the calculator, so every change counts: blocks,
  the calories they were saved with, and block sizes. On track still shows, since it asks for
  nothing. The first blocks a person ever saves aren't a change, so onboarding holds nothing. Undo
  puts the old date back.

### Where does the date of the change come from?

- Options: 1) work it out from the targets stored for past days; 2) store the date.
- Decided: 2. Past days have a target only when Peak was opened on them, and today's is rewritten
  by the change itself, so a person whose scale writes to Health Connect could leave no trace of the
  change. One nullable date on the regimen's row, written together with the targets.

### What does the calories field show when the calculator opens?

- Decided: the calories the day type was saved with, or the blocks' own when they were set by hand.
  Saving without changing anything then leaves everything as it was: Save closes the calculator, and
  no snackbar claims new blocks.

### No blocks saved yet (onboarding's Manual)

- Decided: the calculator starts from the calories of the saved goal, titled "Suggestion for…",
  or from an empty field when there is no goal. Never the onboarding defaults, which would look
  like the person's own numbers.
- Decided: the snackbar has no Undo then, because there is nothing to put back.

### Calories and macros

- Decided: the board only draws blocks. In Calories and macros the tiles show grams ("150 g",
  "protein"), − and + move by one block's grams, and the texts say targets instead of blocks.
  Blocks stay what is saved, as everywhere in Peak.

## Assumptions

- The calculator has no bottom bar (hand-over), and the back arrow or Back leaves without asking,
  as the design has no dialog.
- "Calculate blocks from calories" isn't shown on onboarding's own My regimen step (Manual): the
  calculator is one step back there.
- Nine scenarios instead of about eight, over two entry points.

## Open Questions

None that block this change.
