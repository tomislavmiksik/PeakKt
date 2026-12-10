# Tasks: 0004 Calmer colours for the calculator's warning

## 1. Block calculator

- [x] 1.1 `CalculatorStep.kt`: the warning becomes a row with an info icon on `surfaceContainerLowest`, text in `onSurface`; the `onboarding-calc-warning` tag stays on the text
- [x] 1.2 `CalculatorUnlikelyPreview` also gets `@PreviewFontScale`, since the notice wraps
- [x] 1.3 `calculator-warning.yaml` still passes; check its screenshot in light and dark

## 2. Checks and verification

- [x] 2.1 `./gradlew testDevDebugUnitTest detekt` pass
- [x] 2.2 Verify on Android (verify-change skill); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).

## Notes

- 2026-12-10: Numbered 0004 because 0003 is the TOM-97 change on its own branch.
- 2026-12-10: `calculator-warning` passed on emulator-5554 in light and dark (run `.agents/runs/20261210-1347-0004/`); screenshots show the neutral notice, no red.
- 2026-12-10: Tomislav approved the look and made muted notices the design-system norm; recorded under Decisions in AGENTS.md.
- 2026-12-10: Verification report: `.agents/runs/20261210-1347-0004/report.md` (17/17 on emulator-5554, 1/1 on emulator-5556).
