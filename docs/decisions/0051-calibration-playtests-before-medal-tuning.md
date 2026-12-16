# ADR-0051: Medal times are tuned only after calibration playtests

## Status

Accepted

The owner accepted this record on 2026-12-16. Level C.

## Date

2026-12-16

## Decision makers

- TheMeinerLP (project owner). On 2026-12-16 the owner decided this and took the recommendation of the first daily report.

## Context and problem statement

The medal times of a map decide which runs earn a medal. They are set per map, and they affect how fair a race feels. Until now
they have been set without measured runs from players on the map. The owner wants the times to match real runs before they are
tuned.

## Decision drivers

- A medal time that no player can reach, or that every player reaches, makes the medal meaningless.
- Measured runs are the only evidence that a time is fair for the map.
- The playtests must be cheap to run and must not need a public release.

## Considered options

- **(a) Tune the medal times from the designer's estimates.** Rejected: the estimates have no measured runs behind them.
- **(b) Run closed calibration playtests with friends and the Discord community, with at least 10 measured runs per map, before
  tuning (chosen).**
- **(c) Tune from public play.** Rejected: the first runs of a new map would set the times for everyone.

## Decision outcome

Chosen option: **(b)**, because the runs give the medal times a measured basis before they are changed.

1. Closed playtests run with friends and the Discord community.
2. Each map has at least 10 measured runs before its medal times are tuned.
3. Medal times are tuned after the runs, not before.

### Consequences

- Good, because the medal times rest on measured runs.
- Good, because the closed group keeps the first runs of a new map away from the public.
- Bad, because the playtests take time, and a map cannot be tuned until its 10 runs exist.
- Bad, because a small closed group may not match the wider player base.

### Confirmation

- Each tuning change names the playtest runs it is based on, with the date and the number of runs per map.
- A medal time change without at least 10 measured runs for its map fails review.

## Pros and cons of the options

### (a) Estimates only

- Good, because it is fast.
- Bad, because the times are not measured.

### (b) Closed calibration playtests (chosen)

- Good, because the times rest on measured runs.
- Bad, because it takes time.

### (c) Public play

- Good, because it gives the most runs.
- Bad, because the first runs set the times for everyone.

## More information

- [Decision policy](../reference/decision-policy.md): tuning inside a range the game director has set is level A. This record
  sets the evidence that comes before a tuning change.
