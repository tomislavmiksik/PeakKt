# Spec delta: food

## ADDED Requirements

### Requirement: Add food's corners

Add food's source chips and the food sheet's block shortcut chips SHALL be pills with fully
rounded ends, and Add food's notice cards SHALL use the theme's `large` corners (16 dp).

#### Scenario: Chips are pills and notices have large corners

- **GIVEN** Add food open with the emulator in airplane mode, in Blocks
- **WHEN** the user types 3850999000010, then clears it, types "chicken breast raw" and picks
  "Chicken, breast, boneless, skinless, raw"
- **THEN** the offline notice has 16 dp corners, the chips All, USDA and Open Food Facts have
  fully rounded ends, and so do the sheet's "½ P", "1 P" and "2 P" shortcuts
- **VERIFY** manual (a flow can't read shapes: `.maestro/food/corners.yaml` takes the
  screenshots the report judges, alongside the previews)
