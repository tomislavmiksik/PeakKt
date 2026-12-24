# Tasks: 0047 Steps detail

- [x] 1.1 `DetailPeriod`, `HealthMetric`, the steps reports, and `HealthDetailRepository`, with unit tests
- [x] 1.2 `HealthDetailViewModel`, with unit tests
- [x] 2.1 `PeakTabs` with three segments; the weight history's tile shared as `StatTile`
- [x] 2.2 The detail screen with its chart, tiles and days, previews and Croatian strings; the route
- [x] 3.1 `tools/health-seeder` and `_peak/seed-health.yaml`
- [x] 3.2 Flows the VERIFY lines name
- [x] 4.1 CHANGELOG.md line under Unreleased (Added), ending with TOM-155
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558; report under `.agents/runs/0047-steps-detail/`

## Notes

- 2026-12-24: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed (591 unit tests).
- 2026-12-24: Flows on emulator-5558 (prodRelease, 0fa56fb): 98 of 98, folders health-details, shared-ui, smoke,
  local-data, progress, progress-photos, profile, onboarding, language. Report:
  `.agents/runs/0047-steps-detail/report.md` (not committed).
- 2026-12-24: Health Connect counts steps, distance and calories only from apps it asked about on its own
  permission screen. `pm grant` isn't enough, so the seeder asks there once (`_peak/seed-health.yaml`).

Strings (English, Croatian for review):

| Key | English | Croatian |
|---|---|---|
| `detail_steps` | Steps | Koraci |
| `detail_period_day` | Day | Dan |
| `detail_period_week` | Week | Tjedan |
| `detail_period_month` | Month | Mjesec |
| `detail_earlier` | Earlier | Ranije |
| `detail_later` | Later | Kasnije |
| `detail_week_range` | %1$s · %2$s – %3$s | %1$s · %2$s – %3$s |
| `detail_a_day` | a day | na dan |
| `detail_average_days` (one / other) | average of %1$d day with data / average of %1$d days with data | prosjek %1$d dana s podacima (one, few, other) |
| `detail_average_with_today` | %1$s; today isn’t over | %1$s; današnji još traje |
| `detail_today_so_far` | today so far | danas dosad |
| `detail_so_far` | so far | dosad |
| `detail_info_so_far` | %1$s · so far | %1$s · dosad |
| `detail_total` | Total | Ukupno |
| `detail_best_day` | Best day | Najbolji dan |
| `detail_goal_days` | Goal days | Dani s ciljem |
| `detail_of` | %1$d of %2$d | %1$d od %2$d |
| `detail_distance` | Distance | Udaljenost |
| `detail_of_goal` | Of goal | Od cilja |
| `detail_busiest_hour` | Busiest hour | Najaktivniji sat |
| `detail_days` | Days | Dani |
| `detail_goal` | Goal | Cilj |
| `detail_steps_unit` | steps | koraka |
| `detail_steps_chart_none` | Steps by hour: none | Koraci po satima: nema ih |
| `detail_steps_chart_hours` | Steps by hour. The most in the hour from %1$s: %2$s. | Koraci po satima. Najviše u satu od %1$s: %2$s. |
| `detail_steps_chart_days` | Steps per day. %1$d of %2$d days with data reached %3$s. | Koraci po danima. Cilj od %3$s dosegnut je %1$d od %2$d dana s podacima. |
| `detail_steps_note` | Steps and distance come from Health Connect. | Koraci i udaljenost dolaze iz Health Connecta. |
| `detail_steps_note_days` | Steps and distance come from Health Connect. Tap a day to see its hours. | Koraci i udaljenost dolaze iz Health Connecta. Dodirni dan za prikaz po satima. |
| `detail_empty_day` | No data for this day. | Nema podataka za ovaj dan. |
| `detail_empty_week` | No data for this week. | Nema podataka za ovaj tjedan. |
| `detail_empty_month` | No data for this month. | Nema podataka za ovaj mjesec. |
| `detail_history_note` | Some of these days may be missing. Until you allow past data, Peak only sees Health Connect’s data from 30 days before you connected it. | Neki od ovih dana možda nedostaju. Dok ne dopustiš prošle podatke, Peak iz Health Connecta vidi samo podatke od 30 dana prije povezivanja. |
| `detail_history_allow` | Allow past data | Dopusti prošle podatke |
| `detail_no_access_title` | Peak can’t read this yet | Peak ovo još ne može čitati |
| `detail_no_access_body` | Allow it in Health Connect and it shows up here. Nothing leaves your phone. | Dopusti to u Health Connectu i pojavit će se ovdje. Ništa ne napušta tvoj mobitel. |
| `detail_allow` | Allow access | Dopusti pristup |
| `detail_failed_body` | Peak couldn’t read this just now. Check that Health Connect is working, then try again. | Peak ovo trenutno ne može pročitati. Provjeri radi li Health Connect pa pokušaj ponovno. |
