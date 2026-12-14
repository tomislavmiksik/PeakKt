# Tasks: NNNN Title of the change

<!-- Groups follow the commit order (implement-change skill): data, screens, flows, then the
     changelog and checks. Leave out a group the change doesn't need. -->

## 1. Data and logic

- [ ] 1.1 <Smallest first step, naming the file; its unit tests pass>

## 2. Screens

- [ ] 2.1 <The screen or component, with its previews; how to check it>
- [ ] 2.2 Add test IDs for the elements the flows use

## 3. Flows

- [ ] 3.1 Write the flows the scenarios' VERIFY lines name; each passes, and fails without the change

## 4. Changelog, checks and verification

- [ ] 4.1 Add a line to CHANGELOG.md under Unreleased, for the people who use the app, ending with the ticket ID
- [ ] 4.2 Run the project's checks (typecheck and lint); they pass
- [ ] 4.3 Verify on each platform the app ships on (verify-change skill); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- <YYYY-MM-DD: anything the next person or agent needs to know>
