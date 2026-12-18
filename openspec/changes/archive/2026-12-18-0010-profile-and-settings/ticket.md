# Ticket

Source: https://linear.app/tomislav/issue/TOM-114/ui-profile-and-settings (TOM-114, read 2026-12-18)

**UI: Profile and settings**

Build Profile and wire the Home avatar to it (today it's a TODO in HomeScreen). Design: canvas page **"Profile"**. It has everything, top to bottom: full screens, sheets and dialogs, CTA states, CTA flows, components.

## Sections

* **Header card:** avatar, name, height, weight, goal, edit.
* **Goals:** steps, cardio, goal weight.
* **Nutrition:** My regimen, Tracking (blocks or kcal and macros).
* **Data:** Health Connect status (states: connected, notConnected with inline Connect), Google Drive backup switch, Units, Language.
* **About:** version (with build), Privacy policy and Terms of use (placeholder links for now), Send feedback (email intent), Data sources and licenses.

## Sheets and dialogs

Edit profile, Edit goal, Tracking, Units and Language. All are designed.

## Done when

* Every value reads from and writes to user settings.
* Height (and the header's weight) prefill from Health Connect when available (`HeightRecord`, `WeightRecord`), labelled "From Health Connect". Saving Edit profile writes height back to Health Connect. Name, birth year and sex stay in Peak.
* Edit sheets and choice dialogs work, with their save and validation states (sub-issue).
* The backup row shows the "off" state until Google Drive backup is built (sub-issue, later).

---

Sub-issue, folded into this change only if Decision 3 in proposal.md says so.

Source: TOM-133 (Linear, sub-issue of TOM-114, read 2026-12-18)

**Profile: save and validation states for edit sheets**

States for the Edit profile and Edit goal sheets and the choice dialogs. Design: canvas page "Profile", section "CTA states".

Saves are local (Room / settings) and instant, so there is no loading state.

- [ ] **Invalid input:** inline error under the field, Save disabled until valid (screen "Edit profile · invalid value"). Ranges: height 100–250 cm, birth year so age is 13–100.
- [ ] **Success:** sheet closes, snackbar "Profile saved" with Undo (screen "Profile · Edit profile · saved"). Goal and dialog changes use the same snackbar.
- [ ] Undo restores the previous values.
- [ ] Steppers and choice dialogs can't produce an invalid value, so they have no error state.
