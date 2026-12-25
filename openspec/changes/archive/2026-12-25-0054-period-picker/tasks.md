# Tasks: 0054 One date and period picker

- [x] 1.1 `Period` and `PeriodSelection` in place of `DetailPeriod`, `ChartRange` and `HistoryRange`; unit tests
- [x] 1.2 The view models on `SelectPeriod`, the measurements card's period, the sheet's day; unit tests
- [x] 2.1 `PeriodPicker`, the dialog with chips and `DayPicker`, on Progress and New measurement; previews
- [x] 2.2 The histories, the detail screens, Nutrition and the photo sheet; previews
- [x] 3.1 The existing flows open the dialog for the chips and pick an entry's day in the sheet (own commit)
- [x] 3.2 New flows the VERIFY lines name
- [x] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-165
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558 and the manual scenarios; report under `.agents/runs/0054-period-picker/`

## Notes

- 2026-12-24: strings, for Tomislav's review. New: `common_period_last_half_name` "last 6 months" / "zadnjih 6 mjeseci"
  (TalkBack's name for 6M). Now shared under `common_period_*` and `common_change_date`: the texts of the old chips,
  the detail screens' periods and arrows, and "Change the date", unchanged. Removed as doubles: `measurement_today`,
  `progress_range_dates`, `common_calendar_mode_day`.
- 2026-12-24: the lead's two changes after the first screenshots: the line above the weight chart no longer repeats
  the period, and the period's band is an outline, because logged days nearly vanished on the filled one in dark theme.
- 2026-12-24: the bar on the detail screens stays in sight while the rest scrolls, as on the other screens.
- 2026-12-25: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed.
- 2026-12-25: flows ran once for this change and 0055 together, on 0055's build (it contains this one): 201 of 201 on
  emulator-5558, prodRelease; see 0055's notes.
- By hand on emulator-5558: the dialog open while the phone is turned; `am kill` on Weight history (1Y ending yesterday)
  and on Sleep (a week): both came back on the same period. Light and dark theme, and Croatian at font size 2.0, where
  Raspon goes to a second line. TalkBack itself wasn't run.
- Not changed: Progress forgets its period when Android ends the app in the background, as before. A period that ends
  before the first weigh-in says "No weigh-ins yet", as an earlier day on Progress did.
