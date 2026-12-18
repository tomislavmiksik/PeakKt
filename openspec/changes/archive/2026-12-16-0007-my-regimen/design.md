# Design: 0007 My regimen

The canvas boards are listed in [ticket.md](ticket.md). Behaviour is in the specs. This file
covers how it's built.

## Screens and States

**My regimen** (`ui/regimen/`, route `MyRegimenRoute`), a scrolling column of four cards under
a header with Back:

- Block size: three number fields (Protein, Carbs, Fat, suffix "g"), the note, and
  `supportingText` "Enter 1 to 100 g" with `isError` on an invalid value.
- Day types: a card per type (name, "~N kcal", P/C/F chips in the macro colours), then
  "+ New day type". A built-in type with no stored row shows "Not set".
- Weekly schedule: seven cells, Mon–Sun, each a 48 dp touch target with the short label and a
  content description ("Tuesday, Training day").
- Eating window: a "Last meal by" row with the time or "Not set". It opens Material 3's
  `TimePicker` in a dialog.
- States: loading (until Room's first value), loaded. There is no network, so no error state
  for loading. A failed write shows the shared error snackbar.

**Edit day type sheet** (`ModalBottomSheet`): a name field (custom types only), three stepper
rows (− count +, grams under the macro name), "About, with hidden macros ~N kcal", the note
"Changes apply from today. Past days keep their goal.", Cancel / Save, and Delete (custom
types only, in the header).

**Delete day type dialog** (`AlertDialog`): the canvas text. Delete in the `error` colour, as
the design system allows for destructive actions.

**Today is… sheet** on Nutrition today: one row per day type, with a check on today's, then
"Edit my regimen".

**Nutrition today chip row:** the day chip as now, plus a neutral "Last meal by 17:30"
assist chip when a time is set.

Test IDs (`regimen-…` unless stated):

| Element | ID |
|---|---|
| Screen (its header; the title text is the shared `header-title`) | `regimen-title` |
| Block size fields | `regimen-block-protein`, `regimen-block-carb`, `regimen-block-fat` |
| Day type card, its kcal and chips | `regimen-daytype-<id>`, `regimen-daytype-<id>-kcal`, `regimen-daytype-<id>-protein` / `-carb` / `-fat` |
| New day type | `regimen-daytype-new` |
| Schedule cell | `regimen-schedule-mon` … `regimen-schedule-sun` |
| Last meal row, its value | `regimen-last-meal`, `regimen-last-meal-value` |
| Sheet name, steppers, kcal | `daytype-sheet-name`, `daytype-sheet-protein-minus` / `-plus` / `-count` / `-grams` (same for carb, fat), `daytype-sheet-kcal` |
| Sheet buttons, name error | `daytype-sheet-save`, `daytype-sheet-cancel`, `daytype-sheet-delete`, `daytype-sheet-name-error` |
| Dialog | `daytype-delete-title`, `daytype-delete-body`, `daytype-delete-confirm`, `daytype-delete-cancel` |
| Today is… sheet | `nutrition-daytype-option-<id>`, `nutrition-edit-regimen` |
| Last meal chip | `nutrition-last-meal` |

Custom IDs are generated, so flows find custom cards by their text (`Refeed`) and the built-in
ones by `training` and `rest`. The sheet, dialog and time picker each set
`testTagsAsResourceId = true`.

## Navigation

- Nutrition today → chip → Today is… → "Edit my regimen" pushes `MyRegimenRoute` on the main
  back stack, over the bottom navigation.
- Onboarding's Manual → `MyRegimenRoute`. `PlaceholderKind.MyRegimen` is removed. Back opens
  Home, as now.
- Back and predictive back close the sheet and dialog first. The screen doesn't intercept Back.

## Data and API

No API.

- `regimen` table: a new nullable `lastMealMinutes` column (minutes after midnight). Room
  migration 5 → 6 (`ALTER TABLE … ADD COLUMN`), with a migration test like the existing ones.
- `day_type`: custom types use the existing `name` column and a generated id (`UUID`). No
  schema change.
- `RegimenRepository` grows: `schedule: Flow<Map<DayOfWeek, String>>`,
  `setScheduledDay(day, dayTypeId)`, `saveBlockSizes(sizes)`, `saveDayType(target, name)`,
  `deleteDayType(id)`, `lastMealTime: Flow<LocalTime?>`, `setLastMealTime(time)`. `DayTargets`
  gets a `name: String?`.
- Delete (one Room transaction in `RegimenDao`): set the `week_schedule` rows using the type
  to `rest`, then rewrite today's `daily_target` with Rest's blocks if it uses the type, then
  delete the row. The existing SET NULL on past targets keeps their blocks.
- Saving the first change to the schedule writes all seven days, from what the planner showed.
- `DayTypePlanner.plan` returns the scheduled custom type when no training is owed.

## Technical Choices

- **Room, not DataStore, for the last meal time.** The rest of the regimen is in Room, and
  TOM-105 asks for it to be in the database.
- **Block sizes save when their field is left, day types on Save.** The Block size card has no
  button, as on the boards, and the sheet has Save. A field is left with the keyboard's Done,
  another field, or Back: the screen clears focus before it closes, and the save is
  non-cancellable, so the ViewModel going away can't drop it. Saving on each keystroke (the
  first plan) saved the "2" on the way from "25" to "20" (Tomislav, 2026-12-16).
- **One `MyRegimenViewModel`** with one `StateFlow<MyRegimenState>`. The sheet's draft lives in
  that state, so rotation keeps it.

## Risks

- The flows' helper `start-on-nutrition.yaml` taps the chip to flip Rest to Training. It now
  has to pick Training in the sheet. Every nutrition flow depends on it, so this change
  updates the helper in its own commit, with the reason.
- `TimePicker` in Maestro: the flow types into the picker's keyboard input mode, which is
  steadier than dragging the clock face.
- Font scale 2×: a schedule cell's label is at most two letters, so seven cells fit at 360 dp.
