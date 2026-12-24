# 0053 Pick a progress photo's side

Ticket: [ticket.md](ticket.md) (TOM-170)
Status: agreed (the lead's proposal, told to Tomislav, no objection; the rest by the agent under his standing
instruction (2026-12-22))

## Why

The first progress photo is always saved as Front without saying so, and a photo saved under the wrong side can
only be deleted and added again.

## What Changes

- Add photo shows Angle with Front, Side and Back above Take photo and Choose from gallery. The side the tab shows
  is picked.
- With no photos yet, the tab has one button, Add photo, which opens the same sheet.
- After adding, the tab shows the side the photo was saved as, scrolled to the photo.
- An opened photo shows its side, and tapping another one moves it there. The tab follows to that side, scrolled to
  the photo, which is outlined.

## Out of Scope

- The date while adding, and links to measurements (TOM-166).
- Left and right sides apart.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `progress-photos`: the Photos tab, Adding a photo and One photo requirements.

## Impact

- The Photos tab and its two sheets. No migration: each photo's entry already has its side (`pose`), and file names
  don't contain it. No permissions or libraries. One new text, Angle ("Kut"); "Take first photo" goes away.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### How does the empty tab ask for the side?

- Options: 1) one button, Add photo, that opens the sheet; 2) Take first photo and Choose from gallery both open the
  sheet; 3) chips on the empty tab, above its two buttons.
- Decided: 1. With 2 the person chooses camera or gallery twice. 3 is one tap shorter, but the choice would live in
  two places, and TOM-166 would have to extend both.

### Does picking a side in Add photo change the tab?

- Options: 1) at once; 2) only when a photo is added.
- Decided: 2. Closing the sheet without a photo then leaves the tab as it was.

### What happens after moving a photo?

- Options: 1) the sheet stays open and the tab behind it changes to the new side; 2) the sheet closes with a message.
- Decided: 1, as with changing the date. The chip shows the new side at once, tapping the old one moves it back, and
  after closing the sheet the photo is there, outlined.

## Assumptions

- Front is picked for the first photo, because the tab starts there. It can be seen and changed before the camera or
  the gallery opens.
