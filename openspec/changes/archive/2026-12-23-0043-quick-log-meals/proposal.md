# 0043 Log a saved meal from Nutrition's Quick log

Ticket: [ticket.md](ticket.md) (TOM-117, second of two changes; builds on 0042)
Status: agreed (scenarios and decisions taken by the agent under Tomislav's standing instruction
(2026-12-22))

## Why

Quick log says "Save meals you eat often and log them here in one tap", but logging one takes a trip
to Saved meals.

## What Changes

- Quick log shows the saved meals for the shown day's type, each with its name and blocks (grams in
  Calories and macros), side by side and scrolling sideways.
- A tap logs the meal to the day on screen, with "Logged: …" and Undo, as Log on Saved meals does.
- Without saved meals the card keeps its text. When no meal is for the day's type, it says so.

## Out of Scope

- The board's extras on some chips ("~15:00", "no fat"): the rest of the chip shows what logging adds.
- Choosing or ordering which meals show.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `nutrition`: Quick log's meals.

## Impact

- Screens: Nutrition's Quick log card. API, data, permissions, libraries and services: none.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### Which meals show

- Options: 1) all of them; 2) those for the shown day's type.
- Decided: 2, as the board's training day shows no rest-day meal. On an own day type such as Refeed all
  of them show, since meals can only be for Training and Rest. By name, as on Saved meals.

## Assumptions

- If the saved meals can't be read, the card shows only its title and All meals, never "Save meals you
  eat often".
- Each tap logs once more, as +1 does; Undo takes back the last one.
- No new strings.
