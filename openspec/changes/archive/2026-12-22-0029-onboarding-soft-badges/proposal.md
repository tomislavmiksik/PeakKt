# 0029 Onboarding: soft Health Connect badges and a calmer calculator error

Ticket: [ticket.md](ticket.md) (TOM-148, from TOM-143's review)
Status: agreed (Tomislav, 2026-12-21: scenarios and recommendations accepted)

## Why

Onboarding's Health Connect step is the reference for Peak's soft data tints, yet in dark theme
its icon badges are solid blocks, and heart rate sits on the error red (#93000A), so a normal
kind of data looks like a problem. In the calculator, empty calories turn the whole suggestion
card solid dark red in dark theme, louder than anything else on the screen.

## What Changes

- Health Connect step (step 1): the five icon badges become circles filled with their data
  colour's soft tint, with the icon in the matching text colour, as on Progress:
  - Steps and distance, Workouts: activity (green), as today.
  - Sleep: sleep (blue), as today.
  - Heart rate: heart (rose) instead of the error colours.
  - Weight and body fat: body fat (rose) instead of the fat macro's amber (decision below).
  In light theme the fills stay the pale containers they are today (rose instead of the error
  pink, which looks nearly the same); in dark theme they become faint tints instead of solid
  blocks. Badges are circles instead of rounded squares (12 dp corners); their size doesn't
  change.
- Calculator (step 4): when the calories are empty or out of range, the suggestion card is a
  soft error tint in dark theme (about #332B28, with the error colour, #FFB4AB, as text)
  instead of the solid error container. It stays an error: red-toned text, Save and start
  disabled, the same message. Light theme keeps today's pale pink card and dark red text.
- A soft error tint joins the theme's tokens, outside the data colours, for later error boxes.

## Out of Scope

- Goal step and its trail illustration: no change (the ticket says it already fits).
- The "Health Connect isn't installed" notice on step 1 (solid `secondaryContainer`) and the
  calculator's unusual-numbers notice (TOM-120): not named by the ticket.
- Radii elsewhere (TOM-149, wave 3): only the badge corners change here.
- Home's badges (TOM-146, change 0028) and Profile.

## Capabilities

### Modified Capabilities

- `onboarding`: adds a requirement for the colours of step 1's badges and of the calculator's
  error card.
- `shared-ui`: adds a requirement for the soft error tint token.

## Impact

- Screens: onboarding step 1 (Health Connect) and step 4 (calculator); previews in light and
  dark.
- API: none.
- Data on the device: none.
- Permissions, libraries and services: none.
- Strings: none new (the badges have no text of their own; the error messages are unchanged).

## Decisions

### Which colour for the Weight and body fat badge?

The row stands for two Health Connect record types, `WeightRecord` and `BodyFatRecord` (Read and
write). Peak's "measurements" on Progress are tape measurements (waist, chest and so on), which
Peak keeps only on the phone and never reads from Health Connect. Peak has four data tint
families, so whichever is picked repeats one of the other rows. Rows top to bottom: Steps
(green), Sleep (blue), Heart rate (rose), Workouts (green), Weight and body fat (?).

- Options:
  - `data.bodyFat` (rose): the same as Heart rate, two rows up. Matches Progress's Body fat tile,
    a record type this row really covers. The column reads green, blue, rose, green, rose.
  - `data.measurements` (blue): the same as Sleep. On Progress this colour means tape
    measurements, which this row doesn't cover. The column reads green, blue, rose, green, blue.
  - `data.weight` (green): matches Progress's weight line and tiles, the row's first record
    type, but makes three of five badges green (Steps, Workouts and this one, the last two
    adjacent), so the row stops standing out.
- Recommended: `data.bodyFat`, because it is the colour Progress already gives one of the two
  record types this row stands for, and it sits next to a green badge, not another rose one.
  `data.measurements` would tie the row to data it doesn't cover.
- Means: colour only; no permissions, data or strings. Switching later is a one-line change.
- Decided: `data.bodyFat` (rose), Tomislav, 2026-12-21

## Assumptions

Accepted by Tomislav on 2026-12-21, including the AGENTS.md line and keeping light theme's
error card as it is. The "Health Connect isn't installed" notice stays out of scope.


- Steps and Workouts use `data.activity`, Sleep `data.sleep`, Heart rate `data.heart`. The
  icon uses the family's `onSoft` (in dark theme the line colour, as on Progress's tiles).
- The badges keep their size (the icon plus padding, sized to its content); only the shape
  changes from 12 dp corners to a circle (`CircleShape`), as the ticket names.
- The soft error tint is a new pair in `ExtendedColorScheme` (not in `DataColors`, which is
  never for errors): dark `errorSoftDark` #332B28 (17 % of `errorDark` over the darkest card,
  the same recipe as the other soft tints) with `errorDark` text (contrast about 8:1); light
  `errorContainer` with `onErrorContainer`, which is today's look. `DataColorsTest` (or a test
  beside it) checks contrast and that the dark tint is darker than `errorContainerDark`.
- The 2026-12-10 decision in AGENTS.md (error colours only for real errors) still holds; a line
  is added there that error boxes use the soft error tint in dark theme, so later screens follow
  it. This refines the decision, it doesn't go against it.
- Which badge colour each row uses moves into a small function of `DataColors`, so a unit test
  can check that heart rate never uses the error colours and each row has its family.
- No new flows: Maestro can't read colours or shapes. The existing flows
  `welcome-to-step-one.yaml` and `calculator-invalid.yaml` run again to show the rows, labels and
  the error message are unchanged, and their screenshots plus the previews in light and dark are
  reviewed by eye.
- TOM-146 (change 0028, merging first) may add a shared soft circle badge for Home. If it does,
  this change rebases on it and uses that component instead of its own.
