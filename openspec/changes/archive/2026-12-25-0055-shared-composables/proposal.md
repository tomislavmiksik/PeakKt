# 0055 Shared composables

Ticket: [ticket.md](ticket.md) (TOM-167)
Status: agreed (Tomislav's words and the lead's list; the rest by the agent under his standing instruction
(2026-12-22))

## Why

The same note, header, tile, chip row, dialog and title are written up to nine times, and the copies have drifted.

## What Changes

- One component each in `ui/base/components`, and the copies are gone. Screens look the same, apart from the evened-out
  differences below.
- Home shows the times of sleep and of recent workouts as the phone's clock does, 12-hour or 24-hour.
- On an opened photo, Delete photo goes under the date when they don't fit side by side.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `home`: times on Home.
- `progress-photos`: One photo.

## Impact

- No migration, permissions, libraries or new texts. Unused `stats_*` texts go with the Stats screen nothing opened.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### Which of the copies' differences win?

- Info note: 12 dp around and 8 dp between icon and text, in a box with large corners, and an icon as tall as a line of
  text, so it grows with the font. Some had 16 dp around, a 24 dp icon or medium corners. The text on onboarding's
  Health Connect note is now as dark as in the other notes.
- Option row: 12 dp beside the radio button, and the smaller second line of the Tracking dialog in both.

### What about copies that weren't on the list?

- Merged too: Add food's header, the chips of Saved meals, the note in New measurement, Edit profile, the day type
  sheet, the block offer, the opened photo and onboarding's Health Connect step, and the title over lists on the detail
  and history screens.
- Left alone: the calculator's "unusual numbers" note (white like the tiles it belongs to), the food sheet's note
  (smaller text), the day type picker on Nutrition (a sheet's row with its own margins) and the step presets in Edit
  goals (not pills).
