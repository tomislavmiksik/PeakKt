# 0042 Saved meals

Ticket: [ticket.md](ticket.md) (TOM-117, first of two changes; 0043 adds the Quick log chips)
Status: agreed (scenarios and decisions taken by the agent under Tomislav's standing instruction
(2026-12-22))

## Why

People eat the same meals again and again, and today each food in them has to be searched and
weighed in every time. A saved meal logs all of its foods with one tap.

## What Changes

- Nutrition's Quick log card gets "All meals", which opens a new Saved meals screen.
- Saved meals lists each meal with its name, when it's eaten, day types, kcal, foods and blocks (or
  grams in Calories and macros). Chips show all meals, or those for a Training or a Rest day.
- Log adds every food of the meal to the day Nutrition shows and goes back there, with "Logged: …"
  and Undo.
- "New meal", or a tap on a card, opens the meal editor: name, when, day types, foods with their
  grams, the whole meal's total, Save and Delete. Add food in it opens the food search, with
  barcodes and Open Food Facts as usual.
- With no meals yet, the screen says what saved meals are for and offers "Create first meal".

## Out of Scope

- The meal chips on Nutrition's Quick log card (change 0043, same ticket).
- Meals in the CSV export and the Peak import (open, see below).
- A meal as one row in Logged today: its foods are logged as foods, and the log has no meals
  (change 0016, F5).
- Quick adds of protein, carbs or fat as part of a meal: the data allows them, the board has none.
- Reordering foods in a meal, copying a meal, sorting meals.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `nutrition`: the Saved meals screen, the editor, logging a meal; what a saved meal stores.
- `food`: Add food can pick a food for a meal instead of logging it.

## Impact

- Screens: new Saved meals screen with the editor sheet; Nutrition's Quick log card; Add food when
  opened from the editor.
- API: none.
- Data on the device: `peak_database` version 13: `saved_meal` gains when it's eaten and its day
  types, `saved_meal_item` gains kcal. The tables are there since version 5, unused until now.
- Permissions, libraries and services: none new.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### Slot and day types, which the editor board doesn't have

The cards show "Breakfast · both day types", and the chips filter by day type, but the editor board
has no field for either.

- Options: 1) leave them out of the cards; 2) a list of fixed slots; 3) a free text field and two
  day type chips in the editor.
- Decided: 3. The boards' slots are "Breakfast", "Afternoon", "16:30" and "Last meal", which no fixed
  list covers. "When" is optional. Both day types are on for a new meal. With neither on, the meal
  shows only under All and the card says nothing about day types (for own types such as Refeed).

### What a meal keeps when its food changes or is deleted

- Options: 1) work the numbers out from the food each time; 2) keep the numbers the meal was saved with.
- Decided: 2, as change 0005 decided for the grams (a copy, like the food log), now with kcal too. A
  food whose values change later changes a meal only when its grams are changed or it's added again.
  A deleted food leaves its meals and stays in the log (decided in 0005; Peak can't delete foods yet).

### Which day Log logs to

- Decided: the day Nutrition shows, as Add food does (TOM-152). On a past day Saved meals says
  "Logs to Mon, Dec 21" under the title, and Log returns to that day.

### Undo

- Decided: removes exactly the entries that tap added, by their IDs, even if the same meal or food was
  logged before. One removed by hand in between is skipped.

### The way in

- Decided: "All meals" on the Quick log card, as the boards show. The card's text stays until 0043.

### Export, import and backup

- Android's backup covers meals already: they are in `peak_database`, which is backed up whole.
- Decided: the CSV export and Peak import leave meals out. They need a new file format, a preview and
  rules for clashes, which is a change of its own. Open for Tomislav.

## Assumptions

- kcal shows without "~", as stored kcal does everywhere since 0016 (the board writes "~380 kcal").
- Meals are sorted by name in the phone's language. The board shows no order rule.
- The empty state has no illustration: there is no "cooking" one in the app, the illustration style is
  undecided, and the app's other empty states (Progress, Activity) are text only.
- "no fat" on the board's Pre-workout card is left out: nothing says when it should show.
- Delete is muted and asks first, as deleting a day type does (the board has it in red).
- Tapping a food's grams opens a small dialog to change them (1 to 2000 g, as in Add food).
- Save is off without a name or without a food. Names are up to 60 characters, "When" up to 30.
- Closing the editor without Save drops the changes, as the app's other sheets do.
- A card shows up to three lines of foods; the editor shows all of them.
- Strings in English and Croatian.

## Open Questions

- Should the CSV export and import cover saved meals?
- The illustration for the empty state, once the style is decided.
