# The process

Work moves through five phases, and every pull request also gets a device check.

Each phase leaves files in the app's repository. Agents coordinate through those files
rather than through features of one particular agent tool, so any developer, model or
harness can pick up the work.

This is not a hands-off process. The agent does the mobile-specific work and explains it.
The developer makes the decisions (see [Who decides what](#who-decides-what)).

| Phase | Question it answers | Files it leaves | Skills |
|---|---|---|---|
| 1. Discovery | What exists, and what is needed? | `product/discovery.md`; for rewrites, `product/current-behaviour.md` | planned: `discover-app` (with a clean-room mode), `discover-api` |
| 2. Feature definition | What exactly are we building, what does the developer decide, and how will we know it works? | New app: `product/spec.md`, `product/plan.md`. Each change: `openspec/changes/NNNN-slug/` | `write-change-spec` |
| 3. Iteration | Build it in small, checked steps | Code, `.maestro/` flows, ticked `tasks.md` | `implement-change`, `maestro`, pack skills |
| 4. Integration | Connect to the real backend and other services | `product/integrations.md`, API client code | planned: `integrate-backend`, and one skill per common service (push notifications, crash reporting, analytics) |
| 5. UX evaluation | Is it usable and pleasant on real devices? | `product/ux-review-YYYY-MM-DD.md` | planned: `ux-review` |
| Every PR | Does the change do what its ticket says, on each platform it ships on? | A verification report, posted to the PR | `verify-change` |

The formats of these files are in [work-files.md](work-files.md). How changes are tested
and approved is in [testing.md](testing.md).

## Three kinds of work

### A new app

Spec, then plan, then tasks (the flow GitHub's Spec Kit uses):

1. **Discovery.** Work out the basics:
   - who the users are, and which platforms they use;
   - what the backend looks like, or whether it exists yet;
   - constraints such as offline use, login, push notifications and store accounts.

   Output: `product/discovery.md`.
2. **Spec.** `product/spec.md` lists the user-facing features as user stories, each with
   acceptance criteria written as scenarios (GIVEN, WHEN, THEN), the format changes use.
   It makes no technology choices.
3. **Plan.** `product/plan.md` holds the technical choices:
   - the platform pack and the navigation map;
   - the data model, the API and auth;
   - offline behaviour and analytics;
   - how builds reach testers and the stores.

   The agent proposes each choice with options and a recommendation, and the developer
   decides. Read [mobile-primer.md](mobile-primer.md) first if mobile is new to you.
4. **Start from the pack template** with `scripts/new-app`, which also runs
   `scripts/install` to add the kit (see the pack's README).
5. **Break the spec into changes.** Each one becomes an OpenSpec change,
   `openspec/changes/0001-…`, small enough for one pull request. From here on it is the
   same loop as ongoing work. As changes are archived, `openspec/specs/` grows into the
   description of what the app does; `product/spec.md` stays the original brief.

### A rewrite of an existing app

Discovery reconstructs what the current app does from three sources:

- the running app;
- its documentation;
- its API.

The output is `product/current-behaviour.md`, which covers the screens, user journeys,
business rules and API calls. Where possible, discovery also writes Maestro flows against
the old app. Those flows become the acceptance suite for the new app, since the same
flow should pass on both.

**Clean-room mode** applies when the old app's code may not be reused, for example
because of its licence or ownership. Whoever reads the old code must not write the new
code. In clean-room mode, discovery works only from:

- the running app (screens, behaviour, screenshots);
- user-facing documentation;
- API traffic or API specifications.

It writes descriptions of behaviour, never code. The discovery skills with this mode are
planned.

After discovery, a rewrite continues like a new app: spec, plan, then changes.

### Ongoing iteration

Ticket → OpenSpec change → code and flows → verification report → archive the change →
pull request → review → merge. Now and then: release.

## The loop for one change

1. **Ticket.** From the issue tracker, or a markdown file.
2. **Spec the change** (`write-change-spec`). The skill creates an OpenSpec change,
   `openspec/changes/NNNN-slug/`, with `ticket.md`, `proposal.md`, specs whose scenarios
   are the acceptance criteria, and `tasks.md`, plus `design.md` when the change needs
   one. Before any code is written:
   - the developer confirms the scenarios;
   - the developer makes the decisions listed in `proposal.md`, such as a new permission,
     a library or a service.
3. **Implement** (`implement-change`, plus the pack's skills). This produces the code
   and stable test IDs, and ticks off tasks in `tasks.md`. Commits go in a fixed order by
   part: data and logic with unit tests, screens with previews, flows, then the
   changelog line (D37).
4. **Write the flows** (`maestro`). Each scenario gets at least one Maestro flow, named
   on its VERIFY line, unless it is explicitly marked as manual.
5. **Verify** (`verify-change`). The agent, or the `change-verifier` subagent where the
   agent tool has the kit's [harness extras](harnesses.md#harness-extras---harness):
   - makes test builds;
   - runs every flow on each platform the app ships on (an Android emulator, an iOS
     simulator, or both);
   - explores the changed screens;
   - writes `report.md`, which shows each scenario with its result on each platform and
     screenshots as evidence.
6. **Archive and open the pull request.** `openspec archive` merges the change's specs
   into `openspec/specs/` and moves its folder to `openspec/changes/archive/`; that is the
   last commit before the pull request opens (D35). The PR's description lists the
   commits by part, so the reviewer reads one part at a time. The report goes into the PR
   as a comment. CI (planned) runs
   the same flows and sets a status through the git host's adapter.
7. **Review.** A person reviews the code and the report and approves the pull request,
   or sends it back. General AI code review is left to PR-Agent or similar tools; this
   kit doesn't rebuild it.
8. **Merge.** Once the pull request is approved, it merges. The change was archived
   before the PR opened, so nothing is left to do after approval. Changes asked for in
   review go into `openspec/specs/` directly, with the code (`implement-change` skill).

## The size of a pull request

One ticket is one change and one pull request, and a pull request should be reviewable in
one sitting (D37). `write-change-spec` splits a ticket that needs more (for example new
stored data and a new screen) into changes that merge in order, each with its own
scenarios and flows. A fix for something else never rides along: it gets its own change.

Inside a pull request the commits go by part (spec, data and logic, screens, flows,
changelog, archive), and the description lists them with links. The reviewer can read the
spec first, then step through the parts from the Commits tab, and skip what doesn't need
their eyes.

## Several changes at once

A developer can run several tickets in parallel, one agent per change, each in its own git
worktree (D39; the `implement-change` skill, "Several changes at once"). A lead agent hands
out change numbers, branches, worktrees and the merge order before anyone starts, and
collects every agent's decisions into one message. Each agent writes its progress to
`.agents/runs/<change>/status.md`, which the developer follows in a terminal pane per agent.

The limits are shared things, not agents:

- **The device.** Agents share one running emulator or simulator and take a lock before
  each flow run (the `maestro` skill, "Run flows"); two runs on one device break both.
- **Memory.** An emulator takes about 8 GB and a build 3 to 5 GB. On a 32 to 36 GB
  computer, three agents and one emulator is about the limit; builds run in parallel,
  device runs one at a time.
- **Merges.** Changes merge in the order agreed; after each merge the next rebases, runs
  its checks again and reruns its flows.

## Releases

Versions follow `MAJOR.MINOR.PATCH` (semver.org), kept in one file; the build number comes
from CI, never from a file (D38).

- **Each change** adds a line to `CHANGELOG.md` under `## [Unreleased]`, written for the
  people who use the app. `verify-change` checks it's there.
- **A release** is one button: the Release workflow in GitHub Actions (`ci/README.md`). It
  raises the version, moves the Unreleased lines under it, commits and tags `vX.Y.Z` on
  the default branch, builds from scratch, and publishes a GitHub release with the files
  and notes. The notes are written by Claude from the merged pull requests when the
  repository has an API key, and are GitHub's generated notes otherwise.
- **Agents never** raise the version or the build number, tag, or start a release unless
  the developer asks.

Getting a build into the stores (signing, store listings, review) stays the developer's
decision, through the pack's build skill.

## Who decides what

- **The developer decides.** These are always the developer's call:
  - the acceptance criteria (the scenarios);
  - new permissions, and the wording users see when the app asks for them;
  - libraries with native code;
  - services such as push notifications, crash reporting (for example Sentry) or
    analytics;
  - data stored on the device;
  - app identifiers, signing and store settings;
  - anything touching production data.

  The agent puts each decision to the developer with two or three options, what each
  means in plain terms, and its recommendation. The consequences it explains include:
  - the prompts users see;
  - store review and the privacy forms;
  - cost and accounts;
  - effort.

  The `write-change-spec` skill shows the format.
- **The agent doesn't ask about the obvious.** Where the project already uses something
  (a library, a test framework such as Patrol or Detox, a crash reporter), the agent uses
  it. Where the platform has a standard way, the agent takes it and says so. In a
  non-interactive run, the agent leaves decisions open with its recommendation and writes
  down its assumptions. It doesn't build anything that depends on an open decision,
  unless it builds what the app already does (`Decided: open (built with …)`; see
  `work-files.md`).
- **The flows are the hard check.** A failing flow blocks a change.
- **A person approves.** The agent's exploration and judgement go into the report as
  advisory notes. They never approve or block a change.

## Store readiness

App stores reject builds for paperwork as often as for bugs. Common causes are:

- a missing iOS usage description for a permission;
- an Android manifest entry the app doesn't need;
- privacy forms that don't match what the app collects.

The rules installed in each app tell the agent to raise these issues when a change is
specified, not at release. A store-readiness skill that checks a build against the
current Apple and Google requirements is planned, after the other planned skills.

## Not yet covered

- Agents handing work to each other inside one change is left for later: one agent works
  on one change, and `tasks.md` is its shared task list. Several changes at once are
  covered (below, and D39).
- These skills are planned, in this order:
  - one skill per common integration (push notifications, crash reporting, analytics);
  - discovery that offers choices;
  - store readiness.
