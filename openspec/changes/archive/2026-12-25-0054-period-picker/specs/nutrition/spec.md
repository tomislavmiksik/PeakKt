## MODIFIED Requirements

### Requirement: Calendar of days with food logged

Tapping Nutrition's date SHALL open the shared month calendar without period chips, with days that have
anything logged (foods or the buttons' blocks) as filled circles, past days without as empty
circles, and future days greyed out and not pickable. Picking a day SHALL show it.

#### Scenario: The calendar marks logged days and picks a day

- **GIVEN** a Training day with +1 Protein logged today and nothing logged yesterday
- **WHEN** the person taps the date
- **THEN** the calendar shows no period chips, today chosen, yesterday not marked logged,
  tomorrow (when in this month) disabled, and ▶ to next month disabled
- **AND WHEN** they tap yesterday, the calendar closes and the date reads "Yesterday"
- **AND WHEN** they tap +1 on Protein and open the calendar again, yesterday is marked logged
- **VERIFY** flow `.maestro/nutrition/date-calendar.yaml`
