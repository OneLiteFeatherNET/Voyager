# How to use the agent team

This guide shows which agent or stage skill to use for a task, how to read what an agent returns, how to run the team
check, and how to keep the team small. The agent list and the decision levels are in `CLAUDE.md` and
[the decision policy](../reference/decision-policy.md).

## Pick the agent or skill

Start from the result you need, not from the agent name.

| You need | Use |
|---|---|
| To turn playtest feedback into ranked work | the `feedback` skill |
| The daily status and direction report | the `digest` skill |
| Level C questions answered | the `decide` skill |
| A proposal or requirements document reviewed | the `rnd-review` skill |
| A merged proposal or a level A bug implemented | the `slice` skill |
| A release prepared, with patch notes | the `release` skill |
| A direction or level B decision | `voyager-game-director` |
| Work ranked or a report written | `voyager-producer` |
| Rules, scoring or balance designed | `voyager-game-designer` |
| A cup, map entry or ring value written | `voyager-level-designer` |
| An OpenSpec change drafted | `voyager-spec-writer` |
| An outside fact checked | `voyager-researcher` or `voyager-genre-researcher` |
| A vanilla behaviour confirmed | `voyager-vanilla-reference` |
| Feedback grouped and weighed | `voyager-player-insights` |
| Module boundaries or an ADR | `voyager-tech-lead` |
| Race, ring, scoring or physics code | `voyager-gameplay-developer` |
| Minestom, HUD, persistence or setup code | `voyager-platform-developer` |
| Tests or a regression test | `voyager-test-engineer` |
| CI, deployment or tick budget | `voyager-ops-engineer` |
| A document or diff reviewed against the code | `voyager-tech-reviewer` |
| A final check of claims | `voyager-red-team` |
| Docs, patch notes or team memory | `voyager-docs-writer` |

A skill runs several agents in order, so prefer the skill when one exists for the stage.

## Read an agent's output

Every agent ends its answer with the same three parts:

- **Evidence:** the commands it ran with their result, or `file:line` citations. A claim without evidence is not
  verified; ask for it or send the claim to `voyager-red-team`.
- **Open questions:** each one carries a decision level, A, B or C. Level A needs no one, level B goes to
  `voyager-game-director`, and level C goes to the owner through `decide`.
- **Lesson candidates:** pitfalls or facts worth keeping. `voyager-docs-writer` decides whether one enters the team
  memory in `.claude/agent-memory/team/`.

Before you act on an answer, review the diff and the test results yourself. The agent's summary is not the evidence.

## Run the check

```bash
python3 scripts/check-agent-team.py
```

The check reads every file in `.claude/agents/` and the stage skills. It fails when an agent file breaks the format,
when its model or effort differs from the model map, when a skill names an agent that does not exist, or when the
decision policy or the team memory index is missing. It also runs on every pull request. Fix the file the message names
and run it again.

## Review usage every three months

Once every three months, remove the agents nobody uses:

1. List each agent and the number of tasks it received in the period, from pull requests and decision records.
2. Mark an agent with no task in the period as a candidate.
3. Check whether a skill or another agent already covers its result. If so, remove the agent file and its row in
   `CLAUDE.md`, and run the check.
4. Removing an agent is a level C decision. Bring it to the owner through `decide`.
