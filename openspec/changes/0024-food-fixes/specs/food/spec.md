# Spec delta: food

## ADDED Requirements

### Requirement: Search as you type

Add food SHALL search on every change of the typed text, without waiting for typing to
pause, and SHALL show the results of the latest text: a search for older text that finishes
later SHALL never replace them.

#### Scenario: The list follows the latest text at once

- **GIVEN** Add food is open, in English
- **WHEN** the user types "chicken breast raw", clears the field and types "bananas raw"
- **THEN** the list shows "Bananas, raw" and not "Chicken, breast, boneless, skinless, raw"
- **AND** an older search finishing after a newer one never replaces the newer list (checked
  by the unit test `AddFoodViewModelTest` with a search that answers late: a flow can't time
  two searches)
- **VERIFY** flow `.maestro/food/search-instant.yaml`

### Requirement: Product photo on the food sheet

The food sheet SHALL show the product's photo beside its name for an Open Food Facts product
that has one, and SHALL look as it does without a photo for USDA and own foods, products
without a photo, when offline, and when the photo fails to load.

#### Scenario: An Open Food Facts product shows its photo

- **GIVEN** Add food is open, online
- **WHEN** the user types "skyr natur" and taps "Skyr natur" (z bregov, barcode
  3850108031454, a product with a photo on Open Food Facts)
- **THEN** the sheet shows the product's photo beside "Skyr natur"
- **VERIFY** flow `.maestro/food/sheet-photo.yaml` (needs the emulator online; blocked while
  the emulator's DNS is broken)

#### Scenario: Offline, and for USDA foods, the sheet has no photo

- **GIVEN** the emulator in airplane mode and Add food open
- **WHEN** the user types 3850108031454
- **THEN** the sheet opens on "Skyr natur" with its values and no photo
- **AND** after closing it and picking "Chicken, breast, boneless, skinless, raw", that sheet
  has no photo either
- **VERIFY** flow `.maestro/food/sheet-photo-offline.yaml`

### Requirement: Add food's chips and keyboard

Add food's source chips SHALL have the theme's spacing around their labels, and with the
keyboard up Add food's content SHALL end right on top of the keyboard, without the bottom
bar's height between them.

#### Scenario: The list sits on the keyboard

- **GIVEN** Add food is open with the keyboard up, in English
- **WHEN** the user types "chicken"
- **THEN** the list's last visible row ends at the keyboard's top edge, with no empty band
  between them
- **VERIFY** manual (a flow can't measure positions: `.maestro/food/keyboard-gap.yaml` takes
  the screenshot the report judges)

#### Scenario: The source chips have room around their labels

- **GIVEN** Add food is open
- **WHEN** the user looks at the chips All, USDA and Open Food Facts
- **THEN** each label has 16 dp of chip on either side, the same as the screen's edge
  spacing
- **VERIFY** manual (a flow can't measure padding: the previews and the screenshot of
  `.maestro/food/keyboard-gap.yaml` show it)
