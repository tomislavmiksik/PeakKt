# 0045 Compare progress photos

Ticket: [ticket.md](ticket.md) (TOM-113, second of three changes; builds on 0044)
Status: agreed (scenarios and decisions taken by the agent under Tomislav's standing instruction
(2026-12-22))

## Why

One photo says little. The first next to the latest shows what weeks of small steps add up to.

## What Changes

- With two or more photos of an angle, Photos has Compare first and latest.
- Compare shows the two side by side, or on top of each other with a slider that wipes from one to the
  other; a toggle switches.
- Under them: how much weight and waist changed between the two days, and the time between them.
- Either photo can be changed for another of the same angle, and the two can be swapped.

## Out of Scope

- Cropping or lining photos up, automatically or with on-device AI (its own ticket).
- Sharing or saving the comparison.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `progress-photos`: comparing two photos.

## Impact

- Screens: a new Compare screen, opened from Photos. Data, permissions, libraries and services: none.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### Which mode opens first?

- Options: 1) side by side; 2) the slider; 3) the one used last.
- Decided: 1, as on the board; the slider is one tap away. The choice isn't remembered between visits.

### What the board's footer says about backup

- The board says photos are also in "your Google Drive backup". 0044 keeps them out of it, so the line
  says they stay in Peak on this phone.

## Assumptions

- Only photos whose picture is on this phone are compared.
- Weight is the average of the 7 days ending on each photo's day, as on the weight card. Waist is the
  entry nearest to each photo's day, at most 14 days away. Without both, or with the same entry for
  both, the tile reads "–".
- The change always runs from the older photo to the newer, also when the two are swapped.
- The time between them is in weeks from 14 days on, in days before that.
