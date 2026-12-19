# Agent tools ("harnesses")

The kit works with any agent tool that reads `AGENTS.md` and Agent Skills, with any model.
opencode is the reference harness. This page records where each tool looks for things,
checked against their docs on 2026-12-02. Re-check when a tool updates; these paths have
moved before.

| Tool | Always-loaded rules | Skills, project level | MCP config |
|---|---|---|---|
| opencode | `AGENTS.md` (falls back to `CLAUDE.md`) | `.opencode/skills/`; also reads `.agents/skills/` and `.claude/skills/` | `opencode.json` → `mcp` |
| Claude Code | `CLAUDE.md`; reads `AGENTS.md` only when no `CLAUDE.md` exists in the folder or above, so the kit adds a `CLAUDE.md` with `@AGENTS.md` | `.claude/skills/` | `.mcp.json` |
| OpenAI Codex | `AGENTS.md` | `.agents/skills/` (cwd up to the repo root) | `~/.codex/config.toml` (user level) |
| GitHub Copilot | `AGENTS.md` | `.github/skills/`, `.claude/skills/` or `.agents/skills/` | `.vscode/mcp.json` in VS Code; repository settings for the coding agent |
| Cursor | `AGENTS.md` | `.agents/skills/`, `.cursor/skills/`; also `.claude/skills/` | `.cursor/mcp.json` |

Sources: agentskills.io/specification, code.claude.com/docs/en/skills and /memory,
opencode.ai/docs/skills and /rules, the Codex skills docs, docs.github.com (about agent
skills), cursor.com/docs/skills.

## How apps get the kit

Apps add the kit's skills with the open `skills` CLI from a tagged release:
`DISABLE_TELEMETRY=1 npx skills add <kit repository>#v<version> -s kit-setup -a <agent> -y`,
then the `kit-setup` skill adds the pack's other skills and runs the installer it carries
(decisions D32 and D33). The CLI copies each skill to `.agents/skills/`, links it from
`.claude/skills/` when `claude-code` is among the agents, and records the source, ref,
commit and a hash per skill in `skills-lock.json`. `npx skills install` restores exactly
that (and refuses to change the lock in CI), `npx skills check` reports updates and
skills edited in the project, and `npx skills update` or a new `add` with a newer tag
moves the version. Updates and restores overwrite edited skills, so per-app rules go in
`AGENTS.md`. Checked with `skills` 1.10.1 on 2026-12-08.

## What the installer writes

The same script runs from the `kit-setup` skill (after `npx skills`) and as
`scripts/install` from a kit checkout. From the skill it leaves the skills to the CLI and
names any of the pack's skills that are missing; from a checkout it copies them too.

- **Always:** `AGENTS.md` (a managed block between `<!-- mobile-agent-kit:begin -->` and
  `<!-- mobile-agent-kit:end -->`; anything outside it is yours) and `.agents/skills/`.
  That one skills folder covers opencode, Codex, Copilot and Cursor. Also the Maestro
  helpers in `.maestro/_shared/`, `.maestro/config.yaml` if the project has none, the
  kit's OpenSpec schema in `openspec/schemas/mobile-agent-kit/` (plus `openspec/config.yaml`
  and the empty `openspec/specs/` and `openspec/changes/archive/` if missing), and the
  kit's docs and version in `.agents/kit/`. OpenSpec can also install its own skills and
  slash commands for each agent tool; the kit doesn't, so its own skills are the only
  process (decision D16).
- **With `claude` in `--tools`:** `CLAUDE.md` containing `@AGENTS.md`, and `.claude/skills/`
  as symlinks into `.agents/skills/`. Tools that read both folders (opencode, Copilot,
  Cursor) see the same files twice; that is harmless but shows each skill twice in some
  skill lists. Leave `claude` out if nobody on the project uses Claude Code.
- **With `--harness`:** the extras in [Harness extras](#harness-extras---harness), for
  Claude Code and opencode.
- **With `--mcp`:** Maestro's MCP server (`maestro mcp`) in the config file of each chosen
  tool that has a project-level file. Codex is configured per user:
  `codex mcp add maestro -- maestro mcp`.

## Platform MCP servers

Optional extras, wired per pack where they exist:

| Server | Start | Notes |
|---|---|---|
| Maestro | `maestro mcp` | Core. Devices, screen inspection, screenshots, running flows |
| Expo | `https://mcp.expo.dev/mcp` (HTTP) | Needs an Expo account (OAuth). Local device tools need the `expo-mcp` dev dependency and `EXPO_UNSTABLE_MCP_SERVER=1 npx expo start` |
| Dart and Flutter | `dart mcp-server` | Flutter pack (planned) |
| Xcode | `xcrun mcpbridge` | Native iOS pack (planned) |
| Android | none official as MCP (checked 2026-12-07) | Native Android pack. The SDK's `android` CLI (`android emulator`, `android screen`, `android layout`, `android docs`) is aimed at agents; the kit's skills mention it as optional and don't depend on it (D31) |

## Android tooling for agents

Checked on 2026-12-07:

- **The `android` CLI** (Android SDK command-line tools, 1.1). `emulator start` waits until
  the emulator is ready; `screen` and `layout` inspect a running app (`layout` installs a
  helper app on the device); `docs` searches developer.android.com. `android init` and
  `android skills add` install Google's Android skills (more than 20, such as an AGP 9
  upgrade skill and a Navigation 3 skill) into agent tools' home folders. The kit doesn't:
  rule 6 says third-party skills are read and vendored first, and the kit keeps skills in
  the repository. Ask before running `init` or `skills`.
- **Android Studio** bundles the same skills (Quail 4) and, in Canary, lets ACP agents,
  Claude among them, use its build and preview tools. That is the developer's choice and
  outside the kit.
- **Maestro** stays the kit's device tool on Android, through `maestro test` and
  `maestro mcp`.

## Harness extras (`--harness`)

Subagents, hooks and permission settings differ between tools, so the kit's process never
depends on them: every skill works without them. For Claude Code and opencode, the
installer adds three optional extras when you pass `--harness` (decision D36). Run it
again with `--no-harness` to remove them; the installer takes out only what it added.
Codex, Copilot and Cursor keep working with the skills alone.

| Extra | Claude Code | opencode |
|---|---|---|
| **Read-only commands without a prompt:** `git status`/`diff`/`log`/`show`/`rev-parse`, `adb devices`, `xcrun simctl list`, `emulator -list-avds`, `maestro --version`, the mock API's health check, and OpenSpec's `list`, `show`, `validate` and `status` | `permissions.allow` in `.claude/settings.json` | `permissions` rules in `opencode.json`, first in the list so the project's own rules win |
| **A `change-verifier` subagent:** it runs the `verify-change` skill with fresh context, without the reasoning of the agent that wrote the change, and may write only the run folder and the report link in `tasks.md` | `.claude/agents/change-verifier.md` | `.opencode/agents/change-verifier.md`, with edit rules that enforce that limit |
| **A `ticket-worker` subagent,** one per ticket when the developer asks for several at once: it carries its change from spec to report in its own worktree, writes its stage lines to `.agents/runs/<change>/status.md`, takes the device lock before flows, and returns its decisions to the lead (D39). Named after its ticket, so the developer sees which agent does what | `.claude/agents/ticket-worker.md` | `.opencode/agents/ticket-worker.md` |
| **Ask before editing kit-managed files** (`.agents/skills/`, `.claude/skills/`, `.agents/kit/`, the kit's OpenSpec schema): the next kit update replaces them, so per-app rules go in `AGENTS.md` | A `PreToolUse` hook, `.agents/kit/hooks/protect-kit-files.py` | `edit` rules with `ask` in `opencode.json` |
| **A finished change goes to verification:** when every task of an active change is ticked (or only verification is left) and `tasks.md` links no report, the agent is sent back once to verify, or to say why it stops first | A `Stop` hook, `.agents/kit/hooks/verify-before-done.py` | None: opencode's hooks are JavaScript plugins, which the kit doesn't ship (D2) |

What to know:

- **Commands with anything else are still asked about.** Claude Code checks every part of
  `a && b` or `a | b` on its own; opencode parses the command too.
- **Claude Code applies a project's `allow` rules only once you trust the folder.** The
  hook commands run `python3`, which macOS has with Xcode's command-line tools.
- **The Stop hook costs one more turn** when it fires: the agent either verifies or says in
  a line why it stops. It looks only at changes whose `tasks.md` changed in the last 12
  hours, and never fires twice in a row.
- **The subagents are used when the agent tool offers them.** `implement-change` hands
  verification to `change-verifier` where it exists, and starts a `ticket-worker` per
  ticket for parallel work; without them, the agent runs `verify-change` itself and the
  lead starts a general agent per ticket with the same instructions.
- **The files are the kit's.** Like the skills, the subagents in `.claude/agents/` and
  `.opencode/agents/` and `.agents/kit/hooks/` are replaced on update and
  kept with a note if edited. Your own entries in `.claude/settings.json` and
  `opencode.json` are left alone.
- **opencode 2 syntax** (`permissions`, `.opencode/agents/`), checked with opencode 2.4.3;
  Claude Code checked with 2.1.341, both on 2026-12-10.

Other harness features (slash commands, more hooks) stay out until they solve a problem
the skills can't. A new extra goes under `harness/<tool>/` in the kit, is copied by the
installer, and the process must still work without it.
