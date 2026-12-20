# 0018 Calorie engine and goal onboarding

Ticket: [ticket.md](ticket.md) (TOM-121, with TOM-122, TOM-123 and TOM-124 per Decision 1)
Status: agreed

## Why

Peak's daily kcal target is whatever the person types into the block calculator (1,700 kcal
to start with), so "kcal to go" only means something if they already know their numbers.
Tomislav wants the daily target and the kcal left today to be real and central: worked out
from who the person is and what they want, and explained.

## What Changes

- **Calorie engine** (TOM-121): one pure Kotlin `EnergyCalculator`, no Android, that turns
  sex, age, height, weight, optional body fat, activity level, goal and pace into the energy
  at rest, the maintenance kcal, the goal kcal, the equation used, a "capped at rest"
  flag and the rows the "Why this number?" sheet shows. Every number on the new screens
  comes from it. Equations, factors and paces as the ticket gives them (Decision 9):
  - Energy at rest: a measured value if given; otherwise Cunningham when body fat is known;
    otherwise Ten Haaf for "Training 3–5× a week" and "Very active"; otherwise Mifflin–St
    Jeor.
  - × activity: 1.2 / 1.375 / 1.55 / 1.725.
  - ± pace: Maintain 0; Lose Gentle −275, Standard −550; Gain Gentle +275, Standard +550.
  - Rounded to 10 kcal; never below the larger of the energy at rest and 1,200 kcal
    (Decision 5), with a calm notice when it is raised to that floor.
- **Onboarding becomes four steps** (TOM-124): Welcome → Health Connect (1 of 4) → About you
  (2 of 4) → Your goal (3 of 4) → Block calculator (4 of 4) → Home. Connect, Don't allow,
  Later and "not installed" all go on to About you.
- **About you** (TOM-122): sex, age, height, weight, activity level, and body fat under "Have
  a body composition reading?". Weight and body fat are pre-filled from Health Connect when
  connected and it has them, with "From Health Connect" under the field; without access a
  neutral note asks to type them in. Out-of-range values show a message on that field and
  keep Next disabled.
- **Your goal** (TOM-123): Lose weight, Maintain and Gain weight cards; the picked one
  expands with its illustration, "~2,180 kcal a day", what it means ("About 0.5 kg a
  week."), Gentle / Standard for Lose and Gain, and "Why this number?". The sheet shows the
  formula in two or three sentences and the rows at rest → × activity → ± pace. Continue is
  disabled until a goal is picked.
- **Block calculator** (TOM-124): "Step 4 of 4", a "From your goal" row (goal, pace, kcal)
  with Change back to Your goal, and the calories start at the goal's kcal for both day
  types (Decision 3), split into blocks as today (Decision 4).
- **Save and start** also stores the About you answers, goal and pace on the profile, and
  the goal's kcal as calculated. The day's kcal target depends on Tracking (Decision 2): in
  Calories and macros it is the kcal the day type was saved with (the goal's 2,180), in
  Blocks the blocks' kcal (6 / 6 / 6 = 2,140). The kcal a day type is saved with is kept on
  each day's target, so past days keep theirs; a day type whose blocks were set by hand in
  My regimen has no saved kcal and uses the blocks' kcal in both modes.
- Back from About you and Your goal goes to the previous step and keeps what was entered.

## Out of Scope

- Recalculating from Profile or My regimen (TOM-125): this change stores the inputs it needs.
- Weekly average weight and the adaptive maintenance estimate (TOM-102).
- A field for a measured resting rate (lab test): the engine accepts one, no screen asks for
  it yet (Decision 9).
- Height from Health Connect (TOM-140, needs a new permission; Decision 8).
- Real kcal per food entry (change 0016, Food lane) and weight sync with Health Connect
  (change 0017, Progress lane). This change reads the latest weight and body fat once for
  the pre-fill; see Coordination in design.md.
- The illustrations are the canvas's placeholders, drawn as simple vector paths; Storyset
  versions come in their own ticket.
- Anything for existing installs (Decision 6: the app isn't released).

## Capabilities

### New Capabilities

- none: the engine has no screen of its own; its numbers are checked through onboarding's
  scenarios and its unit tests.

### Modified Capabilities

- `onboarding`: every requirement changes for the four steps ("Welcome and step 1",
  "Health Connect never blocks onboarding", "Block suggestion", "Finishing onboarding",
  "Back between steps"); new requirements "About you", "Your goal", "Goal calories" and
  "Calculator starts from the goal".
- `profile` (added 2026-12-20, after the first full flow run): "Profile and settings
  screen", "Edit profile" and "Goals". After onboarding, Profile already has About you's
  height, weigh-in, birth year and sex, so a new install no longer shows "Add your height and
  goal". The goal weight sheet starts at the weigh-in, not at 70 kg. The scenarios keep what
  they check, with the numbers that follow (Decision 7).
- `progress` (added 2026-12-20, after rebasing onto Progress, 0017): "First day on Progress",
  "Weight card", "New measurement sheet" and "Weight and body fat sync with Health Connect".
  Onboarding saves About you's weigh-in, so Progress opens on the weight card instead of "Your
  progress starts here"; the empty state is kept for Peak without any entry and checked by unit
  test and previews. About you's weigh-in follows Progress's rule against Health Connect
  records of the same day (Decision 10).
- `local-data`: "App updates keep stored data" (migration 7 → 8 for the profile's new
  columns and the day's kcal, Decisions 2 and 7).
- `nutrition`: "Macros today" and "Home shows today's grams" (in Calories and macros the
  kcal target is the day type's saved kcal, Decision 2), and their scenarios' numbers
  (the Nutrition helper saves 1700 kcal, so "~0 / 1700 kcal" instead of 1670).

## Impact

- Screens: two new onboarding steps (About you, Your goal) with the "Why this number?"
  sheet; the Health Connect step and the block calculator change. Nutrition and Home show the
  same blocks' kcal as today, now from the goal.
- API: none.
- Data on the device: new nullable `user` columns `activityLevel`, `weightGoal`,
  `weightGoalPace`, `goalKcal` and (Decision 7) `bodyFatPercent`; sex, birth year and height
  go in the existing `gender`, `birthDate` and `height` columns. New nullable `kcal` on
  `daily_target` (copied from the day type's `calcKcal`, Decision 2). Room 7 → 8 by
  `@AutoMigration`. A weight typed on About you is a weigh-in (Decision 7).
- Permissions, libraries and services: none new with the recommended options. Weight and
  body fat are read with the Health Connect read permissions Peak already declares. Adding
  height from Health Connect would need `READ_HEIGHT` (Decision 8).
- Coordination with the parallel lanes: Room version 8 is taken here; whichever of 0016,
  0017 and 0018 merges second renumbers its migration and schema to the next version.

## Decisions

### 1. One change, or the engine first and the screens after

- Options: (a) one change carrying TOM-121 with TOM-122, TOM-123 and TOM-124: the engine,
  the stored inputs, About you, Your goal and the calculator rework; 9 new scenarios plus
  the existing onboarding scenarios updated for four steps; (b) two changes: 0018 the engine
  and stored inputs only (unit tests and the migration, nothing on screen), then 0019 the
  three onboarding tickets with the flows; (c) two changes split by screen: 0018 the engine
  with About you and Your goal inserted before the unchanged calculator, then 0019 the
  calculator's "From your goal" row, Change link and pre-fill.
- Recommended: (a). The engine has nothing to show on its own, and About you and Your goal
  can't be reached without the four-step flow, so (b) ships an unseen module and (c) ships
  a goal the calculator ignores. Tomislav prefers fewer, bigger changes, and 0010 (15
  scenarios) set the precedent. The pull request is reviewed in commit order: engine and
  its tests, data, About you, Your goal, calculator, flows.
- Means: (a) one review of roughly 2,000 lines, a good third of it tests; four tickets
  closed by one PR, so AGENTS.md records the exception as it did for 0007 and 0010.
  (b) and (c) two reviews of about half that each.
- Decided: (a) one change, TOM-121 to TOM-124; the size exception is recorded in AGENTS.md (Tomislav, 2026-12-19)

### 2. Which number is the day's kcal target

- Options: (a) the blocks' kcal, as today: the goal's 2,180 becomes 6 / 6 / 6 blocks, which
  is 2,140 kcal, and Nutrition and Home count down from 2,140; the goal's 2,180 is stored and
  shown in the "From your goal" row; (b) the goal's kcal itself: a new kcal column on day
  types and daily targets, Nutrition counts down from 2,180 while the blocks add up to
  2,140; (c) (b) in Calories and macros, (a) in Blocks.
- Recommended: (a). TOM-124 already says the calories field follows the blocks, so the
  target and the blocks never disagree, whole blocks are at most about half a block off the
  goal, and nothing in `daily_target` changes, which keeps the Food lane's (0016) kcal
  storage free to evolve. The day's target is still real: it comes from the engine.
- Means: (a) no change to Nutrition or Home. (b) a migration on `day_type` and
  `daily_target`, which 0016 is also touching, and two numbers that differ by up to ~60 kcal.
- Decided: (c) mode-dependent: in Calories and macros the day's target is the kcal the day type was saved with from the calculator (the goal's real kcal, 2,180); in Blocks it is the blocks' kcal (2,140). The kcal is stored with the day type and each day's target. The Food lane (0016) stores real kcal per entry, and "kcal to go" compares those with this target (Tomislav, 2026-12-19)

### 3. One goal, two day types

- Options: (a) Training day and Rest day both start at the goal's kcal; the person can
  still type a different number on either tab; (b) Training day at the goal + 10% and Rest
  day − 10% (roughly the same week on a 3–4 training-day schedule); (c) only Training day
  starts from the goal, Rest day keeps 1,700.
- Recommended: (a). It is what the goal means, it needs no schedule to be correct, and (b)
  can come later with TOM-125's calculator once the week's schedule is known.
- Means: (a) both tabs show 2,180 and 6 / 6 / 6 for the sample person.
- Decided: (a) both day types start at the goal's kcal (Tomislav, 2026-12-19)

### 4. Default block split

- Options: (a) keep 30 / 40 / 30 (protein / carbs / fat) after the 15% hidden share, as
  today: 2,180 kcal gives 6 / 6 / 6 (150 g protein); (b) protein first: protein blocks =
  2 g per kg body weight ÷ block size (94.1 kg → 188 g → 8 blocks), the rest split 40 : 30
  between carbs and fat; (c) protein first at 1.8 g per kg of fat-free mass when body fat is
  known, else 1.6 g per kg body weight.
- Recommended: (a) in this change, with (b) decided for TOM-125's shared calculator. TOM-124
  leaves this open; (a) keeps the ticket's example (2,180 → 6 / 6 / 6 = 2,140) and every
  existing block flow, while (b) changes the calculator's existing scenarios and needs the
  weight passed into it. Say (b) now and it goes in here, adding about one scenario.
- Means: (a) at low targets protein stays low (1,700 kcal → 100 g).
- Decided: (a) 30 / 40 / 30 for now; it can be changed later (Tomislav, 2026-12-19)

### 5. Safety floor

- Options: (a) the ticket's: never below the energy at rest; a goal under it is capped there
  and a neutral notice says so; (b) the larger of the energy at rest and 1,200 kcal (a
  common floor for diets without supervision), with the same notice; (c) (a) plus a cap on
  the deficit at 25% of maintenance.
- Recommended: (a). With the ticket's fixed paces the deficit is never more than 550 kcal,
  which only falls below the energy at rest for small, sedentary people; the calculator's
  existing "unusual numbers" notice already appears under 1,200 kcal.
- Means: (a) a 70-year-old woman, 150 cm, 45 kg, mostly sitting, gets ~880 kcal for
  "Lose" with the notice, and the calculator then shows its unusual-numbers notice too. (b)
  gives her 1,200 instead.
- Decided: the larger of the energy at rest and 1,200 kcal, with the muted notice whenever the target is raised to that floor (Tomislav, 2026-12-19)

### 6. People who finished onboarding before this update

- Options: (a) keep their blocks and kcal as they are; they never see About you or Your goal
  and can recalculate once TOM-125 lands; (b) show a one-time card on Nutrition, "Work out
  your target", that opens About you → Your goal → calculator; (c) recompute their targets
  from the saved profile.
- Recommended: (a). Nothing changes under someone without asking (TOM-125's rule: the
  calculator only suggests, Save decides), and (b) is exactly TOM-125's entry point. (c) is
  not possible: activity and goal were never asked.
- Means: (a) an updated install keeps its targets; `activityLevel`, `weightGoal`, pace and
  `goalKcal` stay empty until TOM-125.
- Decided: the app isn't released, so nothing is built for existing installs; real Room migrations stay (project rule from 0003) (Tomislav, 2026-12-19)

### 7. Where the About you answers are stored

- Options: (a) on the profile in Room: new nullable `user` columns for activity, goal, pace,
  goal kcal and body fat %; sex, birth year (from the age) and height in the columns Profile
  already uses; the weight typed or confirmed on About you saved as a weigh-in
  (`measurement` WEIGHT, today's date) so Home, Profile and later TOM-102 see it; Room
  7 → 8; (b) as (a), but the weight is kept only as an engine input on the profile, not as a
  weigh-in; (c) all answers in DataStore, no Room migration.
- Recommended: (a). Profile already keeps sex, birth year and height in `user`; a weight is a
  weigh-in wherever it was typed, and the Progress lane (0017) decides how weigh-ins reach
  Health Connect. TOM-122 says About you's weight is not written to Health Connect; with
  Tomislav's 2026-12-19 rule ("saved in the app, synced to Health Connect the moment it is
  connected"), 0017's sync would send it. Say which wins: (a) follows the newer rule. A weight
  pre-filled from Health Connect and left unchanged is not saved again.
- Means: (a) Room 8 (whichever lane merges second renumbers); a migration test; one
  `measurement` row per onboarding. (c) avoids the migration clash but splits the profile
  across two stores and breaks Profile's Undo snapshot.
- Decided: (a) About you in Room; a weight typed there is a weigh-in that syncs to Health Connect like any other (Tomislav, 2026-12-19)

### 8. Height from Health Connect

- Options: (a) typed only on About you (pre-filled from Profile if saved there); (b) also
  read the latest height from Health Connect, which needs the new `READ_HEIGHT` permission:
  a new row on Health Connect's permission screen and an update to the Play Console's Health
  Connect declaration.
- Recommended: (a). TOM-140 is the ticket for height and Health Connect; the ticket's "From
  Health Connect" note then shows only under weight and body fat. A height rarely changes.
- Means: (a) no new permission; one field more to type. (b) also touches the permission
  list the Health Connect step shows.
- Decided: (a) typed only; height stays with TOM-140 (Tomislav, 2026-12-19)

### 9. The ticket's equations, activity factors and paces as they are

- Options: (a) as the ticket gives them: Mifflin–St Jeor by default, Ten Haaf for the two
  active levels, Cunningham whenever body fat is given (it wins over Ten Haaf), a measured
  resting rate over all (engine only, no field yet); factors 1.2 / 1.375 / 1.55 / 1.725;
  paces ±275 and ±550 kcal a day; (b) as (a), but paces as a share of body weight per week
  (0.25% and 0.5% for Gentle and Standard, so heavier people get bigger deficits); (c) as
  (a), plus a "Measured resting rate" field under the body fat expander now.
- Recommended: (a). It is designed and its sample case (1,980 / 2,730 / 2,180 / 3,000) is in
  the design; (b) changes the copy ("About 0.5 kg a week") and the sample; (c) adds a field
  no design shows yet. All values live in one config object, so they can change later.
- Means: (a) the copy says "about", since the 7,700 kcal per kg rule overestimates loss
  over time (Hall 2011); TOM-102 corrects the target from the weight trend later.
- Decided: (a) as the ticket gives them (Tomislav, 2026-12-19)

### 10. About you's weigh-in on Progress

After the rebase onto Progress (0017), About you's weight (required, and a weigh-in by
Decision 7) means every person leaves onboarding with a weigh-in, so Progress's first-day empty
state can't be reached through onboarding.

- (a) Keep Decision 7: Progress opens on About you's weigh-in; the empty state stays for Peak
  without any entry. Progress's scenarios start from that weigh-in.
- (b) Store About you's weight only with the profile, not as a weigh-in: Progress keeps its
  empty state after onboarding, but Progress, Home and Profile don't show the onboarding weight.
- Recommended: (a).
- Decided: (a). About you's weigh-in is an ordinary Peak entry: if Health Connect has an entry
  the same day, whichever is latest (by timestamp) wins, Health Connect on a tie, as Progress
  does already (Tomislav, 2026-12-20)

## Assumptions

- Age is typed (16–100) and stored as birth year (this year − age, as 1 January), the way
  Profile stores it; Profile's own range (13–100) stays. Sex offers Male and Female only, as
  Profile does; the formulas need one of the two.
- About you's ranges are TOM-122's: height 120–230 cm, weight 35–300 kg, body fat 3–60 %.
  Height and weight follow the person's unit settings (TOM-136); during onboarding those are
  still kg and cm. The error messages read "Enter 16–100 years", "Enter 120–230 cm",
  "Enter 35–300 kg", "Enter 3–60 %".
- About you is pre-filled from what Peak already has: height, sex and birth year from the
  profile (none on a fresh install), weight and body fat from the latest Health Connect
  record when access was given, else the latest weigh-in in Peak.
- Numbers on Your goal show with "~" and the locale's thousands separator, as the design
  ("~2,180 kcal a day"); "Why this number?" rows show the rounded energy at rest ("1,980
  kcal").
- The floor notice reads "Peak doesn't suggest less than 1,200 kcal or your energy at rest,
  whichever is higher.", in the muted notice style (surfaceContainerLow, Outlined.Info, onSurface).
- Your goal starts with nothing picked; Lose starts on Standard and Gain on Gentle (the
  design); the choice survives rotation and process death (SavedStateHandle).
- Reduce motion (Android's "Remove animations") turns off the expand animation.
- Changing About you after picking a goal recalculates Your goal's numbers; changing the goal
  after reaching the calculator resets the calculator's calories to the new goal (the
  person's own edits there are dropped, as typing new calories does today).

## Open Questions

- Flows can't put a weight into Health Connect (AGENTS.md: "How to seed Health Connect
  records for flows … is still open"), so the pre-fill scenario is manual unless the
  Progress lane (0017) brings a way to seed records.
