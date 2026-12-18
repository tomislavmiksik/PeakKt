# Design: 0010 Profile and settings

Written against the recommended options in [proposal.md](proposal.md); Decisions 1, 2, 3 and 5
change the parts marked with them.

## Screens and States

**Profile and settings** (`ui/profile/ProfileScreen.kt`, replaces the empty state). One
`ProfileViewModel` exposes one `ProfileUiState` as a `StateFlow`, combined from
`UserRepository.user`, `UserRepository.units`, the latest weigh-in (`MeasurementRepository`)
and `HealthConnectRepository.getStatus()`. Sheets and the dialog are part of that state
(`editing: ProfileEditor?` with its draft and errors), so rotation keeps a half-typed draft.

- Loading: Room and DataStore answer at once; until the first value the cards show no values
  (no spinner). A failed read shows the shared error empty state with Retry, never defaults
  passed off as saved values.
- Health Connect status is re-read on resume (the person may change permissions in Health
  Connect and come back).
- Header card: initials from the name (first letter of up to two words), else a person icon.

Test IDs (`profile-…`): `profile-title`, `profile-back`, `profile-name`, `profile-summary`,
`profile-edit`, `profile-goal-steps`, `profile-goal-cardio`, `profile-goal-weight` (each row; the
value as `…-value`), `profile-my-regimen`, `profile-tracking`, `profile-health-connect`,
`profile-health-connect-status`, `profile-health-connect-connect`, `profile-health-connect-get`,
`profile-backup`, `profile-backup-switch`, `profile-units`, `profile-units-value`,
`profile-language`, `profile-version`, `profile-privacy`, `profile-terms`, `profile-feedback`,
`profile-licenses`; each "Coming soon" label `…-coming-soon`.

**Edit profile sheet** (`ModalBottomSheet`, `testTagsAsResourceId` set inside):
`edit-profile-name`, `edit-profile-height` (cm) or `edit-profile-height-feet` and
`edit-profile-height-inches`, `edit-profile-birth-year`, `edit-profile-sex` (two-segment
switch), `edit-profile-height-error`, `edit-profile-birth-year-error`, `edit-profile-cancel`,
`edit-profile-save`. Numeric keyboards for height and year; `imePadding` so the keyboard
never covers Save.

**Edit goal sheet**: one sheet for the three goals: title, line, stepper
(`edit-goal-minus`, `edit-goal-value`, `edit-goal-plus`), presets for steps only
(`edit-goal-preset-<n>`), the 4-week average line (`edit-goal-average`, steps only, when
available), `edit-goal-cancel`, `edit-goal-save`. A stepper can't leave its range, so it has no
error state.

**Units dialog** (Decision 5, option a): `AlertDialog` with three labelled two-segment switches
(`units-weight`, `units-height`, `units-distance`), `units-cancel`, `units-ok`.

**Snackbar** (Decision 3): the shared `PeakSnackbar` with the success tone, "Profile saved",
action Undo (`snackbar-action`, as on Nutrition).

## Navigation

- Home avatar → `ProfileRoute` (exists). Back (button, gesture, predictive back) pops to Home;
  the bottom bar stays with Home selected.
- My regimen → `MyRegimenRoute` (exists); its Back returns to Profile.
- Connect → the Health Connect permission contract, as Home uses; the connected row → Health
  Connect's settings for Peak (`openHealthConnectSettings`); Get Health Connect →
  `openHealthConnectInstall`. Send feedback → `ACTION_SENDTO` `mailto:`; on
  `ActivityNotFoundException`, the snackbar "No email app found".
- Sheets and the dialog close on Back without saving (same as Cancel).

## Data and API

No API. Saves go through `UserRepository` (Room `user` row), extended with
`saveProfile(name, heightCm, birthYear, sex)`, `setStepGoal`, `setCardioGoalMinutesWeekly`,
`setGoalWeightKg`, plus TOM-136's `setWeightUnit`, `setLengthUnit`, `setDistanceUnit`. Undo
writes back a snapshot of the values taken before the save (the user row and the three units).

Decision 2 (a): `user.goalWeightKg REAL` (nullable) and `user.goalCardioMinutesWeekly INTEGER
NOT NULL DEFAULT 120`, `@AutoMigration(6, 7)`, exported `7.json`, a `MigrationTest` case. Values
typed in lb or ft and in are converted with TOM-136's `UnitConverter` and stored unrounded.

## Technical Choices

- One ViewModel for the screen, its sheets and the dialog: the drafts and the Undo snapshot
  need the same saved state, and the project's screens follow one state per screen.
- Validation lives in a small pure function (`ProfileValidation`) so the ranges are unit
  tested without Compose: height 100–250 cm (3 ft 4 in – 8 ft 2 in), inches 0–11, birth year
  so age is 13–100 in the current year.
- No `<queries>` element for the email intent: catching the missing app is enough and adds
  nothing to the manifest.

## Risks

- The flows for Connect go through Health Connect's own screens, whose wording changes between
  versions; the flow reuses the onboarding flow's steps for allowing access.
- Flows can't seed weigh-ins or Health Connect steps, so the header weight and the 4-week
  average are checked in previews and unit tests only.
- The canvas still shows Metric / Imperial; reviewers should read the spec, not the canvas,
  for the Units dialog.
