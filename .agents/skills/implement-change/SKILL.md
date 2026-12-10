---
name: implement-change
description: Implements an agreed OpenSpec change (openspec/changes/NNNN-slug/) in a mobile app task by task, keeping tasks.md current, adding stable test IDs, writing the Maestro flows its scenarios name, verifying on the app's platforms (Android, iOS or both), and archiving the change before its pull request opens. Use when asked to build, fix or continue a change that has spec scenarios, or to pick up a change someone else started.
license: Proprietary, internal use only
metadata:
  kit: mobile-agent-kit
  kit-version: "0.5.2"
---

# Implement a change

A change is an OpenSpec change folder, `openspec/changes/NNNN-slug/` (see the
`write-change-spec` skill). Run OpenSpec with the command in the kit settings at the top
of the kit's block in `AGENTS.md`; below, `openspec …` stands for it. "Both platforms"
means every platform those settings list.

## Before you start

1. **Read the change.** `openspec status --change <name>` shows which files it has.
   Read `proposal.md` (its status should be `agreed`), the specs in `specs/` (their
   scenarios are the acceptance criteria), `tasks.md` (what is done, and the notes), and
   `design.md` if present.
   - No change yet? Use the `write-change-spec` skill first.
   - Status still `draft` in an interactive session? Ask whether the scenarios are
     agreed before you write code.
   - A decision in `proposal.md` still `open`? In an interactive session, ask.
     Otherwise build nothing that depends on it, unless it says
     `Decided: open (built with <option>)`: then build that option.
2. **Load the platform pack's skill** for how this app is built and run. `AGENTS.md`
   lists it (for Expo apps: `expo-app`; for native Android apps: `android-app`).
3. **Make sure the app builds and runs before you change anything.** If it doesn't, fix
   or report that first, in its own commit. Don't mix setup fixes into feature commits.
4. **Work on a branch** named after the change: `change/0001-quantity-stepper`.

## Work through the tasks

Announce each task with a stage line that counts tasks:
`[implement-change 3/9] Add the quantity stepper buttons` (the kit's rules, "Say where you
are, and check in"), and end it with one line: what changed, checks passed, the commit.

**Check in after the first visible piece** of a change that adds or changes UI: once the
first screen or component builds, show the developer a screenshot (or the previews) and
ask whether it is going the right way before building the rest. Also check in whenever
the plan changes: a task turns out bigger than written, the code doesn't work the way
the spec assumed, or you would need to touch something outside the change.

For each unticked task in `tasks.md`, in order (`openspec instructions apply --change
<name> --json` lists them with their progress):

1. Make the smallest change that completes it. Follow the patterns already in the
   codebase rather than inventing new ones.
2. Give every element a flow will tap, type into or check a stable test ID, in
   kebab-case as `<screen>-<element>`: `item-qty-increase`, `items-add`. Never give two
   elements on screen at the same time the same ID. For rows in a list, add the
   record's ID: `items-row-42`.
3. Run the fast checks the pack lists (typecheck, lint).
4. Tick the task (`- [x]`), add a dated note under *Notes* if something surprised you,
   and commit with the change number first: `0001: add quantity stepper buttons`.

## Flows and verification

- Write or update the flows the scenarios' VERIFY lines name, with the `maestro` skill.
  A flow is finished when it passes with your change and would fail if the scenario
  weren't met: a wrong value or a missing update, not only a missing screen.
- Commit your work, then verify it on the app's platforms with the `verify-change` skill
  before you call the change done. Link the report under *Notes* in `tasks.md`, and hand
  it to the developer.

## Archive before the pull request

Archive the change as the last commit before its pull request opens, once the
verification report is written and linked in `tasks.md`. Not after approval: a reviewer
who approves a pull request won't think to call an agent again, so a step left for after
approval gets forgotten, and the app's specs fall behind its code.

```sh
openspec archive 0001-quantity-stepper --yes
```

This merges the change's specs into `openspec/specs/`, the description of what the app
does now, with each scenario's VERIFY line. It moves the change folder to
`openspec/changes/archive/<date>-0001-quantity-stepper/`. Commit both:
`0001: archive the change`.

- `archive` only warns about unticked tasks and goes ahead, so check `tasks.md` first. A
  task that isn't code (a store form before release, say) can stay open with a dated
  note saying why and whose it is.
- The pull request then shows the specs as they will be on the main branch, so the
  reviewer approves the specs and the code together. A rejected pull request never
  merges, so its archive never reaches the main branch.
- **Changes asked for in review** go into `openspec/specs/<capability>/spec.md` directly,
  together with the code and flows, and `openspec validate --specs --strict` passes. The
  archived folder stays as the record of what was agreed. A change of direction big
  enough to need new decisions is a new change (`write-change-spec`).
- If the project has the kit's CI check (`ci/github/openspec-archived.yml`), a pull
  request that still has an unarchived change fails it.

## Rules

- **Stay in scope.** Note unrelated problems in `tasks.md` under *Notes*, or suggest a
  new ticket, instead of fixing them on the way.
- **Don't make the developer's decisions.** A new permission, a library with native
  code, a new service (push notifications, crash reporting, analytics), stored data, or
  app identifiers, signing and release settings: if one comes up that `proposal.md`
  doesn't settle, stop and put it to the developer with options and a recommendation,
  as the `write-change-spec` skill describes. Use what the project already has before
  adding something new. Build tools can make these choices silently (Expo's prebuild
  invents app identifiers when the config has none), so check `git status` after every
  build.
- **Handle every state** of data you show: loading, empty, error (with a way to retry)
  and loaded. Mobile networks fail often.
- **Respect the device:** safe areas, the on-screen keyboard, dark mode, font scaling,
  and the back gesture. The pack skill shows how.
- **Don't change scenarios on your own.** If one turns out to be wrong or impossible,
  stop and ask. When the developer agrees to a change, edit the spec, run
  `openspec validate <name> --strict`, and add a dated note in `tasks.md`.
- **Keep the app runnable after every commit.**

## Done when

- [ ] Every task in `tasks.md` is ticked, or deferred with a written reason.
- [ ] Typecheck and lint pass.
- [ ] Every scenario that isn't manual has its flows, and they pass on each platform.
- [ ] Every flow passes on each platform, the report is linked in `tasks.md`, and the
      developer has it for review.
- [ ] The change is archived and the archive is committed before the pull request opens.
