# 0031 Radii: circles and pills for badges and chips

Ticket: [ticket.md](ticket.md)
Status: agreed

Builds on: change 0024 (food fixes), which also touches Add food.

## Why

Small elements use a mix of 8, 12 and 16 dp corners. TOM-104's direction is fewer radii:
circles for icon badges and avatars, pills for chips and small buttons, and `large` or
`extraLarge` for containers. Home (TOM-146) and onboarding (TOM-148) already follow it; this
change brings the shared components and Add food in line.

## What Changes

- Add food's chips (All, USDA, Open Food Facts) and the food sheet's block shortcut chips
  (½ P, 1 P, 2 P) become pills.
- Add food's notice cards (the offline notice and "Pick a food for this barcode" linking
  notice), the only cards on Add food, go from 12 dp to `large` (16 dp), as Home's tiles.
- The snackbar goes from 12 dp to `large` (16 dp).
- The header avatar (Home's top right) becomes a circle in the weight tint (`data.weight`
  soft fill, its text colour on it) instead of `secondaryContainer`, matching the Profile
  avatar of TOM-150.
- `Shape.kt`'s comment lists the radii as they are now used.

## Out of Scope

- Profile (TOM-144 and TOM-150 rework it), Nutrition and My regimen (TOM-147), Home
  (TOM-146) and onboarding (TOM-148).
- Skeleton blocks (8 dp) stay, as the ticket says.
- Input fields keep Material's own shape.

## Capabilities

### Modified Capabilities

- `shared-ui`: the snackbar's and header avatar's look, and the radius rule.
- `food`: Add food's chips and notices.

## Impact

- Screens: Add food and its food sheet, every screen's snackbar, Home's header avatar.
- API: none.
- Data on the device: none.
- Permissions, libraries and services: none.

## Decisions

### Snackbar corners

- Options: (a) `large` (16 dp), as containers; (b) keep `medium` (12 dp); (c) a pill.
- Recommended: (a), because a snackbar is a container with up to two lines and an action; a
  pill would squeeze two lines, and 12 dp is the radius this ticket removes from containers.
- Decided: (a) (agent's recommendation, accepted by Tomislav's standing instruction
  2026-12-22)

### "Meal cards" on Add food

- Options: (a) read it as Add food's notice cards (offline, linking), its only 12 dp cards;
  (b) Nutrition's logged meals, which TOM-147 owns.
- Recommended: (a), because Add food has no meal cards and Nutrition belongs to TOM-147.
  They become `large` (16 dp), as Home's tiles.
- Decided: (a) (agent's recommendation, accepted by Tomislav's standing instruction
  2026-12-22)

## Assumptions

- Pills are `CircleShape` (fully rounded ends), as Home's climb chip.
- The avatar keeps its size rules (at least a touch target, squared to its content).
