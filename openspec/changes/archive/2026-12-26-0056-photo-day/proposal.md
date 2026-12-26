# 0056 The day of a new photo

Ticket: [ticket.md](ticket.md) (TOM-166, part 1 of 2)
Status: agreed (Tomislav's words and the lead's proposal shown to him; the rest by the agent under his standing
instruction (2026-12-22))

## Why

A photo from an earlier day can only get its date after it is added, and weighing, measuring and photographing on one
morning takes three trips through Progress.

## What Changes

- Add photo has a date under the side. It reads "Day it was taken" until the person picks a day. The photo then goes on
  the picked day, whatever its own date says.
- New measurement has Add photos at the end, with a place for Front, Side and Back. Tapping one takes a photo or picks
  one from the gallery; a filled one can be changed or removed. Save puts them on the sheet's day with the numbers.
- Save also works with photos and no numbers. Undo takes back the numbers and the photos.
- When Android ends Peak while the camera or the gallery is open from New measurement, the sheet comes back with its
  day, what was typed and its photos.
- A quick swipe down inside a sheet with a form no longer closes it and loses what was entered. New measurement got
  taller with the photos, so scrolling back up in it is now common. The other forms get the same fix.

## Out of Scope

- What an opened photo and the histories show of a day (change 0057), and AI alignment (TOM-156).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `progress-photos`: Adding a photo.
- `progress`: Photos in New measurement (new requirement).
- `shared-ui`: Scrolling a form never closes its sheet (new requirement).

## Impact

- No migration: the date is the link, so there is no table or key for it. No permissions or libraries.
- Photos picked in the sheet wait in Peak's private storage, in the folder Android never backs up, until Save.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### How does Add photo show a date it doesn't know yet?

- Options: 1) a button that reads "Day it was taken" until a day is picked; 2) a step after picking the photo that shows
  its date and asks to confirm; 3) Today at first, changed after picking.
- Decided: 1. It is true for the camera and the gallery alike, needs no extra step, and the grid shows the day right
  after. 3 would change a date the person has seen.

### Which day do photos in New measurement get?

- Options: 1) the sheet's day; 2) the day each was taken.
- Decided: 1. The sheet is one day, and a line under the places says so. A photo for another day goes through Add photo.

### Where is the choice between camera and gallery in New measurement?

- Options: 1) a small menu on the place; 2) the Add photo sheet on top of this one.
- Decided: 1. The side and the day are known, so only the source is left to pick.

### What does a place show when the day already has a photo of that side?

- Options: 1) nothing, the new one is added next to it; 2) the stored photo.
- Decided: 1. A stored photo in the place would look as if a new one replaced it. Nothing is ever replaced.

### What still closes a form's sheet?

- Options: 1) its handle, Cancel, Back and a tap outside, as before; 2) those ask first when something is entered.
- Decided: 1. Only the unintended way goes. Asking first is a change of its own.

## Assumptions

- The date in Add photo starts over each time the sheet opens, as the side does.
- A message about a picture that can't be read shows in the sheet, because a snackbar would be hidden behind it.
