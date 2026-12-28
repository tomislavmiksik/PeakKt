# 0066 A picked date range stays on its dates

Ticket: [ticket.md](ticket.md) (TOM-177)
Status: agreed (Tomislav, 2026-12-27; the rest decided by the agent under his standing instruction (2026-12-22))

## Why

Someone who picks Dec 1 to today wants those days. The next day Peak shows Dec 1 to the new day instead.

## What Changes

- A range picked with Range keeps its first and last day after midnight, and when Peak comes back after Android ended it.
- 1M, 3M, 1Y and All that end today still move along with the day.
- Progress moves to the new day as soon as it is back in view, also when nothing new was logged.
- Tapping 1M, 3M, 1Y or All after a picked range ends today, not on the range's last day.

## Out of Scope

- Keeping the period after the person closes Peak themselves (Back twice, or swiped away from the recent apps). Progress
  then starts on the last three months, as since TOM-171. See Open Questions.
- A Range chip on other screens: only Progress has one. The rule is in the shared picker, for any screen that adds it.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `progress`: Date bar on Progress, Progress remembers its period.
- `shared-ui`: Date bar.

## Impact

- What Android keeps for Peak in the background now has a picked range's last day. No other stored data, permissions,
  libraries or strings.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### What does a range saved by an older version do?

- Options: 1) end on the day it is first opened with this version, and stay there; 2) go back to three months.
- Decided: 1. The older version didn't save the day when it was today, so the real one is unknown.

### How do the arrows move a range that ended "today" once that is in the past?

- Options: 1) as any earlier range: by its length, and forward no further than today; 2) forward off.
- Decided: 1. A day later, forward moves both ends by one day. The length stays.

### What does the date bar read when the day has moved on?

- Decided: the same dates. A range of a single day reads "Today" on that day, then "Yesterday", then its date.

### Where does a preset end after a picked range?

- Options: 1) today; 2) on the range's last day, as before.
- Decided: 1. With 2, 3M would end yesterday for a range picked yesterday up to "today", and stay there. A preset that
  itself ends on an earlier day still hands that day to the next preset.

### Does a new entry after the range's last day need a hint?

- Decided: no. The bar shows the dates, and saving says so with Undo, as on any earlier period.

### What does Log weight on Weight history do to a picked range on Progress?

- Options: 1) leave it; 2) stretch it to today, as before.
- Decided: 1. A preset still goes back to today. New measurement opens on today either way.

## Assumptions

- The weekly weight advice is about the blocks from now on, so it goes when the range no longer ends today, as on any
  earlier period.
- After flying west over midnight a range can end "tomorrow" for a few hours. It still stays as picked.

## Open Questions

- Should Progress also remember its period, or only a picked range, after the person closes Peak themselves? Built: no,
  as today. It would need a stored setting. (For Tomislav.)
