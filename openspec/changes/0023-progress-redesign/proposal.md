# 0023 Progress redesign: a real weight chart and soft data colours

Ticket: [ticket.md](ticket.md) (TOM-104, refinement of change 0017; no new Linear ticket)
Status: draft

## Why

Change 0017's Progress works but reads as bare bones: the weight chart is eight weekly dots
joined by lines that break at every week without a weigh-in, with no axes, dates or values, and
the card is mostly empty space. Tomislav can't read his trend from it, and the screen is all
grey text. He wants it reworked, with more (still muted) colour.

## What Changes

- **Weight chart, redrawn** with Compose Canvas:
  - every daily weigh-in as a faint point, and the **7-day average as a smooth trend line**
    over them, unbroken across days without a weigh-in, with a soft tint under it;
  - a **kg (or lb) axis** with three to five round values and faint grid lines, and a **date
    axis** (days and months for 1M and 3M, months for 1Y and All);
  - **range chips 1M, 3M, 1Y and All** above the chart (3M first);
  - **tap or drag** on the chart to read a day: a vertical guide and a ring on the nearest
    weigh-in, and the line above the chart reads "Tue, 15 Dec · 93.4 kg · average 93.8 kg"
    until the range changes or the person taps outside the chart;
  - the **goal weight as a dashed line** with its value, when a goal is set in Profile;
  - a legend under the chart: Weigh-ins, 7-day average, Goal 90.0 kg;
  - **empty and thin states**: one weigh-in shows its point and "Log a few more weigh-ins to
    see your trend"; no weigh-in in the chosen range shows "No weigh-ins in the last 3
    months" with the range chips still there; no weigh-in at all keeps 0017's "No weigh-ins
    yet" with Log weight;
  - **TalkBack** reads a summary instead of the drawing: "Weight, last 3 months: 97.3 kg on
    20 Sep to 94.1 kg on 19 Dec, lowest 93.8 kg, highest 97.5 kg, goal 90.0 kg."
- **Weight card layout:** the 7-day average as the headline, with the latest weigh-in and its
  day under it ("Last weigh-in 93.4 kg · today"); then the chart; then a row of soft tinted
  tiles: **Change** over the chosen range, **Per week** (the trend's average weekly change
  over the range), **To goal** (with a goal weight) and **Body fat** (latest, when there is
  one). 0017's "since start" line and "This week" chip go: All's Change is since start, and
  Per week replaces This week.
- **Measurements card:** each body part (waist, chest, arms, thighs) on a row with a small
  tinted marker, a **small trend line of its entries**, the change since the entry before and
  the latest value; "last <date>" stays in the title row.
- **Soft data colours (PeakTheme tokens):** tinted families (line colour, soft container,
  text on it, faint track) for weight, body fat, measurements and goal, plus activity, sleep
  and heart, and protein, carbs and fat pointing at the existing macro colours; in light and
  dark. The same kind of tones as the Health Connect step of onboarding. Progress is the
  first screen to use them; later changes (Nutrition's rework) reuse them.
- **Room for the date switcher:** a later change puts ◀ date ▶ under the Progress title.
  Nothing is built for it here; the title and the first card keep their places.
- AGENTS.md's 2026-12-10 colour decision is updated: muted still, but data gets soft tints
  from the PeakTheme data tokens.

## Out of Scope

- The date switcher and month calendar, and logging for a past day: a later change.
- History screens behind a chart point or a measurement row, editing or deleting a weigh-in.
- Body fat on its own chart (it stays a tile with the latest value).
- Using the new tokens on Home, Nutrition, onboarding or the Health Connect step (it still
  uses `errorContainer` for heart rate; the new `heart` token can replace it later).
- Photos (0020) and the pace banner with TOM-102's rules (0021).

## Capabilities

### New Capabilities

- None.

### Modified Capabilities

- `progress`: Weight card (chart, ranges, tiles, empty states, TalkBack) and Measurements card
  (trend line per body part).
- `shared-ui`: new requirement for the soft data colours in PeakTheme.

## Impact

- Screens: Progress (weight card, measurements card). New Canvas chart component.
- API: none.
- Data on the device: none. The chosen range lives in the screen's state only (back to 3M
  after the app restarts). No Room migration.
- Permissions, libraries and services: none. The chart is drawn with Compose Canvas.
- Flows: the weight card keeps its test IDs (`progress-weight-average`,
  `progress-weight-chip-goal-value`, `progress-weight-chip-body-fat-value`,
  `progress-weight-goal`) and the measurement rows theirs, so 0017's flows stand; two new
  flows cover the ranges and reading a day.

## Decisions

### Chart: Compose Canvas or a chart library

- Options: Compose Canvas (our own ~300 lines: smoothing, axes, scrubbing, TalkBack text);
  Vico (Apache 2.0, pure Kotlin, no native code or permissions; gives axes, scrolling,
  zooming and a marker out of the box, adds a dependency and its own styling API to learn).
- Recommended: Canvas. The chart needs one line, points, a dashed goal and a scrubber;
  Vico's main extras (scroll and zoom) aren't asked for, and Canvas keeps every colour and
  size in our tokens, which `HardcodedDesignValue` checks.
- Means: no new library, no store forms.
- Decided: Canvas, per the main session's brief ("prefer Canvas"), 2026-12-20.

## Assumptions

- **The headline stays the 7-day average** (as 0017), labelled "7-day average", with the
  latest weigh-in under it. The trend line is the same average, so the headline is the
  line's last point. A single weigh-in reads as itself, so 0017's flows still hold.
- **Trend:** for each day with a weigh-in, the mean of the weigh-ins in the 7 days ending
  that day (0017's `weekAverage`), drawn as a monotone cubic curve through those points.
  The line runs across gaps of any length.
- **Change** = trend at the last weigh-in in the range minus trend at the first; **Per week**
  = Change ÷ days between them × 7. Both need weigh-ins on at least two days at least 7 days
  apart in the range; otherwise the tiles show "–".
- **Default range 3M**; it stays while the app runs and resets to 3M on restart. "All"
  starts at the first weigh-in. A range is always counted back from today (the date switcher
  may change that later).
- **The goal line** is drawn when it fits within the weigh-ins' span plus that span again
  below or above; further away, a small "Goal 80.0 kg ↓" label sits at the chart's edge
  instead, so a far goal doesn't flatten the trend.
- **Tapping** picks the nearest day with a weigh-in; dragging moves it. Tapping the chart
  again, outside it, or changing range clears it.
- **Colour carries no judgement:** changes are written with their sign, in the text colour,
  not green or red, because whether a loss is good depends on the goal (0021's pace rules).
- **Measurement trend line:** all entries of that body part, oldest to newest; drawn only with
  two or more entries. Body parts without any entry keep "–".
- **Tints:** weight uses the green of the app's primary, body fat and heart a muted rose,
  measurements and sleep the slate blue of `tertiary`, goal a muted lavender, activity green,
  protein, carbs and fat the existing macro families. Error colours stay for errors.

## Open Questions

- None.
