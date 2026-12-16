# 0007 My regimen

Ticket: [ticket.md](ticket.md) (TOM-118 and TOM-105)
Status: agreed

## Why

The block system only works if it matches the person's own regimen. Today the block sizes, the
two day types' targets and the week's training days can only be set in onboarding, or not at
all. Onboarding's Manual button leads to a "coming soon" screen.

## What Changes

- A **My regimen** screen with five sections, following the canvas boards:
  - **Block size:** grams per protein, carb and fat block, with the note "Changes apply from
    today. Past days stay accurate because logs are stored in grams."
  - **Day types:** a card for each type, showing its blocks and kcal, plus "+ New day type".
  - **Weekly schedule:** Mon–Sun cells. Tapping a cell moves it on to the next day type.
  - **Eating window:** the last meal time.
- An **Edit day type** sheet: name, protein, carb and fat steppers with grams, and the day's
  kcal. It has Delete for the day types the person added.
- A **Delete day type** dialog: "Delete “Refeed”? Days in your schedule with this type switch
  to Rest day. Past days keep their goal. This can’t be undone." It offers Cancel and Delete.
- Nutrition today's day chip opens a **Today is…** sheet. It lists every day type and has an
  "Edit my regimen" row. Until now the chip flipped between Training and Rest.
- Nutrition today shows **"Last meal by 17:30"** next to the chip once a last meal time is set.
- Onboarding's **Manual** opens the real My regimen instead of the placeholder.
- A weekday scheduled with a custom day type (Refeed on Saturday) is that type, unless a
  missed training moves onto it.

## Out of Scope

- The eating window reminder and the "Eating window closed" chip (decision below).
- The "Confirm from Health Connect" switch (TOM-101, decision below).
- "Calculate blocks from calories" (TOM-125, decision below).
- The My regimen row in Profile: Profile is still a placeholder (TOM-114).
- Half blocks in day type targets: targets stay whole blocks, as stored now.
- Workout name and time on the chip ("Training day · Pull A at 18:00"), which needs Health
  Connect workouts (TOM-101).

## Capabilities

### New Capabilities

- `regimen`: the My regimen screen, the Edit day type sheet, the Delete day type dialog, and
  custom day types and the eating window as stored data.

### Modified Capabilities

- `nutrition`: "Week schedule" (deleting a day type moves its weekdays to Rest instead of
  unscheduling them), "Today's day type follows the week's plan" (scheduled custom types),
  "Switching today's day type" (the chip opens the Today is… sheet).
- `onboarding`: "Finishing onboarding" (Manual opens the real My regimen).

## Impact

- Screens: new My regimen, Edit day type sheet, Delete dialog, and the Today is… sheet. Changed:
  Nutrition today's chip row, and onboarding's Manual destination.
- API: none.
- Data on the device: custom day types (name and blocks) in the existing `day_type` table. A
  new last meal time column on the `regimen` row needs a Room migration (5 → 6). Weekly
  schedule rows in the existing `week_schedule` table.
- Permissions, libraries and services: none.

## Decisions

### Two tickets in one change?

- Options: one change and one PR for TOM-105 and TOM-118; separate changes, data first.
- Recommended: separate changes, to keep each review small.
- Means: one larger PR, about 12 scenarios. The project rule "one ticket per change and per
  PR" (AGENTS.md, 2026-12-14) gets an exception written down in the same change.
- Decided: one change for both (Tomislav, 2026-12-14)

### Eating window reminder

- Options: store only the last meal time and show it on Nutrition today; build the reminder
  with WorkManager (Android's background job scheduler, can be a few minutes late) and the
  notification permission; exact alarms (on time, but Google Play asks you to justify the
  permission).
- Recommended: store and show the time only, with no reminder switch. Add a reminder ticket
  later.
- Means: the reminder needs POST_NOTIFICATIONS. On Android 13+ the system asks "Allow Peak to
  send you notifications?". It also needs a line in Play's Data safety form. Storing only the
  time needs none of that.
- Decided: store and show the time only, no reminder (Tomislav, 2026-12-14)

### "Confirm from Health Connect" switch

- Options: leave it off the screen until TOM-101; show it disabled with "Coming soon".
- Recommended: leave it off. A switch that does nothing is confusing.
- Means: nothing to store now. TOM-101 adds it.
- Decided: leave it off until TOM-101 (Tomislav, 2026-12-14)

### Edit day type sheet

- Options: build the sheet from the canvas board "Edit day type sheet"; stub it, as TOM-118
  says.
- Recommended: build it. The board exists now, and without it "+ New day type" and editing
  a target can't work.
- Means: one more screen in this PR.
- Decided: build the sheet (Tomislav, 2026-12-14)

### "Calculate blocks from calories"

- Options: leave it out until TOM-125; open onboarding's calculator from My regimen.
- Recommended: leave it out. This changes the recommendation given in chat earlier. Onboarding's
  calculator is wired into onboarding and knows only Training and Rest. Making it work for
  custom types is TOM-125's job. The sheet already shows each type's kcal as the blocks change.
- Means: the row isn't on My regimen until TOM-125.
- Decided: leave it out until TOM-125 (Tomislav, 2026-12-14)

### How does a day become a custom type?

- Options: (a) both ways: the schedule cells cycle through every day type, and the chip on
  Nutrition today picks today's type from a sheet; (b) the chip sheet only, with the schedule
  limited to Training and Rest; (c) the schedule only.
- Recommended: (a). The delete dialog says "days in your schedule with this type", so the
  design expects custom types in the schedule. TOM-105 asks for an override for a single day.
- Means: the chip stops flipping Training and Rest on a tap. It opens a sheet, which is one tap
  more to switch.
- Decided: (a) schedule cells and the chip sheet (Tomislav, 2026-12-14)

### Where does My regimen open from?

- Options: the "Edit my regimen" row in the chip's Today is… sheet, plus onboarding's Manual;
  also a row in Profile now.
- Recommended: the chip sheet and Manual now. Profile's row comes with TOM-114, which builds
  Profile.
- Means: until TOM-114, My regimen opens from Nutrition today only.
- Decided: the chip sheet and Manual; Profile with TOM-114 (Tomislav, 2026-12-14)

### The schedule when none is saved

- Options: show what the app plans now (Mon, Wed, Fri and Sun Training); switch the default
  to TOM-105's Mon, Tue, Thu and Fri.
- Recommended: keep what the app does now, so existing installs don't change their plan.
- Means: either way, saving any change writes all seven days.
- Decided: keep Mon, Wed, Fri and Sun (Tomislav, 2026-12-14)

## Assumptions

- Training and Rest can't be deleted or renamed: the week plan and onboarding depend on them.
  Their sheet has no Delete and no name field.
- A day type name is 1–24 characters and unique, ignoring letter case. A duplicate shows
  "You already have a day type called Refeed".
- Block counts in the sheet go from 0 to 30 in whole blocks. Block sizes are 1–100 g. An
  empty or out-of-range size shows "Enter 1 to 100 g" and isn't saved, and leaving the field
  puts back the saved value.
- Block sizes save when the field is left (Done, another field, or Back) with a valid value, not
  on each keystroke. Changed by Tomislav on 2026-12-16: saving each valid keystroke saved the
  "2" on the way from "25" to "20". Day types save with the sheet's Save.
  Schedule taps save at once.
- Kcal everywhere comes from the existing formula, blocks plus 15% for hidden macros, to the
  nearest 10 kcal (1670 for 4 / 5 / 5 at 25 / 30 / 10 g).
- After Manual in onboarding, nothing is stored. My regimen shows Training and Rest as "Not
  set", and Nutrition today keeps its current "no target" state until one is saved.
- Deleting a day type that today uses switches today to Rest's targets. Today's logs stay.
- A weekday's cell shows a short label: T, R, or the first two letters of a custom type
  ("Re"). Its accessibility label is the full name ("Saturday, Refeed").
- The last meal time uses Material 3's time picker and the phone's 12 or 24 hour setting.
- Custom day types have generated IDs. Built-in Training and Rest keep `training` and `rest`.
