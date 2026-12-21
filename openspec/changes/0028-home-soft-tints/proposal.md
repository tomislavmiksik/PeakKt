# 0028 Home: soft tinted icon badges, chips and week bars

Ticket: [ticket.md](ticket.md) (TOM-146, from TOM-143's second review)
Status: agreed (Tomislav, 2026-12-21, through the lead: decisions as recommended)

## Why

Progress uses soft data tints (change 0023, AGENTS.md 2026-12-20), but Home still uses solid
theme containers with 8 and 12 dp corners and raw scheme colours. In dark theme its badges, chip
and week bars read as heavy green blocks, and the heart rate icon is drawn in the error colour,
so a normal heart rate looks like a problem.

## What Changes

- **Today tiles:** each icon sits in a soft circle badge. Sleep uses the sleep tint, Heart rate
  the heart tint (rose, no longer the error red), Burned and Active the activity tint (Burned
  was the secondary colour).
- **Weight card:** the badge is a circle in the weight tint instead of a 12 dp square.
- **Recent activity:** the category badges are circles in soft tints. Strength, walking,
  running and cycling use the activity tint, cardio the heart tint, Other stays neutral.
- **Climb card:** the percentage chip is a pill in the activity tint instead of an 8 dp
  rectangle.
- **Week chart:** bars of days under the step goal use the activity soft tint; days that
  reached the goal keep the full activity colour; future and empty days stay neutral.
- In light theme a family's soft tint equals its container, so light theme mostly changes
  shape (circles and a pill) and the hues named above; dark theme changes from solid blocks to
  faint tints with the line colour on them.

## Out of Scope

- Radii of anything the ticket doesn't name: the week bars keep their 8 dp ends, cards keep
  theirs (TOM-149, wave 3).
- Other Home colours not named in the ticket: the weight change text, the climb line under the
  trail, the trail illustration, the Nutrition card.
- Nutrition, My regimen (TOM-147), Onboarding (TOM-148), Profile (TOM-150) and the
  `ScreenHeader` avatar.
- New colour tokens: every tint used here exists in `DataColors`.

## Capabilities

### New Capabilities

- `home`: Home's cards (Today tiles, Weight, Recent activity, Climb, Week chart). Home had no
  spec of its own; this change adds the requirements for its colours and badge shapes only.

## Impact

- Screens: Home (`TodayTilesGrid`, `WeightCard`, `RecentActivityCard`, `ClimbCard`,
  `WeekChartCard`).
- API: none.
- Data on the device: none.
- Permissions, libraries and services: none.
- Strings: none new. The badges are decorative; each tile, row and chip already has its text.

## Decisions

### How big are the Today tile badges, and where do they sit?

- Options: (A) a small circle badge in the tile's top row, before the label, with the icon
  still sized to the label's text and a little padding around it; the tile grows by a few
  dp. (B) a larger badge (full-size icon, like the Weight card's) on its own line above the
  label; tiles grow by about a line.
- Recommended: A, because it keeps the four tiles compact and the label beside its icon, as
  now. If the 2026-12-21 board shows B, take B.
- Means: no new strings or test IDs either way; only the tiles' height differs.
- Decided: A, small circle before the label (Tomislav, 2026-12-21)

### Week bars under the goal are very faint in dark theme

- The ticket's soft tint on the dark card is about 1.4:1 against the card and about 1.1:1
  against the neutral stubs of empty and future days (the solid container now is about
  2.1:1). Short bars and empty days then look nearly alike in dark theme; height still tells
  them apart, and TalkBack reads each day's steps. Light theme is unchanged (soft = container,
  about 1.3:1, as today).
- Options: (A) as the ticket says: soft for bars under the goal; (B) soft in light theme, but
  keep the activity container in dark theme for the bars only; (C) as the ticket, and draw
  empty and future days as a thin outline instead of a filled stub so they read as "no data".
- Recommended: A, then judge on the light and dark preview renders at the first-screen
  check-in; switch to C if empty days and short bars can't be told apart.
- Means: B and C each add one line to the week chart's requirement; no strings.
- Decided: A, soft as the ticket says; switch to C (thin outlines for empty and future days)
  if the dark renders show short bars and empty days can't be told apart, and note it
  (Tomislav, 2026-12-21)

## Assumptions

- Icons inside a badge use the family's `onSoft` colour (the line colour in dark theme,
  `onContainer` in light), as Progress's tiles do. Other's badge keeps
  `surfaceContainerHigh` with `onSurfaceVariant`.
- Badges and the chip get their size from their content (`squareToContent` plus padding, as
  now); no fixed sizes (AGENTS.md 2026-12-18). Circles use `CircleShape`, the chip a pill
  (`CircleShape` on a wider shape), not a new token in `Shape.kt`.
- The Recent activity icons stay as they are (Material icons: FitnessCenter, FavoriteBorder,
  DirectionsWalk, DirectionsRun, DirectionsBike, SportsGymnastics).
- The category-to-tint and day-to-bar-colour choices move into small functions so a JVM unit
  test can check them; Maestro can't read colours.
- The badges and chip stay out of TalkBack, as now.
- Before the code is reviewed, the Home previews are rendered to PNG in light and dark (before
  and after) under `.agents/runs/0028-home-soft-tints/`, as 0023's mock-up was, with a
  throwaway test that is never committed.
