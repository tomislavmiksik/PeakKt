# Design: 0068 Weekly weight advice for Maintain and Gain

## Screens and States

The banner of change 0034 with its button from TOM-125, unchanged but for the texts. New test IDs on the text:
`progress-advice-<steady|gaining-on-pace|losing-weight|gaining-weight|gaining-slowly|gaining-fast>`.

## Data and API

- `WeightAdvisor` (core/domain) picks the rules by goal. Lose keeps its code and its unit tests as they are. Maintain and
  Gain share the averages, the 14-day hold, `carbChange` and `oneCarbLess` with its floor.
- `WeightAdvice` gets a case for each new verdict, and says itself which change it suggests.
- The new suggestions are the two the calculator already explains (a carb block more on training days, one less on rest
  days), so `CalculatorRoute` and the calculator stay as they are.
- Nothing is stored.

## Technical Choices

- Half a pace and a quarter of it are compared in whole hundredths by multiplying, never dividing, so no limit moves by
  rounding twice.

## Risks

- Weight goes up and down with water. "Consider", and two weeks in a row, keep it a suggestion.
