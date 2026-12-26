# Design: 0060 Forms ask before closing when something was changed

## Screens and States

One question over any of the six forms: `discard-title`, `discard-body`, `discard-confirm` (Discard) and
`discard-cancel` (Keep editing). It is the dialog Delete uses, with other words, in the theme's normal colours.

## Navigation

Back closes the keyboard first, then asks. Back on the question goes back to the form.

## Data and API

`MeasurementDraft` keeps `openedOn`, also in its saved state, so a day picked before Android ended Peak still counts.

## Technical Choices

- `FormSheet` (`ui/base/KeepSheetOpen.kt`) wraps `ModalBottomSheet` for the six forms, which all set it up the same way.
  It takes `isChanged` and hands its content a close function for Cancel.
- The sheet's own `confirmValueChange` refuses to hide a changed form. A drag then settles back open by itself, and a
  tap outside doesn't move the sheet. The alternative, letting it hide and showing it again, makes it blink away.
- Back has its own handler while there are changes: the sheet's would leave it shrunk after a refused back gesture.
- Each form's state says `isChanged`, compared with what it opened with, so it can be unit tested.

## Risks

- `confirmValueChange` is also asked in the middle of a drag, so the question can show before the finger is lifted.
- Material may drop the parameter in a later version; only `FormSheet` would change.
