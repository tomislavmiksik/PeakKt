# Design: 0025 Nutrition date switcher

## Data

No new tables, columns or migration.

- `NutritionRepository.day(date)`: the day's `NutritionDay`, the same read `today` does for
  today. `today` becomes "today's date, then `day(date)`" so midnight still moves it.
- `day(date)` for a date with no stored target and a regimen:
  - today: stores the plan's target on first read, as now;
  - a past date: emits the plan's target (`DayTypePlanner` with the week's stored days and the
    first-use date) without storing it.
- `adjustButtons` and `addFood` on a date with no stored target first insert the plan's target
  (`insertIfAbsent`), in the same transaction, so the day's numbers freeze once it has a log.
  `setDayType` already upserts the target.
- `NutritionRepository.loggedDates`: `SELECT DISTINCT date FROM block_log`, the calendar's filled
  days. Any entry counts: foods and the buttons' entry.

## Nutrition

- `NutritionState` gains `today` and `loggedDays`; `date` is the chosen day.
- The ViewModel keeps the chosen day as `null` while following today: it reads
  `repository.today` then, and `repository.day(date)` for a past day (`flatMapLatest`, so a
  switch cancels the previous read). Picking today goes back to `null`.
- `isToday` picks the wording: `nutrition_blocks_title` or `nutrition_blocks_title_day`, and the
  same for macros, logged, the day type sheet, the moved training notice and the error.
- The screen puts `ScreenHeader` (no date subtitle) and `DateSwitcher` (tag `nutrition`) above
  the list, as Progress does, and opens `MonthCalendarDialog` without `onSelectRange`.

## Add food

- `AddFoodRoute` gains `date: Long?` (epoch day; null = today). Nutrition passes its chosen day
  when it isn't today; Home passes nothing.
- `AddFoodViewModel` reads block sizes from `day(date)` and logs to that date. The button reads
  "Add to today", or "Add to %1$s" with the short date on a past day.

## New strings (EN / HR)

| Key | English | Croatian |
|---|---|---|
| `nutrition_blocks_title_day` | Blocks | Blokovi |
| `nutrition_macros_title_day` | Macros | Makronutrijenti |
| `nutrition_logged_title_day` | Logged | Upisano |
| `nutrition_day_picker_title_day` | This day is… | Ovaj dan je… |
| `nutrition_day_chip_action_day` | choose this day's day type | odaberi vrstu ovog dana |
| `nutrition_moved_notice_day` | %1$s's training moved to this day | Trening je premješten na ovaj dan (bio je: %1$s) |
| `nutrition_error_day` | Couldn't load this day's blocks. | Blokove ovog dana nije moguće učitati. |
| `add_food_add_day` | Add to %1$s | Dodaj za %1$s |
