# 0068 Weekly weight advice for Maintain and Gain

Ticket: [ticket.md](ticket.md) (TOM-161)
Status: agreed (rules decided by Tomislav, 2026-12-23; what they leave open decided by the agent under Tomislav's standing
instruction (2026-12-22))

## Why

Progress tells a person who wants to lose weight whether it is going to plan, and what to change if not. A person who
wants to keep or gain weight sees nothing, although Peak has the same weigh-ins, goal and blocks for them.

## What Changes

- The banner under the weight card also shows for the goals **Maintain weight** and **Gain weight**:

| Goal | The last weeks | Banner |
|---|---|---|
| Maintain | within 0.25% this week | On track, keep the blocks |
| Maintain | more than 0.25% lost, two weeks in a row | one carb block more on training days |
| Maintain | more than 0.25% gained, two weeks in a row | one carb block less on rest days |
| Gain | about the person's own pace this week | On track, keep the blocks |
| Gain | under half their pace, or losing, two weeks in a row | one carb block more on training days |
| Gain | over 0.5% and over their own pace, two weeks in a row | one carb block less on rest days |

- "Adjust" opens the calculator with exactly that change, as for Lose. Nothing changes without Save.
- As for Lose: 4 weigh-ins in each compared week, 14 days without a suggestion after a block change, today only, grams and
  kcal in Calories and macros, and never under the lowest kcal Peak suggests.
- The goal Lose weight behaves exactly as before.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `progress`: a new requirement for Maintain and Gain; "No weight advice without grounds for it" no longer rules them out.

## Impact

- Screens: Progress (the banner). The calculator is only opened, not changed.
- API, data on the device, permissions, libraries and services: none.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### What is "about the person's own pace"?

- Options: 1) everything from half their pace up to the fast limit; 2) within a quarter of their pace either way.
- Decided: 2. At 94 kg and 0.25 kg a week that is 0.19 to 0.33 kg. With option 1 Peak would say "at about your pace" to
  someone gaining half of it, or twice as much.

### Gaining between those limits

- Decided: no banner, as Lose has none between the person's own pace and 0.5%: neither "on track" nor a change is true.

### One week outside the limits

- Decided: no banner, as for Lose. A week that counts as fast is not on track either, also when it is within a quarter of
  a pace over 0.5%.

### At the goal weight with Gain

- Decided: the mirror of Lose. From the goal weight up, neither On track nor the advice to eat more shows; the advice for
  gaining fast still does.

### Maintain and the goal weight

- Decided: the goal weight plays no part; only the change from week to week counts. A person can have one left over from an
  earlier goal, and the ticket gives no rule for it.

### Rounding

- Decided: to a hundredth of a percent, because 0.25% and half a pace don't fit Lose's tenths. 0.25% is on track, 0.26%
  isn't.

### When rest days can't go lower

- Decided: Lose's own text: "Check your weigh-ins and steps. Your rest days are already low, so keep your blocks as they
  are.", without "Adjust".

## Assumptions

- No saved pace with the goal Gain (older installs) counts as 0.25 kg a week, the pace the calculator then uses.
- The suggestions keep the muted notice and On track the soft tint the banner already has.
