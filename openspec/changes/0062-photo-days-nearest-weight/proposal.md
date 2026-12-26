# 0062 Photo days in Measurement history, and the nearest weight

Ticket: [ticket.md](ticket.md) (TOM-174)
Status: agreed (Tomislav, 2026-12-26; the rest decided by the agent under his standing instruction (2026-12-22))

## Why

A day with only photos can't be found in Measurement history. And photos are rarely taken on the day of a weigh-in, so an
opened photo and Compare often show no weight although one is a day or two away.

## What Changes

- Measurement history lists the days with only photos too, with the photo mark and no value. Tapping one opens its photos.
- An opened photo without a weight on its day shows the nearest weigh-in within 7 days, as "≈ 94.6 kg" with "Approximate,
  from Dec 22".
- Compare uses the nearest weigh-in within 7 days where a photo's week has none, and says that the change is approximate and
  which weigh-in it uses. Without one it says which photo's day has no weigh-in near it. Waist says the same.

## Out of Scope

- A weight in the period before a photo counts as before; the 7 and 14 days stay.
- Weight history lists weigh-ins only.
- Health Connect's past data (see the notes in tasks.md).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `progress`: Days with only photos (new requirement).
- `progress-photos`: The day of an opened photo; Comparing two photos; What the change between two photos rests on (new
  requirement).

## Impact

- No migration, permissions or libraries. Nothing new is stored: the date is the link.
- The test-only health seeder can also write a weight.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### Which days without a value for the chosen body part get a row?

- Options: 1) days with photos; 2) also days on which only another body part was measured.
- Decided: 1. The ticket is about photo days; without photos, Waist keeps listing waist entries only. A photo day with only
  a chest measurement is under Waist without a value.

### What shows for a body part without any entry, when there are photos?

- Options: 1) the list of photo days, with "–" and "No entries for this body part yet." in the card; 2) only that text.
- Decided: 1, so a photo day is found under every body part.

### What if the same weigh-in is behind both photos?

- Options: 1) "–" and a line saying so; 2) only "–".
- Decided: 1. A "–" without a reason is what the ticket is about.

### "No measurements on this day." when a nearest weight shows?

- Options: 1) leave it out; 2) keep both.
- Decided: 1. The tile already says that its weight is from another day.

## Assumptions

- With photos from two different years, the dates under Compare's tiles have the year.
- An approximate waist isn't marked: the ticket keeps waist as it is.
