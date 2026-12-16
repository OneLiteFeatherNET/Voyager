---
name: rnd-review
description: Reviews a proposal, requirements document or story set with parallel reviewers and a red team, and reports each finding as confirmed, refuted or unverifiable. Use when such a document is ready and needs checking before it is merged or built.
---

# R&D review

The input is a document path (proposal, design, requirements or story set). The review never edits it.

## Step 1: Parallel review

Start these agents in one message (Agent tool), each with the document path and the review question:
- `voyager-game-designer`: does it serve the game, the principles and the red lines in `docs/reference/decision-policy.md`?
- `voyager-tech-reviewer`: is it technically sound against the rebuild's modules, the fitness rules and the existing specs?
- `voyager-researcher` or `voyager-genre-researcher`, only when the document makes outside claims (library behaviour, versions, genre conventions, other games). Use `voyager-genre-researcher` for genre and game claims, `voyager-researcher` for technical sources.

Each reviewer returns findings with a `file:line` or source citation.

## Step 2: Red team last

After all reviewers finish, run `voyager-red-team` over the document and all findings. It tries to refute the findings and to find what the reviewers missed.

## Step 3: Verify

For each finding, the session checks the cited line or source itself where it can. Mark each finding:
- `confirmed`: the red team or the session checked it against the citation and it holds;
- `refuted`: the check shows it is wrong;
- `unverifiable`: nobody checked it, or the citation cannot be checked.

Only `confirmed` findings count. An unchecked finding is `unverifiable`, never `confirmed`.

## Step 4: Report

Return the report in the chat: findings grouped by the three marks, each with its citation and the agent that raised it; open questions with a decision level A, B or C each (see `docs/reference/decision-policy.md`); lesson candidates for `voyager-docs-writer`.

## Rules

- Do not edit the reviewed document. Its owner changes it after reading the report.
- Verify with `git status` that the document has no changes from the review.
