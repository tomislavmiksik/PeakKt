# Spec delta: shared-ui

## ADDED Requirements

### Requirement: Tapping outside a field clears focus

Every screen and sheet with text fields SHALL clear a field's focus and hide the keyboard
when the user taps outside any field, button or other control, through one shared behaviour
rather than each screen's own code. A tap on a control SHALL still do only what the control
does.

#### Scenario: Tapping outside Add food's search hides the keyboard

- **GIVEN** Add food is open with the search field focused and the keyboard up
- **WHEN** the user types "chicken" and taps the title "Add food"
- **THEN** the search field is no longer focused and the keyboard is hidden
- **AND** the field still holds "chicken"
- **VERIFY** flow `.maestro/shared-ui/tap-outside-clears-focus.yaml`

#### Scenario: Tapping outside the grams field in the food sheet

- **GIVEN** the food sheet is open on "Chicken, breast, boneless, skinless, raw"
- **WHEN** the user taps the grams field, types 150 and taps the food's name
- **THEN** the grams field is no longer focused and the preview reads "150 g is 168 kcal"
- **VERIFY** flow `.maestro/shared-ui/tap-outside-clears-focus.yaml`

#### Scenario: Tapping outside a field in My regimen

- **GIVEN** My regimen is open
- **WHEN** the user taps the protein block size field and then the screen's title
- **THEN** the field is no longer focused
- **VERIFY** flow `.maestro/shared-ui/tap-outside-clears-focus.yaml`
