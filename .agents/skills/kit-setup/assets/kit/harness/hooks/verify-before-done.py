#!/usr/bin/env python3
"""Claude Code Stop hook: don't end a turn with a finished change that wasn't verified.

Looks at the active OpenSpec changes (openspec/changes/<name>/, not the archive) whose
tasks.md changed in the last 12 hours. When every task is ticked, or only the
verification task is left, and tasks.md links no report that exists under .agents/runs/,
the agent is sent back once to run the verify-change skill, or to say plainly why it
stops first (a check-in with the developer is a good reason). It never loops: when Claude
is already continuing because of a stop hook, this one lets it stop.

Installed by the kit with --harness; see .agents/kit/docs/harnesses.md.
Python 3.9+, standard library only.
"""
from __future__ import annotations

import json
import os
import re
import sys
import time
from pathlib import Path

RECENT = 12 * 3600
TASK = re.compile(r"^\s*- \[( |x|X)\]\s*(.*)$")
# The verification task, as the kit's tasks.md template words it: "2.2 Verify on each platform ...
# (verify-change skill)". Not "Write the flows the scenarios' VERIFY lines name".
VERIFY_TASK = re.compile(r"^(\d+(\.\d+)*\s+)?verify\b|verify-change", re.IGNORECASE)
REPORT = re.compile(r"\.agents/runs/[^\s)\]>`'\"]*report\.md")


def unverified(tasks: Path, project: Path) -> str | None:
    """Why this change looks finished but unverified, or None."""
    text = tasks.read_text(errors="replace")
    boxes = [m.groups() for m in map(TASK.match, text.splitlines()) if m]
    if not boxes:
        return None
    open_tasks = [label for mark, label in boxes if mark == " "]
    if any(not VERIFY_TASK.search(label) for label in open_tasks):
        return None                                  # still implementing
    if any((project / link).is_file() for link in REPORT.findall(text)):
        return None
    name = tasks.parent.name
    if open_tasks:
        return f"{name}: every task but verification is ticked, and no report is linked"
    return f"{name}: every task is ticked, but tasks.md links no report that exists under .agents/runs/"


def main() -> int:
    try:
        event = json.load(sys.stdin)
    except ValueError:
        return 0
    if event.get("stop_hook_active"):
        return 0
    project = Path(os.environ.get("CLAUDE_PROJECT_DIR") or event.get("cwd") or ".")
    changes = project / "openspec/changes"
    if not changes.is_dir():
        return 0
    now = time.time()
    found = []
    for tasks in sorted(changes.glob("*/tasks.md")):
        if tasks.parent.name == "archive" or now - tasks.stat().st_mtime > RECENT:
            continue
        why = unverified(tasks, project)
        if why:
            found.append(why)
    if found:
        reason = ("A change looks finished but isn't verified (" + "; ".join(found) + "). Before calling it done, "
                  "run the verify-change skill (or hand it to the change-verifier subagent) and link the report in "
                  "tasks.md. If you are stopping on purpose, for example to check in with the developer or because "
                  "a device isn't available, say so in one line and stop.")
        json.dump({"decision": "block", "reason": reason}, sys.stdout)
    return 0


if __name__ == "__main__":
    sys.exit(main())
