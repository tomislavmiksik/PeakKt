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

## Harness-specific features

Subagents, hooks and slash commands differ between tools. The kit doesn't depend on any
of them. If one is added later it goes under `harness/<tool>/`, is generated or copied by
the installer, and the process must still work without it.
