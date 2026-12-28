# Ticket

Source: https://linear.app/tomislav/issue/TOM-161 (TOM-161; rules decided by Tomislav 2026-12-23, copied from the
lead's hand-out of 2026-12-28)

# Weekly weight advice for Maintain and Gain goals

TOM-102 built the advice for Lose only. Same banner on Progress, same "Adjust" into the calculator, same need for 4
weigh-ins a week, same 14-day wait after a block change. Nothing changes without Save.

Changes are of the 7-day average against the week before, in % of body weight.

Maintain:

- Within ±0.25% a week: on track.
- Losing more than 0.25% two weeks in a row: +1 carb block on training days.
- Gaining more than 0.25% two weeks in a row: −1 carb block on rest days.

Gain:

- Gaining at about the person's own pace: on track.
- Gaining less than half their pace, or losing, two weeks in a row: +1 carb block on training days.
- Gaining more than 0.5% a week, and faster than their own pace, two weeks in a row: −1 carb block on rest days.
- Past the goal weight: no advice to eat more.

A suggestion never goes under the lowest kcal Peak suggests, as for Lose. Lose must behave exactly as before.

Done when: unit tests for each rule and its edges (exact boundaries, one week only, the kcal floor, past the goal weight, a
block change within 14 days, too few weigh-ins); flows for at least one Maintain and one Gain case; English and Croatian
texts.
