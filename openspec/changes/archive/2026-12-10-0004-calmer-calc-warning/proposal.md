# 0004 Calmer colours for the calculator's warning

Ticket: [ticket.md](ticket.md)
Status: agreed

## Why

The "these numbers are unusual" warning on the block calculator looks like an error (pink
box, red text), though the person can still save. It is louder than the rest of the app.

## What Changes

- The warning shows as a neutral notice: the same light background as the macro tiles,
  the normal text colour, and an info icon, in light and dark theme.
- Its wording, when it shows, and Save and start staying enabled don't change.

## Out of Scope

- Other uses of the error colours (for example the save-failed message, which is a real
  error).

## Capabilities

### Modified Capabilities

- `onboarding`: the warning in "Block suggestion" reads as a notice.

## Impact

- Screens: onboarding step 2 (block calculator), and My regimen if it shows the same
  calculator.
- API: none.
- Data on the device: none.
- Permissions, libraries and services: none.

## Decisions

### How should the warning look?

- Options: neutral box with an info icon; muted brand tint (`tertiaryContainer`); plain
  text without a box.
- Recommended: neutral box with an info icon.
- Means: no new colours; reuses the theme.
- Decided: neutral box with an info icon (Tomislav, 2026-12-10)

## Assumptions

- The box uses `surfaceContainerLowest`, the macro tiles' colour, rather than the
  ticket's `surfaceVariant`: inside the grey suggestion card (`surfaceContainerHigh`) a
  grey box would barely show. The icon and layout match Health Connect's note on step 1.
