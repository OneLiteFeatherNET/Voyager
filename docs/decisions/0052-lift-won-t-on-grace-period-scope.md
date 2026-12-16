# ADR-0052: The grace period scope is lifted from Won't

## Status

Accepted

The owner accepted this record on 2026-12-16. Level C.

## Date

2026-12-16

## Decision makers

- TheMeinerLP (project owner). On 2026-12-16 the owner decided this and took the recommendation of the first daily report.

## Context and problem statement

Story US-E01.16 describes a grace period against inactive racers. It was rated Won't, so it was out of scope. The
[product principles](../reference/decision-policy.md) say that no player waits on an inactive one, and a grace period is one
way to keep a race from waiting. The owner wants the question reopened, but the rule itself, its timings and its handling of a
DNF, is a rule change.

## Decision drivers

- No player waits on an inactive one (principle 3).
- A rule change is a level B decision, and the game director decides it.
- A rating in a requirements list should say whether the work is in scope, not hold the rule's details.

## Considered options

- **(a) Keep US-E01.16 rated Won't.** Rejected: the owner has asked for the question to be reopened.
- **(b) Lift the Won't rating and leave the rule to a level B decision (chosen).** The rating changes. The rule is set later by
  the game director, in proposal PR #405.
- **(c) Adopt the rule now, with its timings and DNF handling.** Rejected: a rule change is level B, and it must go through the
  director and a proposal.

## Decision outcome

Chosen option: **(b)**, because the rating only says the work is in scope. The rule follows through the level B process.

1. The Won't rating of US-E01.16 is lifted.
2. The rule itself (its timings and its handling of a DNF) is a level B decision for the game director. The director decides it
   in proposal PR #405.
3. This record does not adopt any timing or any DNF rule.

### Consequences

- Good, because the question is open again, and the principle that no player waits on an inactive one has a path to a rule.
- Good, because the rule gets the director's review and a proposal, as level B requires.
- Bad, because until PR #405 is merged, the racers of a race can still wait on an inactive one.
- Bad, because a grace period adds a rule that the players must learn.

### Confirmation

- The requirements entry for US-E01.16 should show the lifted rating and link to this record. The entry is not in the
  repository when this record is written, so this check is open.
- No grace period timing or DNF handling is merged without the director's decision and the proposal.

## Pros and cons of the options

### (a) Keep Won't

- Good, because nothing changes.
- Bad, because the owner's question stays closed.

### (b) Lift Won't, rule to level B (chosen)

- Good, because the scope is open and the rule keeps its review.
- Bad, because the rule is still open.

### (c) Adopt the rule now

- Good, because the rule exists at once.
- Bad, because it skips the level B review.

## More information

- Story US-E01.16 and proposal PR #405: cited from the owner's decision. They are not found in the repository when this record is
  written.
- [Decision policy](../reference/decision-policy.md): the level B process.
