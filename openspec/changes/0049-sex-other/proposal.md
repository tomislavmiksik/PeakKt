# 0049 Sex: Other

Ticket: [ticket.md](ticket.md) (TOM-163)
Status: agreed (scenarios and decisions taken by the agent under Tomislav's standing instruction
(2026-12-22))

## Why

About you asks for sex and offers only Male and Female. Someone who is neither can't answer truthfully, and
can't go on without answering.

## What Changes

- About you and Edit profile offer a third choice, Other. It is saved and shown like the other two.
- The calorie estimate for Other uses the middle of the formula's values for men and women, and "Why this
  number?" says so. With body fat filled in, sex isn't used, and the sheet doesn't mention it.

## Out of Scope

- Any other word for the choice, or a free-text field.
- "Calculate blocks from calories" in My regimen: it starts from kcal and never uses sex.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `onboarding`: About you offers Other, and the estimate and its explanation cover it.
- `profile`: Edit profile offers Other, and Goal and pace and Recalculate work with it.

## Impact

- Screens: About you, Edit profile and the "Why this number?" sheet; none new.
- Data: none new. The profile stores sex as text (`MALE`, `FEMALE`, `OTHER`), and `OTHER` could already be
  read and written, so there is no migration.
- Permissions, libraries and services: none.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### Which value does the estimate use for Other?

- Options: 1) the middle of men's +5 and women's −161, which is −78; 2) ask which of the two to use; 3) ask
  for body fat, whose formula doesn't use sex.
- Decided: 1. The estimate at rest is then at most 83 kcal a day from either value, less than the formula's
  usual error, and the maintenance measured from the food log corrects it. Option 2 asks the question the
  person just answered with Other, and 3 blocks anyone without a reading.
- Open: this was the lead's proposal. Tomislav saw it and didn't object, but hasn't confirmed it.

## Assumptions

- The word is "Other" in English and "Drugo" in Croatian, in the neuter like "Muško" and "Žensko".
- Changing sex in Edit profile doesn't change saved calories or blocks, as today for Male and Female; Goal and
  pace and Recalculate use it the next time they open.
