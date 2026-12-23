## ADDED Requirements

### Requirement: Calculating blocks from calories on My regimen

My regimen SHALL offer "Calculate blocks from calories" under the day types. It SHALL open the block
calculator with Training's and Rest's saved blocks exactly as they are, titled "Your training day
now" or "Your rest day now" until that day is changed. Typing calories SHALL suggest new blocks, and
every block SHALL still be settable by hand. Save SHALL store Training and Rest from today and return
to My regimen; own day types and past days SHALL keep their blocks.

#### Scenario: The calculator opens with the blocks as they are, and new calories suggest others

- **GIVEN** Training set by hand on My regimen to 6 / 5 / 5 blocks (~1900 kcal, which the calculator
  would split into 5 / 6 / 6)
- **WHEN** the person taps "Calculate blocks from calories"
- **THEN** the calculator shows "Your training day now", 6 / 5 / 5 blocks and 1900 kcal, without
  "Step 4 of 4" and "Manual"
- **AND WHEN** they type 2020, it shows "Suggestion for a training day" and 5 / 6 / 6 blocks
- **AND** Rest day still shows "Your rest day now" and 4 / 4 / 4
- **VERIFY** flow `.maestro/regimen/calculator-save.yaml`

#### Scenario: Save changes Training from today, leaves Refeed alone, and Undo puts it back

- **GIVEN** the same, with an own day type Refeed at 4 / 8 / 2, and 2020 kcal typed for Training
- **WHEN** the person taps Save
- **THEN** My regimen shows Training at "5 P", "6 C", "6 F", Rest at "4 P", "4 C", "4 F" and Refeed
  at "~1770 kcal", and a snackbar says "New blocks apply from today"
- **AND** after Undo, Training shows "6 P", "5 C" and "5 F" again
- **AND** when saved again, Nutrition today counts to 5 protein, 6 carb and 6 fat blocks
- **VERIFY** flow `.maestro/regimen/calculator-save.yaml`

#### Scenario: Leaving without Save changes nothing

- **GIVEN** Training at 4 / 5 / 5 blocks and the calculator open from My regimen
- **WHEN** the person types 2500 and taps the back arrow
- **THEN** My regimen shows Training at "4 P", "5 C", "5 F" and no snackbar
- **AND** the calculator, opened again, shows "Your training day now" with 1700 kcal
- **AND** Save without a change returns to My regimen without a snackbar
- **VERIFY** flow `.maestro/regimen/calculator-cancel.yaml`

#### Scenario: In Calories and macros the calculator shows grams

- **GIVEN** Training at 4 / 5 / 5 blocks of 25 / 30 / 10 g, and Tracking set to Calories and macros
- **WHEN** the person taps "Calculate targets from calories" and then + on carbs
- **THEN** the tiles show "100 g" protein, "150 g" and then "180 g" carbs, and "50 g" fat, with no
  block counts
- **AND** after Save, the card shows "180 g C" and the snackbar says "New targets apply from today"
- **VERIFY** flow `.maestro/regimen/calculator-macros.yaml`

#### Scenario: Without saved blocks, the calculator starts from the goal

- **GIVEN** onboarding finished through Manual with the sample person and Maintain (2730 kcal a day),
  so Training and Rest are "Not set"
- **WHEN** the person opens the calculator from My regimen
- **THEN** it shows "Suggestion for a training day" and 2730 kcal
- **AND** after Save, both day types have blocks and the snackbar has no Undo
- **VERIFY** flow `.maestro/regimen/calculator-not-set.yaml`

#### Scenario: Past days keep their targets, and what was typed survives a restart

- **GIVEN** yesterday's stored target 7 / 5 / 2, and calories typed in the calculator
- **WHEN** Android stops Peak in the background and it is opened again, and then Save is tapped
- **THEN** the typed calories were still there
- **AND** yesterday's target is still 7 / 5 / 2 and today's is the new one
- **VERIFY** manual (unit tests `RegimenRepositoryImplTest` and `CalculatorViewModelTest`: Maestro
  can't move the date or stop the app in the background)
