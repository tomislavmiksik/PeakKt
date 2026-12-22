# Tasks: 0025 Nutrition date switcher

## 1. Data and logic

- [ ] 1.1 `NutritionRepository.day(date)` and `loggedDates`; past days without a target show the
      plan's and store it only on a log (`BlockLogDao.observeLoggedDates`);
      `NutritionRepositoryImplTest` covers both
- [ ] 1.2 `NutritionViewModel`: chosen day, today, logged days, `SelectDate`; follows today across
      midnight, a past day stays; `NutritionTodayViewModelTest`
- [ ] 1.3 `AddFoodRoute(date)` and `AddFoodViewModel` log to the given date; unit test

## 2. Screens

- [ ] 2.1 Nutrition: `DateSwitcher` and `MonthCalendarDialog` under the title, past-day wording,
      last meal chip only on today; previews for a past day
- [ ] 2.2 Add food: "Add to <date>" on a past day; preview
- [ ] 2.3 New strings with Croatian (design.md's table)

## 3. Flows

- [ ] 3.1 `.maestro/nutrition/date-past-day.yaml`, `date-log-past-day.yaml`, `date-calendar.yaml`
      and `.maestro/food/add-to-past-day.yaml`; each passes, and fails without the change

## 4. Changelog, checks and verification

- [ ] 4.1 Add a line to CHANGELOG.md under Unreleased, ending with TOM-152
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` pass
- [ ] 4.3 Verify on emulator-5554 (verify-change skill); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-22: Spec written; decisions taken on the agent's recommendation under Tomislav's
  standing instruction.
