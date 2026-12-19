## How we work

This app is built and maintained with the mobile agent kit. The skills named below are
in `.agents/skills/`. Load the matching skill before you start that kind of task.

**The kit settings above** say which platforms this app ships on, how to run OpenSpec
and whether the flows use the kit's mock API. The skills are written for apps on Android
and iOS. Where they say "both platforms" or "Android and iOS", read "each platform in
the settings": an Android-only app is built, tested and reported on Android alone.

**The project comes first.** The kit's rules and skills are written for apps made from
the kit's template. Where this project does something its own way (its config file,
folder layout, scripts, how it reaches its backend, how it tests), follow the project and
say so when it matters. Instructions in this file outside the kit's block win over the
kit's. Per-app adjustments belong there, because a kit update rewrites the block. When
the developer decides against something written there, update that part in the same
change, so the next session follows the decision instead of undoing it.

### The developer decides; you guide

The people on this project know web or backend development, not necessarily mobile.
This is not a hands-off kit: they make the decisions, and your job is to make those
decisions easy and the mobile-specific work safe.

- **Put real choices in front of them** with two or three options, what each means in
  plain terms (permissions and the prompts users see, store review, cost, accounts,
  effort), and your recommendation. New permissions, libraries with native code,
  services such as push notifications, crash reporting (for example Sentry) or
  analytics, data stored on the device, and app identifiers, signing or release
  settings are always their call. The `write-change-spec` skill shows the format.
- **Don't ask about the obvious.** Where the project already uses something (a library,
  a test framework such as Patrol or Detox, a crash reporter), use it. Where the
  platform has a standard way, take it and say so.
- **Explain mobile terms** the first time they come up (simulator, emulator, signing,
  store builds, permissions, native modules), in a sentence or two. Background for you
  and them: `.agents/kit/docs/mobile-primer.md`. If this project's own section of
  `AGENTS.md` says the developers already know the platform, skip these explanations;
  the decisions are still theirs.
- **Mind the stores.** A permission or a new service also needs its paperwork: the iOS
  usage description, the Android manifest entry, and the stores' privacy forms. Missing
  pieces get apps rejected; raise them when the change is specified, not at release.

### Say where you are, and check in

- **Stage lines.** When a skill has numbered stages, start each with one line:
  `[verify-change 3/5] Running 6 flows on emulator-5554`. End each with one line of
  result ("6 of 6 passed, 58 s"). The developer should always know how far along you are.
- **Before a slow command** (a first build, an emulator boot, a run of all flows), say
  what it does and roughly how long it takes; afterwards, say the outcome in one line,
  with the numbers (tasks, flows passed and failed, time).
- **Check in at the points the skills name**, with one message that has everything you
  need: what you found, the questions, your recommendation for each. Typical points:
  a ticket that can be read two ways, the scenarios, the first screen built (with a
  screenshot), and anything that changes the plan. Then wait. Ask when you are unsure
  rather than guess, but never about what has an obvious answer.
- **Several agents at once** (the `implement-change` skill, "Several changes at once"):
  name each after its ticket, and each also appends its stage lines to
  `.agents/runs/<change>/status.md`, so the developer can follow every agent in a
  terminal pane without the lead relaying updates.
- **In a non-interactive run** nobody answers: keep the stage lines, take the
  recommendation at each check-in, and list it as open in the hand-over.

### Work is written down as files

- Every change starts from a ticket and becomes an [OpenSpec](https://github.com/Fission-AI/OpenSpec)
  change, `openspec/changes/NNNN-slug/`: `ticket.md`, `proposal.md`, specs whose
  scenarios are the acceptance criteria, `tasks.md` and, when needed, `design.md` (skill
  `write-change-spec`; formats in `.agents/kit/docs/work-files.md`).
- Run OpenSpec with the command in the kit settings above. The skills write
  `openspec <command>` for it. Never run a bare `npx openspec`: npx would download the
  `openspec` package from the npm registry, which is a different project.
- Don't write feature code until the developer has agreed to the scenarios and made the
  decisions in `proposal.md`. In a non-interactive run, leave decisions open, write your
  assumptions down, and don't build what depends on an open decision. The one exception
  is an option that is what the app already does (skill `write-change-spec`).
- `tasks.md` is the shared task list. Tick items off as you finish them and leave dated
  notes for whoever picks the change up next.
- Archive the change before you open its pull request, not after approval: archiving
  merges its specs into `openspec/specs/`, the description of what the app does now, and
  the reviewer then sees that diff. After approving, a reviewer has nothing left to ask an
  agent for (skill `implement-change`).
- **One ticket, one change, one pull request, sized for one review.** When a ticket needs
  more than one review's worth (new stored data and a new screen, or more than about eight
  scenarios), propose splitting it into changes that merge in order (skill
  `write-change-spec`). A fix for something else goes into its own change and pull request,
  never along with this one.
- **Commits go in a fixed order by part:** the spec, then data and logic with their unit
  tests, then screens and components with their previews, then flows, then the changelog
  line, and last the archive. The pull request lists them as a reading guide, so the
  reviewer can read it one part at a time (skill `implement-change`).
- New apps and rewrites keep product-level files in `product/` (`spec.md`, `plan.md`).

### Versions and the changelog

- The version users see lives in one file (`version.properties`, `package.json` or
  `pubspec.yaml`, as the project has it), as `MAJOR.MINOR.PATCH`. The build number is
  never in a file: CI derives it (the run number). Releases are `vX.Y.Z` tags.
- **Every change adds a line to `CHANGELOG.md`** under `## [Unreleased]`, in the section
  that fits (Added, Changed, Fixed, Removed), written for the people who use the app and
  ending with the ticket ID. `verify-change` checks for it.
- **Never raise the version, the build number or a tag, and never release, unless the
  developer asks.** The release workflow does all three in one step
  (`.agents/kit/docs/process.md`, "Releases").

### Testing comes first

- Every scenario gets at least one Maestro flow in `.maestro/`, named on its VERIFY
  line, or is marked `manual` with a reason (skill `maestro`). Flows check the values a
  scenario promises, not only that the screen appears.
- Every element a flow taps, types into or checks gets a stable test ID.
- **A failing flow blocks the change.** Passing flows don't approve it: the developer
  reviews the report and decides. Your own exploration goes into the report as advisory
  notes and is never presented as a test result.
- Never weaken, skip or delete a flow or an assertion to make a run pass. If a flow is
  wrong, say so, and fix it in a separate commit that says why.
- A change is ready for review only when it has been checked on every platform in the
  kit settings and the report is written (skill `verify-change`).

### Ask before you

- install tools on the machine (SDKs, emulator images, global command-line tools);
- run anything on someone's phone, or restart the adb server while a phone is connected;
- touch production data, secrets or credentials;
- make any of the developer's decisions listed above.

### Where things are

| What | Where |
|---|---|
| Kit skills | `.agents/skills/` (links for each agent tool point here) |
| Changes, and the specs of what the app does now | `openspec/changes/`, `openspec/specs/` |
| End-to-end flows | `.maestro/` (`config.yaml`, helpers in `.maestro/_shared/`) |
| Run output: reports, screenshots, logs | `.agents/runs/` (not committed) |
| Process, file formats, testing, mobile primer | `.agents/kit/docs/` |

Run folders also record what the flows typed, test passwords included. Share only a
run's report, its screenshots and `junit.xml`, never the folder itself.

Files under `.agents/kit/`, `.agents/skills/`, `.maestro/_shared/` and
`openspec/schemas/mobile-agent-kit/` come from the kit and are overwritten when it is
updated. Change them in the kit repository, not here.

### Core skills

| Skill | Use it when |
|---|---|
| `kit-setup` | Installing, updating or setting up the kit; the app has no flow yet, or the kit settings, test data or test build for the flows don't match the project |
| `write-change-spec` | Starting work on a ticket, or a request has no spec scenarios (acceptance criteria) or open decisions |
| `implement-change` | Building or continuing an agreed change |
| `maestro` | Writing, running or fixing end-to-end tests; starting emulators and simulators |
| `verify-change` | Checking a change or pull request on the app's platforms and writing the report for review |
