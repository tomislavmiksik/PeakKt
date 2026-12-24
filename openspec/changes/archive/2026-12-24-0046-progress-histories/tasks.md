# Tasks: 0046 Weight and measurement history

- [x] 1.1 `WeightHistory` and its ViewModel, with unit tests
- [x] 1.2 `MeasurementRepository.deleteLength` and Undo for it; the measurement history's ViewModel
- [x] 2.1 Both screens, with previews and Croatian strings
- [x] 2.2 The buttons on Progress's cards, and the routes
- [x] 3.1 Flows the VERIFY lines name
- [x] 4.1 CHANGELOG.md line under Unreleased (Added), ending with TOM-113
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558: the whole suite; report under `.agents/runs/0046-progress-histories/`

## Notes

- 2026-12-24: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed (567 unit
  tests).
- 2026-12-24: Flows on emulator-5558 (prodRelease, ad4f4cd): the whole suite, 175 of 175. Not run: the two
  `health-connect-missing` flows, which need the Android 13 emulator. Report:
  `.agents/runs/0046-progress-histories/report.md` (not committed).
- 2026-12-24: `_peak/log-weight.yaml` and `_peak/log-lengths.yaml` no longer use `hideKeyboard`: its Back
  sometimes closed the sheet with the keyboard and failed flows at random.

Strings (English, Croatian for review):

| Key | English | Croatian |
|---|---|---|
| `history_open_weight` | Weight history | Povijest težine |
| `history_open_measurements` | Measurement history | Povijest mjera |
| `history_since` | %1$s since %2$s | %1$s od %2$s |
| `history_pace` | Average pace | Prosječni tempo |
| `history_pace_value` | %1$s %%/wk | %1$s %%/tj. |
| `history_goal_date` | At this pace | Ovim tempom |
| `history_weeks` | Weeks | Tjedni |
| `history_week` | Week %1$d | %1$d. tjedan |
| `history_week_info` | %1$s · %2$s – %3$s | %1$s · %2$s – %3$s |
| `history_week_show` | Show weigh-ins | Prikaži vaganja |
| `history_week_hide` | Hide weigh-ins | Sakrij vaganja |
| `history_waist_where` | At the navel, relaxed | U visini pupka, opušteno |
| `history_range_half` | 6M | 6M |
| `history_range_empty` | No entries in this range. | Nema unosa u ovom razdoblju. |
| `history_part_empty` | No entries for this body part yet. | Još nema unosa za ovaj dio tijela. |
| `history_entries` | Entries | Unosi |
| `history_first_entry` | first entry | prvi unos |
| `history_edit` | Change or delete | Promijeni ili izbriši |
| `history_edit_title` | %1$s, %2$s | %1$s, %2$s |
| `history_entry_deleted` | Measurement deleted | Mjerenje izbrisano |
| `history_measure_note` | Measure every 2 weeks, in the morning, at the same spot. Tap an entry to change or delete it. | Mjeri se svaka 2 tjedna, ujutro, na istom mjestu. Dodirni unos da ga promijeniš ili izbrišeš. |
