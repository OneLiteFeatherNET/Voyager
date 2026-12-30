## Conventional Commits

- Type and scope: `refactor(agents)`. The change ships as one code PR `refactor(agents): rebuild the agent team as a small game studio`.
- This proposal PR is `docs(openspec): propose rework-agent-team` and contains only files under `openspec/changes/rework-agent-team/`.

## Why

The owner wants the agents to work like a small Minecraft game studio. The team develops Voyager largely on its own. The owner plays rounds and drops feedback afterwards. The current team cannot work that way, for three reasons.

1. **The agent files do not work as written.** The 24 files in `.claude/agents/` carry a `persona:` field that Claude Code silently ignores. 16 agents run on `opus` and 8 on `sonnet`, whatever the task. Four bodies run to 365 to 1001 lines, and they load on every spawn. Roles overlap, and some content targets retired code (Paper, the legacy ECS, JUnit 5).
2. **The team is cut by knowledge, not by outcome.** There are experts for Minestom, databases and ECS. Missing are the roles a game team relies on:
   - nobody holds the vision and makes the day-to-day design calls;
   - nobody turns playtest feedback into work;
   - nobody compares Voyager with other racing games;
   - nobody verifies a document against the code.

   The 2026-12-16 review of the 2.0.0 requirements showed both kinds of gap. The largest problems were on the product side: placement is scored by points, solo play is impossible, and there is no reason to return. Three Sonnet fact-checkers missed stories wrongly marked as implemented; only an adversarial Opus pass found them.
3. **Every decision waits for the owner.** `CLAUDE.md` requires asking "at every significant decision point". The review found no merged feature code since 2026-11-02, 36 open pull requests, and about 700 tasks waiting on 25 blocks of open questions. Agents produce questions faster than one person can answer them.

## What Changes

- **BREAKING** Replace the 24 agent files with a studio of seventeen `voyager-*` agents. Each has a short description, a fixed output contract, `memory: project`, an explicit `model` and `effort`, and a focused body. No persona names remain. The agents fall into five areas:
  - **Lead:** game director, producer.
  - **Design:** game designer, level designer, spec writer.
  - **Research:** researcher, genre researcher, vanilla reference, player insights.
  - **Engineering:** tech lead, gameplay developer, platform developer, test engineer, ops engineer.
  - **Quality and community:** tech reviewer, red team, docs writer.
- **A game director decides day-to-day.** `voyager-game-director` holds the game's vision and makes the level B decisions. It reads the owner's feedback and briefs from game design and engineering. Before a new mechanic, it consults game design, the tech lead and the red team.
- **Feedback is the owner's main input.** The `feedback` skill takes the owner's free text after a play session and works in three steps:
  - It files every point as a task in the owner's private Vikunja tracker, project "Voyager Playtest Feedback", labelled `playtest-feedback`.
  - It has `voyager-player-insights` group the points with earlier ones.
  - It has `voyager-producer` rank them, assign a decision level and route them into the flow.

  The owner can also confirm or reject a level B decision in the same message.
- **Model by risk, not by role.** A checked model map pins each agent's model:
  - **Haiku** implements wherever a deterministic gate checks the result.
  - **Sonnet** reads code against prose and makes the product and design calls.
  - **Opus** is used only by the red team.
- **Content has an author.** `voyager-level-designer` writes cups, catalogue entries, ring values, medal times and player texts. Each change must pass `validateCatalog`, and `voyager-game-designer` reviews it. Map geometry stays with human builders.
- **A shared, curated team memory.** `.claude/agent-memory/team/` is read by every agent at the start of a task. Only the docs writer, acting as curator, writes to it, and every note cites its source.
- **Read-only where judgement must stay independent.** Researchers and reviewers cannot edit, write or run shell commands; `disallowedTools` enforces it.
- **A daily report pushed to the owner.** The `digest` skill has `voyager-producer` and `voyager-game-director` write a daily report in German. It is published as a private Claude artifact, one artifact that gains a new version each day, and a push notification with the link goes to the owner. The report opens with the game's direction: the vision, the current focus and how the latest feedback moved it. After that it lists:
  - level B decisions with their veto deadline;
  - what shipped and what is in progress;
  - the status of each feedback item;
  - waiting level C questions;
  - the error rate per category.
- **Stage skills instead of always-active agents.** `feedback`, `digest`, `rnd-review`, `slice`, `release` and `decide` each call the right specialists. The existing OpenSpec skills remain the way to write proposals.
- **A decision policy replaces "always ask".** A new reference page, `docs/reference/decision-policy.md`, defines three levels:
  - **A:** the team decides and merges.
  - **B:** the game director decides, and the owner may veto within 48 hours of the daily report.
  - **C:** only the owner decides.

  The start is cautious. Level A covers documentation, tests and bug fixes inside a merged spec. A level A bug fix starts with a regression test that fails on the base commit; a fix that changes a requirement needs a proposal. New features and mechanics are level B. Level C covers breaking releases, cost, privacy, public communication and the game's direction. The page also holds the vision and the red lines; the game director drafts them and the owner approves them.
- **Level C questions go out in one batch.** `decide` collects them from the open changes' `design.md` files. There is no separate question file.
- Rewrite the "Agent Team Workflow" section of `CLAUDE.md`: the seventeen-row team table, the stage skills, and the decision policy in place of the "Human in the Loop (ALWAYS)" checkpoints. The four always-active agents and the codename table go, and so does the codename line in `.claude/skills/create-pr.md`.
- Migrate the notes in `.claude/agent-memory/` to the successor agents.
- Add an agent check, `scripts/check-agent-team.py`, and wire it into CI. It enforces the format, the model map, the read-only reviewers, the team table and the skill references.
- Leave historical documents (`docs/decisions`, `docs/research`, archived OpenSpec changes) unchanged, codenames included.

## Capabilities

### New Capabilities

- `tooling/agent-team`: the studio of agents that develops Voyager. It covers:
  - the agent file format and the model map;
  - the read-only reviewers and memory;
  - the list of agents and their output contracts;
  - the stage skills and the feedback intake;
  - the decision policy;
  - the `CLAUDE.md` team section.

  These rules all describe one team, so they form one capability.

### Modified Capabilities

None. No existing capability under `openspec/specs/` describes the agent team.

## Impact

- `.claude/agents/`: 24 files replaced by 17.
- `.claude/skills/`: six new stage skills. The codename line in `create-pr.md` is removed.
- `.claude/agent-memory/`: three directories folded into two.
- `CLAUDE.md`: the "Agent Team Workflow" section is rewritten, and "Human in the Loop (ALWAYS)" becomes a pointer to the decision policy. No other section changes.
- `docs/`: `reference/decision-policy.md`, `guides/how-to-use-the-agent-team.md` and `guides/how-to-give-playtest-feedback.md`. The material moved out of agent bodies goes to reference pages.
- Vikunja: one private project for playtest feedback, with the labels `playtest-feedback`, `level-a`, `level-b` and `level-c`. Only the owner's sessions reach it, through the owner's Vikunja connector.
- Claude artifacts: one private artifact for the daily report.
- CI: one step runs the agent check.
- No Java code and no game behaviour change. No vertical slice (race, ring, cup, map setup) is touched, and no decision in the greenfield design spec changes.
- Out of scope; each is its own later change:
  - **A headless bot-race runner and a `playtest` skill.** They need code in the race slice.
  - **Player insights from statistics.** This needs statistics switched on. Until then, `voyager-player-insights` works from the owner's feedback only.
  - **A scheduled orchestrator.** It would run the flow, and the daily report, without an open session. Until it exists, `digest` runs at the end of each working session and on request.
  - **Automatic merging for level A.** This needs branch protection and auto-merge. Until then, a session merges level A work.

## Trade-offs

### Pros

- The owner plays and gives feedback. The studio carries the rest, apart from level C questions.
- The roles a game team relies on now exist: direction, production, level design, genre research and player insights.
- Quality comes from gates and an adversarial red team, not from long expert prompts.
- Format-conformant files, with every rule enforced by a check.
- Cheaper per task: Haiku does the bulk. Sonnet and Opus are limited to the agents where precision decides the outcome.

### Cons

- A game director deciding on its own will sometimes decide wrongly. Three things limit the damage: level A starts narrow, there is a 48-hour veto on level B, and the producer reports the error rate before a level widens.
- Seventeen agents need test tasks and tuning. An unused agent is dead weight, so the how-to guide sets a review after three months.
- Sonnet and Opus cost more per spawn than Haiku. Six agents run on Sonnet and one on Opus.
- Until bot playtests and statistics exist, the studio learns only from the owner's feedback and the test suites.
- The codenames used in older docs and on the stream overlay stop matching the team.
