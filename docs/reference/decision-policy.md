# Decision policy

This page states who may decide what in the Voyager studio, how the owner can overrule a decision, and how decisions are recorded. The level names `Level A`, `Level B` and `Level C` below are checked by `scripts/check-agent-team.py`, so do not rename them.

## Vision

Status: approved by the owner on 2026-12-16.

Voyager is an elytra racing game for Minecraft. Players fly through rings, race a cup of maps and want to fly the next run. A race is easy to start, fair to lose and quick to restart.

## Product principles

Status: approved by the owner on 2026-12-16.

1. Finish order decides placement; time decides the medal.
2. A solo player can always race.
3. No player waits on an inactive one.
4. Every run gives a reason to fly the next one.

Known conflict with principle 1: the current placement bonus ranks the racers by the map score total, not by finish order. The code is `voyager/race/src/main/java/net/elytrarace/voyager/race/scoring/PlacementBonus.java`. Aligning it with principle 1 is a rule change at level B, and it needs an OpenSpec proposal before any code changes.

## Red lines

Status: approved by the owner on 2026-12-16.

No agent may cross these lines, and no decision level can approve it except the owner changing this page:

- No pay-to-win. Skill decides results.
- No dark patterns. The ethics part of the [player psychology checklist](player-psychology-checklist.md) applies.
- No player data leaves the network.
- No deletion of player data without the owner.

## Decision levels

| Category | Level |
|---|---|
| Documentation, tests, refactors inside a merged spec | A |
| Bug fix that restores behaviour a merged spec already requires | A |
| Tuning values inside a range the game director has set | A |
| New feature or new mechanic | B |
| Rule change | B |
| A new map in a cup | B |
| Refactor across vertical slices | B |
| Breaking release | C |
| Cost | C |
| Privacy | C |
| Public communication | C |
| Vision, principles and red lines | C |
| Widening a level | C |

When a change fits two categories, the higher level applies. When you are unsure, ask at the next level up.

## Level A

The studio decides. A session merges the work once the gates are green: the module tests, `voyager-fitness` and the agent check.

A bug fix needs no proposal when it restores behaviour that a merged spec already requires. The fix:

- cites the Vikunja task and the requirement it restores;
- starts with a regression test as its first commit, and that test fails on the base commit.

A fix that changes or adds a requirement is not level A. It goes through a proposal.

## Level B

`voyager-game-director` decides, after it consults `voyager-game-designer`, `voyager-tech-lead` and `voyager-red-team`. The decision gets a decision record (see below). The owner can veto it within 48 hours.

## Level C

The owner decides, through the `decide` skill. The skill collects open level C questions, shows them in one batch with options and the director's recommendation, and writes the answers back. Until the owner answers, nothing at this level proceeds.

## The 48-hour veto

Every level B decision appears in the daily report with its reason and its veto deadline, which is 48 hours after the report that lists it.

- The owner vetoes by answering in the session or in the next `feedback` message.
- A veto reverses the decision. The director records the veto and the reason.
- If no veto arrives by the deadline, the decision stands.
- A vetoed decision counts as an error for the error rate below.

## Error rate and widening a level

`voyager-producer` reports the error rate per category in the daily report. An error is a change that the owner vetoed, that was reverted, or that the owner reported again in feedback.

A category moves from level B to level A only when both conditions hold:

- two weeks have passed with no errors in that category;
- the owner approves the move. Widening a level is itself a level C decision.

Narrowing a category back to level B needs no approval, and any error in a level A category triggers a review of its range.

## How decisions are recorded

Every level B and level C decision gets a decision record, stored where its readers will look:

| Kind of decision | Record |
|---|---|
| Changes architecture or module boundaries | A MADR ADR in `docs/decisions/` (see [doc-templates.md](doc-templates.md) and `.claude/skills/adr.md`) |
| Changes gameplay or rules | The `design.md` of the OpenSpec change |
| Has no open change (for example a new map in a cup) | A short decision record in `docs/decisions/`, in the same MADR format |
| Changes this policy | A pull request that edits this page, approved by the owner |

A record states the decision, the reason, the level, who decided and the date. Later decisions cite earlier ones as precedent. Feedback is input data. It lives in the Vikunja tracker and is linked from the record, not copied into `docs/`.
