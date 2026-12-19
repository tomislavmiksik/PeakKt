---
name: verify-change
description: Checks a change or pull request on an Android emulator and an iOS simulator (or only the platform the app ships on) and writes the report a person uses to approve it. Works out the expected outcome from the ticket and the diff, makes test builds, runs every Maestro flow on each platform, explores the changed screens, and writes report.md linking each spec scenario (acceptance criterion) to its flow results and screenshots. Use before calling a change done, and when asked to test or QA a ticket or pull request.
license: Proprietary, internal use only
metadata:
  kit: mobile-agent-kit
  kit-version: "0.7.0"
---

# Verify a change

| Who | Decides | How |
|---|---|---|
| The flows | Whether everything they check still works, on each platform | Maestro's exit code. A failing flow blocks the merge |
| You, the agent | Nothing | You run the flows, collect the evidence and write the report |
| A person | Whether the change does what the ticket asked | They read the report and approve the pull request, or send it back |

Never write that a change is approved, and never present your own judgement as a test
result.

**Platforms.** The kit settings at the top of the kit's block in `AGENTS.md` list the
platforms the app ships on. Build, run and report on those only. For an app on one
platform, skip the other platform's steps, and leave its column and its rows out of the
report: it isn't "not run", it doesn't exist. Run OpenSpec with the command in those
settings; below, `openspec …` stands for it.

## Inputs

- The change, `openspec/changes/NNNN-slug/`: `ticket.md`, `proposal.md` and its specs.
  The scenarios in the specs are the acceptance criteria. List them, each with its
  VERIFY line, with `openspec show <name> --type change --json --deltas-only` (the `scenarios` of each requirement). An archived change
  is in `openspec/changes/archive/<date>-<name>/`; read its specs there.
- For a pull request: the ticket it links to, and the diff against the base branch
  (`git diff <base>...HEAD`).
- How to build the app: the pack's build skill (Expo apps: `expo-build-and-run`; native
  Android apps: `android-build-and-run`).
- How to run flows and where their output goes: the `maestro` skill.

## Steps

Report progress in five stages, each with a stage line (the kit's rules, "Say where you
are, and check in"):

| Stage | Steps | Example stage line |
|---|---|---|
| 1/5 | 1 to 3 | `[verify-change 1/5] Checking coverage: 6 scenarios, 6 flows` |
| 2/5 | 4 and 5 | `[verify-change 2/5] Building and installing the test build (about 2 min)` |
| 3/5 | 6 and 7 | `[verify-change 3/5] Running 6 flows on emulator-5554 (about 1 min)` |
| 4/5 | 8 and 9 | `[verify-change 4/5] Checking screenshots against the scenarios` |
| 5/5 | 10 and 11 | `[verify-change 5/5] Writing the report` |

After running the flows, give the count for each platform at once ("Android: 5 of 6
passed; `items/edit-notes` failed"), before the report is written.

1. **Work out the expected outcome.** Read `ticket.md`, the specs and the diff. In
   three to six sentences of your own, write what should now be different on screen.
   Note anything the diff does that the ticket doesn't ask for, and anything the ticket
   asks for that the diff doesn't do.
   - No change (a pull request without one)? Create it with the `write-change-spec`
     skill in non-interactive mode, and say so in the report.
   - A change with `skip_specs: true` in `.openspec.yaml` changes no behaviour, so it
     has no scenarios: run every flow, and say in the report that the change has none.
     The developer may choose a smaller set instead, when the change can only break a
     few things (a new app ID can break install, launch and permissions). Offer it with
     the flows you would run and why; never pick it yourself. The report names the
     flows that ran, the developer's decision and its reason under *Needs attention*.
2. **Check coverage.**
   `openspec validate <name> --strict` passes, and
   every scenario ends with a VERIFY line naming flow files that exist, or
   `manual (<reason>)`. A flow tagged `android-only` or `ios-only` leaves the other
   platform manual. When checking someone else's pull request, list missing flows in
   the report instead of writing them.

   Also check the change's paperwork (D37, D38), and list what is missing under *Needs
   attention*:
   - `git diff <base>...HEAD -- CHANGELOG.md` adds at least one line under
     `## [Unreleased]`. A project without `CHANGELOG.md` gets a suggestion instead.
   - The diff doesn't raise the version or add a tag (`git diff <base>...HEAD` on the
     version file; `git tag --points-at HEAD`), unless the developer asked for a release.
   - `git log --oneline <base>..HEAD` holds only this change's commits, in the parts'
     order. Commits for another ticket are named under *Needs attention*.
3. **Check a commit.** Verify committed work, so the report names exactly what was
   tested: `git status` shows nothing to commit, and `git rev-parse --short HEAD` goes in
   the report. If you must check uncommitted work, write "uncommitted changes on top of
   `<hash>`" in the report's Commit row.
4. **Make test builds** for each platform, one after the other, and install them on a
   running emulator and simulator, as the pack's build skill describes. Building both at
   once starves the computer and the emulator, and flows then fail for reasons that
   have nothing to do with the app. Then run `git status` again: a build must not change
   tracked files. Undo what it changed (`git checkout -- <file>`) and
   list it in the report; the build skill says which files its tools touch.
5. **Start the backend** the flows use (apps from the kit's template: `npm run api`;
   otherwise the project's own test backend) and check
   that it answers, for example `curl -s http://localhost:4000/health`.
6. **Run every flow** on Android, then on iOS (or on the one platform), into one run
   folder (the `maestro` skill, "Run flows"). Note each platform's exit code.
7. **Read the results.** For each failure, open the failing step's screenshot and
   `maestro.log`, and decide: app bug, flow bug, or environment. Fix environment
   problems (a dropped device, another run on the same device, a computer short of
   memory, a stale build, the backend not running; the `maestro` skill, "Flaky flows")
   and rerun the failed flows. Don't change app code or flows while verifying: if a flow is wrong,
   say so in the report; fixing it is a separate step.
8. **Check the evidence against the scenarios.** A passing flow proves only what it
   asserts. Open the screenshots each scenario's flows took next to the scenario and
   check:
   - the values and text the scenario's THEN names are there and right. Compare
     numbers with the test data (the seed, or the backend's own answer), and check that
     parts add up to their totals;
   - nothing is drawn under the status bar, the notch or the home indicator, no text is
     cut off or overlapping, and icons show (not empty boxes or placeholder symbols);
   - screenshots that should differ, such as before and after a refresh, aren't
     identical. Equal checksums (`md5 -q` on macOS, `md5sum` on Linux) mean the flow
     didn't show a change.

   A screenshot that contradicts its scenario goes under *Needs attention*. The
   scenario keeps the status its flows gave it, and the person decides; name the
   missing assertion as a follow-up.
9. **Explore, as an advisor.** Open the changed screens on at least one platform. Check
   dark mode, large text, long text, empty and error states, and the wording. The
   `maestro` skill's `references/devices.md` has the commands; put every setting back
   afterwards. Save screenshots in `<run>/advisory/`.
10. **Write `<run>/report.md`** from [assets/report.md](assets/report.md), following the
    rules below.
11. **Hand over.** Tell the person the flow results for each platform, the scenarios
    table, what needs attention and where the report is. Show them the screenshots of
    the changed screens and ask them to look: flows check what they assert, and a person
    sees what they don't. Link the report under *Notes*
    in the change's `tasks.md`. On a pull request, post the report as a comment.
    Share only the report, its screenshots and `junit.xml`, never the run folder
    itself: it also records what the flows typed, test passwords included (the
    `maestro` skill, "Run flows").

## Writing the report

- **Start with what needs attention:**
  - failing flows;
  - screenshots that contradict their scenario;
  - scenarios checked by hand, each with the steps the reviewer follows;
  - scenarios without a flow;
  - a platform that didn't run, or a rerun after a dropped or overloaded device;
  - files the build changed;
  - a missing changelog line, a version raised without being asked, or commits for
    another ticket.

  Write "Nothing." only when that list is empty.
- **Say what you compared,** not that things looked fine. "Low-stock count: matches
  the seed data (3 items low on stock)" helps the reviewer; "everything was visible"
  doesn't.
- **One row per scenario,** named `<scenario> (<capability>)`. It is "passed" on a
  platform only when every flow on its VERIFY line passed there in this run. Otherwise
  write failed, not run, or manual with the reason. Never mark a scenario passed
  because exploring looked fine.
- **Link evidence instead of describing it:** the screenshots each scenario's flows
  took, for each platform; the failure screenshot; the error from `junit.xml`.
- **List changed flow files** (`git diff --name-status <base>...HEAD -- .maestro/`), so
  the reviewer can check that no assertion was removed or weakened.
- **Keep your own observations in the advisory section,** short and concrete, each with
  a severity and a screenshot or a step.
- **Keep it short enough to review in two minutes.** Leave out what the reviewer
  doesn't need.

## Rules

- A failing flow blocks the merge. Only a person can decide to merge anyway, with a
  written reason and a ticket to fix the flow.
- Report what happened, with evidence. If something couldn't run (no simulator, a
  failed build), say what and why; the scenarios it affects are "not run".
- Verification changes nothing in the app or its flows.
