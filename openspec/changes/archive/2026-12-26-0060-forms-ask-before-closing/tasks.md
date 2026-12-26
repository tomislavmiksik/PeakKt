# Tasks: 0060 Forms ask before closing when something was changed

- [x] 1.1 `isChanged` on the six forms' states, and the day New measurement opened on in its saved state; unit tests
- [x] 2.1 `ConfirmDialog` shared by Delete and Discard, `FormSheet`, the four strings with Croatian, previews
- [x] 2.2 The six sheets on `FormSheet`
- [x] 3.1 Existing flows that cancel a changed form answer the question, in their own commit
- [x] 3.2 New flows, one per form
- [x] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-173
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558; by hand rotation, Android ending Peak, the back gesture; report under
  `.agents/runs/0060-forms-ask-before-closing/`

## Notes

- 2026-12-26: strings, for Tomislav's review:

  | Key | English | Croatian |
  |---|---|---|
  | `common_discard_title` | Discard changes? | Odbaciti promjene? |
  | `common_discard_body` | Your changes aren’t saved yet. | Promjene još nisu spremljene. |
  | `common_discard` | Discard | Odbaci |
  | `common_keep_editing` | Keep editing | Nastavi uređivati |

- 2026-12-26: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed.
- 2026-12-26: flows on emulator-5558, prodRelease: 210 of 210 passed on their latest run, every folder but
  health-details, which opens no form. Ten needed a rerun: nine because Maestro granted Health Connect to the test-only
  seeder instead of Peak, and `overview` also because it still expected version 1.0.0.
- By hand: rotation, `am kill`, the back gesture, Back with the keyboard open, dark, Croatian at font size 2.0. TalkBack
  wasn't run. Report: `.agents/runs/0060-forms-ask-before-closing/report.md` (not committed).
