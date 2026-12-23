# Tasks: 0036 Flow profile/coming-soon scrolls its rows clear of the bottom bar

- [x] 1.1 Reproduce the failure, and check that a person can scroll both rows clear
- [x] 1.2 Centre both rows in the flow
- [x] 1.3 Changelog line
- [x] 1.4 The flow at least 5 times in a row, and the profile folder, on emulator-5558

## Notes
- 2026-12-23: reproduced on emulator-5558 by dragging Profile until the backup row just peeks out
  above the bottom bar. The old scroll stops there, with "Coming soon" hidden; the centred one
  goes on until the row is clear. The licenses row did the same, so it is centred too. Untouched,
  the old flow passed 3 of 3, so the failure needs a first swipe that barely moves the list.
- 2026-12-23: both rows scroll fully clear of the bottom bar, so this is not an app bug.
- 2026-12-23: the flow passed 8 times in a row on emulator-5558 (prodRelease). Profile folder: 11
  of 11, `overview` on a rerun, because the emulator itself crashed during its first run. No unit
  tests, lint or detekt: no code changed. Report: `.agents/runs/0036-steady-coming-soon-flow/report.md`.
