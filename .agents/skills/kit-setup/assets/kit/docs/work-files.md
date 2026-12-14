# Work files

Work is written down as plain markdown files in the app's repository. Agents read and
update them, so any agent tool can pick up where another left off, and people can review
them in pull requests.

Changes use [OpenSpec](https://github.com/Fission-AI/OpenSpec): a format for specs, and a
command-line tool that creates, checks and archives changes. Each app has it as a dev
dependency (`@fission-ai/openspec`). The kit's schema, `mobile-agent-kit`, sets which
files a change has and how to write them. The kit's skills drive OpenSpec; OpenSpec's
own agent skills and slash commands aren't installed.

```
product/                       new apps and rewrites
  discovery.md                 users, platforms, backend, constraints
  current-behaviour.md         rewrites: what the existing app does
  spec.md                      user stories with scenarios: the first brief
  plan.md                      technical plan
openspec/
  config.yaml                  says which schema new changes use (the project's file)
  schemas/mobile-agent-kit/    the kit's schema and templates (installed by the kit)
  specs/items/spec.md          what the app does now, one spec per capability
  changes/
    0001-quantity-stepper/     one change (one pull request)
      .openspec.yaml           the schema this change uses, and the date it was created
      ticket.md                the ticket, copied word for word, with its source
      proposal.md              why, what, the capabilities it touches, the developer's decisions
      specs/items/spec.md      requirements and scenarios: the acceptance criteria
      design.md                optional: screens, data, API, technical choices
      tasks.md                 the shared task list for this change
    archive/                   finished changes, such as 2026-12-03-0001-quantity-stepper/
.maestro/                      end-to-end flows (see testing.md)
.agents/runs/                  verification runs: report, screenshots, logs (not committed)
```

## Commands

Run OpenSpec from the app's folder with the command in the kit settings at the top of
the kit's block in `AGENTS.md`. The installer picks it, and it always sets
`OPENSPEC_TELEMETRY=0`, so OpenSpec sends no usage data:

- **JavaScript projects** (with `package.json`) have OpenSpec as a dev dependency and
  run `OPENSPEC_TELEMETRY=0 npx --no-install openspec <command>`. `--no-install` makes
  npx fail if it isn't installed, instead of downloading the `openspec` package from
  the npm registry, which is a different project.
- **Other projects** (Gradle, Xcode) run one exact version without adding it to the
  project: `OPENSPEC_TELEMETRY=0 npx --yes @fission-ai/openspec@<version> <command>`.
  The kit keeps that version in one place, `OPENSPEC_VERSION` in `scripts/install`.

Both need Node.js 22.20 or later. Below, `openspec` stands for the command. The skills
say when to use each one.

| Command | What it does |
|---|---|
| `new change 0003-edit-item-notes --schema mobile-agent-kit` | Creates the change folder |
| `instructions <ticket\|proposal\|specs\|design\|tasks> --change <name>` | Prints a file's template, its format rules and where it goes |
| `status --change <name>` | Shows which files the change has, and which come next |
| `validate <name> --strict` | Checks the format of the change's specs |
| `show <name> --type change --json --deltas-only` | Lists the change's requirements and scenarios as JSON |
| `list --specs`, then `show <capability> --type spec` | Lists the app's capabilities, then shows one capability's spec |
| `archive <name> --yes` | Merges the change's specs into `openspec/specs/` and moves the change to `archive/` |

## Numbering and names

Changes are numbered `0001`, `0002` and so on, followed by a short slug of lowercase
words joined by hyphens: `0007-edit-item-notes`. Use the next free number, counting
archived changes too; their folder names start with the date they were archived. The
number is the change's ID in reports, branch names and commit messages.

Capabilities are the app's features, named like its folders: `items` for
`src/features/items/` and `.maestro/items/`.

## ticket.md

The ticket as written, so the change is self-contained even if the tracker changes
later.

```markdown
# Ticket

Source: https://tracker.example.com/INV-1 (or: evals/tasks/INV-1/ticket.md)

<ticket text, copied word for word>
```

## proposal.md

```markdown
# 0001 Quantity stepper

Ticket: [ticket.md](ticket.md)
Status: draft | agreed

## Why
## What Changes          user-visible behaviour, one bullet per change
## Out of Scope
## Capabilities          new and modified capabilities; each gets a spec in specs/
## Impact                screens, API endpoints, data on the device, permissions, libraries
## Decisions             choices the developer makes (see below)
## Assumptions           small choices with an obvious default, for a person to check
## Open Questions        anything else that blocks the work
```

`Status: agreed` means the developer has agreed to the scenarios. Archiving marks the
change done.

### Decisions

The developer makes these decisions; the agent prepares them. Each decision is a
question with two or three options, the agent's recommendation, and what it means for
the app:

- the permissions and the prompts users see;
- store review and the stores' privacy forms;
- cost and accounts;
- whether a development build is needed;
- effort.

```markdown
### Which crash reporting service?

- Options: Sentry (free tier, needs an account, adds native code); none for now.
- Recommended: Sentry, because the app is about to reach testers and crashes on their
  phones are otherwise invisible.
- Means: a development build instead of Expo Go; a line in the privacy forms of both
  stores (crash data).
- Decided: open
```

When the developer has answered, `Decided:` records the answer and the date, for example
`Decided: Sentry (2026-12-03)`. Nothing that depends on an open decision gets built.
A non-interactive run makes one exception: an option that is what the app already does
can be built while the decision stays open, if switching later changes neither the
scenarios nor the data the app stores. It is written `Decided: open (built with <option>)`.
Typical decisions:

- new permissions;
- libraries with native code;
- services such as push notifications, crash reporting or analytics;
- data stored on the device or offline behaviour;
- app identifiers, signing and store settings;
- product behaviour the ticket leaves open.

Obvious choices aren't decisions. Use what the project already has, or the platform's
standard way, and list it under *Assumptions*.

## `specs/<capability>/spec.md`

One file per capability the change adds or changes. Requirements say what the app does;
their scenarios are the acceptance criteria. Scenarios are observable on a device and
written so a Maestro flow can check them. The verification report has one row per
scenario, and agents find the flows through the VERIFY lines, so keep to the format:

```markdown
# Spec delta: items

## Purpose

Lets people see the stock items, open one, and change its details and quantity.

## ADDED Requirements

### Requirement: Quantity stepper

The item screen SHALL show the item's quantity between a − and a + button, and SHALL
save each change as soon as it is tapped.

#### Scenario: Tapping + raises the quantity and saves it

- **GIVEN** an item "Cable ties" with quantity 3
- **WHEN** the user opens it and taps +
- **THEN** the quantity shows 4
- **AND** it still shows 4 after going back and opening the item again
- **VERIFY** flow `.maestro/items/quantity-increase.yaml`

#### Scenario: The − button can't take the quantity below zero

- **GIVEN** an item "Zip bags" with quantity 0
- **WHEN** the user opens it
- **THEN** the − button is disabled
- **VERIFY** flow `.maestro/items/quantity-floor.yaml`

#### Scenario: A short vibration confirms each change

- **GIVEN** an item "Cable ties" with quantity 3
- **WHEN** the user taps +
- **THEN** the phone vibrates briefly
- **VERIFY** manual (simulators have no haptics; check on a phone)
```

Format rules:

- `### Requirement: <name>`, then one or two sentences with SHALL or MUST.
- `#### Scenario: <name>` with exactly four `#`. Scenario names are unique within a spec,
  because flows name the scenario they check.
- Bullets in this order: `**GIVEN**`, `**WHEN**`, `**THEN**`, any `**AND**`, and last
  `**VERIFY**`. VERIFY lists one or more flow files in backticks, or `manual (<reason>)`,
  or both, such as `flow … on Android; manual on iOS (<reason>)`. A scenario without a
  VERIFY line shows as "not run" in the report, and under *Needs attention*.
- Every platform in the kit settings by default. In an app that ships on both, a scenario
  for one platform says so in its name and its GIVEN line.
- One flow may cover several scenarios, and one scenario may need several flows.
- Sections: `## ADDED Requirements` for new behaviour; `## MODIFIED Requirements` with
  the whole requirement copied from `openspec/specs/` and edited; `## REMOVED
  Requirements` with `**Reason**:` and `**Migration**:`; `## RENAMED Requirements`. A new
  capability starts with `## Purpose`.

`openspec validate <name> --strict` checks the format, but not the VERIFY lines; the
`write-change-spec` skill counts those.

## design.md (optional)

Write one when a change adds a screen, changes navigation, adds API calls, changes the
data model, or involves a decision someone might later question. Cover screens and their
states (loading, empty, error, success), navigation, data and API, the technical choices
with the alternatives considered, and risks.

## tasks.md

The shared task list for the change. Whoever works on the change ticks items off and
adds notes, so the next person or agent knows where things stand. OpenSpec tracks only
the checkbox lines; the last two sections have none. The groups follow the order the
commits go in (data and logic, screens, flows, then the changelog and checks), so each
group ends in one or a few commits of one part.

```markdown
# Tasks: 0001 Quantity stepper

## 1. Data and logic

- [x] 1.1 Add `updateItem()` to the items API client, with its unit test

## 2. Screens

- [ ] 2.1 Add + and − buttons with test IDs `item-qty-increase` and `item-qty-decrease`, with previews

## 3. Flows

- [ ] 3.1 Write the flows the scenarios' VERIFY lines name; each fails without the change

## 4. Changelog, checks and verification

- [ ] 4.1 Add "Change an item's quantity with + and − (INV-12)" to CHANGELOG.md under Unreleased, Added
- [ ] 4.2 Typecheck and lint
- [ ] 4.3 Verify on Android and iOS; link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request.
- The pull request lists the commits by part as a reading guide.

## Notes

- 2026-12-02: the API returns 409 if the item was deleted meanwhile; shown as an error toast.
```

## Archive

Before the change's pull request opens, `openspec archive <name> --yes` merges its specs
into `openspec/specs/` and moves the folder to `openspec/changes/archive/<date>-<name>/`.
The archive is the last commit before the pull request, so the reviewer sees the specs as
they will be and nothing is left to do after approval (D35). Changes asked for in review
go into `openspec/specs/` directly. `openspec/specs/` is then
the description of what the app does now, with each scenario's VERIFY line pointing at
the flow that checks it.

`archive` warns about unticked tasks but goes ahead, so check `tasks.md` first.

## Commits and the pull request

A change's commits go in this order, one part at a time (D37). The prefix is what the
project already uses, for example `0001:` or `feat(INV-12):`.

| Part | What the commits hold |
|---|---|
| Spec | The change folder: ticket, proposal, specs, tasks |
| Data and logic | Storage, API client, repositories, domain code, each with its unit tests |
| Screens | Screens and shared components, with their previews and test IDs |
| Flows | The Maestro flows the VERIFY lines name |
| Changelog | The line under `## [Unreleased]` in `CHANGELOG.md`, and the ticked tasks |
| Archive | `openspec archive`: the specs merged into `openspec/specs/` |

A fix found while working (a flow that was wrong, a setup problem) is its own commit,
placed in the part it belongs to. The pull request's description lists the commits by
part, each with a link, so the reviewer can read one part at a time from the Commits tab:

```markdown
## Review in this order

1. **Spec**: [proposal and scenarios](…/commits/abc1234) (the agreed behaviour)
2. **Data and logic**: [updateItem() and its tests](…/commits/def5678)
3. **Screens**: [+ and − buttons, previews](…/commits/0a1b2c3)
4. **Flows**: [quantity flows](…/commits/4d5e6f7)
5. **Changelog and archive**: [changelog line](…/commits/8a9b0c1) · [archive](…/commits/2d3e4f5), the `openspec/specs/` diff
```

## CHANGELOG.md

What changed in each release, for the people who use the app, in the
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) format: newest first, an
`## [Unreleased]` section on top, and `### Added`, `### Changed`, `### Fixed` and
`### Removed` under each version. Each change adds its lines under Unreleased:

```markdown
## [Unreleased]

### Added

- Change an item's quantity with + and − on its screen (INV-12)
```

The release workflow moves the Unreleased lines under `## [1.3.0] - 2026-12-14` (D38).
Nobody edits the version headings by hand.

## product/ files for new apps and rewrites

- `discovery.md`: users and their goals, platforms and minimum OS versions, backend status
  and API documentation, login, offline needs, push notifications, analytics, store
  accounts and who owns them, deadlines.
- `current-behaviour.md` (rewrites): one section per screen with its states, the user
  journeys across screens, business rules, and the API calls each screen makes. Written
  from the running app, its docs and its API; in clean-room mode, never from its code.
- `spec.md`: user stories (`As a …, I want …, so that …`), each followed by scenarios in
  the spec format above. It is the first brief; once changes are archived,
  `openspec/specs/` describes what the app does.
- `plan.md`: platform pack, navigation map, data model, API client, auth, offline
  strategy, error handling, analytics, and how builds reach testers and the stores.

## Coming from kit 0.2

Kit 0.2 kept changes in `changes/NNNN-slug/`, with the criteria in `acceptance.md`. Kit
0.3 skills only read OpenSpec changes.

- **Finished changes** can stay in `changes/` as history.
- **A change still in progress** moves over. For the format of each file, run
  `openspec instructions <proposal|specs|tasks> --change <name>`.
  1. Create the OpenSpec change with the same number
     (`openspec new change 0001-… --schema mobile-agent-kit`), and `git mv` the old folder's `ticket.md`, `proposal.md`,
     `design.md` and `tasks.md` into it.
  2. In `proposal.md`, make the ticket line `Ticket: [ticket.md](ticket.md)`. Add a
     `## Capabilities` section naming the capability the criteria belong to, named like
     the feature's folders (`dashboard` for `src/features/dashboard/`).
  3. Turn `acceptance.md` into `specs/<capability>/spec.md`, then remove it. A new
     capability's spec starts with `## Purpose`, then `## ADDED Requirements`. Each
     requirement is a `### Requirement:` with one or two sentences that use SHALL. Each
     `### AC-n` criterion becomes a `#### Scenario:` under one of them, named after its
     title, with the same text: Given, When and Then become `- **GIVEN**`, `- **WHEN**`
     and `- **THEN**`, and `- Verify:` becomes `- **VERIFY**`.
  4. Number the tasks as `## 1. Group` and `- [x] 1.1`, keeping their text and ticks.
     Add the template's `## Workflow follow-up` section, and a dated line under
     `## Notes` saying what moved.
  5. Check the decisions against a rule kit 0.2 didn't have: when one goes against a rule
     in the project's `AGENTS.md`, add a task to change that rule.
  6. In the flows, remove the `# AC-n` comment and put `# Scenario: <name> (<capability>)`
     on the first line after `---`. Rename `AC-n-…` screenshots to start with the flow's
     file name.
  7. Fix links to the old folder, such as in progress notes. This searches the files git
     tracks, and leaves out the new `openspec/changes/` paths:
     `git grep -nE '(^|[^/])changes/0001'`. Leave old run reports as they are.
  8. Run `openspec validate <name> --strict`, and check that the scenario and VERIFY
     counts match (`write-change-spec`, step 5).
- **A verification report from before the move** has `AC-n` rows. Before a person
  approves the change, verify it again, so the report has a row per scenario.
