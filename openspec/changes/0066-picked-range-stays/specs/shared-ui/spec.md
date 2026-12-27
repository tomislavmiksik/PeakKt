## MODIFIED Requirements

### Requirement: Date bar

Every screen that shows a day or a period SHALL have the same date bar: an arrow back, the day or period in words,
and an arrow forward. The arrows SHALL move by one whole period. The arrow forward SHALL be off when the period
reaches today, and both SHALL be off for All. When the day turns, a period that ended today SHALL move along to the
new day, and days picked by hand SHALL stay. TalkBack SHALL read the arrows, the days and the kind of period.

#### Scenario: Stepping through days

- **GIVEN** Nutrition on today
- **WHEN** the person taps the arrow back twice
- **THEN** the date reads the weekday and date of two days ago, and the arrow forward is on
- **AND WHEN** they tap the arrow forward twice, it reads "Today" and that arrow is off
- **VERIFY** flow `.maestro/nutrition/date-past-day.yaml`

#### Scenario: Stepping through whole periods

- **GIVEN** Progress on 1M, ending today
- **WHEN** the person taps the arrow back
- **THEN** the period ends a month ago and the arrow forward is on
- **AND WHEN** they tap the arrow forward, the period ends today and that arrow is off
- **AND** on All both arrows are off
- **VERIFY** flow `.maestro/progress/period-arrows.yaml`

#### Scenario: Only days picked by hand stay when the day turns

- **GIVEN** any screen with the date bar, on a period that ends today
- **WHEN** the screen reads the new day after midnight
- **THEN** a day, a week, a month, 1M, 3M, 6M, 1Y or All ends on the new day
- **AND** a range picked by hand keeps its first and last day
- **VERIFY** manual (a flow can't change the phone's date); checked by `PeriodSelectionTest` for every period
