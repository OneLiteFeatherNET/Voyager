---
name: feedback
description: Turns the owner's playtest feedback (free text, any language) into tracked Vikunja tasks, groups and ranks them, and replies in German. Use when the owner drops feedback after a play session or says something felt wrong, unclear or good while playing.
---

# Feedback: playtest notes become tracked work

The main session runs this skill. It makes every Vikunja call itself and hands only task texts to the agents. No agent file names a Vikunja tool.

## Step 0: Load the tracker tools

Vikunja is reached through the owner's Vikunja connector. Its tools are named like `mcp__claude_ai_Vikunja__*` and are deferred, so load them with ToolSearch first (query: `vikunja`, then `select:` the tools you need).

If the tools do not load, or the connector is unreachable or unauthenticated: file nothing, do not keep a local copy, and tell the owner in German that the tracker is unreachable. Stop there.

## Step 1: Split into points

Split the message into distinct points. One point is one observation or wish. Write each as an English task text:
- a short title and a description of what the player saw and expected;
- no player names, no server addresses, no other personal data (these texts can reach public pull requests).

## Step 2: Merge repeated points

Project: "Voyager Playtest Feedback". Labels: `playtest-feedback`, `level-a`, `level-b`, `level-c`.

If the project or one of these labels is missing, stop and tell the owner which one. Do not file into another project and do not create a substitute.

For each point, search the open tasks of the project. If an open task already describes the point, add a comment to that task and do not open a new one. Otherwise create one task with the label `playtest-feedback`.

## Step 3: Group and rank

1. Delegate to `voyager-player-insights` (Agent tool, `subagent_type: "voyager-player-insights"`) with the English task texts and the titles of open tasks. It returns groups and an insight note per group.
2. Then delegate to `voyager-producer` with the groups. It ranks the points, assigns a decision level (A, B or C, see `docs/reference/decision-policy.md`) and routes each point: a bug or small tuning goes to the `slice` skill, a new mechanic is a level B decision (see "Level B decisions" below).
3. Add the level label (`level-a`, `level-b` or `level-c`) to each task. Link the OpenSpec change or pull request in the description once one exists.

Do not decide a level C question yourself. It waits for the `decide` skill.

## Level B decisions

For each point the producer marks level B:
1. Run `voyager-game-designer`, `voyager-tech-lead` and `voyager-red-team` on the point and its insight note (designer and tech lead in parallel, then the red team over both).
2. Hand all three positions to `voyager-game-director`. It decides and writes the record. If it returns `blocked: consultations missing`, run the missing consultation and ask again.
3. A go decision goes to `voyager-spec-writer` for a proposal. The decision appears in the next daily report with its veto deadline.

## Step 4: Apply the owner's veto or confirmation

If the same message vetoes or confirms named level B decisions (from the daily report), apply it: a veto stops or reverts the work and is recorded in the decision record; a confirmation is recorded as such. Comment on the affected tasks.

## Step 5: Reply in German

Reply to the owner in German, short:
- what was understood (one line per point, with the task and its level);
- what happens next (which skill or agent takes each point, and any level C question that waits for the owner).

## Output

Vikunja tasks or comments, one insight note per group, and the German reply. Evidence: task IDs and the agent results.
