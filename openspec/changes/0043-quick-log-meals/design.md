# Design: 0043 Quick log meals

- `NutritionViewModel` reads `SavedMealRepository.meals` into `NutritionState.meals` (null until read, or
  when the read fails). `NutritionState.quickMeals` keeps those for the shown day's type.
- A tap runs `NutritionRepository.logMeal(state.date, meal)` and shows 0042's `ShowMealLogged`, so Undo is
  the same code.
- `QuickLogCard` gets a `LazyRow` of outlined chips: name on one line, amounts under it from 0042's
  `macroAmounts`. TalkBack reads "Log Chicken lunch".
- Test IDs: `nutrition-quicklog-meal-<id>` with `-name` and `-amount`; `nutrition-quicklog-no-match`.
