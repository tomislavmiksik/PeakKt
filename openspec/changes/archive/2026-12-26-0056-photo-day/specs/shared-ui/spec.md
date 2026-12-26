## ADDED Requirements

### Requirement: Scrolling a form never closes its sheet

A sheet with something to fill in SHALL stay open, with everything entered, however its content is dragged or flicked.
Its handle, Cancel, Back and a tap outside SHALL still close it.

#### Scenario: A quick swipe down in New measurement

- **GIVEN** New measurement with weight "94.6" typed and its content at the top
- **WHEN** the person swipes down quickly over the fields
- **THEN** the sheet stays open and the weight still reads "94.6"
- **AND WHEN** they swipe up to Save and quickly down again, it does too
- **AND WHEN** they tap Cancel, it closes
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
