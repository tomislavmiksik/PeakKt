## MODIFIED Requirements

### Requirement: Detail layout

A Home detail screen SHALL have the date bar (see shared-ui "Date bar") with Day, Week and Month in its dialog, in
sight while the rest scrolls, a big number, a chart and three tiles. It SHALL open on Day with the day Home
shows. The arrow to a later period SHALL be off on the current one. Week and Month SHALL list the days with
data, newest first, and tapping one SHALL open it on Day.

#### Scenario: Opening Steps from Home shows the same number

- **GIVEN** 4,200 steps and 3.0 km today in Health Connect, and a goal of 10,000
- **WHEN** the person taps Home's climb card
- **THEN** Steps opens on Day with "Today", 4,200 steps, 3.0 km and 42% of the goal, as Home shows
- **AND** the arrow to a later day is off
- **AND WHEN** they tap Back, Home shows
- **VERIFY** flow `.maestro/health-details/steps-day.yaml`

#### Scenario: A week's average, total, best day and goal days

- **GIVEN** a goal of 10,000 and last week's steps in Health Connect: Monday 12,400, Tuesday 6,100,
  Thursday 10,000 and Saturday 3,500, and none on the other days
- **WHEN** the person opens Steps, picks Week in the date's dialog and taps the arrow to the earlier week
- **THEN** the number is 8,000 a day, "average of 4 days with data"
- **AND** the tiles read Total 32,000, Best day 12,400 and Goal days "2 of 4"
- **AND** the list has Saturday, Thursday, Tuesday and Monday, with Goal on Monday and Thursday only, and no
  row for the other days
- **AND WHEN** they tap Tuesday, Day shows that Tuesday with 6,100 steps, and Back returns to the week
- **VERIFY** flow `.maestro/health-details/steps-week.yaml`

#### Scenario: A month, and distance in miles

- **GIVEN** distance set to miles, and last month's steps in Health Connect: 8,000 with 6.4 km on the 3rd,
  12,000 with 9.6 km on the 10th
- **WHEN** the person opens Steps, picks Month in the date's dialog and taps the arrow to the earlier month
- **THEN** the number is 10,000 a day over 2 days, and the days read 4.0 mi and 6.0 mi
- **VERIFY** flow `.maestro/health-details/steps-month.yaml`

#### Scenario: Steps two apps counted aren't added twice

- **GIVEN** a phone and a watch that both wrote the same walk of 1,000 steps
- **WHEN** Steps shows that day, its week or its month
- **THEN** it counts 1,000 steps, as Health Connect does
- **VERIFY** manual (Health Connect merges them, and flows have one writing app); `HealthDetailRepositoryTest`
  checks that Peak asks Health Connect for its totals and reads no single records

#### Scenario: The day the clocks change

- **GIVEN** a phone in Zagreb, and steps on 25 October 2026, which has 25 hours, and on 29 March 2026, which
  has 23
- **WHEN** Steps shows those days, and their weeks
- **THEN** Day covers all 25 or 23 hours, and the week has 7 days with those steps on their own day
- **VERIFY** manual (a flow can't change the phone's date); checked by `HealthDetailRepositoryTest`

#### Scenario: Picking a day in the calendar of a detail screen

- **GIVEN** the last week's steps above, and Steps on Week
- **WHEN** the person taps the date and picks a day of that week in the calendar
- **THEN** the week with that day shows, with 8,000 a day
- **VERIFY** flow `.maestro/health-details/steps-week.yaml`
