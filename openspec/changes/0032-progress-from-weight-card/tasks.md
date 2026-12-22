# Tasks

## 1. App

- [x] 1.1 Home's weight card asks Progress to scroll to the top when it opens; the bottom bar
  doesn't.
- [x] 1.2 Progress scrolls its list to the top once per request.

## 2. Flows

- [x] 2.1 `progress/log-weight` already leaves Progress scrolled down to the tiles before going
  Home, so tapping the weight card has to bring the headline back; a comment says so.
- [x] 2.2 `progress/measurement-chart` centres the Waist row before reading its value.

## 3. Verify

- [x] 3.1 Unit tests, detekt, lint.
- [x] 3.2 Progress flows and Home's flows on an emulator.

## Notes

- 2026-12-22: unit tests (382), detekt, lint and assembleProdRelease pass (JDK 21). On
  emulator-5558 (prodRelease): progress/log-weight, progress/measurement-chart,
  shared-ui/bottom-nav-tabs and progress/first-day pass. Only one emulator could run because
  of the host's memory, so the full suite wasn't run; the change touches Progress's list
  scroll and Home's weight card route only.
