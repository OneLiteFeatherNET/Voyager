#!/usr/bin/env python3
"""Check the Voyager agent team against the rules of the agent-team spec (design D6)."""
import argparse
import re
import sys
from pathlib import Path

# Documented subagent frontmatter fields. Fallback list, taken from the brief because
# https://code.claude.com/docs/en/sub-agents was not fetched when this was written.
DOCUMENTED_FIELDS = {
    "name", "description", "tools", "disallowedTools", "model", "effort", "memory",
    "skills", "hooks", "mcpServers", "permissionMode", "isolation", "color",
    "maxTurns", "background", "initialPrompt",
}
EFFORTS = {"low", "medium", "high", "xhigh", "max"}

NAMES = [
    "voyager-game-director", "voyager-producer", "voyager-game-designer",
    "voyager-level-designer", "voyager-spec-writer", "voyager-researcher",
    "voyager-genre-researcher", "voyager-vanilla-reference", "voyager-player-insights",
    "voyager-tech-lead", "voyager-gameplay-developer", "voyager-platform-developer",
    "voyager-test-engineer", "voyager-ops-engineer", "voyager-tech-reviewer",
    "voyager-red-team", "voyager-docs-writer",
]
_OPUS = {"voyager-red-team"}
_SONNET = {
    "voyager-game-director", "voyager-game-designer", "voyager-genre-researcher",
    "voyager-player-insights", "voyager-tech-lead", "voyager-tech-reviewer",
}
MODEL_MAP = {n: "opus" if n in _OPUS else "sonnet" if n in _SONNET else "haiku" for n in NAMES}
READ_ONLY = {
    "voyager-game-designer", "voyager-genre-researcher", "voyager-vanilla-reference",
    "voyager-player-insights", "voyager-tech-reviewer", "voyager-red-team",
}
JAVA_STYLE = {
    "voyager-tech-lead", "voyager-gameplay-developer", "voyager-platform-developer",
    "voyager-test-engineer", "voyager-ops-engineer", "voyager-tech-reviewer",
}
CODENAMES = [
    "Compass", "Pulse", "Scribe", "Lumen", "Flightplan", "Atlas", "Helix", "Bedrock",
    "Drift", "Thrust", "Origami", "Vault", "Hangar", "Scout", "Forge", "Lattice",
    "Quench", "Vector", "Piston", "Spark", "Glint", "Beacon", "Anvil", "Loom",
]
CODENAME_RE = re.compile(r"\b(%s)\b" % "|".join(CODENAMES))
STAGE_SKILLS = ["feedback", "digest", "decide", "rnd-review", "slice", "release"]
MODULES = {
    "voyager-api", "voyager-physics", "voyager-race", "voyager-platform", "voyager-server",
    "voyager-setup", "voyager-cloudnet-bridge", "voyager-fitness", "voyager-persistence",
}
ID_RE = re.compile(r"voyager-[a-z]+(?:-[a-z]+)*")
TEAM_PATH = ".claude/agent-memory/team/"


def parse_frontmatter(text):
    """Return (fields, body, body_start_line). Values are str or list[str]."""
    lines = text.split("\n")
    if not lines or lines[0].strip() != "---":
        return {}, text, 1
    end = next((i for i in range(1, len(lines)) if lines[i].strip() == "---"), None)
    if end is None:
        return {}, text, 1
    fields, key = {}, None
    for line in lines[1:end]:
        m = re.match(r"^([A-Za-z][\w-]*):\s*(.*)$", line)
        if m:
            key, val = m.group(1), m.group(2).strip()
            if re.fullmatch(r"[>|][+-]?\d*", val):  # block scalar indicator
                fields[key] = ""
            else:
                fields[key] = val.strip("\"'") if val else []
        elif key and line.strip() and line[0] in " \t" and not re.match(r"^\s*-\s+", line) \
                and isinstance(fields[key], (str, list)) and not (
                    isinstance(fields[key], list) and fields[key]):
            # continuation line of a block scalar or a plain multi-line value
            prev = fields[key] if isinstance(fields[key], str) else ""
            fields[key] = f"{prev} {line.strip()}".strip()
        elif key and re.match(r"^\s*-\s+", line) and isinstance(fields[key], list):
            fields[key].append(re.sub(r"^\s*-\s+", "", line).strip().strip("\"'"))
    return fields, "\n".join(lines[end + 1:]), end + 2


def as_list(value):
    if isinstance(value, list):
        return [x.strip() for v in value for x in v.split(",") if x.strip()]
    return [x.strip() for x in value.split(",") if x.strip()]


def start_item(body):
    """First list item under a heading containing 'Start of every task', or None."""
    inside = False
    for line in body.split("\n"):
        if re.match(r"^#+\s", line):
            if inside:
                return None
            inside = "Start of every task" in line
        elif inside and re.match(r"^\s*(?:\d+[.)]|[-*])\s+", line):
            return line
    return None


def agent_section(text):
    """Lines (number, text) from the first '## ' heading containing 'Agent' to the next '## '."""
    out, inside = [], False
    for n, line in enumerate(text.split("\n"), 1):
        if line.startswith("## "):
            if inside:
                break
            inside = "Agent" in line
        if inside:
            out.append((n, line))
    return out


def check(root):
    root = Path(root)
    v = []

    def add(path, rule, msg):
        v.append((str(path), rule, msg))

    agents_dir = root / ".claude/agents"
    files = {p.stem: p for p in sorted(agents_dir.glob("*.md"))} if agents_dir.is_dir() else {}
    rel = lambda p: str(Path(p).relative_to(root))

    # Rule 9
    for n, p in files.items():
        if n not in NAMES:
            add(rel(p), "agent-set", f"unknown agent file {n}")
    for n in NAMES:
        if n not in files:
            add(f".claude/agents/{n}.md", "agent-set", f"missing agent {n}")

    for n, p in files.items():
        f, body, start = parse_frontmatter(p.read_text())
        r = rel(p)
        for k in f:  # rule 1
            if k not in DOCUMENTED_FIELDS:
                add(r, "frontmatter-field", f"undocumented field {k}")
        if n in MODEL_MAP:  # rule 2
            if f.get("model") != MODEL_MAP[n]:
                add(r, "model", f"model {f.get('model') or '(none)'} but expected {MODEL_MAP[n]}")
        if not f.get("effort"):
            add(r, "effort", "effort is missing")
        elif f["effort"] not in EFFORTS:
            add(r, "effort", f"effort {f['effort']} not in {sorted(EFFORTS)}")
        desc = f.get("description")  # rule 3
        words = len(desc.split()) if isinstance(desc, str) else 0
        if words > 60:
            add(r, "description", f"description has {words} words, at most 60 allowed")
        if f.get("memory") != "project":  # rule 4
            add(r, "memory", "memory must be project")
        if n in READ_ONLY:  # rule 5
            have = set(as_list(f.get("disallowedTools", [])))
            for t in ("Edit", "Write", "Bash"):
                if t not in have:
                    add(r, "read-only", f"disallowedTools lacks {t}")
        if n in JAVA_STYLE and "java-style" not in as_list(f.get("skills", [])):  # rule 6
            add(r, "java-style", "skills must list java-style")
        for i, line in enumerate(body.split("\n"), start):  # rule 7
            for m in CODENAME_RE.finditer(line):
                add(r, "codename", f"persona codename {m.group(1)} at line {i}")
        item = start_item(body)  # rule 12
        if item is None or TEAM_PATH not in item or "read" not in item.lower():
            add(r, "team-memory",
                f"first item under 'Start of every task' must say Read and name {TEAM_PATH}")
        if f.get("name") != n:
            add(r, "name", f"name {f.get('name') or '(none)'} must equal file name {n}")

    claude = root / "CLAUDE.md"  # rules 7 and 8
    if claude.is_file():
        section = agent_section(claude.read_text())
        ids = []
        for n, line in section:
            for m in CODENAME_RE.finditer(line):
                add("CLAUDE.md", "codename", f"persona codename {m.group(1)} at line {n}")
            if line.lstrip().startswith("|"):
                cell = line.strip().strip("|").split("|")[0]
                ids += ID_RE.findall(cell)
        for n in files:
            if ids.count(n) == 0:
                add("CLAUDE.md", "claude-table", f"no row for {n}")
            elif ids.count(n) > 1:
                add("CLAUDE.md", "claude-table", f"{n} listed more than once")
        for i in sorted(set(ids)):
            if i not in files:
                add("CLAUDE.md", "claude-table", f"row {i} has no agent file")
    else:
        add("CLAUDE.md", "claude-table", "CLAUDE.md is missing")

    for s in STAGE_SKILLS:  # rule 10
        p = root / ".claude/skills" / s / "SKILL.md"
        rp = f".claude/skills/{s}/SKILL.md"
        if not p.is_file():
            add(rp, "stage-skill", f"stage skill {s} has no SKILL.md")
            continue
        text, fenced = p.read_text(), False
        for line in text.split("\n"):
            if line.lstrip().startswith("```"):
                fenced = not fenced
            for m in ID_RE.finditer(line):
                i = m.group(0)
                if i in MODULES or i in files:
                    continue
                if fenced and line[m.end():m.end() + 1] == "/":
                    continue
                add(rp, "stage-skill", f"skill {s} names {i} which has no agent file")

    policy = root / "docs/reference/decision-policy.md"  # rule 11
    rp = "docs/reference/decision-policy.md"
    if not policy.is_file():
        add(rp, "decision-policy", "decision policy file is missing")
    else:
        text = policy.read_text()
        for lvl in ("A", "B", "C"):
            if not re.search(rf"^## Level {lvl}\b", text, re.M):
                add(rp, "decision-policy", f"missing heading ## Level {lvl}")

    mem = root / ".claude/agent-memory"
    if mem.is_dir():
        for d in sorted(mem.iterdir()):
            if d.is_dir() and d.name != "team" and d.name not in files:
                add(rel(d), "agent-memory", f"memory directory {d.name} has no agent file")

    if not (root / ".claude/skills/java-style/SKILL.md").is_file():
        add(".claude/skills/java-style/SKILL.md", "java-style", "java-style skill is missing")

    if not (root / TEAM_PATH / "MEMORY.md").is_file():  # rule 12
        add(f"{TEAM_PATH}MEMORY.md", "team-memory", "team memory file is missing")
    return list(dict.fromkeys(v))


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--root", default=str(Path(__file__).resolve().parent.parent))
    args = ap.parse_args(argv)
    violations = check(args.root)
    for p, rule, msg in violations:
        print(f"{p}: {rule}: {msg}")
    if violations:
        return 1
    print("agent team check: OK")
    return 0


if __name__ == "__main__":
    sys.exit(main())
