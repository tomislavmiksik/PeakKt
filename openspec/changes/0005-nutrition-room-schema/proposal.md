# 0005 Nutrition: Room schema for foods, logs, saved meals and targets

Ticket: [ticket.md](ticket.md)
Status: agreed (Tomislav, 2026-12-10)

## Why

The nutrition screens (TOM-100, TOM-115, TOM-117) need somewhere to keep foods, what the
person ate, saved meals and the block targets of each day. Logged food has to stay correct
when the person later changes their block sizes or targets.

## What Changes

- Peak can store foods (per 100 g, metric), logged food and quick adds as absolute macro
  grams, saved meals, which day type each weekday uses, and each day's block target.
- Today's protein, carb and fat totals are available as a live total that updates when
  something is logged or removed.
- Blocks are worked out from grams with the current block size, only for display; changing
  block sizes changes how many blocks a past entry shows as, never its grams.
- A past day's target stays as it was; editing the regimen today also changes today's
  target.
- The database goes from version 4 to 5 without losing data.

No screen changes in this change: the person sees nothing new until TOM-100 and TOM-115.

## Out of Scope

- Screens: nutrition today, logging, saved meals, regimen settings (TOM-100, TOM-115,
  TOM-117, TOM-105, TOM-118).
- Seeding foods (TOM-99) and barcode lookup (TOM-103).
- Choosing a date's day type when its weekday has no schedule, and creating the snapshot
  when a day starts (TOM-100, TOM-101). This change gives the storage and the "today
  follows the regimen" rule.
- Rounding blocks for display (TOM-100).

## Capabilities

### New Capabilities

- `nutrition`: foods, logged food, saved meals, week schedule and daily targets, and how
  blocks are worked out from grams. Its screens come in later changes.

### Modified Capabilities

- `local-data`: "App updates keep stored data" gets the 4 → 5 update.

## Impact

- Screens: none.
- API: none.
- Data on the device: six new Room tables (`food`, `block_log`, `saved_meal`,
  `saved_meal_item`, `week_schedule`, `daily_target`); database version 5. `regimen` and
  `day_type` are reused unchanged.
- Permissions, libraries and services: none.

## Decisions

### Where does WeekSchedule live?

- Options: a Room table `week_schedule` (weekday → day type); a `weekdays` column on
  `day_type`; DataStore.
- Recommended: Room table, with a foreign key to `day_type`.
- Means: a weekday without a row has no fixed day type; nothing is seeded.
- Decided: Room table (Tomislav, 2026-12-10)

### What does DailyTargetSnapshot store, and does today's row follow edits made today?

- Options: block counts and block sizes, today follows regimen edits; the same, frozen once
  written; target grams only.
- Recommended: block counts and sizes, today follows.
- Means: one row per date with the day type, P/C/F blocks and grams per block. Past dates
  never change; saving the regimen rewrites today's row if there is one.
- Decided: block counts and sizes, today follows (Tomislav, 2026-12-10)

### What is one item of a saved meal?

- Options: like a BlockLog (a food with grams, or a quick add of P/C/F grams); food with
  grams only; food with block counts.
- Recommended: like a BlockLog.
- Means: logging a saved meal copies each item into the log unchanged, and old meals don't
  change when block sizes do.
- Decided: like a BlockLog (Tomislav, 2026-12-10)

### What happens to logs and saved meals when a food is deleted?

- Options: keep logs (food link cleared, grams kept), remove the meal items; refuse the
  delete; never delete, archive instead.
- Recommended: keep logs, remove the meal items.
- Means: history and day totals never change; a saved meal loses that item.
- Decided: keep logs, remove the meal items (Tomislav, 2026-12-10)

### Extend `regimen` and `day_type` instead of new BlockSize and DayType tables?

- Decided: extend the existing tables (Tomislav, Linear comment on TOM-98, 2026-12-09).
  They already hold everything the ticket lists, so neither changes.

## Assumptions

- Grams and kcal are stored as decimals (`Double`); per-100 g values for foods, absolute
  grams for logs.
- A log's `date` is the phone's local date when it was logged, stored like `measurement`'s
  (epoch day); its `timestamp` is the instant.
- `source` is stored by name (`USDA`, `OFF`, `CUSTOM`). `fdcId` and `barcode` are indexed,
  not unique.
- Deleting a day type removes its weekdays from the schedule (they become unscheduled) and
  clears the day type on snapshots; a snapshot keeps its blocks and sizes.
- Grams to blocks returns the exact value (40 g protein at 25 g per block is 1.6); a block
  size of 0 or less gives no value instead of a division by zero.
- The data is checked by unit and instrumented tests, not Maestro flows: there is no screen
  to drive yet.
