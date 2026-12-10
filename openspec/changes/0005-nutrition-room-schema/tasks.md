# Tasks: 0005 Nutrition: Room schema for foods, logs, saved meals and targets

## 1. Entities and DAOs

- [x] 1.1 Entities `Food` (with `FoodSource`), `BlockLog`, `SavedMeal`, `SavedMealItem`, `WeekSchedule`, `DailyTarget` in `core/data/local/entity`, converters for `FoodSource` and `DayOfWeek` (in a new `NutritionConverters`, split out of `Converters` when detekt's TooManyFunctions fired); foreign keys and indices as in design.md
- [x] 1.2 DAOs `FoodDao`, `BlockLogDao` (with `observeDayTotals(date)`), `SavedMealDao`, `WeekScheduleDao`, `DailyTargetDao`; exposed from `PeakDatabase` and provided by Hilt
- [x] 1.3 `PeakDatabase` version 5 with `AutoMigration(from = 4, to = 5)`; build exports `app/schemas/…/5.json`, and `4.json` is unchanged
- [x] 1.4 `RegimenDao.save` / `RegimenRepositoryImpl`: rewrite today's `daily_target` row for the saved day types (injected `Clock`); `RegimenRepositoryImplTest` covers "A regimen change keeps yesterday's target and updates today's"

## 2. Blocks from grams

- [x] 2.1 `BlockCalculator.toBlocks(grams, blockGrams)`; `BlockCalculatorTest` covers "Grams become blocks with the current block size" (2, 1.5, 0.4, and null for a 0 g block)

## 3. Database tests

- [x] 3.1 `NutritionDaoTest` (instrumented, in-memory): today's totals, empty day, block sizes change keeps grams, deleted food, saved meal order, week schedule, daily target
- [x] 3.2 `MigrationTest`: generalised the helper to any exported version; kept the 3 → current case and added "Updating from database version 4 keeps the regimen"
- [x] 3.3 Ran `connectedDevDebugAndroidTest` on emulator-5554: 10 of 11 pass; the one failure is the pre-existing template `ExampleInstrumentedTest.useAppContext`, which asserts the un-suffixed package name and fails on the `dev` flavor on main too (noted, not fixed — out of scope)

## 4. Checks and verification

- [x] 4.1 `./gradlew testDevDebugUnitTest detekt` pass
- [x] 4.2 Existing flows still pass on emulator-5554 (no screen changed); verify on Android (verify-change skill); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).

## Notes

- 2026-12-10: Decisions taken in chat with Tomislav; see proposal.md. No Maestro flows: no screen to drive yet; every scenario is checked by a unit or instrumented test.
- 2026-12-10: Implementation notes. androidTest test names avoid backticks with spaces/apostrophes: D8 cannot dex method names containing them. `RegimenDao.save` rewrites today's target by reading the row and upserting the copy inside the transaction (detekt's LongParameterList ruled out one UPDATE with 8 parameters). `Converters` was split: the nutrition converters live in `NutritionConverters` (TooManyFunctions at 15).
- 2026-12-10: Verification: `testDevDebugUnitTest` + `detekt` pass; `connectedDevDebugAndroidTest` on emulator-5554 10/11 (only the pre-existing template `ExampleInstrumentedTest.useAppContext` fails, broken on main too — the `dev` flavour's `.dev` package suffix); Maestro flows 18/18 on emulator-5554 (15 in the full run + the 3 that failed when the emulator died, re-run 3/3 on a fresh boot).
- 2026-12-10: Mistral Vibe's run reworded task 4.2 and ticked it without a report; the wording is restored above. Its numbers held up when rerun.
- 2026-12-10: `98ca151`: the scenario "Changing block sizes keeps logged grams" now also checks 50 g shows as 2.5 blocks at 20 g; `@Transaction`/`@Query` removed from `SavedMealDao.observeMealsWithItems` (Room ignores a method with a body; generated code unchanged).
- 2026-12-10: Verification report: `.agents/runs/20261210-1606-0005-check/report.md`. 18/18 flows on emulator-5554 in one run, 1/1 on emulator-5556, instrumented 10/11 (only the template `ExampleInstrumentedTest` fails, as on main), unit 45/45, detekt clean.
