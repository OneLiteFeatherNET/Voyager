# ADR-0050: Player statistics persistence stays off until an erasure path and a retention rule exist

## Status

Accepted

The owner accepted this record on 2026-12-16. Level C.

## Date

2026-12-16

## Decision makers

- TheMeinerLP (project owner). On 2026-12-16 the owner decided this and took the recommendation of the first daily report.

## Context and problem statement

The server stores race results and player statistics in PostgreSQL when `VOYAGER_PERSISTENCE` is `on`. The setting is off when it
is unset ([ADR-0037](0037-player-stats-on-postgresql.md), [database reference](../reference/database.md)). No erasure path and no
retention rule exist yet for the stored data. Without them, a player who asks for their data to be removed cannot be served, and
the data is kept with no end date.

## Decision drivers

- No player data is deleted without the owner (red line in the [decision policy](../reference/decision-policy.md)).
- No player data leaves the network (the same red line).
- The owner still needs cup results for the next decisions, so the server must record something while persistence is off.

## Considered options

- **(a) Turn `VOYAGER_PERSISTENCE` on now.** Rejected: the data would be kept without an erasure path or a retention rule.
- **(b) Keep `VOYAGER_PERSISTENCE` off until an erasure path (tested) and a retention rule exist, and log one line per cup in the
  meantime (chosen).** The log line gives the owner the cup numbers without storing player data in the database.
- **(c) Keep nothing at all while persistence is off.** Rejected: the owner would have no record of the cups.

## Decision outcome

Chosen option: **(b)**, because the erasure path and the retention rule must exist before player data is stored.

1. `VOYAGER_PERSISTENCE` stays off (unset, or `off`) until an erasure path, covered by tests, and a retention rule are both in
   place.
2. The work on the erasure path and the retention rule is tracked as US-E08.05, and its proposal is open as PR #404.
3. Meanwhile, the server writes one log line per cup with the racer count, the result and the duration.

### Consequences

- Good, because no player data is stored without a way to erase it and an end date for keeping it.
- Good, because the owner still gets the cup numbers from the log line.
- Bad, because the log line is not a statistics store. Per-player statistics are not collected until persistence is on.
- Bad, because the decision waits on proposal PR #404 and on the erasure work it describes.

### Confirmation

- The erasure path has its own tests, which the proposal must name. Until then, `VOYAGER_PERSISTENCE` is off in the live task.
- A test captures the per-cup log line through an appender, and asserts the racer count, the result and the duration. No such
  test was found in the repository when this record was written, so the line is an open item for the rebuild.

## Pros and cons of the options

### (a) Turn persistence on now

- Good, because statistics are collected from the start.
- Bad, because the stored data has no erasure path and no end date.

### (b) Keep it off, log one line per cup (chosen)

- Good, because the red lines on player data hold.
- Good, because the owner still gets cup numbers.
- Bad, because per-player statistics wait.

### (c) Keep nothing

- Good, because nothing is stored.
- Bad, because the owner has no cup numbers at all.

## More information

- [ADR-0037](0037-player-stats-on-postgresql.md): the statistics store, which this record keeps off.
- [Configuration reference](../reference/configuration.md) and [how to deploy on CloudNet](../guides/how-to-deploy-on-cloudnet.md)
  describe the switch.
- Proposal PR #404 and story US-E08.05: cited from the owner's decision; they are not found in the repository.
