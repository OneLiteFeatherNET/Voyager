## 1. Check first (red)

- [ ] 1.1 Write unit tests for `scripts/check-agent-team.py`: one failing fixture per rule in design.md D6, in temp directories, with no wall-clock or network access (F.I.R.S.T.).
- [ ] 1.2 Implement the stdlib-only script so that the tests pass. Run it against today's 24 agent files and record the failures for rules 1 to 9 as the red bar in the code PR body.

## 2. Reference material and decision policy

- [ ] 2.1 Move the material named in design.md D4 out of the old agent bodies into `docs/reference/devops/`, `docs/reference/player-psychology-checklist.md`, `docs/reference/research-method.md` and `docs/reference/doc-templates.md`.
- [ ] 2.2 Write `docs/reference/decision-policy.md` per design.md D9:
  - vision, draft principles and red lines, marked "awaiting owner approval";
  - levels A, B and C, the start configuration and the widening rule;
  - how decisions are recorded.

## 3. Memory migration

- [ ] 3.1 Move the notes of `voyager-tech-writer` and `voyager-scientist` into `.claude/agent-memory/voyager-docs-writer/` with `git mv`. Merge the two `MEMORY.md` indexes, and flag the legacy-ECS notes as history in their first line.
- [ ] 3.2 Keep `.claude/agent-memory/voyager-researcher/` and confirm that its index still resolves.
- [ ] 3.3 Create `.claude/agent-memory/team/MEMORY.md` (design.md D12) with the note format and no notes yet.

## 4. The seventeen agents (each step turns part of the check green)

- [ ] 4.1 Settle design.md open question 5 (memory on read-only agents) with one test agent before writing the read-only agents.
- [ ] 4.2 Lead: write `voyager-game-director` and `voyager-producer`. The director's body cites the decision policy, and the producer's body holds the triage, digest and error-rate procedure.
- [ ] 4.3 Design: write `voyager-game-designer`, `voyager-level-designer` and `voyager-spec-writer`.
- [ ] 4.4 Research: write `voyager-researcher`, `voyager-genre-researcher`, `voyager-vanilla-reference` and `voyager-player-insights`.
- [ ] 4.5 Engineering: write `voyager-tech-lead`, `voyager-gameplay-developer`, `voyager-platform-developer`, `voyager-test-engineer` and `voyager-ops-engineer`. They target the rebuild (`voyager/*`), Java 25 and JUnit 6.
- [ ] 4.6 Quality and community: write `voyager-tech-reviewer`, `voyager-red-team` and `voyager-docs-writer`.
- [ ] 4.7 Delete the 24 old agent files.

## 5. Stage skills

- [ ] 5.1 Write `.claude/skills/feedback/SKILL.md` per design.md D8 and D10:
  - split the owner's text into points;
  - strip personal data;
  - file or extend `playtest-feedback` tasks in the owner's Vikunja project (design.md D10);
  - have the insights agent group the points;
  - have the producer assign a level and a route;
  - reply to the owner.

  Create the Vikunja project and the labels `playtest-feedback`, `level-a`, `level-b` and `level-c`.
- [ ] 5.2 Write `.claude/skills/digest/SKILL.md` per design.md D11. First confirm which push channel the harness offers for sending the artifact link to the owner's devices. Publish a first report from a sample state and record the artifact link and push result in the PR body.
- [ ] 5.3 Write `.claude/skills/decide/SKILL.md` and `.claude/skills/rnd-review/SKILL.md`.
- [ ] 5.4 Write `.claude/skills/slice/SKILL.md`, with Red/Green TDD in a worktree and the gates from D8, and `.claude/skills/release/SKILL.md`.
- [ ] 5.5 Dry-run `feedback` on a sample text with two points against a scratch Vikunja project, and record the reply in the PR body.

## 6. CLAUDE.md, skills and guides

- [ ] 6.1 Replace the "Agent Team Workflow (MANDATORY)" section of `CLAUDE.md` per design.md D7, including the decision policy summary in place of "Human in the Loop (ALWAYS)".
- [ ] 6.2 Remove the codename line from `.claude/skills/create-pr.md`, and grep `.claude/skills/` for agent IDs that no longer exist.
- [ ] 6.3 Write `docs/guides/how-to-use-the-agent-team.md` (which agent and which skill when, the three-month usage review) and `docs/guides/how-to-give-playtest-feedback.md`, which covers what the owner writes after a round, what happens next, and how to read and veto the daily report.

## 7. Enforce, validate and open the code PR

- [ ] 7.1 Add the check step to `.github/workflows/pr-lint.yml`, or to the workflow the owner picks. The check is green on the new studio.
- [ ] 7.2 Run the script's unit tests, the check and `openspec validate rework-agent-team --strict`, and record the output in the PR body.
- [ ] 7.3 Open the code PR titled `refactor(agents): rebuild the agent team as a small game studio`, containing only the implementation (no file under `openspec/`) and based on the merged proposal. This task is last.
