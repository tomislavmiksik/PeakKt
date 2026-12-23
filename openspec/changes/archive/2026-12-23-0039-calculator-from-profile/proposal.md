# 0039 Recalculate from Profile, and new blocks after a new goal

Ticket: [ticket.md](ticket.md) (TOM-125, second of two changes; builds on 0038)
Status: agreed (scenarios and decisions taken by the agent under Tomislav's standing instruction
(2026-12-22); the split and scope set by the lead on 2026-12-23)

## Why

A person's weight, goal and pace change, but the numbers Peak worked out from them in onboarding
can't be worked out again. Nothing in Profile shows or changes the goal and pace at all.

## What Changes

- Profile, Nutrition: "Recalculate from my goal" opens onboarding's About you, Your goal and block
  calculator again, filled in with the saved answers and the latest weight. Save stores all of it and
  returns to Profile, with Undo.
- Profile, Goals: a row "Goal and pace" shows the goal and its daily calories. Tapping it opens Your
  goal; Save stores only the goal. When the current blocks don't fit it, a sheet compares them with
  blocks that do: "Update blocks" or "Keep current blocks".
- Without a goal the row says "Not set", and tapping it asks About you first.
- An own number typed on Your goal is remembered as the person's own.

## Out of Scope

- My regimen's and Progress's entry points (change 0038).
- Own day types such as Refeed: neither path changes them.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `profile`: the two rows, the recalculation and the offer.

## Impact

- Screens: Profile, and onboarding's About you and Your goal opened again.
- API: none.
- Data on the device: one new yes/no on the profile, whether the goal's calories are the person's own
  number (Room version 12, added automatically, "no" for existing installs).
- Permissions, libraries and services: none new.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### An own number on Your goal

- Options: 1) open with Peak's estimate, as the saved number doesn't say whose it is; 2) store that it
  is the person's own.
- Decided: 2. With 1, someone who typed 1,800 kcal in onboarding would get Peak's 2,180 back on the way
  to new blocks, and manual entry should win. The row then reads "Lose weight · Your own number" and
  "1,800 kcal" without "~". For people who typed one before this version Peak can't tell, so it opens
  with the estimate once.

### Undo

- Options: 1) Undo for the blocks alone; 2) also the goal and About you, as designed; 3) none.
- Decided: 2. Profile's Undo already puts back a whole saved profile, so it costs little. A weight typed
  on the way stays a weigh-in, as designed. Without blocks before there is no Undo.

### When does the offer open?

- Decided: when Training's or Rest's blocks differ from what the new calories suggest, as designed. In
  Calories and macros also when only the calories differ, because Nutrition counts down from those.
- Decided: closing the sheet by swiping or Back is the same as "Keep current blocks".

### About you's body fat

- Decided: like the weight, the newest reading; without one, the value saved before.

### Calories and macros

- Decided: the sheet, its buttons and Recalculate's subtitle say targets instead of blocks. The
  hand-over names only the grams on the chips.

## Assumptions

- Saving the same goal again closes Your goal without an offer.
- A goal that can't be shown because an answer is missing (height removed in Edit profile, say) also
  starts on About you.
- About you's note about connecting Health Connect stays out when it is opened from Profile, which has
  its own Health Connect row.
- If Android stops Peak while the offer is open, it doesn't come back; the goal is saved and the blocks
  are the current ones, as after "Keep current blocks".

## Open Questions

None that block this change.
