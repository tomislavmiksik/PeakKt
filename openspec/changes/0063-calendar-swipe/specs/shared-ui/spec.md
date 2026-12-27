## ADDED Requirements

### Requirement: Changing the month in the calendar

In the month calendar, swiping left on the month SHALL show the next month and swiping right the previous one, with the
month following the finger. The arrows SHALL do the same. Neither SHALL go past the current month, pick a day, or change
the days already chosen for a range. The dialog SHALL keep its height from month to month, and the month shown SHALL
survive turning the phone.

#### Scenario: Swiping to another month

- **GIVEN** the calendar open on the current month
- **WHEN** the person swipes right on the month
- **THEN** it shows the previous month, the dialog stays open and the next arrow is on
- **AND WHEN** they swipe left twice, it shows the current month and stops there, with the next arrow off
- **AND WHEN** they tap the previous arrow and turn the phone, it still shows the previous month
- **AND WHEN** they tap the 15th there, the dialog closes and the period ends on that day
- **VERIFY** flow `.maestro/progress/calendar-swipe.yaml`

#### Scenario: A range across two months by swiping

- **GIVEN** the calendar open with Range chosen
- **WHEN** the person swipes to the previous month, taps the 20th and swipes back
- **THEN** the 20th is still the chosen first day
- **AND WHEN** they tap the 1st of the current month and Apply, the period runs from the 20th to the 1st
- **VERIFY** flow `.maestro/progress/calendar-swipe-range.yaml`

#### Scenario: Every month takes the same room

- **GIVEN** months of four, five and six weeks
- **WHEN** the calendar shows them
- **THEN** each has six rows, with all its days in them
- **VERIFY** unit test `CalendarMonthsTest`
