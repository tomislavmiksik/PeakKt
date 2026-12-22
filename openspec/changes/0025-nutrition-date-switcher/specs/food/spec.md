# Spec delta: food

## MODIFIED Requirements

### Requirement: Adding a food to today

Add SHALL log the food's exact grams with its kcal (the food's kcal per 100 g × grams) and
its protein, carb and fat grams to today, or to the day Nutrition shows when opened from it,
return to Nutrition and show "Added: <name> · <grams> g" with Undo, which removes that entry.

#### Scenario: Adding chicken counts its blocks and kcal today

- **GIVEN** a Training day in Blocks with nothing logged
- **WHEN** the user opens Add food, picks "Chicken, breast, boneless, skinless, raw", taps
  "2 P · 222 g" and "Add to today"
- **THEN** Nutrition today shows the snackbar "Added: Chicken, breast, boneless, skinless,
  raw · 222 g"
- **AND** Protein shows "2 / 4" and "2 to go", Fat "0.4 / 5", and the kcal line
  "249 / 1670 kcal · 50 g protein"
- **AND** Logged today shows the food with "222 g" and "2 P · 0.4 F"
- **AND** Home's card shows Protein "2 / 4"
- **VERIFY** flow `.maestro/food/add-to-today.yaml`

#### Scenario: Undo removes the added food

- **GIVEN** a Training day where +1 Protein was tapped
- **WHEN** the user adds 222 g of "Chicken, breast, boneless, skinless, raw" and taps Undo
  in the snackbar
- **THEN** Protein shows "1 / 4", the kcal line "115 / 1670 kcal · 25 g protein", and Logged
  today shows only "Added with buttons"
- **VERIFY** flow `.maestro/food/add-undo.yaml`

#### Scenario: Adding in Calories and macros counts grams and kcal

- **GIVEN** a Training day in Calories and macros (helper `.maestro/_peak/use-macros.yaml`)
  with nothing logged
- **WHEN** the user opens "Chicken, breast, boneless, skinless, raw", types "200" and taps
  "Add to today"
- **THEN** Protein shows "45 / 100 g" and "55 g to go", and the kcal line "224 / 1700 kcal"
  and "1476 kcal to go"
- **AND** Logged today shows the food with "200 g" and "45 g P · 4 g F"
- **AND** (pending decision F8) the sheet showed no "1 P = …" chip and no block shortcuts,
  and its preview showed Protein "45 g" without blocks
- **VERIFY** flow `.maestro/food/add-macros.yaml`

#### Scenario: Adding a food to a past day

- **GIVEN** a Training day in Blocks with nothing logged, Nutrition on yesterday
- **WHEN** the user opens Add food, picks "Chicken, breast, boneless, skinless, raw", taps
  "2 P · 222 g" and the button, which reads "Add to" and yesterday's short date
- **THEN** Nutrition still shows "Yesterday", with the snackbar "Added: Chicken, breast,
  boneless, skinless, raw · 222 g", Protein "2 / 4", and the food with "222 g" in
  the logged card
- **AND WHEN** they go to today, Protein shows "0 / 4" and the logged card "Nothing logged yet"
- **VERIFY** flow `.maestro/food/add-to-past-day.yaml`
