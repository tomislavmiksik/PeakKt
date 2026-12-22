# 0030 Soft macro buttons and chips

Ticket: [ticket.md](ticket.md) (TOM-147)
Status: agreed (the ticket names every element and its colour; Tomislav's standing instruction of
2026-12-22 accepts the agent's recommendations)

Builds on change 0025 (Nutrition date switcher, TOM-152), because both change the Nutrition
screen.

## Why

In dark theme the +½ buttons and My regimen's block chips are solid deep green, blue and brown
blocks, and training days in the schedule use a grey-green that matches nothing else. The design
review of 2026-12-21 (TOM-143) asks for the soft data tints Progress and Home use.

## What Changes

- **Nutrition:** each macro's +½ button (and its "+15 g" form in Calories and macros) uses the
  macro's soft tint with its text colour: the container in light theme, a faint tint in dark
  (change 0026's values). +1 stays the solid macro colour, − stays outlined.
- **Nutrition:** the last meal chip is a pill (fully rounded), still a neutral surface.
- **My regimen:** the block chips on each day type ("4 P", "5 C", "5 F", or grams) are soft
  tinted pills instead of 8 dp solid containers.
- **My regimen:** training days in the weekly schedule are circles in the activity tint
  (`data.activity.soft` with `onSoft` text), as training reads on Home.
- The moved-training notice doesn't change.

## Capabilities

- `nutrition`: soft +½ buttons, pill last meal chip.
- `regimen`: soft block chips and training days.

## Decisions

None: the ticket gives each colour and shape.

## Assumptions

- The rest days' circles stay `surfaceContainerHighest`, and custom day types' circles too: the
  ticket names only training.
- Colour is checked on the previews in light and dark and on the device's screenshots, as in
  changes 0023 and 0026; flows can't read colours. `DataColorsTest` already checks the soft pairs'
  contrast.
