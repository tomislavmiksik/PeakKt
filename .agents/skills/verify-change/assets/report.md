<!-- mobile-agent-kit report v3 -->
# Device check: <change name, for example 0001-quantity-stepper>

| | |
|---|---|
| Ticket | <ticket ID, with a link if there is one> |
| Commit | `<short hash>` on `<branch>` (or: uncommitted changes on top of `<short hash>`) |
| Tests | Android: <passed>/<total> flows passed (exit <code>) · iOS: <passed>/<total> flows passed (exit <code>) |
| Changelog | <the line added under Unreleased, or: missing> |
<!-- Only the platforms in the kit settings (AGENTS.md). An app on one platform has one
     entry here, one status column in the tables below, and no mention of the other. -->
| Decision | **Waiting for review.** A failing flow blocks the merge; a person reviews this report and approves the change or sends it back. |

## Needs attention

<!-- Failing flows; screenshots that contradict their scenario; scenarios checked by hand,
     each with the steps the reviewer follows; scenarios without a flow; a platform that
     didn't run; a rerun after a dropped device; files the build changed; anything else the
     reviewer must look at. Write "Nothing." only if there is none. -->

- 

## Scenarios

<!-- The acceptance criteria: one row per scenario in the change's specs, as
     `<scenario> (<capability>)`. "passed" only when every flow on its VERIFY line passed
     on that platform in this run. Otherwise: failed, not run, or manual (with the reason;
     for example, a flow tagged android-only leaves iOS manual).
     Link the screenshots its flows took (paths relative to this file). A change with
     skip_specs has no scenarios: say so instead of the table. -->

| Scenario | Flow | Android | iOS | Evidence |
|---|---|---|---|---|
| <scenario> (<capability>) | `.maestro/<feature>/<flow>.yaml` | passed | passed | [Android](android/…/<flow>-….png) · [iOS](ios/…/<flow>-….png) |

Other flows (not on a VERIFY line of this change): <each flow and its result, for
example `smoke/app-starts` passed on both platforms>.

## Failures

<!-- For each failing flow: platform, the step that failed, the error from junit.xml, the
     failure screenshot, and your diagnosis: app bug, flow bug or environment.
     Delete this section when nothing failed. -->

## Flow files changed

<!-- Output of `git diff --name-status <base>...HEAD -- .maestro/`, so the reviewer can check
     that no assertion was removed or weakened. "None." if empty. -->

## Agent's notes (advisory, not part of the check)

### Expected outcome

<!-- Three to six sentences: what should now be different on screen. -->

### Findings

<!-- - <high | medium | low> <what you saw, where, on which platform> ([screenshot](advisory/<file>.png)) -->

### Ticket vs diff

<!-- Anything the diff does that the ticket doesn't ask for, or the reverse. -->

### Suggested follow-ups

<!-- Missing flows, new tickets. -->

## Run details

| | Android | iOS |
|---|---|---|
| Device | <name> (`<ID>`) | <name> (`<UUID>`) |
| OS | <version> | <version> |
| Build | `<command>` | `<command>` |

Maestro <version> · run folder `.agents/runs/<run ID>/` · <date and time>
