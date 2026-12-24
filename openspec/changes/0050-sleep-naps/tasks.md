# Tasks: 0050 Sleep naps and touch-ups

- [x] 1.1 `SleepRule` with unit tests; one read of sleep for Home and the Sleep screen
- [x] 2.1 Sleep screen: naps on Day and in the lists, time asleep, time in bed; previews, Croatian
- [x] 2.2 Energy legend in Week and Month; softer heart rate bars in dark theme
- [x] 3.1 Existing sleep flows: the number is now the time asleep
- [x] 3.2 Flows the VERIFY lines name
- [x] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-168
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558; report under `.agents/runs/0050-sleep-naps/`

## Notes

- 2026-12-24: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed (632 unit tests).
- 2026-12-24: Flows on emulator-5558 (prodRelease, 53060ab): 101 of 101, folders health-details, shared-ui, smoke,
  local-data, language, nutrition, food and onboarding. Report: `.agents/runs/0050-sleep-naps/report.md` (not
  committed).
- "Only a nap today" checked by hand: Home and Sleep showed yesterday's 7 h 30 min, Today only the nap.

Strings (English, Croatian for review). `detail_sleep_asleep` is gone.

| Key | English | Croatian |
|---|---|---|
| `detail_sleep_in_bed` | Time in bed | Vrijeme u krevetu |
| `detail_sleep_naps` | Naps | Drijemanje |
| `detail_sleep_nap_count` (one / other) | %1$d nap, %2$s / %1$d naps, %2$s | %1$d drijemanje, %2$s / %1$d drijemanja, %2$s (one, few, other) |
| `detail_sleep_note_naps` | Sleep comes from Health Connect, on the day you woke up. Naps don’t count in the averages. A daytime sleep under 3 hours is always a nap. | San dolazi iz Health Connecta i pripada danu buđenja. Drijemanje se ne računa u prosjeke. Dnevni san kraći od 3 sata uvijek je drijemanje. |
