# ADR-0049: Version 2.0.0 means ready to play and fair, not the legacy cut-over

## Status

Accepted

The owner accepted this record on 2026-12-16. Level C.

## Date

2026-12-16

## Decision makers

- TheMeinerLP (project owner). On 2026-12-16 the owner decided the meaning of version 2.0.0 and took the recommendation of the
  first daily report.

## Context and problem statement

The release tooling bumps the major version when a commit marks a breaking change. Until now, the rebuild's cut-over of the
`legacy/` tree was the event that would carry the major version, so version 2.0.0 was tied to removing the old code. The
rebuild is meant to replace the old tree, and the owner wants the number to say something a player can judge: that the game is
ready to play and fair.

## Decision drivers

- A major version must tell players something about the game, not about the internal history of the code.
- Removing the `legacy/` tree is a large change, and it should not need a breaking commit to be merged.
- The release tooling reads a `!` or a `BREAKING CHANGE:` footer as a major bump, so the wrong marker would publish 2.0.0 by accident.

## Considered options

- **(a) 2.0.0 marks the legacy cut-over.** Rejected: the number would describe the code history, and the removal would have to
  carry a breaking marker.
- **(b) 2.0.0 means ready to play and fair, released once readiness criteria are met (chosen).** The removal of `legacy/` comes
  earlier, in a non-breaking commit. 2.0.0 is released with a `Release-As: 2.0.0` footer once the criteria are met.
- **(c) Release 2.0.0 on the calendar date of the rebuild.** Rejected: it ties the number to time, not to readiness.

## Decision outcome

Chosen option: **(b)**, because the major version describes what a player can expect, and the removal of the old tree is not a
change a player sees.

1. The `legacy/` tree is removed in a non-breaking commit (no `!`, no `BREAKING CHANGE:` footer).
2. Version 2.0.0 is released with a `Release-As: 2.0.0` footer once the readiness criteria are met.
3. The readiness criteria come in a later OpenSpec proposal. This record does not define them.
4. Until 2.0.0 is released, no pull request carries `!` or a `BREAKING CHANGE:` footer, because the release tooling would bump to
   2.0.0 on its own. The commit and pull request rules in the project's global instructions apply.

### Consequences

- Good, because the major version has one meaning that players can read: ready to play and fair.
- Good, because removing the old tree needs no breaking marker, so no accidental major release follows from it.
- Bad, because the readiness criteria do not exist yet. Until the proposal is merged, the owner cannot say when 2.0.0 comes.
- Bad, because a commit that really breaks a public interface needs a separate decision before it can carry `!`.

### Confirmation

- The release tooling reads `release-please-config.json`. The `Release-As: 2.0.0` footer is a commit footer, read by that
  tooling when the release is cut. A review of each pull request title and commit checks for `!` and for `BREAKING CHANGE:`
  until 2.0.0 is released.
- The `legacy/` removal is reviewed as a non-breaking change in its own pull request.

## Pros and cons of the options

### (a) 2.0.0 marks the legacy cut-over

- Good, because the number follows one visible event.
- Bad, because the event is internal to the code and means nothing to a player.
- Bad, because it forces a breaking marker onto the removal.

### (b) 2.0.0 means ready to play and fair (chosen)

- Good, because the number follows readiness, which players can judge.
- Good, because the removal is a normal change.
- Bad, because the criteria must be written and agreed before the release can happen.

### (c) Release on a calendar date

- Good, because the date is easy to plan.
- Bad, because a date says nothing about whether the game is fair or ready.

## More information

- [ADR-0046](0046-cup-rotation-state.md) and [ADR-0047](0047-restart-service-after-cup.md) show the format of the records that
  come before this one.
- [Decision policy](../reference/decision-policy.md): the release decision is a breaking release, which is a level C decision.
- The readiness criteria: a later OpenSpec proposal, not yet written.
