---
name: write-change-spec
description: Turns a ticket, bug report or feature request into an OpenSpec change (openspec/changes/NNNN-slug/ with the ticket, a proposal, spec scenarios that are the acceptance criteria, and a task list) before any code is written, and puts the decisions the developer has to make (new permissions, libraries and services such as push notifications or crash reporting, stored data, anything that affects store review or cost) in front of them with options and a recommendation. Use when starting work on a ticket, when someone asks for a feature or a fix, or when a pull request has no acceptance criteria.
license: Proprietary, internal use only
metadata:
  kit: mobile-agent-kit
  kit-version: "0.7.0"
---

# Write a change spec

Turn a ticket into an OpenSpec change, `openspec/changes/NNNN-slug/`, so that anyone,
person or agent, can implement and verify it without having to ask what was meant.

[OpenSpec](https://github.com/Fission-AI/OpenSpec) is a format for specs and a
command-line tool that checks them. The kit's schema, installed in
`openspec/schemas/mobile-agent-kit/`, sets which files a change has. The scenarios in a
change's specs are its acceptance criteria: the developer agrees to them, a Maestro flow
checks each one, and the verification report has a row for each.

## Inputs

- The ticket: pasted text, a markdown file, or a tracker link you can open.
- The app: `AGENTS.md`, the specs of what the app does now (`openspec/specs/`), changes
  in progress (`openspec/changes/`), the code of the screens the ticket touches, and the
  flows in `.maestro/`.

## Run OpenSpec

Run OpenSpec with the command in the kit settings at the top of the kit's block in
`AGENTS.md`. Below, `openspec …` stands for that whole command. It is one of these:

- `OPENSPEC_TELEMETRY=0 npx --no-install openspec`, in JavaScript projects, where
  OpenSpec is a dev dependency. `--no-install` makes npx fail instead of downloading
  the `openspec` package from the npm registry, which is a different project.
- `OPENSPEC_TELEMETRY=0 npx --yes @fission-ai/openspec@<exact version>`, in other
  projects (Gradle, Xcode). npx fetches that exact version once and caches it; nothing
  is added to the project.

`OPENSPEC_TELEMETRY=0` stops OpenSpec sending usage data. Never run a bare
`npx openspec`.

- `openspec --version` fails? OpenSpec needs Node 22.20 or later (`node --version`).
  In a JavaScript project, install it: `npm install --save-dev @fission-ai/openspec@^2.3`.
- No `openspec/schemas/mobile-agent-kit/`? The kit isn't installed in this project. Say
  so and stop.

## Steps

Announce each step with a stage line, `[write-change-spec 2/6] Reading the screens the
ticket touches` (the kit's rules, "Say where you are, and check in").

1. **Get the ticket text.** If all you have is a link you can't open, ask for the text.
2. **Understand the current behaviour.** Find the screens, API calls and flows the
   ticket touches, and the test IDs that already exist. `openspec list --specs` lists
   the app's capabilities (one per feature); read the ones the ticket touches with
   `openspec show <capability> --type spec`.

   **Check in early** if the ticket can be read two ways, leaves out what happens in an
   error or empty case, or asks for something you can't see or build yet (a design you
   can't open, data no API returns). Ask those questions now, together, each with the
   reading you recommend, before writing files that depend on the answers. A clear
   ticket needs no questions here.

   **Size it for one review.** One change becomes one pull request, which a person
   should review in one sitting. A ticket that needs new stored data or a new data layer
   *and* a new screen, touches several features, or needs more than about eight
   scenarios is usually two or three changes that merge in order: for example the data
   layer with its unit tests first, then the screen with its flows. Propose the split,
   with what each change delivers on its own, in the same check-in. Each change then
   gets its own number, and the later ones say in `proposal.md` which change they build
   on. Never fold a second ticket into a change.
3. **Create the change.** Its name is the next free four-digit number plus two to four
   lowercase words from the ticket title. Count archived changes too; their folder
   names start with a date. The first command prints the highest change so far (nothing
   means this is `0001`):

   ```sh
   ls openspec/changes openspec/changes/archive | sed -E 's/^[0-9]{4}-[0-9]{2}-[0-9]{2}-//' | grep -E '^[0-9]{4}-' | sort | tail -1
   openspec new change 0003-edit-item-notes --schema mobile-agent-kit
   ```

4. **Write the files in order:** `ticket.md`, `proposal.md`, the specs, `design.md` if
   needed, then `tasks.md`. Before each one, run
   `openspec instructions <ticket|proposal|specs|design|tasks> --change <name>`. It
   prints the template, the format rules and where the file goes.
   - `ticket.md`: the ticket word for word, under a line naming its source.
   - `proposal.md`: user-visible behaviour, not code. Choices the developer has to make
     go under *Decisions* (see below); small choices with an obvious default go under
     *Assumptions*; anything else that blocks you goes under *Open Questions*. List
     the capabilities the change adds or changes, one per feature of the app, named like
     its folders (`items` for `src/features/items/` and `.maestro/items/`).
   - `specs/<capability>/spec.md` for each capability: requirements and their
     scenarios, following the rules below. The verification report is built from them,
     so keep the format.
   - `design.md` only if the change adds a screen, changes navigation, adds API calls,
     changes stored data, or involves a decision someone may later question.
   - `tasks.md`: small, ordered steps, each finishable in one sitting, grouped in the
     order the commits go in (data and logic, screens, flows), and ending with the
     changelog line, the checks and the verification.

   A change that alters no behaviour (a refactor, a dependency update) has no specs:
   add `skip_specs: true` to its `.openspec.yaml` instead of inventing a requirement.
5. **Check the change.** `openspec validate <name> --strict` passes, and every scenario
   has a VERIFY line. These two counts match:

   ```sh
   grep -rh '^#### Scenario:' openspec/changes/<name>/specs | wc -l
   grep -rh '^- \*\*VERIFY\*\*' openspec/changes/<name>/specs | wc -l
   ```

6. **Check in with the developer.** Show them, in one message: the scenarios (names and
   THEN lines), the decisions with your recommendations, the assumptions you made, and
   the open questions. Ask them to confirm or change each, and wait for their answers
   before implementing. Then set `Status: agreed` in `proposal.md`. In a non-interactive run
   (CI, batch jobs), don't wait: leave `Status: draft` and write every assumption down.

## Decisions the developer makes

The developer decides; your job is to make the decision easy for someone who knows web
or backend development but not mobile. Ask only where the answer matters. When there is
an obvious default (the library the project already uses, the platform's standard
pattern), use it and list it under *Assumptions*.

Put these in front of the developer, each with two or three options:

- **A new permission** (camera, photos, location, notifications, contacts, microphone,
  Bluetooth). Say what the user will see (the system prompt and its wording), what the
  stores require (the iOS usage description, the Android manifest entry, Google Play's
  declaration forms for sensitive permissions), and whether there is a way without the
  permission, such as the system photo picker.
- **A new library or service:** push notifications, crash reporting and logging (for
  example Sentry), analytics, maps, payments, sign-in providers. Say what it costs,
  which account it needs, whether it contains native code (Expo apps then need a
  development build instead of Expo Go), and what it means for the stores' privacy
  forms. Check what the project already uses first, and prefer that.
- **Data kept on the device,** offline behaviour, and what happens on conflicts.
- **Anything touching app identifiers, signing, store listings or release settings.**
- **Product behaviour the ticket leaves open,** where the platforms have conventions
  (confirmations, navigation, gestures).

Write each one in `proposal.md` like this:

```markdown
### Which crash reporting service?

- Options: Sentry (free tier, needs an account, native code); none for now.
- Recommended: Sentry, because the app goes to testers next month and crashes on
  devices are otherwise invisible.
- Means: a development build instead of Expo Go; a line in the privacy forms of both
  stores.
- Decided: open
```

When the developer answers, replace `open` with the choice, who made it and the date.
If the answer goes against a rule in the project's `AGENTS.md` (outside the kit's
block), add a task to change that rule in the same change, so a later session follows
the decision instead of undoing it.

In a non-interactive run, leave decisions `open` and don't implement anything that
depends on them, with one exception: an option that is what the app already does, such
as an API call it already makes. If switching to another option later would change
neither the scenarios nor the data the app stores, build that one and write
`Decided: open (built with <option>)`. The developer can still choose another. New
permissions, libraries, services and identifiers are never what the app already does,
so work that needs them waits.

## Writing scenarios

A requirement says what the app does, in one or two sentences with SHALL or MUST. Its
scenarios are the acceptance criteria:

```markdown
### Requirement: Quantity stepper

The item screen SHALL show the item's quantity between a − and a + button, and SHALL
save each change as soon as it is tapped.

#### Scenario: Tapping + raises the quantity and saves it

- **GIVEN** an item "Cable ties" with quantity 3
- **WHEN** the user opens it and taps +
- **THEN** the quantity shows 4
- **AND** it still shows 4 after going back and opening the item again
- **VERIFY** flow `.maestro/items/quantity-increase.yaml`
```

- **Observable on a device.** Describe what the user sees or can do. Not "the API is
  called", but "the new quantity shows, and is still there after reopening the item".
- **GIVEN / WHEN / THEN with concrete data:** "an item 'Cable ties' with quantity 3".
- **Cover more than the happy path:** validation and errors (empty input, server error),
  empty states, and every case the ticket mentions explicitly.
- **Every platform the app ships on.** The kit settings in `AGENTS.md` list them. With
  two platforms, a scenario holds on both by default; when the behaviour really
  differs, say which platform in the scenario's name and its GIVEN line. An app on one
  platform never mentions the other.
- **Say where the right values come from.** A scenario with numbers or lists names its
  test data ("the seed has 3 items low on stock", or "the count the API returns for
  low-stock items"), so its flow can check the values and not just the screen.
- **Every scenario ends with a VERIFY line** naming the flow file or files that will
  check it, even if they don't exist yet, or `manual (<reason>)` for things an emulator
  or simulator can't check: camera, Bluetooth, push notifications, haptics,
  performance. Offline behaviour can be checked on the Android emulator, but not on iOS
  simulators (in an Android-only app, the VERIFY line names just the flow):

  ```markdown
  - **VERIFY** flow `.maestro/items/offline-banner.yaml` on Android; manual on iOS (simulators have no airplane mode)
  ```
- **Keep scenario names unique within a spec, and stable** once a person has agreed to
  them: flows and reports refer to scenarios by name. Add scenarios instead of renaming.
- **Changing what the app already does:** copy the whole requirement from
  `openspec/specs/<capability>/spec.md`, every scenario and VERIFY line included, under
  `## MODIFIED Requirements`, then edit it. A partial copy loses the rest when the
  change is archived.
- **Two to six scenarios is typical.** More than about eight usually means the change
  should be split into several changes.

Flow paths follow `.maestro/<feature>/<what-it-checks>.yaml`, for example
`.maestro/items/quantity-increase.yaml`.

## Done when

- [ ] The change has `ticket.md`, `proposal.md`, a spec for each capability the proposal
      lists (or `skip_specs: true`) and `tasks.md`, plus `design.md` if it needs one.
- [ ] `openspec validate <name> --strict` passes.
- [ ] Every scenario is observable on a device and ends with a VERIFY line.
- [ ] Every decision is decided. Otherwise the work that depends on it is left out, or
      built with what the app already does and marked `built with`.
- [ ] Open questions are answered, or explicitly parked with a person's agreement.
- [ ] A person agreed to the scenarios (interactive), or every assumption is written
      down (non-interactive).
- [ ] The change fits one review, or the developer agreed to a split into several changes.
