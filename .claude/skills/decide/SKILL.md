---
name: decide
description: Collects open level C questions from the OpenSpec change design documents, asks the owner in one batch and records the answers. Use when the producer reports level C questions or the owner asks what is waiting for a decision.
---

# Decide: level C questions go to the owner

Level C questions are the ones only the owner may decide: breaking releases, cost, privacy, public communication, the vision and red lines, and widening a decision level. See `docs/reference/decision-policy.md`. No agent decides them.

## Step 1: Collect

Read the "Open questions" sections of `openspec/changes/*/design.md` (not the archive). Keep the questions marked level C. If a question's level is missing, ask `voyager-producer` to assign one. Add level C questions from open Vikunja tasks labelled `level-c` if the Vikunja tools are loaded (ToolSearch, `mcp__claude_ai_Vikunja__*`).

If nothing is open, say so and stop.

## Step 2: Prepare options

For each question, ask `voyager-game-director` (Agent tool) for a recommendation with the pros and cons of each option. Questions that need outside facts first go to `voyager-researcher`.

## Step 3: Ask in one batch

Ask all questions in one AskUserQuestion call (or a few calls when the tool limits the count). For each question put the director's recommended option first and mark it as recommended. Give the trade-offs of every option. Questions are in German, because the owner reads them.

## Step 4: Write the answers back

- Write each answer into the question's `design.md` (the question becomes a decision, with the date). Do this through the OpenSpec change workflow, so it ships in a proposal pull request and not in a code pull request.
- Record each decision: an architecture decision becomes a MADR ADR in `docs/decisions/`; a gameplay decision goes into the change's `design.md`. Cite earlier decisions as precedent.
- Update the Vikunja task, if any, with the answer and remove the waiting state.
- Work that waited on the answer may continue.

## Output

A list of answered questions with the decision records, and any question the owner skipped (it stays open).
