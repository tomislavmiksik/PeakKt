# health-details Specification

## Purpose

TBD - created by archiving change 0047-steps-detail. Update Purpose after archive.

## Requirements

### Requirement: Detail layout

A Home detail screen SHALL have a switch between Day, Week and Month, the period's name between arrows to the
earlier and the later one, a big number, a chart and three tiles. It SHALL open on Day with the day Home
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
- **WHEN** the person opens Steps, taps Week and then the arrow to the earlier week
- **THEN** the number is 8,000 a day, "average of 4 days with data"
- **AND** the tiles read Total 32,000, Best day 12,400 and Goal days "2 of 4"
- **AND** the list has Saturday, Thursday, Tuesday and Monday, with Goal on Monday and Thursday only, and no
  row for the other days
- **AND WHEN** they tap Tuesday, Day shows that Tuesday with 6,100 steps, and Back returns to the week
- **VERIFY** flow `.maestro/health-details/steps-week.yaml`

#### Scenario: A month, and distance in miles

- **GIVEN** distance set to miles, and last month's steps in Health Connect: 8,000 with 6.4 km on the 3rd,
  12,000 with 9.6 km on the 10th
- **WHEN** the person opens Steps, taps Month and then the arrow to the earlier month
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

### Requirement: Detail states

A detail screen SHALL say which of these it is, and SHALL NOT show any of them as zero: still loading, no
Health Connect, no permission for this data, a read that failed, a period without data, and a day that isn't
over. A result SHALL only be shown for the period the person has chosen.

#### Scenario: A period without data

- **GIVEN** no steps in Health Connect yesterday
- **WHEN** the person opens Steps and taps the arrow to the earlier day
- **THEN** it says "No data for this day", without a number, a chart or tiles
- **AND** Day, Week, Month and the arrows still work
- **VERIFY** flow `.maestro/health-details/steps-day.yaml`

#### Scenario: Peak can't read steps

- **GIVEN** Health Connect is installed and Peak wasn't allowed to read steps
- **WHEN** Steps opens
- **THEN** it says Peak has no access, with Allow access, which opens Health Connect's permission screen
- **AND** after the person turns it down, the button opens Health Connect's settings instead
- **AND** without Health Connect it offers to get it from Google Play
- **VERIFY** manual (Home shows its connect card instead of the climb then, so a flow can't get there;
  checked by hand with the permission taken away while Steps was open); unit tests `HealthDetailViewModelTest`

#### Scenario: A failed read offers Retry

- **GIVEN** Health Connect fails when Peak reads
- **WHEN** Steps loads
- **THEN** it says Peak couldn't read Health Connect, with Retry, and shows no number
- **AND WHEN** the person taps Retry and the read works, the steps show
- **VERIFY** manual (a flow can't make Health Connect fail); checked by `HealthDetailViewModelTest`

#### Scenario: Switching fast shows only the last choice

- **GIVEN** Steps on Day while Health Connect answers slowly
- **WHEN** the person taps Week and right after it Month, and the week's answer arrives last
- **THEN** Month shows the month's steps, and the week's never show
- **VERIFY** manual (Health Connect answers too fast on the emulator); checked by `HealthDetailViewModelTest`

#### Scenario: Days Peak may not see

- **GIVEN** Peak may read steps but not past data
- **WHEN** the person goes to a period that starts more than 30 days ago
- **THEN** a note says Peak may only see Health Connect's data from 30 days before it was connected, with
  Allow past data
- **AND** with past data allowed, or in a later period, there is no note
- **VERIFY** manual (a flow can't take the permission away; checked by hand after `pm revoke`); unit tests
  `HealthDetailViewModelTest`
