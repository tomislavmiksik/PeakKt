# Design: 0038 Block calculator from My regimen and the weight advice

## Screens and States

Boards: RecalcRegimen, RecalcFromRegimen, RecalcRegimenSaved, RecalcFromTrend and their dark
versions (canvas Peak v1, Nutrition and Profile pages).

Calculator opened again (`CalculatorRoute`, `ui/calculator/`):

- A back arrow instead of the progress bar; no illustration, "Step 4 of 4", Manual or bottom bar.
- Title "How many blocks do you need?", then what the screen does and that nothing changes before
  Save.
- From the advice, a row "From your weight trend: One carb block less on rest days", and the day
  type of the advice selected.
- A day type nobody touched is titled "Your training day now"; from the first change, onboarding's
  "Suggestion for a training day".
- Above Save: "Applies from today to Training and Rest. Past days keep their goal."
- Loading: a progress circle. A failed read: an error with Retry, never default blocks. A failed
  save: the message above Save, with everything as typed.

Progress: "Adjust" is a text button under the advice's text, only when the advice names a change.

Test IDs: `regimen-calculate`, `progress-advice-adjust`, `calculator-back`, `calculator-loading`,
`calculator-error`, `calculator-from-trend-value`, `calculator-note`, `onboarding-calc-suggestion-title`; the
calculator's own parts keep their `onboarding-calc-…` IDs, because they are the same composables.

## Data and API

- `regimen.targetsChangedOn` (Room 10 → 11, `@AutoMigration`, nullable, null for existing
  installs). `RegimenDao` sets it to today in the same transaction as the targets, when a stored
  Training or Rest gets other blocks or calories, or when block sizes change while they are stored.
- `RegimenRepository.saveTargets(targets)` saves day types from today and returns a `TargetsUndo`:
  the previous targets and the previous date. `undoTargets` puts both back. Today's snapshot
  follows, past days' stay (as `saveDayType` already did).
- `WeightAdvisor` gets the date through `WeightPlan` and gives only On track until 14 days after it.

## Navigation

`CalculatorRoute` carries the advice's exact blocks (day type, three counts and their calories), or
nothing when opened from My regimen. The calculator reads everything else itself. When it closes it
pops back to the screen it came from. The saved change goes to that screen through
`CalculatorNotices`, a one-shot holder like Add food's, and `CalculatorSavedSnackbar` shows it.

## Technical Choices

- One implementation: `CalculatorStep` and its state are onboarding's own. `OnboardingState` gets
  `reopened`, null in onboarding, which only decides what the step draws. The changes to the inputs
  (typing calories, − and +, the targets to save) move from `OnboardingViewModel` into shared
  functions both ViewModels call. A second ViewModel, rather than a mode in onboarding's, because
  loading, saving, Back and what survives a restart all differ, and onboarding must not change.
- What was typed is kept in the `SavedStateHandle`, so it survives rotation and Android stopping
  the app. What was not typed is read again.
- Saving finishes even if the person leaves at once (`NonCancellable`), as in Profile.

## Risks

- The schema change: `MigrationTest` covers 10 → 11.
- Calories and macros counts down from the saved calories, so one block less from 2,180 kcal
  (6 / 6 / 6) saves 2,000, the new blocks' own total. The same already happens with − and + in
  onboarding.
