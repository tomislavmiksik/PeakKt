# 0010 Profile and settings

Ticket: [ticket.md](ticket.md) (TOM-114 with its sub-issue TOM-133, Decision 3)
Status: agreed

## Why

The Home avatar opens a "Coming soon" screen. The person can't see or change their name,
height, goals or units anywhere, and TOM-136's three unit settings have no screen yet.

## What Changes

Following the canvas page "Profile" (Peak v1 design canvas), with the unit changes decided on
2026-12-18:

- **Profile and settings** replaces the "Coming soon" screen behind the Home avatar: a header
  with Back and the title "Profile and settings", then five cards.
  - **Header card:** avatar with initials, name, and "186 cm · 94.1 kg · goal 90.0 kg" (height,
    latest weigh-in, goal weight, each in the person's unit; missing parts left out), and an
    edit button.
  - **Goals:** Steps (daily, 10,000), Cardio (weekly, 120 min), Goal weight ("Not set" until
    set). Each row opens the **Edit goal** sheet: a − / + stepper, with 6,000 / 8,000 / 10,000
    / 12,000 presets for steps.
  - **Nutrition:** My regimen (opens My regimen); Tracking (TOM-137, see Decision 1).
  - **Data:** Health Connect (Connected; Not connected with an inline Connect; Not installed
    with Get Health Connect), Back up to Google Drive (TOM-134), Units, Language (TOM-138).
  - **About:** Version "1.0.0 (build 1)", Privacy policy and Terms of use (TOM-135), Send
    feedback (opens the email app), Data sources and licenses (TOM-139).
- **Edit profile** sheet: name, height (cm, or feet and inches when height is in ft and in),
  birth year, sex (Male / Female). Everything stays in Peak.
- **Units** dialog for TOM-136's three settings: weight (kg / lb), height (cm / ft and in),
  distance (km / mi). The canvas's single Metric / Imperial dialog is replaced (Decision 5).
- With TOM-133 (Decision 3): invalid input shows an inline error and keeps Save disabled;
  every save closes the sheet or dialog and shows "Profile saved" with Undo.

## Out of Scope

- Height from and to Health Connect (TOM-140: needs new read and write permissions). Height is
  typed and kept in Peak only, so the sheet has no "From Health Connect" label and no note about
  saving to Health Connect.
- Google Drive backup (TOM-134), Tracking (TOM-137), Language (TOM-138), Privacy policy and
  Terms (TOM-135), Data sources and licenses (TOM-139): their rows only, per Decision 1.
  Whichever of TOM-137 and TOM-138 merges after this change wires its row to its dialog.
- Reading weight from Health Connect for the header (Decision 6).
- The block calculator in Profile (TOM-125).

## Capabilities

### New Capabilities

- `profile`: the Profile and settings screen, the Edit profile and Edit goal sheets, the
  Units dialog, the Health Connect row, About, and the stored goal weight and weekly cardio
  goal.

### Modified Capabilities

- `shared-ui`: "Screen header" (the avatar now opens Profile and settings, not an empty state).
- `local-data`: "App updates keep stored data" (migration 6 → 7 for the new goal columns).
- `units` (from TOM-136): "Unit settings" scenarios get flows, since Profile is the screen
  that shows and changes the units.

## Impact

- Screens: Profile and settings (new, replacing the empty state), Edit profile sheet, Edit
  goal sheet, Units dialog. Home's greeting and climb goal follow the saved name and step goal
  (they already read them).
- API: none.
- Data on the device: name, height, birth year and sex in the existing `user` columns
  (`name`, `height`, `birthDate`, `gender`); the step goal in `goalSteps`. New `user` columns
  `goalWeightKg` (nullable) and `goalCardioMinutesWeekly` (default 120): Room migration 6 → 7
  (Decision 2). Units through TOM-136's `UserRepository` (weight and height in Room, distance
  in DataStore).
- Permissions, libraries and services: none. Send feedback uses an `ACTION_SENDTO` `mailto:`
  intent, which needs no permission; Peak catches the case of no email app instead of
  declaring a `<queries>` entry.
- Depends on TOM-136 (change 0009), which merges first; this change is rebased on main then.

## Decisions

### 1. Rows that belong to other tickets

- Options: (a) show them as designed but greyed out with "Coming soon" and no action, the
  backup switch shown off and disabled; (b) leave them out until their ticket lands.
- Recommended: (a), as Tomislav suggested earlier. The screen keeps the designed layout, the
  ticket's "backup row shows the off state" holds, and each later ticket only wires its row.
- Means: six rows (Tracking, Back up to Google Drive, Language, Privacy policy, Terms of use,
  Data sources and licenses) that do nothing yet; one flow checks they say "Coming soon".
  With (b) those rows and that scenario go, and each later ticket adds its row and layout.
- Decided: (a) greyed out with "Coming soon" (Tomislav, 2026-12-18)

### 2. Edit profile and Edit goal sheets now, with the new goal columns

- Options: (a) build both sheets now; goal weight and weekly cardio minutes get new `user`
  columns (`goalWeightKg` nullable, `goalCardioMinutesWeekly` default 120) through an
  `@AutoMigration(6, 7)`; (b) the same, but reuse the unused `goalActiveMinutes` column
  (today a daily 30) as the weekly cardio goal, so only goal weight needs a column; (c) build
  the screen read-only now and stub the sheets ("Coming soon") for a later change.
- Recommended: (a). Every value on the screen then reads and writes as the ticket asks. An
  additive migration is the project's usual pattern (0007 did 5 → 6). (b) saves a column but
  gives an old name a new meaning; (c) leaves the screen half done.
- Means: database version 7 with its exported schema and a migration test; a scenario that an
  update from version 6 keeps the profile. Goal weight is stored in kg and shown in the
  person's weight unit.
- Decided: (a) build both sheets, new `goalWeightKg` and `goalCardioMinutesWeekly` columns, Room 6 → 7 (Tomislav, 2026-12-18)

### 3. Fold TOM-133 (save and validation states) into this change

- Options: (a) fold it in: inline errors (height 100–250 cm, inches 0–11, birth year for ages
  13–100), Save disabled until valid, and "Profile saved" with Undo after every save; (b)
  keep it a separate change after this one: Save is simply disabled for out-of-range values,
  with no message, and no snackbar.
- Recommended: (a). The sheets need range checks anyway; the inline message and the shared
  Snackbar (with Undo) already exist, so it adds two scenarios and little code. Tomislav
  prefers fewer, bigger changes.
- Means: two more scenarios ("Profile: invalid values", "Profile saved and Undo"); TOM-133 is
  closed by the same PR. It is a sub-issue of TOM-114, so the "one ticket per change" rule is
  bent the same way as 0007; AGENTS.md gets the exception written down (task 4.1).
- Decided: (a) fold TOM-133 in, exception recorded in AGENTS.md (Tomislav, 2026-12-18)

### 4. One change or a split

- Options: (a) one change and one PR, about 15 scenarios, commits by part (data, screens,
  flows); (b) two changes: 0010 the screen with Health Connect, Units, About and the
  coming-soon rows (read-only goals, about 8 scenarios), then 0013 the Edit profile and Edit
  goal sheets with the migration and TOM-133.
- Recommended: (a), because Tomislav prefers fewer, bigger changes and the parts share one
  ViewModel and one screen. The PR's "Review in this order" list keeps it readable. (b) is
  the kit's default for this size (new stored data plus a new screen, over eight scenarios).
- Means: (a) one review of roughly 1,500 lines with tests and flows. (b) two reviews; the
  first ships a Profile where goals can't be changed.
- Decided: (a) one change (Tomislav, 2026-12-18)

### 5. How the three unit choices appear in Profile

- Options: (a) one **Units** row ("kg · cm · km") opening one dialog with three labelled
  two-segment switches (Weight kg | lb, Height cm | ft in, Distance km | mi) and Cancel / OK;
  (b) three rows (Weight, Height, Distance), each opening a two-choice dialog like the
  canvas's; (c) three rows with a two-segment switch inline, no dialog, saving on tap.
- Recommended: (a). It keeps the canvas's single Units row and dialog, reuses the shared
  two-segment switch, and one OK gives one "Profile saved" and one Undo. (c) is quickest to
  use but adds three rows to the Data card and saves on every tap.
- Means: the canvas's Units dialog (Metric / Imperial) and the Data card's "Metric (kg, cm)"
  are out of date; the screen follows this proposal, and the canvas can be updated later.
- Decided: (a) one Units row and a dialog with three two-way switches (Tomislav, 2026-12-18)

### 6. Where the header card's weight comes from

- Options: (a) the latest weigh-in stored in Peak (Room), as Home's weight card does; (b) the
  latest `WeightRecord` from Health Connect (Peak already holds the read permission), labelled
  "From Health Connect"; (c) Health Connect when there is one, else Peak's latest weigh-in.
- Recommended: (a) for now, so Profile and Home never show two different weights. Reading
  weights from Health Connect fits better in a ticket that also feeds Home's card (alongside
  TOM-140).
- Means: (a) the header shows no weight until a weigh-in exists in Peak (Progress can't add
  one yet, TOM-104); the ticket's "header's weight from Health Connect" moves to a new ticket.
  (b) and (c) need new Health Connect reading code and tests, and can differ from Home.
- Decided: (a) Peak's latest weigh-in; Health Connect weight moves to a new ticket (follow-up, not created yet) (Tomislav, 2026-12-18)

## Assumptions

- The screen's title is "Profile and settings" (the canvas); the bottom bar stays with Home
  selected, as for every screen opened from Home today.
- Birth year is stored in the existing `birthDate` column as 1 January of that year. Sex
  offers Male and Female only, as designed; the existing `OTHER` value is not offered.
- With no name saved, the avatar shows a person icon and the header card reads "Add your
  name"; with no height, weigh-in or goal weight, the second line reads "Add your height and
  goal" instead of an empty line.
- Edit goal steppers: steps by 500 (1,000–50,000), cardio by 10 min (0–1,000), goal weight by
  0.5 kg or 1 lb (30–300 kg). An unset goal weight starts at the latest weigh-in, else 70 kg,
  rounded to the step (70 kg starts at 154 lb).
- The steps sheet's "Your last 4 weeks averaged 9,420 steps" line shows only when Health
  Connect is connected and has steps for that period; otherwise it is left out.
- Tapping the Health Connect row when connected opens Health Connect's settings, where Peak's
  permissions are, as Home's "open settings" does; Connect asks for the same permissions as
  onboarding; Get Health Connect opens its Play Store page (existing helpers).
- The version reads `VERSION_NAME` and `versionCode` from the build: "1.0.0 (build 1)" on local
  and prodRelease builds, with "-dev" or "-staging" appended on those flavours.
- Goal and Units saves use the same "Profile saved" snackbar as Edit profile (TOM-133).

### 7. Send feedback address

- Options: a personal inbox; a dedicated alias on a domain you own.
- Recommended: a dedicated alias, since the address ships inside the app.
- Means: the address lives in one place, the string resource `profile_feedback_email`; until
  it is filled in, the placeholder `feedback@example.com` is used.
- Decided: dedicated alias (Tomislav, 2026-12-18); address to come

## Follow-ups

- New ticket (not created yet): read weight from Health Connect for Home's weight card and
  Profile's header (Decision 6).
- Fill in the feedback address in `profile_feedback_email` (Decision 7).
