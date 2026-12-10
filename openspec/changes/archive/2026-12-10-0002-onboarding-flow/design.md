# Design: 0002 Onboarding: welcome, Health Connect and block calculator

Behaviour is in [proposal.md](proposal.md) and [the spec](specs/onboarding/spec.md). Visuals
are on the Peak v1 canvas: Onboarding · Welcome, Onboarding · Health Connect, Onboarding ·
block calculator, Onboarding · CTA flows.

## Screens and States

All three steps are one `OnboardingScreen`, with one `OnboardingViewModel` exposing
`OnboardingState` (`step`, `isHealthConnectAvailable`, `isRequestingPermissions`, and the
calculator's inputs per day type and the selected tab). The screen draws the step it is on.
Colours, type and spacing come from `PeakTheme`; strings from `strings.xml`.

- **Loading:** the Health Connect availability check runs first, as today; a spinner
  until it returns (a few milliseconds).
- **Welcome:** illustration, label, title, body, step dots, Skip, Next.
- **Health Connect:** two-segment progress bar, illustration, "Step 1 of 2", title, body,
  the five rows (icon, name, use, "Read"), info note, Connect, Later. While the permission
  screen is open, Connect is disabled, so a second tap doesn't open it twice.
- **Calculator:** progress bar, illustration, "Step 2 of 2", title, body, `PeakTabs`
  (Training day, Rest day), the inputs card, the suggestion card, Manual, Save and start.
  An error message replaces the suggestion's kcal line when the inputs are invalid. The
  content scrolls, and the inputs stay above the keyboard (`imePadding`).

Test IDs (`onboarding-…`):

| Element | Test ID |
|---|---|
| Welcome title (kept from today) | `onboarding-title` |
| Next, Skip | `onboarding-next`, `onboarding-skip` |
| Step 1 title, Connect, Later | `onboarding-hc-title`, `onboarding-hc-connect`, `onboarding-hc-later` |
| Step 1 without Health Connect | `onboarding-hc-get` (in place of `onboarding-hc-connect`), `onboarding-hc-missing` |
| Step 1 rows | `onboarding-hc-row-steps`, `-sleep`, `-heart-rate`, `-workouts`, `-body` |
| Step 2 title | `onboarding-calc-title` |
| Tabs (`PeakTabs`, by index) | `onboarding-calc-tab-0` (training), `onboarding-calc-tab-1` (rest) |
| Inputs | `onboarding-calc-kcal` |
| Steppers | `onboarding-calc-protein-decrease`, `-increase`, and the same for `-carb-` and `-fat-` |
| Suggestion | `onboarding-calc-protein-blocks`, `-carb-blocks`, `-fat-blocks` (counts), `onboarding-calc-protein-grams`, `-carb-grams`, `-fat-grams`, `onboarding-calc-note`, `onboarding-calc-warning` |
| Error | `onboarding-calc-error` (invalid inputs), `onboarding-calc-save-failed` |
| Buttons | `onboarding-calc-manual`, `onboarding-calc-save` |

## Navigation

- The step lives in the ViewModel, not as separate navigation destinations: the
  permission result comes back through `MainActivity`'s launcher to this ViewModel, and
  the calculator's inputs survive configuration changes in one place. A `BackHandler`,
  enabled only on steps 1 and 2, moves back a step. On Welcome, and on Home in the main
  graph, `ExitConfirmBackHandler` (`ui/base/`) asks first: a Toast "Press back again to
  exit", and a second Back within 2 seconds finishes the activity.
- Save and start: write the targets to Room, then the "onboarding completed" flag to
  DataStore, then `RootNavViewModel` switches to the main graph (as today).
- Manual: set the flag, switch to the main graph, and open `PlaceholderKind.MyRegimen` on
  top of Home, so Back from it lands on Home.

## Data and API

No API. Room, database version 3 → 4, two new tables (decided: Room):

| Table | Columns | Rows after Save and start |
|---|---|---|
| `regimen` | `id` (always 1), `proteinBlockGrams`, `carbBlockGrams`, `fatBlockGrams` | one row: 25, 30, 10 |
| `day_type` | `id` (text: `training`, `rest`; custom day types later get their own ids), `name` (null for the two built-in ones, which the UI names from strings), `proteinBlocks`, `carbBlocks`, `fatBlocks`, `calcKcal`, `calcProteinGrams`, `calcCarbShare` (the calculator inputs, null when entered by hand), `sortOrder` | `training` 4/5/5 (1700, 100, 40); `rest` 4/4/4 (1500, 100, 40) |

- `RegimenDao` reads the regimen as a `Flow` (with the defaults when the row doesn't exist
  yet) and saves the regimen and day types in one `@Transaction`.
- `RegimenRepository` (domain interface, Room implementation) is what the ViewModel uses.
  TOM-98 adds foods, logs and saved meals next to these tables and extends `day_type`.
- Schema export: `ksp { arg("room.schemaLocation", "$projectDir/schemas") }`. The version
  3 schema is exported from `main` first, so the migration test has both ends.
- `MIGRATION_3_4` creates the two tables (SQL copied from the exported 4.json).
  `fallbackToDestructiveMigration` stays for other version jumps until TOM-97.
- The "onboarding completed" flag stays in DataStore. Save and start writes Room first,
  then the flag: if the flag write fails, onboarding shows again and saving again
  overwrites the same rows.

Health Connect: `HealthConnectClientWrapper.PERMISSIONS` gains `WRITE_WEIGHT`,
`READ_BODY_FAT` and `WRITE_BODY_FAT`, and the manifest declares them, each with a comment.
`isConnected` still needs only steps, so body fat stays optional.

The arithmetic is pure, in the domain layer: `BlockCalculator.suggest(kcal, blockSizes)`
splits calories into blocks, and `totalKcal(protein, carbs, fat, blockSizes)` turns blocks
back into calories for the field. Both are unit-tested with the scenarios' numbers. It also returns the validation result (error or warning).

## Technical Choices

- One screen with steps over three navigation destinations: see Navigation.
- Room with one real migration: proposal, Decisions. A manual `Migration` and not an
  `AutoMigration`, because version 3's schema was never exported until now; once both are
  exported, a migration test (`MigrationTestHelper`) checks that version 3 data survives.
- Day type ids are text so the two built-ins have stable ids that flows, Nutrition and
  later schedules can refer to.
- The step 1 list is text; the permission request is `PERMISSIONS`. Calories and floors
  (read today) sit under "Steps and distance".

## Risks

- The Health Connect permission screen differs by Android version (a separate app on 13,
  part of the system settings on 14+). The flows run on emulator-5554's image only; text
  selectors in the allow/deny flows ("Allow all", "Allow", "Don't allow") may need a
  second spelling on another image.
- Android stops showing the permission screen after two denials. A fresh install resets
  this, but the flows must revoke permissions, not rely on `clearState`, which keeps them.
- Small screens with large font scale: the calculator is long, so it scrolls; the buttons
  scroll with it, as on the canvas.
