# Tasks: 0060 Forms ask before closing when something was changed

- [ ] 1.1 `isChanged` on the six forms' states, and the day New measurement opened on in its saved state; unit tests
- [ ] 2.1 `ConfirmDialog` shared by Delete and Discard, `FormSheet`, the four strings with Croatian, previews
- [ ] 2.2 The six sheets on `FormSheet`
- [ ] 3.1 Existing flows that cancel a changed form answer the question, in their own commit
- [ ] 3.2 New flows, one per form
- [ ] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-173
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [ ] 4.3 Flows on emulator-5558; by hand rotation, Android ending Peak, the back gesture; report under
  `.agents/runs/0060-forms-ask-before-closing/`

## Notes

- 2026-12-26: strings, for Tomislav's review:

  | Key | English | Croatian |
  |---|---|---|
  | `common_discard_title` | Discard changes? | Odbaciti promjene? |
  | `common_discard_body` | Your changes aren’t saved yet. | Promjene još nisu spremljene. |
  | `common_discard` | Discard | Odbaci |
  | `common_keep_editing` | Keep editing | Nastavi uređivati |
