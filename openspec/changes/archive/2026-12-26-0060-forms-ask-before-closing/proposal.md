# 0060 Forms ask before closing when something was changed

Ticket: [ticket.md](ticket.md) (TOM-173)
Status: agreed (the ticket; the rest decided by the agent under Tomislav's standing instruction (2026-12-22))

## Why

A tap beside a form, Back, or a pull on its handle closes it at once, and everything typed in it is gone.

## What Changes

- Closing a form with changes asks "Discard changes?" with Keep editing and Discard. That goes for Back, a tap outside,
  the handle and Cancel.
- Keep editing leaves the form fully open with everything entered. Discard closes it and nothing is saved.
- A form without changes closes straight away, as now. Typing something and undoing it is no change.
- It holds for New measurement (also from Log weight), Edit profile, Edit goal, a day type, a saved meal and a food's
  amount.
- While New measurement, a meal or a food is being saved, its form can't be closed.

## Out of Scope

- The other places with something to fill in, which aren't sheets: the dialogs for one measurement in Measurement
  history, a food's grams in the meal editor, the last meal time, Units, Tracking and Language, and the full screens
  About you, Your goal, the calculator and My regimen's block sizes (saved when the field is left). The person can lose
  one value there at most in a dialog; whether they should ask too is Tomislav's call.
- The sheets without a form (Add photo, a photo, "Why this number?", the blocks offer, the day type picker).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `shared-ui`: closing a changed form asks first; scrolling a form, whose Cancel now asks.
- `progress`, `profile`, `regimen`: the scenarios that cancel a changed form go through the question.

## Impact

- Screens: the six sheets, through one shared sheet.
- Data on the device: the open New measurement also remembers the day it opened on. No migration.
- Four new strings. No permissions, libraries or services.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### Does picking another day in New measurement count as a change?

- Options: 1) yes; 2) only numbers and photos.
- Decided: 1. A change is anything that differs from how the form opened, and one rule is easier to trust.

### What does a tap outside the question, or Back on it, do?

- Options: 1) keep editing; 2) discard.
- Decided: 1, the answer that loses nothing.

### Can a form be closed while it is being saved?

- Options: 1) no; 2) ask; 3) close, as a food's amount did.
- Decided: 1. It takes a moment, and asking to discard something that is being saved would be wrong. New measurement
  and the meal editor already ignored Cancel then.

## Assumptions

- A photo still being copied counts as picked.
- Texts: title "Discard changes?", body "Your changes aren’t saved yet.", buttons "Keep editing" and "Discard".
- A changed form gives up the shrinking preview of Android's back gesture, because the gesture doesn't close it. An
  unchanged one keeps it.
