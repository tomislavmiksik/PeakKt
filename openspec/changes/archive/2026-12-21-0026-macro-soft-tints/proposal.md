# 0026 Dark soft tints for the macro colours

Ticket: [ticket.md](ticket.md) (TOM-145)
Status: agreed (the ticket gives the values; Tomislav asked to merge it on 2026-12-21)

## Why

Change 0023 gave every data colour a faint dark-theme tint (`ColorFamily.soft`), but protein,
carbs and fat still fall back to their solid containers in dark theme. The screens that will
use them (TOM-147's +½ buttons and regimen chips, TOM-151's export tile) would show deep green,
blue and brown blocks.

## What Changes

- Dark theme: protein's `soft` is `primarySoftDark` with `primaryDark` text; carbs get
  `macroCarbSoftDark` (#222F35) with `macroCarbDark`; fat gets `macroFatSoftDark` (#312D17) with
  `macroFatDark`.
- Light theme is unchanged (`soft` = `container`).
- `DataColorsTest` checks that the macro tints are darker than their containers in dark theme;
  its contrast check already covers them.
- No screen uses the macro `soft` values yet, so nothing on screen changes in this change.

## Decisions

None: the values come from the ticket.
