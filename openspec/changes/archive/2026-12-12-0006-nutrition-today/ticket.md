# Ticket

Source: Linear TOM-100 (https://linear.app/tomislav/issue/TOM-100/nutrition-screen-block-counters-for-today)
and TOM-115 (https://linear.app/tomislav/issue/TOM-115/ui-nutrition-today-blocks-quick-log-logged-list-undo),
taken together as step 1 of the Nutrition MVP order agreed in chat by Tomislav, 2026-12-11.
TOM-100's quick log, food search and target settings items moved to TOM-117, TOM-116 and
TOM-118 (comment on TOM-100, 2026-12-11).

## TOM-100: Nutrition screen: block counters for today

New tab in the bottom nav, next to Progress.

- [ ] Three counters (P / C / F) with +/− and a "X left" display
- [ ] Half blocks (0.5)
- [ ] One-tap quick log from `SavedMeal`
- [ ] Search by `Food`: pick a food and grams, and the app converts it to blocks
- [ ] Estimated kcal and protein for the day (secondary, blocks are primary)
- [ ] Target settings for training and rest days (default 7/5/2 and 6/4/3)

## TOM-115: UI: Nutrition today (blocks, quick log, logged list, undo)

UI for TOM-100. Design: canvas pages "Nutrition" (Nutrition · today), "Nutrition · features" and "States and dialogs" (first day, Log + Undo).

### Components

* **Header** with My regimen icon.
* **Day chips:** day type and last-meal time. States: training, rest, windowClosed.
* **Blocks today:** one row per macro with pips, count/target, "x to go / Goal reached / x over goal", and −, +½, +1. Over-goal pips turn error red. States: today, firstDay, afterLog, over.
* **Quick log:** saved-meal chips, All meals. States: default, empty.
* **Logged today:** entries with block chips. States: default, empty (illustration "breakfast", Log first meal).
* **FAB:** Add food.

### CTA states

Any log (+/−, quick log, add food) shows a snackbar "Logged: … " with Undo.

### Done when

* Block size and targets come from the day type in settings; logs are stored in grams.
