# Ticket

Source: Linear [TOM-117](https://linear.app/tomislav/issue/TOM-117) "UI: Saved meals", as handed to
this lane by the lead on 2026-12-23.

> - Filter chips: All, Training day, Rest day.
> - Meal cards: name, slot, day types, kcal, ingredients, block chips, Log.
> - FAB: New meal.
> - States: default, and empty (illustration "cooking", "Create first meal").
> - Log goes back to Nutrition today with an Undo snackbar.
> - The ticket says to stub the meal editor sheet because it wasn't designed. It is on the canvas now
>   (`MealEditorSheet`), so build it.

The one-tap Quick log chips of TOM-100 and TOM-115 were moved to this ticket on 2026-12-11 (change
0006's ticket.md). They come in change 0043.

Design: canvas "Peak v1", boards `Obroci`, `ObrociEmpty`, `SavedMealsList`, `MealEditorSheet`,
`NutritionQuickLog`, `StanjeSnackbar` and `NutritionFlows`.
