# 0025 Nutrition date switcher

Ticket: [ticket.md](ticket.md) (TOM-152)
Status: agreed (decisions taken on the agent's recommendation, accepted by Tomislav's standing
instruction of 2026-12-22)

## Why

Nutrition shows only today, so a meal forgotten yesterday can't be logged, and the person can't
look back at what they ate. Progress got a date switcher and month calendar in change 0023;
Nutrition should work the same way.

## What Changes

- **Date switcher (◀ date ▶)** under the Nutrition title, the shared one from change 0023. It
  replaces the date under the title. ◀ steps back a day, ▶ stops at today, and the date reads
  "Today", "Yesterday" or "Sat, 19 Dec".
- **Month calendar**, opened by tapping the date: days with anything logged (foods or blocks
  from the buttons) are filled circles, past days without are empty circles, the chosen day is
  solid, today is ringed, and future days are greyed out and can't be picked. Day mode only (no
  Range switch).
- **Everything on Nutrition is for the chosen day:** the day chip and its day type, the blocks
  (or grams) and kcal, the logged list, and the −, +½ and +1 buttons. Add food, opened from
  Nutrition, adds to the chosen day; its button reads "Add to Sat, 19 Dec" on a past day and
  "Add to today" on today. The "Added" snackbar and Undo work as before.
- **Wording on a past day:** the titles drop "today": "Blocks", "Macros", "Logged", "This day
  is…" in the day type sheet, "Tuesday's training moved to this day", and the error "Couldn't
  load this day's blocks." Today keeps today's wording.
- **A past day the app has no target for** (the app wasn't opened that day) shows the target
  the week's plan gives it. Looking at it stores nothing; the target is stored the first time
  something is logged on that day or its day type is switched, so later regimen changes leave
  it alone from then on.
- Following today: while Nutrition shows today it moves to the new day at midnight, as it does
  now. A past day stays chosen while the app runs, as on Progress.

## Out of Scope

- Home's Nutrition card and Add food opened from Home stay on today.
- Days after today, and editing a past day's regimen.
- Soft colours for the macro buttons (TOM-147, change 0030, builds on this change).

## Capabilities

- `nutrition`: Nutrition for a chosen day; past days' targets.
- `food`: Add food adds to the day Nutrition shows.

## Decisions

### Which days count as logged in the calendar?

- Options: any entry (foods and the buttons' blocks); foods from Add food only.
- Recommended: any entry, because the buttons log real food too, and a day with only blocks
  would otherwise look empty.
- Means: one more read of the dates that have entries; no new stored data.
- Decided: any entry (agent's recommendation, accepted by Tomislav's standing instruction
  2026-12-22)

### What does a past day without a stored target show?

- Options: (a) the plan's target, stored only once something is logged there; (b) the plan's
  target, stored as soon as the day is shown (what today does); (c) no target, "nothing to
  count against", and no logging.
- Recommended: (a). Browsing back should change nothing, and (b) would make the first day the
  app was used look earlier, which changes how this week's missed trainings are counted. (c)
  would block logging a forgotten meal, the reason for the ticket.
- Means: no new tables or columns, no migration; the plan's target is worked out when shown.
- Decided: (a) (agent's recommendation, accepted by Tomislav's standing instruction 2026-12-22)

### Where does the switcher sit, and does the date under the title stay?

- Options: fixed under the title like Progress, replacing the date under it; inside the list,
  scrolling away.
- Recommended: fixed under the title, like Progress, so the two screens match and the chosen day
  is always in sight. The date under the title would repeat it.
- Decided: fixed, replacing the date (agent's recommendation, accepted by Tomislav's standing
  instruction 2026-12-22)

### Does Nutrition go back to today when the person comes back to it?

- Options: keep the chosen day while the app runs (as Progress does); reset to today each time
  the Nutrition tab opens.
- Recommended: keep it, as Progress does; the switcher always says which day it is, and coming
  back from Add food has to keep the day anyway.
- Decided: keep it (agent's recommendation, accepted by Tomislav's standing instruction
  2026-12-22)

## Assumptions

- The calendar keeps the weight (primary green) tint for logged and chosen days, as on Progress:
  it is the shared component's look, and green is the app's main colour.
- The last meal chip ("Last meal by 19:00", from My regimen) shows only on today: it is a
  reminder for the day in progress.
- The day type of a past day can be switched with the chip, as today's can; it changes that day
  only.
- Add food's "Add to <date>" uses the short date ("Sat, 19 Dec"), never "Yesterday", so it reads
  well in Croatian too ("Dodaj za sub, 19. pro").
