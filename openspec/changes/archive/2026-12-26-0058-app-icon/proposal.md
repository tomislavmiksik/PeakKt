# 0058 App icon

Ticket: [ticket.md](ticket.md) (TOM-172)
Status: agreed (the drawing and the steps: Tomislav, 2026-12-26, in the ticket)

## Why

Peak has a new logo, and its launcher icon still shows the old one. The old icon also has no one-colour version for
Android's themed icons.

## What Changes

- The launcher icon is the new mark on green, drawn as vectors.
- It has a one-colour (monochrome) layer, which Android tints when themed icons are on.
- The old bitmaps are gone, and the Play Store picture in the repo is the new one.

## Out of Scope

- The logo inside the app's screens, icons for dev and staging, the Play Store listing.

## Capabilities

### New Capabilities

- `app-icon`: Peak's launcher icon, its themed version and the splash screen that uses it.

### Modified Capabilities

None.

## Impact

- Resources only. No code, stored data, permissions, libraries or strings.

## Assumptions

- The background is a vector that takes its green from the `ic_launcher_background` colour, so the colour is in one
  place.
- The new vectors keep the names of Android's template drawables, which they replace.
