## ADDED Requirements

### Requirement: Closing a changed form asks first

A sheet with something to fill in SHALL ask "Discard changes?" before it closes when what it holds differs from what it
opened with, whether by Back, a tap outside, its handle or Cancel. Keep editing SHALL leave it fully open with
everything entered, and Discard SHALL close it and save nothing. Without a difference it SHALL close straight away.
Values Peak fills in SHALL NOT count as a change, and Save SHALL NOT ask.

#### Scenario: New measurement with a weight typed

- **GIVEN** New measurement open from Progress with weight "94.6" typed
- **WHEN** the person taps Cancel
- **THEN** "Discard changes?" shows with "Your changes aren’t saved yet.", Keep editing and Discard
- **AND WHEN** they tap Keep editing, the sheet is open and the weight reads "94.6"
- **AND WHEN** they pull the handle down, or go Back, it asks again, and Keep editing keeps "94.6"
- **AND WHEN** they tap Discard, the sheet closes and the weight card still reads "94.1 kg"
- **VERIFY** flow `.maestro/shared-ui/form-discard-measurement.yaml`

#### Scenario: A form without changes closes straight away

- **GIVEN** New measurement, Edit profile, Edit goal, a day type, a new meal or a food's amount, just opened
- **WHEN** the person goes Back, pulls the handle down, taps outside or taps Cancel
- **THEN** it closes without a question
- **AND** it does too after they change something and change it back, such as + and − on the step goal
- **VERIFY** flow `.maestro/shared-ui/form-discard-measurement.yaml`, `.maestro/shared-ui/form-discard-profile.yaml`, `.maestro/shared-ui/form-discard-goal.yaml`, `.maestro/shared-ui/form-discard-day-type.yaml`, `.maestro/shared-ui/form-discard-meal.yaml`, `.maestro/shared-ui/form-discard-food.yaml`

#### Scenario: Edit profile and Edit goal with changes

- **GIVEN** Edit profile with the name "Ana" typed, or the step goal raised to 10,500
- **WHEN** the person taps Cancel, pulls the handle down, goes Back or taps outside
- **THEN** it asks, and Keep editing keeps "Ana" or 10,500
- **AND WHEN** they tap Discard, Profile shows no name and 10,000 steps
- **VERIFY** flow `.maestro/shared-ui/form-discard-profile.yaml`, `.maestro/shared-ui/form-discard-goal.yaml`

#### Scenario: A day type, a meal and a food's amount with changes

- **GIVEN** Training's protein raised to 5, a new meal named "Chicken lunch", or a food's amount changed to 110 g
- **WHEN** the person goes Back, pulls the handle down, taps outside or taps Cancel
- **THEN** it asks, and Keep editing keeps what was entered
- **AND WHEN** they tap Discard, Training still has 4 P, there is no saved meal, and nothing is logged
- **VERIFY** flow `.maestro/shared-ui/form-discard-day-type.yaml`, `.maestro/shared-ui/form-discard-meal.yaml`, `.maestro/shared-ui/form-discard-food.yaml`

#### Scenario: Save doesn't ask

- **GIVEN** the step goal raised to 10,500
- **WHEN** the person taps Save
- **THEN** the sheet closes without a question, and Profile shows 10,500 steps
- **VERIFY** flow `.maestro/shared-ui/form-discard-goal.yaml`

#### Scenario: The question survives turning the phone

- **GIVEN** the question over New measurement with weight "94.6"
- **WHEN** the phone is turned, or Android ends Peak in the background and the person comes back
- **THEN** the question still shows, and Keep editing shows the sheet with "94.6"
- **VERIFY** manual (Android ending Peak needs adb; steps and screenshots in the report)

## MODIFIED Requirements

### Requirement: Scrolling a form never closes its sheet

A sheet with something to fill in SHALL stay open, with everything entered, however its content is dragged or flicked.
Only its handle, Cancel, Back and a tap outside SHALL close it, after a question when something was changed.

#### Scenario: A quick swipe down in New measurement

- **GIVEN** New measurement with weight "94.6" typed and its content at the top
- **WHEN** the person swipes down quickly over the fields
- **THEN** the sheet stays open and the weight still reads "94.6"
- **AND WHEN** they swipe up to Save and quickly down again, it does too
- **AND WHEN** they tap Cancel and Discard, it closes
- **VERIFY** flow `.maestro/shared-ui/sheet-scroll-keeps.yaml`

#### Scenario: A quick swipe down in Edit profile

- **GIVEN** Edit profile with the name "Ana" typed
- **WHEN** the person swipes down quickly over the fields
- **THEN** the sheet stays open and the name still reads "Ana"
- **VERIFY** flow `.maestro/shared-ui/sheet-scroll-keeps.yaml`

#### Scenario: A quick swipe down in the other forms

- **GIVEN** something entered in Edit goal, a day type, a saved meal or a food's amount
- **WHEN** the person swipes down quickly over the content
- **THEN** the sheet stays open with what was entered
- **VERIFY** flow `.maestro/shared-ui/sheet-scroll-keeps-forms.yaml`
