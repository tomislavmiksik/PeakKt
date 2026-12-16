# Tasks: 0008 Welcome without the dots

## 2. Screens

- [x] 2.1 Remove the dots and Skip from Welcome; the button reads "Get started" (`OnboardingScreen.kt`, `strings.xml`); the Welcome preview shows it

## 3. Flows

- [x] 3.1 Update `.maestro/onboarding/welcome-to-step-one.yaml`: "Get started", no "Skip"; it passes, and fails without the change

## 4. Changelog, checks and verification

- [x] 4.1 Add a line to CHANGELOG.md under Unreleased, for the people who use the app, ending with the ticket ID
- [x] 4.2 Run the project's checks (`./gradlew testDevDebugUnitTest detekt`); they pass
- [x] 4.3 Verify on Android (verify-change skill); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-16: The scenario keeps its name ("…and Next opens step 1") because flows and reports refer to it by name; the button it calls Next now reads "Get started".
- 2026-12-16: Verified, 11/11 onboarding flows passed. Report: `.agents/runs/20261216-1639-0008-welcome-without-dots/report.md` (not committed).
