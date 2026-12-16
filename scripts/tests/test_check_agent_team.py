"""Tests for scripts/check-agent-team.py. Each test builds its own fixture tree."""
import importlib.util
import io
import tempfile
import unittest
from contextlib import redirect_stdout
from pathlib import Path

SCRIPT = Path(__file__).resolve().parent.parent / "check-agent-team.py"
spec = importlib.util.spec_from_file_location("check_agent_team", SCRIPT)
cat = importlib.util.module_from_spec(spec)
spec.loader.exec_module(cat)

NAMES = [
    "voyager-game-director", "voyager-producer", "voyager-game-designer",
    "voyager-level-designer", "voyager-spec-writer", "voyager-researcher",
    "voyager-genre-researcher", "voyager-vanilla-reference", "voyager-player-insights",
    "voyager-tech-lead", "voyager-gameplay-developer", "voyager-platform-developer",
    "voyager-test-engineer", "voyager-ops-engineer", "voyager-tech-reviewer",
    "voyager-red-team", "voyager-docs-writer",
]
STAGE = ["feedback", "digest", "decide", "rnd-review", "slice", "release"]


def agent_text(agent, **over):
    name = agent
    model = cat.MODEL_MAP[name]
    fields = {
        "name": name,
        "description": "Owns one result. Delegate when needed.",
        "tools": "Read, Grep",
        "model": model,
        "effort": "medium",
        "memory": "project",
    }
    if name in cat.READ_ONLY:
        fields["disallowedTools"] = "Edit, Write, Bash"
    if name in cat.JAVA_STYLE:
        fields["skills"] = ["java-style"]
    fields.update(over)
    lines = ["---"]
    for k, v in fields.items():
        if v is None:
            continue
        if isinstance(v, list):
            lines.append(f"{k}:")
            lines += [f"  - {i}" for i in v]
        else:
            lines.append(f"{k}: {v}")
    lines += ["---", "", "## Start of every task", "",
              "1. Read `.claude/agent-memory/team/MEMORY.md` first.", ""]
    return "\n".join(lines)


def build(root, agent_over=None, body_extra=None):
    agent_over = agent_over or {}
    body_extra = body_extra or {}
    (root / ".claude/agents").mkdir(parents=True)
    for n in NAMES:
        (root / ".claude/agents" / f"{n}.md").write_text(
            agent_text(n, **agent_over.get(n, {})) + body_extra.get(n, ""))
    rows = "\n".join(f"| `{n}` | use it |" for n in NAMES)
    (root / "CLAUDE.md").write_text(
        f"# X\n\n## Agent Team\n\n| Agent | Use |\n|---|---|\n{rows}\n\n## Other\n\nCompass here\n")
    for s in STAGE:
        d = root / ".claude/skills" / s
        d.mkdir(parents=True)
        (d / "SKILL.md").write_text(f"# {s}\nUse `voyager-producer` and voyager-api.\n")
    (root / "docs/reference").mkdir(parents=True)
    (root / "docs/reference/decision-policy.md").write_text(
        "# P\n## Level A\n## Level B\n## Level C\n")
    (root / ".claude/agent-memory/team").mkdir(parents=True)
    (root / ".claude/agent-memory/team/MEMORY.md").write_text("# m\n")
    (root / ".claude/skills/java-style").mkdir(parents=True)
    (root / ".claude/skills/java-style/SKILL.md").write_text("# java-style\n")


class CheckTest(unittest.TestCase):
    def run_check(self, **kw):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        root = Path(tmp.name)
        build(root, **kw)
        return root, cat.check(root)

    def rules(self, violations):
        return [v[1] for v in violations]

    def test_valid_tree_passes(self):
        _, v = self.run_check()
        self.assertEqual(v, [])

    def test_persona_field_fails(self):
        _, v = self.run_check(agent_over={"voyager-producer": {"persona": "x"}})
        self.assertTrue(any(r == "frontmatter-field" and "persona" in m and "voyager-producer" in p
                            for p, r, m in v), v)

    def test_unknown_agent_file_fails(self):
        root, _ = self.run_check()
        (root / ".claude/agents/voyager-extra.md").write_text(agent_text("voyager-producer"))
        v = cat.check(root)
        self.assertTrue(any(r == "agent-set" and "voyager-extra" in m for _, r, m in v), v)

    def test_missing_agent_file_fails(self):
        root, _ = self.run_check()
        (root / ".claude/agents/voyager-red-team.md").unlink()
        v = cat.check(root)
        self.assertTrue(any(r == "agent-set" and "voyager-red-team" in m for _, r, m in v), v)

    def test_missing_effort_fails(self):
        _, v = self.run_check(agent_over={"voyager-producer": {"effort": None}})
        self.assertTrue(any(r == "effort" for _, r, _m in v), v)

    def test_invalid_effort_fails(self):
        _, v = self.run_check(agent_over={"voyager-producer": {"effort": "huge"}})
        self.assertIn("effort", self.rules(v))

    def test_wrong_model_fails(self):
        _, v = self.run_check(agent_over={"voyager-red-team": {"model": "haiku"}})
        self.assertTrue(any(r == "model" and "haiku" in m and "opus" in m for _, r, m in v), v)

    def test_long_description_fails(self):
        _, v = self.run_check(agent_over={"voyager-producer": {"description": "w " * 61}})
        self.assertTrue(any(r == "description" and "61" in m for _, r, m in v), v)

    def test_sixty_word_description_passes(self):
        _, v = self.run_check(agent_over={"voyager-producer": {"description": "w " * 60}})
        self.assertEqual(v, [])

    def test_read_only_agent_with_write_fails(self):
        _, v = self.run_check(agent_over={"voyager-red-team": {"disallowedTools": "Edit, Write"}})
        self.assertTrue(any(r == "read-only" and "Bash" in m for _, r, m in v), v)

    def test_java_agent_without_skill_fails(self):
        _, v = self.run_check(agent_over={"voyager-tech-lead": {"skills": None}})
        self.assertTrue(any(r == "java-style" and "tech-lead" in p for p, r, _m in v), v)

    def test_missing_memory_fails(self):
        _, v = self.run_check(agent_over={"voyager-producer": {"memory": None}})
        self.assertIn("memory", self.rules(v))

    def test_codename_in_body_fails_with_line(self):
        _, v = self.run_check(body_extra={"voyager-producer": "\nAsk Compass.\n"})
        self.assertTrue(any(r == "codename" and "Compass" in m and "line" in m for _, r, m in v), v)

    def test_lowercase_word_is_not_codename(self):
        _, v = self.run_check(body_extra={"voyager-producer": "\nvector math and spark.\n"})
        self.assertEqual(v, [])

    def test_codename_in_claude_md_agent_section_fails(self):
        root, _ = self.run_check()
        p = root / "CLAUDE.md"
        p.write_text(p.read_text().replace("use it |", "use it Atlas |", 1))
        v = cat.check(root)
        self.assertTrue(any(r == "codename" and p.name in pp for pp, r, _m in v), v)

    def test_codename_outside_agent_section_ignored(self):
        _, v = self.run_check()  # fixture has "Compass" under ## Other
        self.assertEqual(v, [])

    def test_missing_table_row_fails(self):
        root, _ = self.run_check()
        p = root / "CLAUDE.md"
        p.write_text(p.read_text().replace("| `voyager-red-team` | use it |\n", ""))
        v = cat.check(root)
        self.assertTrue(any(r == "claude-table" and "voyager-red-team" in m for _, r, m in v), v)

    def test_extra_table_row_fails(self):
        root, _ = self.run_check()
        p = root / "CLAUDE.md"
        p.write_text(p.read_text().replace("\n## Other", "| `voyager-ghost` | x |\n\n## Other"))
        v = cat.check(root)
        self.assertTrue(any(r == "claude-table" and "voyager-ghost" in m for _, r, m in v), v)

    def test_skill_naming_missing_agent_fails(self):
        root, _ = self.run_check()
        (root / ".claude/skills/slice/SKILL.md").write_text("use voyager-nobody now")
        v = cat.check(root)
        self.assertTrue(any(r == "stage-skill" and "voyager-nobody" in m and "slice" in p
                            for p, r, m in v), v)

    def test_skill_module_name_is_ignored(self):
        _, v = self.run_check()  # fixture names voyager-api
        self.assertEqual(v, [])

    def test_missing_stage_skill_fails(self):
        root, _ = self.run_check()
        (root / ".claude/skills/release/SKILL.md").unlink()
        v = cat.check(root)
        self.assertTrue(any(r == "stage-skill" and "release" in p for p, r, _m in v), v)

    def test_policy_missing_heading_fails(self):
        root, _ = self.run_check()
        (root / "docs/reference/decision-policy.md").write_text("## Level A\n## Level B\n")
        v = cat.check(root)
        self.assertTrue(any(r == "decision-policy" and "Level C" in m for _, r, m in v), v)

    def test_policy_missing_file_fails(self):
        root, _ = self.run_check()
        (root / "docs/reference/decision-policy.md").unlink()
        self.assertIn("decision-policy", self.rules(cat.check(root)))

    def test_team_memory_missing_fails(self):
        root, _ = self.run_check()
        (root / ".claude/agent-memory/team/MEMORY.md").unlink()
        self.assertIn("team-memory", self.rules(cat.check(root)))

    def test_agent_body_without_team_path_fails(self):
        root, _ = self.run_check()
        f = root / ".claude/agents/voyager-producer.md"
        f.write_text(f.read_text().replace(".claude/agent-memory/team/", "nothing"))
        v = cat.check(root)
        self.assertTrue(any(r == "team-memory" and "voyager-producer" in p for p, r, _m in v), v)

    def test_block_scalar_description_counts_all_words(self):
        for ind in (">", "|", ">-"):
            with self.subTest(indicator=ind):
                desc = ind + "\n  " + "\n  ".join(["w w w w w w"] * 11)  # 66 words
                _, v = self.run_check(agent_over={"voyager-producer": {"description": desc}})
                self.assertTrue(any(r == "description" and "66" in m for _, r, m in v), v)

    def test_short_block_scalar_description_passes(self):
        _, v = self.run_check(agent_over={"voyager-producer": {"description": ">\n  one two\n  three"}})
        self.assertEqual(v, [])

    def test_plain_multiline_description_counts_all_words(self):
        desc = "start\n  " + "\n  ".join(["w w w w w w"] * 11)  # 67 words
        _, v = self.run_check(agent_over={"voyager-producer": {"description": desc}})
        self.assertTrue(any(r == "description" and "67" in m for _, r, m in v), v)

    def test_name_must_equal_file_stem(self):
        _, v = self.run_check(agent_over={"voyager-producer": {"name": "voyager-other"}})
        self.assertTrue(any(r == "name" and "voyager-producer" in p and "voyager-other" in m
                            for p, r, m in v), v)

    def test_missing_name_fails(self):
        _, v = self.run_check(agent_over={"voyager-producer": {"name": None}})
        self.assertIn("name", self.rules(v))

    def test_team_path_outside_start_heading_fails(self):
        root, _ = self.run_check()
        f = root / ".claude/agents/voyager-producer.md"
        f.write_text(f.read_text().replace("## Start of every task", "## Something else"))
        v = cat.check(root)
        self.assertTrue(any(r == "team-memory" and "voyager-producer" in p for p, r, _m in v), v)

    def test_first_list_item_without_read_fails(self):
        root, _ = self.run_check()
        f = root / ".claude/agents/voyager-producer.md"
        f.write_text(f.read_text().replace("1. Read `", "1. Skim `"))
        v = cat.check(root)
        self.assertTrue(any(r == "team-memory" and "voyager-producer" in p for p, r, _m in v), v)

    def test_team_path_only_in_second_item_fails(self):
        root, _ = self.run_check()
        f = root / ".claude/agents/voyager-producer.md"
        f.write_text(f.read_text().replace(
            "1. Read `.claude/agent-memory/team/MEMORY.md` first.",
            "1. Read the docs.\n2. Read `.claude/agent-memory/team/MEMORY.md`."))
        v = cat.check(root)
        self.assertTrue(any(r == "team-memory" and "voyager-producer" in p for p, r, _m in v), v)

    def test_lowercase_read_in_first_item_passes(self):
        root, _ = self.run_check()
        f = root / ".claude/agents/voyager-producer.md"
        f.write_text(f.read_text().replace("1. Read `", "1. please read `"))
        self.assertEqual(cat.check(root), [])

    def test_leftover_memory_directory_fails(self):
        root, _ = self.run_check()
        (root / ".claude/agent-memory/voyager-scientist").mkdir()
        v = cat.check(root)
        self.assertTrue(any(r == "agent-memory" and "voyager-scientist" in m for _, r, m in v), v)

    def test_memory_directory_of_existing_agent_passes(self):
        root, _ = self.run_check()
        (root / ".claude/agent-memory/voyager-producer").mkdir()
        self.assertEqual(cat.check(root), [])

    def test_missing_java_style_skill_fails(self):
        root, _ = self.run_check()
        (root / ".claude/skills/java-style/SKILL.md").unlink()
        v = cat.check(root)
        self.assertTrue(any(r == "java-style" and "java-style/SKILL.md" in p for p, r, _m in v), v)

    def test_cli_output_and_exit_codes(self):
        root, _ = self.run_check()
        buf = io.StringIO()
        with redirect_stdout(buf):
            self.assertEqual(cat.main(["--root", str(root)]), 0)
        self.assertEqual(buf.getvalue().strip(), "agent team check: OK")
        (root / ".claude/agents/voyager-red-team.md").unlink()
        buf = io.StringIO()
        with redirect_stdout(buf):
            self.assertEqual(cat.main(["--root", str(root)]), 1)
        self.assertRegex(buf.getvalue().splitlines()[0], r"^[^:]+: agent-set: .+")


if __name__ == "__main__":
    unittest.main()
