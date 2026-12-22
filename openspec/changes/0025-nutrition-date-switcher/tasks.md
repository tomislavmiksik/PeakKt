# Tasks: 0025 Nutrition date switcher

## 1. Data and logic

- [x] 1.1 `NutritionRepository.day(date)` and `loggedDates`; past days without a target show the
      plan's and store it only on a log (`BlockLogDao.observeLoggedDates`);
      `NutritionRepositoryImplTest` covers both
- [x] 1.2 `NutritionViewModel`: chosen day, today, logged days, `SelectDate`; follows today across
      midnight, a past day stays; `NutritionTodayViewModelTest`
- [x] 1.3 `AddFoodRoute(date)` and `AddFoodViewModel` log to the given date; unit test

## 2. Screens

- [x] 2.1 Nutrition: `DateSwitcher` and `MonthCalendarDialog` under the title, past-day wording,
      last meal chip only on today; previews for a past day
- [x] 2.2 Add food: "Add to <date>" on a past day; preview
- [x] 2.3 New strings with Croatian (design.md's table)

## 3. Flows

- [x] 3.1 `.maestro/nutrition/date-past-day.yaml`, `date-log-past-day.yaml`, `date-calendar.yaml`
      and `.maestro/food/add-to-past-day.yaml`; each passes, and fails without the change

## 4. Changelog, checks and verification

- [x] 4.1 Add a line to CHANGELOG.md under Unreleased, ending with TOM-152
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` pass
- [x] 4.3 Verify on emulator-5554 (verify-change skill); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-22: Spec written; decisions taken on the agent's recommendation under Tomislav's
  standing instruction.
- 2026-12-22: Flows' text checks look inside the tagged element (Compose puts a button's text
  and the calendar's "Logged" label on a child node), so they use `containsDescendants`.
- 2026-12-22: `croatian-dates` checks the header date on Home: Nutrition's date moved into the
  switcher (separate test commit).
- 2026-12-22: Verified on emulator-5558: 106 of 106 flows at 3bcb5f7; checks and affected flows
  rerun after rebasing onto TOM-150's merge. Report:
  `.agents/runs/0025-nutrition-date-switcher/report.md` (not committed; run folders stay local).
