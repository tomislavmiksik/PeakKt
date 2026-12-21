# 0022 Calorie targets refined

Ticket: [ticket.md](ticket.md) (TOM-121, a refinement of change 0018; no new ticket)
Status: agreed

## Why

Tomislav (male, 178 cm, about 94 kg) got about 2,800 kcal a day to lose weight from change
0018's engine; he has lived on 1,800 for years. The activity levels count training on top of
daily life, the floor never goes below the energy at rest (about 1,960 kcal for him), and the
fastest loss is 0.5 kg a week. Maintain and gain come out too high for the same reasons.

## What Changes

- **Activity describes the day outside training** (About you). Three levels instead of four:
  Mostly sitting ×1.2 ("Desk work, little walking"), On my feet ×1.375 ("Walking or standing
  a lot of the day"), Physical work ×1.5 ("A physical job most of the day"). The question
  reads "How active is your day, outside training?". "Training 3–5× a week" and "Very
  active" go: training is never added to the target.
- **Energy at rest:** a measured value if given (engine only, no field, as before), else
  Cunningham when body fat is given, else Mifflin–St Jeor. Ten Haaf is no longer used.
- **Floor:** a plain 1,200 kcal a day, no longer the energy at rest. The muted notice reads
  "Peak doesn't suggest less than 1,200 kcal a day.".
- **Paces:** Lose and Gain each offer 0.25, 0.5, 0.75 and 1 kg a week (±275, ±550, ±825,
  ±1,100 kcal) instead of Gentle and Standard. Lose starts on 0.5, Gain on 0.25, as before
  (the old Gentle was 0.25 and Standard 0.5, so those numbers don't move). The meaning line
  says each pace ("About 0.75 kg a week. Harder to keep up."), the "Why this number?" row
  "− 550 · 0.5 kg a week", and the calculator's row "Lose weight · 0.5 kg a week · ~2,180
  kcal".
- **Your own number** (Your goal): under the picked goal, "Set my own number" opens a kcal
  field, filled with Peak's estimate. What is typed becomes the target: the card shows it
  without "~", the meaning line says "Your own number. Peak's estimate: ~2,180.", and the
  pace chips hide (they no longer change anything). Below 1,200 the target is 1,200 with the
  same muted notice; above 6,000, or empty, the field shows its message and Continue is
  disabled. "Use Peak's estimate" goes back. The calculator's row then reads "Lose weight ·
  Your own number · 1,800 kcal", and its calories start there, for both day types, as with
  the estimate.
- **What it gives:** Tomislav's case (30 years, 178 cm, 94 kg, Mostly sitting, lose 0.5 kg a
  week) comes out at ~1,740; the design's sample person (25, 186, 94.1, On my feet) keeps
  ~2,180 / ~2,730 / ~3,000.
- Answers stored by 0018 read as the new ones: "Training 3–5× a week" as Mostly sitting,
  "Very active" as Physical work, Gentle as 0.25 and Standard as 0.5 kg a week.

## Out of Scope

- Recalculating from Profile or My regimen (TOM-125). Profile shows none of these answers
  today, so nothing changes there.
- Recomputing a goal already saved: the stored kcal and blocks stay as they are; only the
  labels of old answers change.
- An adaptive target from the weight trend (TOM-102).
- Pounds on Your goal: onboarding is in kg as in 0018 (TOM-136's units start after it).

## Capabilities

### New Capabilities

- none.

### Modified Capabilities

- `onboarding`: "About you" (the three levels and the question), "Your goal" (four paces),
  "Goal calories" (the engine's rules, the plain floor, Tomislav's case), "Calculator starts
  from the goal" (the row's wording), "Back between steps" (the pace in its scenario); new
  requirement "Your own number".
- `local-data`: new requirement "Answers from before the refinement" (old activity and pace
  names read as the new ones). Added rather than modifying "App updates keep stored data", so
  it doesn't collide with the Food lane's migrations in that requirement.

## Impact

- Screens: About you's activity cards (three, new question and hints), Your goal's pace chips
  (four), meaning lines, floor notice and "Your own number"; the "Why this number?" sheet
  (no Ten Haaf text, new pace row); the calculator's "From your goal" row. Strings in English
  and Croatian.
- Data on the device: no Room migration. Activity and pace are stored by name in TEXT
  columns; the type converters read the old names as the new values. An own number is saved
  in the existing `goalKcal` (the target "when it was saved"); whether it was typed isn't
  stored, since nothing after onboarding shows it yet (TOM-125 can add that).
- API, permissions, libraries, services: none.
- Specs whose wording names the old paces but whose numbers stand: nutrition's "Macros today"
  ("Lose weight on Standard" = 0.5 kg a week, 2180 kcal). Left as is to stay clear of the Food
  lane's changes to that capability; a one-line wording fix can follow once Food has merged.
- Flows: test IDs `goal-pace-gentle|standard` become `goal-pace-250|500|750|1000` (grams a
  week) and `about-you-activity-training|very-active` become `about-you-activity-physical-work`;
  the flows that use them (`goal-sample`, `goal-why`, `goal-floor`, `back-keeps-answers`,
  `calculator-from-goal`) are updated in their own commit saying why. Numbers that change:
  `goal-why`'s Ten Haaf part (now Physical work: Mifflin, 1,980 → × 1.5 → 2,980), and
  `goal-floor`'s notice text. No assertion is dropped.

## Decisions

### 1. Where the old "Training 3–5× a week" answer goes

- Options: (a) Mostly sitting: the old level described training, which no longer counts, and
  most people who train have a desk day; (b) On my feet.
- Recommended: (a). It errs low, which is what Tomislav asked for; Very active ("hard
  training or a physical job") maps to Physical work.
- Means: only affects installs that finished 0018's onboarding (Tomislav's phone); their saved
  kcal and blocks don't change either way.
- Decided: (a), the lane's recommendation, as Tomislav left the details to it (2026-12-20)

### 2. Where "your own number" lives

- Options: (a) on Your goal, inside the picked card, with the calculator's row naming it;
  (b) only on the calculator (its calories field already takes any number, per day type);
  (c) both.
- Recommended: (a). Your goal is where the target is decided; the calculator then starts both
  day types from it, as it does from the estimate, and its own field stays for per-day
  tweaks.
- Means: one field and one "Use Peak's estimate" link on Your goal; the calculator's row
  reads "… · Your own number · 1,800 kcal".
- Decided: (a), recommended by the lane on Tomislav's "keep it simple" (2026-12-20)

## Assumptions

- Physical work is ×1.5, as Tomislav's example; the three factors live in `EnergyConfig`.
- The own number is one value for whichever goal is picked: switching goals keeps it on.
  Range: typed 1–6,000; below 1,200 it is used as 1,200 with the notice; above 6,000 "Enter
  up to 6,000 kcal". It survives rotation and process death like the other answers.
- "Why this number?" still explains Peak's estimate while an own number is on.
- The pace chips read "0.25 kg", "0.5 kg", "0.75 kg", "1 kg" under the label "Per week".
- Croatian follows change 0012's glossary; Tomislav reviews the wording.
- Tomislav is 178 cm (corrected 2026-12-20; 186 cm is only the design's sample person). His
  age isn't known to the lane: the unit test uses 30 (1,740 kcal; 25 gives 1,770, 35 gives
  1,710).
