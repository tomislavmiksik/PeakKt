# 0047 Steps detail

Ticket: [ticket.md](ticket.md) (TOM-155, first of two changes)
Status: agreed (scenarios and decisions taken by the agent under Tomislav's standing instruction
(2026-12-22))

## Why

"Steps detail" on Home opens a screen that says it isn't designed yet. The steps of a day, a week or a
month are in Health Connect, and Peak may already read them.

## What Changes

- Home's Steps detail opens a screen with Day, Week and Month, arrows to earlier periods, the steps, a chart
  and three tiles. Week and Month list their days; tapping one opens that day.
- The screen says when Peak can't read steps, when a read failed, when a period has no data, and when Peak
  may not see a period because Health Connect hides data from before it was connected.
- The layout is shared: change 0048 puts Sleep, Heart rate and Energy in it. Until then those three keep
  the "isn't designed yet" screen.

## Out of Scope

- Sleep, Heart rate and Energy (change 0048).
- A day screen with steps, sleep and workouts together, which the board's note promises: it isn't designed,
  and workouts are on hold. A tap on a day opens the Steps screen on that day.
- Step goals of earlier days: Peak saves only the current goal.

## Capabilities

### New Capabilities

- `health-details`: the detail screens behind Home's Health Connect numbers.

### Modified Capabilities

- `shared-ui`: the segment switch also takes three segments.

## Impact

- Screens: one new. Data: reads only, nothing stored. Permissions: none new; steps, distance and past data
  are already in the manifest. Libraries and services: none in Peak.
- Tests: `tools/health-seeder`, a small app of its own (own Gradle build, own app ID
  `dev.coralforge.peak.seeder`, never part of Peak's build or release) that writes made-up records into the
  emulator's Health Connect. This answers AGENTS.md's open question on how to seed Health Connect for flows.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### Which period does the screen open on?

- Options: 1) Week, as on the board; 2) Day.
- Decided: 2. Home shows today's steps, so the first number on the detail is the one that was tapped.

### How does the person reach earlier periods?

- The board has no control for it. Decided: arrows on both sides of the period's name under the switch, as
  in Progress's date switcher. The right arrow stops at the current period.

### What is the average over?

- Options: 1) all days so far, as Home's week card; 2) the days with data; 3) as 2, without today.
- Decided: 2, with today in it, as on the board. The line under the number says how many days it covers
  and that today isn't over. It can differ from Home's average, which counts days without data as zero.

### What about data Peak can't see?

- Without "Access past data", Health Connect gives an app only the 30 days before it was first allowed.
  Peak can't ask when that was, so a period that starts more than 30 days ago shows a neutral note with
  "Allow past data". Days without data are left empty in the chart, never drawn as zero.

### How do flows get steps into Health Connect?

- Options: 1) give Peak a write permission; 2) an instrumented test inside Peak's project; 3) a separate
  test-only app.
- Decided: 3. Peak's permissions and release build stay as they are, and a flow can start the app itself
  with the records it needs.

## Assumptions

- Weeks run Monday to Sunday, as on Home and in Weight history. Months are calendar months.
- The three Day tiles aren't on the board, which shows Week: distance, share of the goal, busiest hour.
- Tiles use the activity colours, as Progress's tiles use theirs.
- A day that reached the goal counts against today's goal.
