---
name: digest
description: Writes and publishes the daily report for the owner, in German, as a private Claude artifact with a push notification. Use at the end of a working session, when the owner asks for the report, or when the producer asks for it.
---

# Digest: the daily report

The main session runs this skill. The report is in German because it is addressed to the owner. Everything in the repository stays English.

## Step 1: Collect the content

Run both agents in parallel (Agent tool):
- `voyager-producer` writes the status part: level B decisions with their veto deadlines, shipped and open work (each linked to the feedback it answers), feedback status by Vikunja task (new, ranked, in work, done), waiting level C questions (point to the `decide` skill) and the error rate per category as defined in `docs/reference/decision-policy.md`. If it needs Vikunja data, the main session loads the tools with ToolSearch (`mcp__claude_ai_Vikunja__*`) and passes the task data in. If Vikunja is unreachable, say so in the report.
- `voyager-game-director` writes the direction section: the vision in one sentence, the current focus, the principles that applied today, and whether feedback changed the direction since the last report.

## Step 2: Assemble in this order

1. Spielrichtung (the director's section, always first)
2. Entscheidungen der Stufe B, with veto deadlines
3. Ausgeliefert und in Arbeit
4. Stand des Feedbacks
5. Wartende Fragen der Stufe C
6. Fehlerquote je Kategorie

## Step 3: Publish as one private artifact

Use the claude-artifacts MCP tools. Call `guide` before the first publish of a session.
- Title: "Voyager – Tagesbericht".
- Find the report artifact with `list_artifacts` (query `Voyager – Tagesbericht`). If it exists, republish it as a new version: `get_artifact` for the live version, then `publish_version` with its `slug` and `base_version`. The title stays the same, so the link stays the same.
- If none exists (first run), create it with `publish_version` without a slug. It starts private. Nothing needs to be stored: the next run finds it by its title.
- Never change who can see the artifact.

## Step 4: Push the link to the owner

Send a push with the artifact link: use the SendUserFile tool with status `proactive`, or the best notification tool the session offers. At first run, tell the owner that this channel is unconfirmed and ask them to confirm it arrived. Later runs use the confirmed channel.

## Cadence

A day without a session produces no report. The next report covers the gap.

## Output

The published artifact link, the version, and the push result. Evidence: the publish result and the agent outputs.
