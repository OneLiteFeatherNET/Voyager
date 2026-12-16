## Purpose

Defines the studio of Claude Code subagents that develops Voyager:
- which agents exist, how each is formatted and what each may do;
- how the owner's playtest feedback enters the work;
- who may decide what;
- how all of this is checked.

## ADDED Requirements

### Requirement: Agent files use only documented frontmatter fields

MUST: every file in `.claude/agents/` SHALL contain only frontmatter fields documented for Claude Code subagents. The field `persona` MUST NOT appear, because Claude Code silently ignores unknown fields.

#### Scenario: Persona field is rejected
- **WHEN** the agent check runs against an agent file whose frontmatter contains `persona:`
- **THEN** the check fails and names the file and the field

#### Scenario: Documented fields pass
- **WHEN** every agent file contains only documented frontmatter fields
- **THEN** the check reports no unknown-field violation

### Requirement: The studio has seventeen agents

MUST: `.claude/agents/` SHALL contain exactly the seventeen agent files of the studio, listed in the scenario below, and no other agent file.

#### Scenario: Studio names
- **WHEN** the check lists the files in `.claude/agents/`
- **THEN** the names are `voyager-game-director`, `voyager-producer`, `voyager-game-designer`, `voyager-level-designer`, `voyager-spec-writer`, `voyager-researcher`, `voyager-genre-researcher`, `voyager-vanilla-reference`, `voyager-player-insights`, `voyager-tech-lead`, `voyager-gameplay-developer`, `voyager-platform-developer`, `voyager-test-engineer`, `voyager-ops-engineer`, `voyager-tech-reviewer`, `voyager-red-team` and `voyager-docs-writer`

#### Scenario: Unknown agent file fails
- **WHEN** `.claude/agents/` contains a file whose name is not in the list
- **THEN** the check fails and names the file

#### Scenario: Missing agent file fails
- **WHEN** one of the seventeen names has no file in `.claude/agents/`
- **THEN** the check fails and names the missing agent

### Requirement: Each agent runs on the model the model map assigns

MUST: every agent file SHALL declare an `effort` from `low`, `medium`, `high`, `xhigh` or `max`, and a `model` equal to the model map:
- `opus` for `voyager-red-team`;
- `sonnet` for `voyager-game-director`, `voyager-game-designer`, `voyager-genre-researcher`, `voyager-player-insights`, `voyager-tech-lead` and `voyager-tech-reviewer`;
- `haiku` for every other agent.

#### Scenario: Agent without effort fails
- **WHEN** the check runs against an agent file that omits `effort`
- **THEN** the check fails and names the file

#### Scenario: Model differs from the map
- **WHEN** an agent file declares a model other than the one the map assigns to it
- **THEN** the check fails and names the file, the declared model and the expected model

### Requirement: Agent descriptions are short and name one owned result

MUST: each agent `description` SHALL contain at most 60 words and SHALL name the one result the agent owns. SHOULD: it names when to delegate to the agent.

#### Scenario: Long description fails
- **WHEN** an agent's description exceeds 60 words
- **THEN** the check fails and reports the file and the word count

### Requirement: Researchers and reviewers cannot modify files

MUST: the agents `voyager-game-designer`, `voyager-genre-researcher`, `voyager-vanilla-reference`, `voyager-player-insights`, `voyager-tech-reviewer` and `voyager-red-team` SHALL deny `Edit`, `Write` and `Bash` through `disallowedTools`. A prompt instruction alone MUST NOT be the only restriction.

#### Scenario: Read-only agent with write access fails
- **WHEN** one of the six agents lacks `Edit`, `Write` or `Bash` in `disallowedTools`
- **THEN** the check fails and names the file and the missing entry

### Requirement: Java-writing and Java-reviewing agents preload java-style

MUST: `voyager-tech-lead`, `voyager-gameplay-developer`, `voyager-platform-developer`, `voyager-test-engineer`, `voyager-ops-engineer` and `voyager-tech-reviewer` SHALL list `java-style` under `skills`.

#### Scenario: Java agent without the skill fails
- **WHEN** one of the six agents does not list `java-style`
- **THEN** the check fails and names the file

### Requirement: Every agent uses project memory

MUST: every agent file SHALL declare `memory: project`, and the notes under `.claude/agent-memory/voyager-researcher/`, `voyager-scientist/` and `voyager-tech-writer/` SHALL be moved without loss to `voyager-researcher/` and `voyager-docs-writer/`.

#### Scenario: Agent without project memory fails
- **WHEN** an agent file lacks `memory: project`
- **THEN** the check fails and names the file

#### Scenario: Notes survive the migration
- **WHEN** the migration is complete
- **THEN** every note that existed before exists under exactly one current agent's memory directory, and no memory directory of a removed agent remains

### Requirement: The team shares a curated memory

MUST: `.claude/agent-memory/team/MEMORY.md` SHALL exist, and every agent body SHALL name `.claude/agent-memory/team/` as the first thing to read on a task. Only `voyager-docs-writer` SHALL write notes there, and each note SHALL cite its source.

#### Scenario: Agent body without the team memory fails
- **WHEN** the check finds an agent body that does not name `.claude/agent-memory/team/`
- **THEN** the check fails and names the file

#### Scenario: Lesson from another agent goes through the curator
- **WHEN** `voyager-gameplay-developer` ends a task with a lesson candidate
- **THEN** the note appears in the team memory only after `voyager-docs-writer` promotes it with a cited source

### Requirement: The level designer authors catalogue content

MUST: `voyager-level-designer` SHALL be the agent that writes cups, map catalogue entries, ring values, medal and reference times, and player-facing message texts. Every content change it makes SHALL pass `./gradlew :voyager:server:validateCatalog`. Map geometry stays with human builders on the setup server.

#### Scenario: Invalid catalogue change is not handed on
- **WHEN** a content change by `voyager-level-designer` fails `validateCatalog`
- **THEN** the change is not handed to review, and the failure is reported with the validator output

### Requirement: Agent bodies and CLAUDE.md carry no persona codenames

MUST: neither agent bodies nor the agent section of `CLAUDE.md` SHALL use a persona codename (for example Compass, Pulse, Scribe, Lumen, Atlas, Helix, Thrust) as an identifier or delegation target. Historical documents under `docs/decisions/`, `docs/research/` and `openspec/changes/archive/` are excluded.

#### Scenario: Codename in an agent body fails
- **WHEN** the check finds a persona codename in an agent body
- **THEN** the check fails and reports the file and line

#### Scenario: Historical documents are not scanned
- **WHEN** a codename appears under an excluded path
- **THEN** the check does not report it

### Requirement: CLAUDE.md lists exactly the agent files

MUST: the team table in the agent section of `CLAUDE.md` SHALL list each agent file exactly once with when to use it, and SHALL NOT list an identifier without a file.

#### Scenario: Missing row fails
- **WHEN** an agent file has no row in the table
- **THEN** the check fails and names the agent

#### Scenario: Extra row fails
- **WHEN** the table lists an identifier with no agent file
- **THEN** the check fails and names the identifier

### Requirement: Stage skills name only existing agents

MUST: the project skills `feedback`, `digest`, `decide`, `rnd-review`, `slice` and `release` SHALL exist under `.claude/skills/<name>/SKILL.md`, and every `voyager-*` identifier they name SHALL have an agent file.

#### Scenario: Skill names a missing agent
- **WHEN** a stage skill names a `voyager-*` identifier with no agent file
- **THEN** the check fails and names the skill and the identifier

#### Scenario: Stage skill is missing
- **WHEN** one of the six stage skills has no `SKILL.md`
- **THEN** the check fails and names the skill

### Requirement: Playtest feedback becomes tracked work

MUST: the `feedback` skill SHALL file each distinct point of the owner's feedback as a task labelled `playtest-feedback` in the owner's private Vikunja project. The task SHALL be in English, free of personal data, and carry a decision level from `voyager-producer`. The skill SHALL reply to the owner with what it understood and what happens next.

#### Scenario: Feedback with two points
- **WHEN** the owner writes "der dritte Ring ist kaum zu sehen, und nach dem Cup lande ich im Hub"
- **THEN** two Vikunja tasks exist with the label `playtest-feedback`, each with a decision-level label, and the reply names both

#### Scenario: Repeated point is merged
- **WHEN** the owner reports a point that an open `playtest-feedback` task already describes
- **THEN** the skill comments on that task and does not open a second one

#### Scenario: No tracker access
- **WHEN** the session has no access to the owner's Vikunja
- **THEN** the skill files nothing and tells the owner that the tracker is unreachable

### Requirement: Decisions follow the decision policy

MUST: `docs/reference/decision-policy.md` SHALL define:
- the vision, product principles and red lines;
- level A (the studio decides and merges after green gates);
- level B (`voyager-game-director` decides, and the owner may veto within the stated window);
- level C (only the owner decides).

It SHALL also hold the category-to-level table. No agent MUST decide a question its level assigns to the owner. Widening a category's level SHALL itself be a level C decision.

#### Scenario: Level C question is not decided by an agent
- **WHEN** a change needs a level C decision, for example a breaking release
- **THEN** the question waits in the change's `design.md` until the owner answers through `decide`, and no agent merges work that depends on it

#### Scenario: Level B decision is recorded and can be vetoed
- **WHEN** `voyager-game-director` makes a level B decision
- **THEN** a decision record exists, the next daily report lists it with its veto deadline, and an owner veto inside the window reverts or stops the work

#### Scenario: Policy file is checked
- **WHEN** the agent check runs and `docs/reference/decision-policy.md` is missing or lacks one of the three level headings
- **THEN** the check fails

### Requirement: The owner receives a daily report with the game's direction

MUST: the `digest` skill SHALL publish the daily report as one private Claude artifact, republished as a new version under the same slug, and SHALL send the owner a push notification with its link. The report SHALL open with the game's direction, written by `voyager-game-director`. It SHALL then list level B decisions with their veto deadlines, shipped and open work, feedback status, waiting level C questions and the error rate per category.

#### Scenario: Report opens with the direction
- **WHEN** `digest` runs
- **THEN** the first section of the published report states the vision, the current focus, and whether feedback since the last report changed the direction

#### Scenario: Same link every day
- **WHEN** `digest` runs on two different days
- **THEN** both reports are versions of the same artifact, and the owner receives a push with the same link each time

### Requirement: An R&D review reports only verified findings as confirmed

MUST: the `rnd-review` skill SHALL run `voyager-game-designer` and `voyager-tech-reviewer` in parallel, and `voyager-red-team` last over the document and all findings. The report SHALL mark each finding `confirmed`, `refuted` or `unverifiable` with a `file:line` or source citation. The skill MUST NOT edit the reviewed document.

#### Scenario: Unchecked finding is not confirmed
- **WHEN** a reviewer reports a finding that neither the red team nor the session has checked against the cited line
- **THEN** the report lists it as `unverifiable`

#### Scenario: Reviewed document stays unchanged
- **WHEN** `rnd-review` finishes
- **THEN** the reviewed document has no changes from the review
