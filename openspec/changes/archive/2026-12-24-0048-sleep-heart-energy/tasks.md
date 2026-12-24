# Tasks: 0048 Sleep, heart rate and energy detail

- [x] 1.1 The reports and `HealthDetailRepository`'s reads, with unit tests
- [x] 1.2 `HealthDetailViewModel` opens on Home's day, with unit tests
- [x] 2.1 The three screens, previews and Croatian strings; the placeholder removed
- [x] 3.1 Flows the VERIFY lines name; the placeholder's flow now checks the no-access screen
- [x] 4.1 CHANGELOG.md line under Unreleased (Added), ending with TOM-155
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558; report under `.agents/runs/0048-sleep-heart-energy/`

## Notes

- 2026-12-24: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed (610 unit tests).
- 2026-12-24: Flows on emulator-5558 (prodRelease, b896564), folders health-details, shared-ui, smoke, local-data,
  nutrition, progress: 77 of 78; `log-weight` failed on its own `hideKeyboard` and passed twice after its fix.
  Report: `.agents/runs/0048-sleep-heart-energy/report.md` (not committed).

Strings (English, Croatian for review):

| Key | English | Croatian |
|---|---|---|
| `detail_average` | Average | Prosjek |
| `detail_lowest` | Lowest | Najniže |
| `detail_highest` | Highest | Najviše |
| `detail_days_with_data` | Days with data | Dani s podacima |
| `detail_part` | %1$s · %2$s | %1$s · %2$s |
| `detail_sleep` | Sleep | San |
| `detail_sleep_night` | %1$s → %2$s | %1$s → %2$s |
| `detail_sleep_min_a_night` | min a night | min po noći |
| `detail_average_nights` (one / other) | average of %1$d night with data / average of %1$d nights with data | prosjek %1$d noći s podacima (one, few, other) |
| `detail_sleep_bedtime` | Bedtime | U krevet |
| `detail_sleep_wake` | Woke up | Buđenje |
| `detail_sleep_asleep` | Asleep | Spavanje |
| `detail_sleep_average_bedtime` | Avg. bedtime | Prosj. u krevet |
| `detail_sleep_average_wake` | Avg. wake-up | Prosj. buđenje |
| `detail_sleep_long_nights` | Nights 7 h+ | Noći 7 h+ |
| `detail_sleep_seven_hours` | 7 h | 7 h |
| `detail_sleep_deep` | Deep | Duboki |
| `detail_sleep_light` | Light | Lagani |
| `detail_sleep_rem` | REM | REM |
| `detail_sleep_awake` | Awake | Budno |
| `detail_sleep_stages` | Sleep stages | Faze sna |
| `detail_sleep_chart` | Sleep per night. %1$d of %2$d nights with data were 7 hours or longer. | San po noćima. %1$d od %2$d noći s podacima trajalo je 7 sati ili dulje. |
| `detail_sleep_note` | Sleep comes from Health Connect, on the day you woke up. It shows stages only if the app that recorded it does. | San dolazi iz Health Connecta i pripada danu buđenja. Faze se vide samo ako ih bilježi aplikacija koja ga je zabilježila. |
| `detail_sleep_note_days` | Sleep comes from Health Connect, on the day you woke up. Tap a day to see its stages. | San dolazi iz Health Connecta i pripada danu buđenja. Dodirni dan za faze sna. |
| `detail_heart` | Heart rate | Puls |
| `detail_heart_bpm` | %1$s bpm | %1$s o/min |
| `detail_heart_latest` | latest reading, %1$s | zadnje mjerenje, %1$s |
| `detail_heart_band` | %1$s – %2$s bpm | %1$s – %2$s o/min |
| `detail_heart_chart_hours` | Heart rate by hour, from %1$s to %2$s bpm. | Puls po satima, od %1$s do %2$s o/min. |
| `detail_heart_chart_days` | Heart rate per day, from %1$s to %2$s bpm. | Puls po danima, od %1$s do %2$s o/min. |
| `detail_heart_note` | Heart rate comes from Health Connect. Each bar goes from the hour’s lowest to its highest reading. | Puls dolazi iz Health Connecta. Svaki stupac ide od najnižeg do najvišeg mjerenja u tom satu. |
| `detail_heart_note_days` | Heart rate comes from Health Connect. Each bar goes from the day’s lowest to its highest reading. Tap a day to see its hours. | Puls dolazi iz Health Connecta. Svaki stupac ide od najnižeg do najvišeg mjerenja tog dana. Dodirni dan za prikaz po satima. |
| `detail_energy` | Energy | Energija |
| `detail_energy_kcal` | %1$s kcal | %1$s kcal |
| `detail_energy_kcal_a_day` | kcal a day | kcal na dan |
| `detail_energy_at_rest` | At rest | U mirovanju |
| `detail_energy_active` | Active | Aktivno |
| `detail_energy_active_share` | Active share | Udio aktivnog |
| `detail_energy_active_a_day` | Active a day | Aktivno na dan |
| `detail_energy_highest_day` | Highest day | Najviše u danu |
| `detail_energy_split` | %1$s kcal at rest and %2$s kcal active | %1$s kcal u mirovanju i %2$s kcal aktivno |
| `detail_energy_chart_days` | Calories burned per day. Average %1$s, highest %2$s. | Potrošene kalorije po danima. Prosjek %1$s, najviše %2$s. |
| `detail_energy_estimate` | estimate at rest, today so far | procjena u mirovanju, danas dosad |
| `detail_energy_note` | Burned calories come from Health Connect. Peak doesn’t add them to your food targets. | Potrošene kalorije dolaze iz Health Connecta. Peak ih ne dodaje tvojim ciljevima prehrane. |
| `detail_energy_note_estimate` | No app has recorded energy today, so this is Health Connect’s estimate of what a body burns at rest. | Danas nijedna aplikacija nije zabilježila energiju, pa je ovo procjena Health Connecta koliko tijelo troši u mirovanju. |
