# 0032 Progress: Home's weight card opens Progress at the top

Ticket: [ticket.md](ticket.md) (TOM-154)
Status: agreed (Tomislav, 2026-12-22: "just fix it now")

## Why

Home's weight card opens the Progress tab, and the tab restores its earlier state, scroll
position included. After the person has scrolled down Progress, tapping the weight card lands
on the tiles or the Measurements card, and the weight they tapped to see is off screen.

## What Changes

- Tapping Home's weight card opens Progress scrolled to the top, so the weight card's headline
  (the 7-day average) shows. The chosen date and range stay as they were.
- The bottom bar's Progress tab still comes back where the person left it.
- Flow `progress/measurement-chart` centres the Waist row before reading its value (the row
  sat at the list's bottom edge, counted as visible with its value off screen).

## Out of Scope

- Resetting Progress's date or range when it opens from Home.
- Other tabs' scroll positions.

## Capabilities

### Modified Capabilities

- `progress`: adds "Home's weight card opens Progress at the top".
