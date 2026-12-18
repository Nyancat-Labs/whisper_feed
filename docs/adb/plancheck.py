#!/usr/bin/env python3
"""Check an ADB plan before it goes to the rig (Szept 868, 18 December 2026).

The headless rig session may run only what its allowlist permits (see
docs/RIG_WATCHER.md, "Narrow permissions"): `rig <Helper>`, adb, the ui.py
reader, git pull, sqlite3 and curl to Szept. Anything else is refused at run
time with nobody there to approve it, and the step ends as "needs owner".
This reads every command in a plan (inline `code` and fenced blocks) and
lists what the rig would refuse, so it's fixed before the job is posted.

Use: python3 -I docs/adb/plancheck.py docs/ADB_PLAN_<hash>.md [Block letters]
     e.g. ... ADB_PLAN_a8c5f85.md N M   (only those blocks)
Exit 0: nothing found. 1: something the rig would refuse. 2: usage.
"""
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
TOOLBOX = os.path.join(HERE, "toolbox.sh")

# First words the rig may run, besides the toolbox helpers themselves.
ALLOWED = {"rig", "adb", "python3", "git", "sqlite3", "curl"}
# Read-only filters Claude Code lets through on the far side of a pipe.
FILTERS = {"grep", "head", "tail", "wc", "sort", "uniq", "sed", "awk", "cut", "tr", "paste"}
# Words that are commands the rig refuses (or must not run unattended).
REFUSED = {
    "systemd-run": "use `rig ArmWatch <name> <until>` (pre-installed unit)",
    "systemctl": "use `rig ArmWatch` / `rig StopWatch` / `rig WatchStatus`",
    "sudo": "not on the rig's allowlist: owner job",
    "source": "Claude Code refuses `source`: call `rig <Helper>`",
    ".": "Claude Code refuses `. file`: call `rig <Helper>`",
    "nohup": "nothing may outlive the run: use `rig ArmWatch`",
    "setsid": "nothing may outlive the run: use `rig ArmWatch`",
    "crontab": "not on the allowlist: use `rig ArmWatch`",
    "at": None,  # only when followed by a time, see below
    "bash": "call `rig <Helper>`, not a shell",
    "sh": "call `rig <Helper>`, not a shell",
    "kill": "not on the allowlist: stop a watch with `rig StopWatch`",
    "pkill": "not on the allowlist: stop a watch with `rig StopWatch`",
    "tmux": "nothing may outlive the run: use `rig ArmWatch`",
    "screen": "nothing may outlive the run: use `rig ArmWatch`",
}
# Prose that means "something keeps running after the session" without saying how.
# Only inside a Block: the plan's opening lines are history ("lost its timer").
OUTLIVE = re.compile(r"\b(timer|systemd|overnight watch|outlives?|arm (it|the watch))\b", re.I)


def helpers():
    with open(TOOLBOX, encoding="utf-8") as f:
        return set(re.findall(r"^([A-Z][A-Za-z]+)\(\)", f.read(), re.M))


def blocks(text, wanted):
    """Yield (block letter or '', line number, line). Blocks are '## Block X' headings."""
    block = ""
    for n, line in enumerate(text.splitlines(), 1):
        m = re.match(r"#+\s*Block\s+([A-Z])\b", line)
        if m:
            block = m.group(1)
        elif line.startswith("## "):
            block = ""
        if not wanted or block in wanted:
            yield block, n, line


def commands(text, wanted):
    fence = False
    for block, n, line in blocks(text, wanted):
        if line.strip().startswith("```"):
            fence = not fence
            continue
        if fence:
            s = line.strip()
            if s and not s.startswith("#"):
                yield block, n, s, line
        else:
            for span in re.findall(r"`([^`]+)`", line):
                yield block, n, span.strip(), line


def check(cmd, known):
    """Return a problem for one command, or None. Ignores spans that aren't commands."""
    words = cmd.split()
    if not words:
        return None
    first = words[0]
    if first in known:
        return None if not re.search(r"&&|\|\||;|\$\(", cmd) else "compound command: one helper per call"
    if first == "at":
        return "`at` isn't on the allowlist: use `rig ArmWatch`" if len(words) > 1 and re.match(r"\d", words[1]) else None
    if first in REFUSED:
        return f"`{first}`: {REFUSED[first]}"
    if first not in ALLOWED:
        return None  # a file name, a setting, a quoted line: not a command
    if re.search(r"&&|\|\||;|\$\(|\{", cmd):
        return "compound command (&&, ;, $(…), {…}): Claude Code refuses these unattended; make it a helper"
    for seg in cmd.split("|")[1:]:
        w = seg.split()
        if w and w[0] not in FILTERS:
            return f"pipe into `{w[0]}`: only read-only filters ({', '.join(sorted(FILTERS))})"
    if first == "python3" and "docs/adb/" not in cmd:
        return "python3 only for docs/adb scripts, with -I"
    if first == "git" and (len(words) < 2 or words[1] != "pull"):
        return "git: only `git pull` on the rig"
    return None


def main(argv):
    if len(argv) < 2 or not os.path.isfile(argv[1]):
        print(__doc__.strip().splitlines()[-3])
        return 2
    wanted = set(argv[2:])
    text = open(argv[1], encoding="utf-8").read()
    known = helpers()
    problems = []
    for block, n, cmd, _ in commands(text, wanted):
        p = check(cmd, known)
        if p:
            problems.append(f"line {n} (Block {block or '-'}): `{cmd}`: {p}")
    if "ArmWatch" not in text:
        for block, n, line in blocks(text, wanted):
            if block and OUTLIVE.search(line) and not line.lstrip().startswith(">"):
                problems.append(f"line {n} (Block {block or '-'}): something must outlive the run "
                                f"(\"{OUTLIVE.search(line).group(0)}\") but the plan doesn't say `rig ArmWatch`")
    for p in problems:
        print(p)
    print(f"{len(problems)} problem(s) in {os.path.basename(argv[1])}"
          + (f", blocks {' '.join(sorted(wanted))}" if wanted else ""))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
