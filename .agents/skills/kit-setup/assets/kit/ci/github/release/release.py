#!/usr/bin/env python3
"""Release helper for apps made with the mobile agent kit (decision D38).

Called by the release workflow (`ci/github/release-*.yml`), and runnable by hand:

  release.py bump --file version.properties --part minor   # prints the new version
  release.py changelog --version 1.3.0                     # Unreleased -> [1.3.0] - <today>
  release.py notes --version 1.3.0 --out notes.md          # exit 3: use GitHub's notes

The version lives in one file. Three kinds are understood:

  version.properties   VERSION_NAME=1.2.3            (native Android)
  package.json         "version": "1.2.3"            (Expo; app.config.ts reads it)
  pubspec.yaml         version: 1.2.3+45             (Flutter; the +45 is left alone)

The build number is never in the file: CI passes it as BUILD_NUMBER.

Release notes: with ANTHROPIC_API_KEY set, Claude writes them from the pull requests
merged since the previous tag and the CHANGELOG section. Without a key, or when the call
fails, the command exits 3 and the workflow uses GitHub's generated notes instead.

Python 3.9+, standard library only (the kit's rule 2). Needs `git`, and `gh` for notes.
"""
from __future__ import annotations

import argparse
import datetime as dt
import json
import os
import re
import subprocess
import sys
import urllib.error
import urllib.request
from pathlib import Path

SEMVER = re.compile(r"^(\d+)\.(\d+)\.(\d+)$")
UNRELEASED = re.compile(r"^## \[Unreleased\][^\n]*\n", re.MULTILINE)
NEXT_SECTION = re.compile(r"^## \[", re.MULTILINE)
FALLBACK_EXIT = 3

# Versions: patterns that find the semantic version in each kind of file.
PATTERNS = {
    ".properties": re.compile(r"^(VERSION_NAME\s*=\s*)(\d+\.\d+\.\d+)[ \t]*$", re.MULTILINE),
    ".json": re.compile(r'^(\s*"version"\s*:\s*")(\d+\.\d+\.\d+)(")', re.MULTILINE),
    ".yaml": re.compile(r"^(version:\s*)(\d+\.\d+\.\d+)", re.MULTILINE),
}


def _pattern(path: Path) -> re.Pattern:
    suffix = ".yaml" if path.suffix == ".yml" else path.suffix
    if suffix not in PATTERNS:
        sys.exit(f"release.py: don't know where the version is in {path.name}")
    return PATTERNS[suffix]


def read_version(path: Path) -> str:
    match = _pattern(path).search(path.read_text())
    if not match:
        sys.exit(f"release.py: no X.Y.Z version found in {path}")
    return match.group(2)


def next_version(current: str, part: str) -> str:
    match = SEMVER.match(current)
    if not match:
        sys.exit(f"release.py: {current!r} is not X.Y.Z")
    major, minor, patch = (int(n) for n in match.groups())
    if part == "major":
        return f"{major + 1}.0.0"
    if part == "minor":
        return f"{major}.{minor + 1}.0"
    if part == "patch":
        return f"{major}.{minor}.{patch + 1}"
    sys.exit(f"release.py: part must be major, minor or patch, not {part!r}")


def write_version(path: Path, version: str) -> None:
    text = path.read_text()
    new = _pattern(path).sub(lambda m: m.group(1) + version + (m.group(3) if m.lastindex == 3 else ""), text, count=1)
    path.write_text(new)


# Changelog: Keep a Changelog (keepachangelog.com), newest first, an Unreleased section on top.


def unreleased_section(text: str) -> str:
    """The body of the Unreleased section, without its heading."""
    head = UNRELEASED.search(text)
    if not head:
        sys.exit("release.py: CHANGELOG.md has no '## [Unreleased]' section")
    rest = text[head.end():]
    end = NEXT_SECTION.search(rest)
    return (rest[: end.start()] if end else rest).strip("\n")


def roll_changelog(text: str, version: str, date: str) -> str:
    """Move the Unreleased entries under a new `## [version] - date` heading."""
    body = unreleased_section(text)
    head = UNRELEASED.search(text)
    rest = text[head.end():]
    end = NEXT_SECTION.search(rest)
    after = rest[end.start():] if end else ""
    entries = body if body.strip() else "No changes listed."
    return f"{text[: head.start()]}## [Unreleased]\n\n## [{version}] - {date}\n\n{entries}\n\n{after}".rstrip("\n") + "\n"


def section_for(text: str, version: str) -> str:
    match = re.search(rf"^## \[{re.escape(version)}\][^\n]*\n", text, re.MULTILINE)
    if not match:
        return ""
    rest = text[match.end():]
    end = NEXT_SECTION.search(rest)
    return (rest[: end.start()] if end else rest).strip()


# Release notes.

API_URL = "https://api.anthropic.com/v1/messages"
NOTES_PROMPT = """You write the release notes for version {version} of a mobile app.

Readers are the app's testers and the people who decide on its release, not developers.
Write in plain words:
- one short paragraph on what this release is about;
- then "### New", "### Changed" and "### Fixed", each a list of what someone using the
  app will notice, one line per item, with the pull request number in brackets;
- leave out a heading that would be empty, and leave out internal work (refactors,
  tests, build and CI changes) unless it changes what users get.
Use only what the changelog and the pull requests below say. Don't invent features,
numbers or dates. Answer with the notes in Markdown and nothing else.

<changelog>
{changelog}
</changelog>

<pull_requests>
{pulls}
</pull_requests>
"""


def run(*cmd: str) -> str:
    return subprocess.run(cmd, check=True, text=True, capture_output=True).stdout.strip()


def previous_tag(version: str) -> str | None:
    try:
        tags = run("git", "tag", "--list", "v*", "--sort=-v:refname").splitlines()
    except subprocess.CalledProcessError:
        return None
    return next((t for t in tags if t != f"v{version}"), None)


def merged_pulls(since_tag: str | None) -> list[dict]:
    search = []
    if since_tag:
        search = ["--search", "merged:>=" + run("git", "log", "-1", "--format=%cI", since_tag)]
    out = run("gh", "pr", "list", "--state", "merged", "--limit", "200",
              "--json", "number,title,body,url", *search)
    return json.loads(out or "[]")


def ask_claude(prompt: str, key: str) -> str | None:
    body = {
        "model": os.environ.get("RELEASE_NOTES_MODEL", "claude-opus-5-5"),
        "max_tokens": 16000,
        "output_config": {"effort": "low"},
        # If a safety classifier declines, the API retries on a fallback model itself.
        "fallbacks": "default",
        "messages": [{"role": "user", "content": prompt}],
    }
    request = urllib.request.Request(
        API_URL,
        data=json.dumps(body).encode(),
        headers={
            "content-type": "application/json",
            "x-api-key": key,
            "anthropic-version": "2026-10-21",
            "anthropic-beta": "server-side-fallback-2026-07-01",
        },
    )
    try:
        with urllib.request.urlopen(request, timeout=300) as response:
            message = json.load(response)
    except (urllib.error.URLError, TimeoutError, json.JSONDecodeError) as error:
        print(f"release.py: the Claude API call failed ({error})", file=sys.stderr)
        return None
    if message.get("stop_reason") not in ("end_turn", "stop_sequence"):
        print(f"release.py: no usable notes (stop_reason {message.get('stop_reason')})", file=sys.stderr)
        return None
    text = "".join(b.get("text", "") for b in message.get("content", []) if b.get("type") == "text").strip()
    return text or None


def notes(version: str, changelog: Path, out: Path) -> int:
    key = os.environ.get("ANTHROPIC_API_KEY", "")
    if not key:
        print("release.py: no ANTHROPIC_API_KEY; using GitHub's generated notes", file=sys.stderr)
        return FALLBACK_EXIT
    section = section_for(changelog.read_text(), version) if changelog.exists() else ""
    try:
        pulls = merged_pulls(previous_tag(version))
    except (subprocess.CalledProcessError, FileNotFoundError, json.JSONDecodeError) as error:
        print(f"release.py: couldn't list merged pull requests ({error})", file=sys.stderr)
        return FALLBACK_EXIT
    listing = "\n\n".join(f"#{p['number']} {p['title']}\n{(p.get('body') or '').strip()[:4000]}" for p in pulls)
    text = ask_claude(NOTES_PROMPT.format(version=version, changelog=section or "(empty)", pulls=listing or "(none)"), key)
    if not text:
        return FALLBACK_EXIT
    out.write_text(text + "\n")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    sub = parser.add_subparsers(dest="command", required=True)

    p = sub.add_parser("version", help="print the current version")
    p.add_argument("--file", type=Path, required=True)

    p = sub.add_parser("bump", help="raise the version in its file and print it")
    p.add_argument("--file", type=Path, required=True)
    p.add_argument("--part", choices=["major", "minor", "patch"], required=True)

    p = sub.add_parser("changelog", help="move the Unreleased entries under the new version")
    p.add_argument("--version", required=True)
    p.add_argument("--file", type=Path, default=Path("CHANGELOG.md"))
    p.add_argument("--date", default=dt.date.today().isoformat())

    p = sub.add_parser("notes", help="write release notes with Claude; exit 3 to fall back")
    p.add_argument("--version", required=True)
    p.add_argument("--changelog", type=Path, default=Path("CHANGELOG.md"))
    p.add_argument("--out", type=Path, required=True)

    args = parser.parse_args(argv)
    if args.command == "version":
        print(read_version(args.file))
    elif args.command == "bump":
        version = next_version(read_version(args.file), args.part)
        write_version(args.file, version)
        print(version)
    elif args.command == "changelog":
        args.file.write_text(roll_changelog(args.file.read_text(), args.version, args.date))
    elif args.command == "notes":
        return notes(args.version, args.changelog, args.out)
    return 0


if __name__ == "__main__":
    sys.exit(main())
