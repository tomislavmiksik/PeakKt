# 0034 Weekly weight advice on Progress

Ticket: [ticket.md](ticket.md) (TOM-102)
Status: agreed (scenarios and decisions taken by the agent under Tomislav's standing instruction
(2026-12-22); scope set by the lead on 2026-12-23)

## Why

Progress shows the weekly average, but the person has to work out alone whether they lose weight
at a healthy pace and what to change if they don't. Peak has the weigh-ins, the goal and the
blocks, so it can say so in one line.

## What Changes

- Progress shows a banner between the weight card and the measurements card for a person whose
  goal is **Lose weight**, when their weigh-ins support one of three verdicts:
  - **On track:** losing 0.5–1% a week. Keep your blocks as they are.
  - **Losing fast:** more than 1% a week. Consider adding one carb block on training days.
  - **Little or no weight loss for 2 weeks.** Check your weigh-ins and steps first, then consider
    removing one carb block on rest days. When rest days are already low, it asks for the check
    only and says to keep the blocks.
- In Calories and macros, the same advice names grams and kcal instead of blocks: "Consider adding
  30 g of carbs (about 140 kcal) on training days."
- In every other case there is no banner. Peak never changes the blocks.

## Out of Scope

- The adaptive maintenance estimate (TOM-157, after TOM-125).
- "Strength dropping 2 weeks in a row": Peak has no strength data (Health Connect sessions carry
  no weights lifted), so that condition is left out.
- An "Adjust" button: it opens the calculator TOM-125 builds. The rule's answer already carries
  the exact blocks for it (design.md).
- Advice for Maintain and Gain.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `progress`: a new requirement, the weekly weight advice.

## Impact

- Screens: Progress.
- API: none.
- Data on the device: nothing new is stored.
- Permissions, libraries and services: none new.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### Who gets advice?

- Options: 1) only the goal Lose weight; 2) also Maintain and Gain, with rules of our own.
- Decided: 1. The ticket's rules and the board are for losing weight; the same text would tell a
  person who gains on purpose to eat less. No goal stored (installs from before change 0018)
  also means no banner.

### What are the two weeks compared?

- Decided: the 7 days ending today against the 7 before, as on the weight card. Each week needs
  weigh-ins on at least 4 days (ticket); a day counts once. "2 weeks" for little or no loss is
  two such comparisons in a row, so three weeks with 4 weigh-ins each. The ticket says 2–3 weeks
  and the board 2; 2 is the board's. One slow week alone shows nothing.

### Where exactly are 0.5% and 1%?

- Decided: the loss is rounded to one decimal first (half up), then 0.5 and 1.0 both count as on
  track: 0.45% is on track, 1.04% is on track, 1.05% is fast. A tenth of a percent is about
  0.1 kg, what a scale shows; finer limits would only react to noise.

### A chosen pace slower than 0.5%

- Options: 1) the ticket's 0.5% for everyone; 2) little or no loss starts below the person's own
  pace when that is less than 0.5% of their weight.
- Decided: 2. At 94 kg, the pace 0.25 kg a week is 0.3%, so with option 1 Peak would tell a person
  doing exactly what they picked to eat less. Between their pace and 0.5% there is no banner,
  because "losing 0.5–1%" wouldn't be true. The 1% limit doesn't move with a faster pace:
  Profile already calls 0.5–1% sustainable.

### Wording of the third banner

- Options: 1) the board's "No change for 2 weeks."; 2) "Little or no weight loss for 2 weeks."
- Decided: 2. The rule also covers losing 0.3% a week and gaining, where "no change" is false. The
  ticket's "first check weigh-ins and steps" is added, which the board left out.

### When not to suggest a block less

- Decided: when Rest day has no carb blocks, or would fall under 1,200 kcal a day (the floor
  Peak's goal calories already have). The banner then says rest days are already low and to keep
  the blocks.
- Decided: at or below the goal weight, neither On track nor Little or no weight loss shows, so
  nobody is told to eat less past their goal. Losing fast still shows.

### How big is the change?

- Decided: one whole block. The ticket allows −0.5, but a day type's targets are whole blocks.

### Colours

- Options: 1) the board's three tints; 2) AGENTS.md's muted rules.
- Decided: 2. On track gets a new token pair, `positiveSoft`: the board's own tint in light theme
  (greyer than the weight tiles' mint right above it) and a faint tint in dark, where that
  container read as a solid block on the emulator (2026-12-20). The other two are notices: neutral
  surface, `Icons.Outlined.Info`, `onSurface` text (2026-12-10).

## Assumptions

- The banner shows only while Progress is on today: the advice is about blocks from now on, so an
  earlier day has none.
- Without targets for Training and Rest (onboarding's Manual, nothing saved yet) there is no
  banner, since there are no blocks to keep or change.
- Nine scenarios instead of about eight: each is a separate rule with a short flow.

## Open Questions

Parked for Tomislav; none blocks this change.

- Should Maintain and Gain get advice of their own? The board has no design for them.
- After the person changes their blocks, the weigh-ins still show the old pace for up to two
  weeks, so the banner stays and could be followed twice. TOM-125's Adjust should record when
  the blocks changed and hold the advice until new weeks are in.
- The advice names training and rest days even when the person's week has none of them.
