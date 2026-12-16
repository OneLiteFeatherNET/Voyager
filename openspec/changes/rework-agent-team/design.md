## Context

Voyager's agent team lives in `.claude/agents/` as 24 Markdown files with YAML frontmatter. Claude Code reads only the documented subagent fields (see https://code.claude.com/docs/en/sub-agents). Unknown fields are ignored without an error. The documentation also states that combined descriptions above 15,000 tokens trigger a startup warning, that `project` is the recommended memory scope, and that `tools` and `disallowedTools` are the way to restrict a subagent.

Verified baseline, read from the repository on 2026-11-23 (all 24 files):

- Every file has a `persona:` field, which is not a documented field. The 24 persona fields have no effect.
- Models: 16 files `model: opus`, 8 files `model: sonnet`. No file declares `effort`. Only three files declare `memory` (`voyager-researcher`, `voyager-scientist`, `voyager-tech-writer`, all `project`).
- Body length: `voyager-devops-expert.md` 1001 lines, `voyager-tech-writer.md` 779, `voyager-game-psychologist.md` 537, `voyager-researcher.md` 365. All other files are 66 to 281 lines.
- Descriptions above 60 words: `voyager-game-psychologist` (117), `voyager-project-manager` (98), `voyager-game-designer` (94), `voyager-tech-writer` (91), `voyager-researcher` (87), `voyager-product-manager` (66). The 60-word bound is this design's choice, not a documented limit. The 15,000-token startup threshold is a documented limit; the current descriptions total well below it, so the bound is about focus, not the warning.
- Stale targets, confirmed by grep:
  - `voyager-senior-testing` writes "JUnit 5". The catalog pins `junit` 6.1.2 (`settings.gradle.kts`, line 78), and `CLAUDE.md` says JUnit 6.
  - `voyager-senior-ecs` targets the legacy ECS in `legacy/shared/common`. The rebuild has no such target.
  - `voyager-paper-expert` says the setup plugin "stays on Paper" and cites Paper 1.21.11. The project memory records that Paper was dropped (decision D6). This design did not re-read D6 in the greenfield design spec; the owner should confirm before the file is deleted.
  - `voyager-devops-expert` says "Gradle 9.4". The wrapper pins Gradle 9.8.1 (`gradle/wrapper/gradle-wrapper.properties`). `CLAUDE.md` says 9.5.1. Both are stale; the new `voyager-ops-engineer` body must read the wrapper instead of hard-coding a version.
  - `voyager-senior-backend` lists "Java 21+ features". This describes language knowledge, not the target. The project targets Java 25. The new body states the target as Java 25.
- Overlaps, confirmed from the description fields: `game-developer`, `math-physics` and `senior-ecs` all claim collision and physics code; `product-manager` and `project-manager` both claim ticket and planning work; `tech-writer` and `scientist` both claim documentation and research records.
- Always-active agents: `CLAUDE.md` lines 209 to 221 require four codenames on every non-trivial task. `.claude/skills/create-pr.md` line 18 names them too. A grep for the other codenames across `.claude/skills/` found no further references; the agent IDs inside skills are re-checked at apply time.
- Gaps against a game team, from the 2026-12-16 review of the 2.0.0 requirements (148 stories). No agent owns the game's direction, playtest feedback, comparison with other racing games, or player data. The largest findings were product findings: placement is scored by points rather than by finish order, solo play needs two players, and there is no reason to return.
- Verification evidence from the same review. Sonnet researchers and three Sonnet fact-checkers corrected 45 lines. An Opus red-team pass afterwards still found two stories wrongly marked as implemented, and it refuted one claim of the product-management review. The owner had excluded Haiku from that work as too imprecise for reading code against a document.
- Decision backlog from the same review: no merged feature code since 2026-11-02, 36 open pull requests, and about 700 tasks waiting on 25 blocks of open questions. `CLAUDE.md` (line 271 onwards, "Human in the Loop (ALWAYS)") requires asking the owner at every significant decision point.

## Goals / Non-Goals

Goals:
- A small game studio of agents that develops Voyager with the owner's playtest feedback as its main input.
- Agents cut by the result they own, each with an output contract that the next stage can consume.
- A decision policy that lets the studio decide inside agreed limits and escalates only level C questions.
- Model by risk: Haiku behind deterministic gates, Sonnet for judgement and code-against-prose reading, and Opus only for the red team.
- Every agent file conforms to the documented format, and a check enforces every rule in the spec.

Non-goals:
- No change to Java code, game behaviour or any vertical slice.
- No bot-race runner, no statistics, no scheduled orchestrator and no auto-merge. These are later changes, listed in the proposal.
- No rewrite of historical docs or archived OpenSpec changes.

## Decisions

### D1. The studio: seventeen agents

| Area | Agent | Owns (output contract) | Replaces | Model | Effort | Read-only | Skills |
|---|---|---|---|---|---|---|---|
| Lead | `voyager-game-director` | Vision, product principles, level B decisions, the direction section of the daily report; writes a decision record per decision | new; vision part of `voyager-product-manager` | sonnet | high | no (writes decision records and `design.md` answers) | — |
| Lead | `voyager-producer` | Feedback triage, ranking, WIP limits, decision levels, daily report (status part), release checklist, error-rate report | `voyager-product-manager`, `voyager-project-manager` | haiku | high | no (also `Bash` for `gh`) | — |
| Design | `voyager-game-designer` | Design brief: rules, scoring, balancing, core loop, player-psychology checklist review | `voyager-game-designer`, `voyager-game-psychologist`, `voyager-junior-creative` | sonnet | high | yes | — |
| Design | `voyager-level-designer` | Content author: cups, map catalogue entries, ring values, medal and reference times, player-facing texts (`voyager/server/src/main/resources/{cups,maps}` and the message bundles); every change passes `validateCatalog` | new; map part of `voyager-game-designer` | haiku | high | no (catalogue and message bundles only) | — |
| Design | `voyager-spec-writer` | OpenSpec proposal, specs (EARS, MoSCoW), design, tasks | spec part of `voyager-product-manager` | haiku | high | no (`openspec/` only) | — |
| Research | `voyager-researcher` | Technical research report with sources and confidence tiers | `voyager-researcher` | haiku | medium | `Edit`, `Bash` denied | — |
| Research | `voyager-genre-researcher` | Genre report: how other racing games and minigames solve a problem, and why | new | sonnet | medium | yes | — |
| Research | `voyager-vanilla-reference` | Vanilla mechanics and protocol, cited from decompiled source | `voyager-minecraft-expert` | haiku | high | yes | — |
| Research | `voyager-player-insights` | Insight report: grouped feedback, recurring problems, evidence strength | new; evidence part of `voyager-scientist` | sonnet | high | yes | — |
| Engineering | `voyager-tech-lead` | Module boundaries, ADRs, fitness rules, technical feasibility for the director | `voyager-architect` | sonnet | high | no (`docs/`, fitness tests) | java-style |
| Engineering | `voyager-gameplay-developer` | Race, ring, scoring, physics and cup code with tests | `voyager-game-developer`, `voyager-math-physics`, `voyager-senior-ecs` | haiku | high | no | java-style |
| Engineering | `voyager-platform-developer` | Minestom adapters, HUD, persistence, setup server, with tests | `voyager-minestom-expert`, `voyager-senior-backend`, `voyager-database-expert`, `voyager-junior-frontend` | haiku | medium | no | java-style |
| Engineering | `voyager-test-engineer` | Game-rule tests, regression tests for feedback bugs, test quality | `voyager-senior-testing` | haiku | medium | no | java-style |
| Engineering | `voyager-ops-engineer` | CI, CloudNet deployment, tick budget, heap, JVM flags | `voyager-devops-expert`, `voyager-java-performance` | haiku | high | no | java-style |
| Quality | `voyager-tech-reviewer` | Review of a document or diff against the code, each claim with `file:line` | new | sonnet | high | yes | java-style |
| Quality | `voyager-red-team` | Verdict per claim and finding: `confirmed`, `refuted` or `unverifiable`, with a citation | new | opus | high | yes | — |
| Community | `voyager-docs-writer` | Diátaxis docs, changelog, player-facing patch notes, community posts; curator of the team memory (D12) | `voyager-tech-writer`, `voyager-scientist`, `voyager-social-media` | haiku | medium | no (`docs/` only) | — |

Read-only means `disallowedTools: Edit, Write, Bash`. Path limits, such as `openspec/` only, cannot be expressed in the tool list. They are prompt rules, and the check does not enforce them.

Removed without a successor: `voyager-paper-expert` (Paper dropped, open question 6), `voyager-skill-creator` (built-in skill creator), `voyager-agent-architect` (the subagent documentation and this spec replace it).

### D2. Model by risk

- **Haiku:** the work a deterministic gate checks (tests, fitness rules, the agent check), plus triage and writing that a later stage reviews.
- **Sonnet:** the work where judgement or precise reading decides the outcome and no gate exists: the director, game design, genre research, player insights, the tech lead and the tech reviewer.
- **Opus:** only the red team, once per review, at the end, where one missed false claim costs the most.

The check holds the model map from D1. An agent whose model differs from the map fails, so moving an agent to a stronger model is a visible change to this spec.

### D3. Descriptions and bodies

- **Description:** at most 60 words. It names the one result the agent owns and says when to delegate to it.
- **Body:** role, scope, the files the agent may touch, the rules that apply, the output contract, and the next stage the output goes to. Reference tables, checklists and long recipes move out (D4). Target: no body above 300 lines (open question 3).

### D4. Where moved reference material goes

- **DevOps recipes** (GitHub Actions pins, Docker multi-stage, CloudNet v4 templates, Trivy and Cosign steps): `docs/reference/devops/`. The Gradle version is read from `gradle/wrapper/gradle-wrapper.properties`, never hard-coded.
- **The V-O-Y-A-G-E-R checklist and its theory summaries:** `docs/reference/player-psychology-checklist.md`, cited by the game designer and the director.
- **Research tiers T1 to T6 and the research method:** `docs/reference/research-method.md`, used by all four research agents.
- **MADR and Diátaxis templates:** `docs/reference/doc-templates.md`. `.claude/skills/adr.md` stays the entry point for ADRs.

### D5. Memory migration

The memory directories are `.claude/agent-memory/<agent>/`, as the existing directories show.

| From | To | Files |
|---|---|---|
| `voyager-researcher/` | `voyager-researcher/` (unchanged name) | `MEMORY.md`, `pm_agent_methodology.md`, `hotswap_agent_jbr.md`, `minestom_velocity_and_elytra.md`, `elytra_physics.md` |
| `voyager-tech-writer/` | `voyager-docs-writer/` | `MEMORY.md`, `adr-0011-flyway.md`, `gamemode-and-scoring-decisions.md`, `ecs_system_registration.md`, `elytra_authority_model.md`, `docs_structure.md` |
| `voyager-scientist/` | `voyager-docs-writer/` | `MEMORY.md`, `project_authority_divergence_pattern.md`, `project_ecs_migration_pattern.md` |

Two `MEMORY.md` index files merge into one `voyager-docs-writer/MEMORY.md`, with each entry kept. Notes that describe the retired ECS (`ecs_system_registration.md`, `project_ecs_migration_pattern.md`) are kept as history and flagged in their first line as describing the legacy tree. Files are moved with `git mv` so history follows them.

### D6. Enforcement check

`scripts/check-agent-team.py` is a stdlib-only Python script. It parses each agent file's frontmatter between the first two `---` lines and checks:

1. Field names against the documented subagent fields (official table, read 2026-11-23). `persona` is not one of them.
2. `model` equals the D1 model map, and `effort` is present and in the allowed set.
3. `description` has at most 60 words.
4. `memory` equals `project`.
5. The six read-only agents deny `Edit`, `Write` and `Bash` through `disallowedTools`.
6. The six agents marked `java-style` in D1 list it under `skills`.
7. Agent bodies and the `CLAUDE.md` agent section contain no persona codename. Historical docs are excluded.
8. The `CLAUDE.md` team table lists each agent file exactly once, and no other identifier.
9. `.claude/agents/` holds exactly the seventeen names.
10. Every `voyager-*` identifier in the stage skills (D8) names an existing agent file.
11. `docs/reference/decision-policy.md` exists and contains the three level headings.
12. `.claude/agent-memory/team/MEMORY.md` exists, and every agent body names that path.

Wiring: a step in `.github/workflows/pr-lint.yml` runs the script on every pull request (open question 4). Red step: the script runs first against today's 24 files and must fail on rules 1 to 9.

Alternative considered: a JUnit test in `voyager/fitness`. The fitness module holds Java architecture rules, and this check needs no Java.

### D7. CLAUDE.md

The "Agent Team Workflow (MANDATORY)" section is replaced by:

- the studio in one sentence;
- the seventeen-row table (agent, use it for);
- the six stage skills and when each runs;
- the model rule;
- a pointer to the decision policy;
- the existing rule that the main session delegates and reviews diffs.

"Human in the Loop (ALWAYS)" becomes the decision policy summary: levels A, B and C, and the start configuration from D9. The always-active agents and the codename table are removed. No other section of `CLAUDE.md` changes.

### D8. Stage skills

Each skill is a project skill under `.claude/skills/<name>/SKILL.md` and names agents only by file name (D6 rule 10).

| Skill | Trigger | Flow | Output |
|---|---|---|---|
| `feedback` | The owner drops feedback after a play session (free text, any language) | Split into points, then file one Vikunja task per point (D10). `voyager-player-insights` groups the points with open issues. `voyager-producer` ranks them, assigns a level (D9) and routes each one: bug to `slice`, small tuning to `slice`, new mechanic to the director and a proposal. Owner vetoes or confirmations in the same message are applied to the named level B decisions. | Issues, an insight note on each group, and a short reply to the owner: what was understood and what happens next |
| `digest` | Once a day: end of a working session, or on request; later the orchestrator | `voyager-producer` writes the status part, and `voyager-game-director` writes the direction section. The session republishes the report artifact and sends the push (D11). | The daily report |
| `decide` | The producer finds level C questions, or the owner asks | Collect open level C questions from open changes' `design.md`. Present them in one batch with options and the director's recommendation. Write the answers back. | Answered questions and decision records |
| `rnd-review` | A proposal, requirements document or story set is ready | `voyager-game-designer`, `voyager-tech-reviewer` and, for outside claims, `voyager-researcher` or `voyager-genre-researcher` run in parallel. `voyager-red-team` runs last over the document and all findings. Only verified findings count. | Review report; the reviewed document is not edited |
| `slice` | A merged proposal or a level A bug | Red/Green TDD in a worktree: `voyager-test-engineer` writes the failing test, a developer makes it pass, and `voyager-tech-reviewer` reviews the diff. Gates: the module tests, `voyager-fitness`, the agent check. | Code PR under the proposal's title |
| `release` | The producer sees a release-ready main branch | Release checklist, player-facing patch notes from `voyager-docs-writer`, and a level C confirmation for breaking releases | Release PR notes and patch notes |

### D9. Decision policy

`docs/reference/decision-policy.md` holds:

1. **Vision and product principles.** The director drafts them from the existing design spec and the 2026-12-16 review, and the owner approves them (level C). Draft principles:
   - finish order decides placement;
   - a solo player can always race;
   - no player waits on an inactive one;
   - every run gives a reason to fly the next one.
2. **Red lines.** No pay-to-win, no dark patterns (the psychology checklist's ethics part), no player data leaves the network, and no deletion of player data without the owner.
3. **The three levels and the start configuration:**

| Level | Who decides | Start configuration |
|---|---|---|
| A | The studio decides; a session merges once the gates are green | Documentation, tests, bug fixes and refactors inside a merged spec; tuning values inside ranges the director set. A bug fix needs no proposal when it restores behaviour a merged spec already requires: it cites the Vikunja task and the requirement, and its first commit is a regression test that fails on the base commit. A fix that changes or adds a requirement is not level A and goes through a proposal. |
| B | The director decides after consulting game design, the tech lead and the red team; the owner may veto within 48 hours of the daily report that lists the decision | New features, new mechanics, rule changes, a new map in a cup, cross-slice refactors |
| C | The owner, through `decide` | Breaking releases, cost, privacy, public communication, the vision and red lines, and widening a level |

4. **Widening a level.** The producer reports the error rate per category: changes that the owner vetoed, reverted, or reported again in feedback. A category moves from B to A only by a level C decision, and only after two weeks with no such errors.
5. **Recording decisions.** Every level B and C decision gets a decision record. A decision that changes architecture is a MADR ADR in `docs/decisions/`. A gameplay decision goes into the change's `design.md`. Later decisions cite earlier ones as precedent.

### D10. Feedback storage: Vikunja

The owner chose a private tracker: feedback lives in the owner's Vikunja.

- **Project:** one project, "Voyager Playtest Feedback". One task per feedback point, in English.
- **Labels:** `playtest-feedback`, plus one of `level-a`, `level-b` or `level-c` once the producer has assigned it.
- **Links:** the task description links the OpenSpec change or pull request that addresses the point. The task is closed when that work merges, or with a reason when the director declines it.
- **Access:** the owner's Vikunja connector, available only in the owner's own sessions. The `feedback` and `digest` skills make all Vikunja calls from the main session and hand the task texts to the agents. No agent file names a Vikunja tool, so the repository stays usable for contributors without access. Without access the skill stops and says so.
- **Personal data:** the tracker is private, but the skill still keeps player names and server addresses out of task text that later appears in public pull requests.
- **The OpenSpec-only rule:** it is kept. Feedback is input data, not a planning document, and nothing new is added under `docs/` or `openspec/`.

### D11. Daily report

The owner receives one report a day, pushed to them. It is written in German, because it is addressed to the owner, while everything in the repository stays English.

- **Medium:** one private Claude artifact, "Voyager – Tagesbericht", that is republished each day as a new version under the same slug. The link stays stable, and earlier days remain as versions. The session publishes it through the owner's artifact connector and then sends a push notification with the link to the owner's devices. Which push channel the harness offers is confirmed at apply time (task 5.2).
- **Content, in this order:**
  1. **Game direction**, by `voyager-game-director`: the vision in one sentence, the current focus, and the principles that applied today. It also says how feedback changed the direction since the last report, or that it did not.
  2. **Level B decisions:** each decision with its reason and its veto deadline. The owner vetoes by answering in the session or in the next `feedback` message.
  3. **Shipped and in progress:** merged pull requests and open work, each linked to the feedback it answers.
  4. **Feedback status:** new, ranked, in work and done, by Vikunja task.
  5. **Waiting level C questions:** a pointer to `decide`.
  6. **Error rate per category,** as defined in D9.
- **Cadence:** until the scheduled orchestrator exists, a session runs `digest` at its end and on request. A day without a session produces no report, and the next report covers the gap.

### D12. Team memory and its curator

Per-agent memory (`memory: project`) stays private scratch. The team shares one more layer, `.claude/agent-memory/team/`:

- **Contents:** `MEMORY.md` as the index, with one note per lesson. A lesson is a pitfall, project fact or proven pattern that no spec, ADR or reference page already records. Every note carries its source (PR, Vikunja task, playtest date or ADR), the date, the affected module, and a review date.
- **Readers:** every agent body tells the agent to read the team index at the start of a task. The read is part of each body's opening, and the check verifies that the path is named (D6 rule 12).
- **Writer:** only `voyager-docs-writer`, as curator, writes there. Other agents end their output with a "lesson candidates" list. The curator promotes a candidate in a normal pull request only when it cites a source, and it removes notes whose review date has passed and that no longer hold.
- **Why:** shared memory without a single writer collects contradictions, stale facts and notes with no known source. Specs and ADRs remain the primary truth; the team memory holds only what falls between them.

## Open questions for the owner

1. **Effort levels:** confirm or change them per agent (D1).
2. **Genre researcher:** the owner kept `voyager-level-designer`. Keep `voyager-genre-researcher` as well? Proposed: yes; the three-month review removes it if it goes unused.
3. **Body length:** add a requirement that no body exceeds 300 lines?
4. **Where the agent check runs:** `pr-lint.yml` (proposed) or `build.yml`.
5. **Memory on read-only agents:** the subagent documentation enables Read, Write and Edit for memory upkeep when `memory` is set. Check at apply time whether `disallowedTools: Write` blocks memory writes. If it does, either drop memory for read-only agents or allow Write and keep the read-only limit as a prompt rule (the spec requirement would then change).
6. **Paper:** confirm that Paper was dropped (D6 in the greenfield spec) before `voyager-paper-expert` is deleted.
7. **Veto window:** 48 hours for level B (proposed). Shorter or longer?

Answered by the owner on 2026-12-16:
- Feedback goes to a private Vikunja tracker (D10).
- The daily report is an artifact pushed to the owner, and it states the game's direction (D11).
- `voyager-level-designer` stays.
