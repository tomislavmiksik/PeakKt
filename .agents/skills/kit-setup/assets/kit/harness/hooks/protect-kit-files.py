#!/usr/bin/env python3
"""Claude Code PreToolUse hook (Edit|Write): ask before editing a file the kit manages.

The kit's skills, its docs and the OpenSpec schema are replaced on the next kit update
(`npx skills update`, the installer), so a hand edit is lost. Per-app rules belong in the
project's section of AGENTS.md. This hook doesn't block: it turns the edit into a question
for the developer, with the reason. Installed by the kit with --harness; see
.agents/kit/docs/harnesses.md. Python 3.9+, standard library only.
"""
from __future__ import annotations

import json
import os
import sys
from pathlib import Path

MANAGED = (".agents/skills/", ".claude/skills/", ".agents/kit/", "openspec/schemas/mobile-agent-kit/")


def managed(path: str, project: str) -> str | None:
    """The managed folder path is in, or None."""
    try:
        # realpath: macOS /tmp is /private/tmp, and .claude/skills/ links into .agents/skills/
        rel = Path(os.path.realpath(path.replace("\\", "/"))).relative_to(os.path.realpath(project)).as_posix()
    except ValueError:
        return None                                  # outside the project
    return next((m for m in MANAGED if rel.startswith(m)), None)


def main() -> int:
    try:
        event = json.load(sys.stdin)
    except ValueError:
        return 0
    path = (event.get("tool_input") or {}).get("file_path") or ""
    project = os.environ.get("CLAUDE_PROJECT_DIR") or event.get("cwd") or "."
    folder = managed(path, project) if path else None
    if folder:
        reason = (f"{folder} is managed by the mobile agent kit: the next kit update replaces this file and "
                  "the edit is lost. Put per-app rules in the project's section of AGENTS.md instead, or "
                  "change the kit itself. Edit anyway only if the developer says so.")
        json.dump({"hookSpecificOutput": {"hookEventName": "PreToolUse", "permissionDecision": "ask",
                                          "permissionDecisionReason": reason}}, sys.stdout)
    return 0


if __name__ == "__main__":
    sys.exit(main())
