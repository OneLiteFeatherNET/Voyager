# ADR-0054: After a tick failure the server hands every racer to the hub and exits with a failure status

## Status

Proposed

Level B. The veto window opens with the next daily report that lists this record; the owner may veto within 48 hours of that report
(decision policy). Status moves to Accepted when the window has passed without a veto. The change that implements it is a later
OpenSpec proposal; this record changes no code.

## Date

2026-12-17

## Decision makers

- `voyager-game-director` decides, after consulting `voyager-game-designer`, `voyager-tech-lead` and `voyager-red-team` (decision
  policy, level B). The designer and the red team gave their positions on 2026-12-17; the tech lead's positions on the two open
  points (the restart-loop guard and the kept results) are in this record.
- TheMeinerLP (project owner) may veto within 48 hours of the daily report.

## Context and problem statement

`VoyagerServer.scheduleTick` guards the race tick. The first `RuntimeException` sets `broken`, stops the cup through
`CupSession.stop()` and logs one ERROR line. Every later tick returns at once (`VoyagerServer.java:595`, `:609-612`). The restart
after a finished cup (`restart.tick`) and the stop request (`shutdown.request`) sit inside the same guarded block
(`VoyagerServer.java:603-605`), so they never run again. The process stays up, the racers stay in a stopped cup, no new cup starts
and nobody is told. The comment on the guard promises that `/race` still reports the state it stopped in; that helps an operator
who is logged in, and no player.

The question is what the server does after the first failed tick, so that racers are not stranded and the failure cannot repeat
without end.

## Decision drivers

- A racer must not be stuck in a dead cup. The normal path hands racers to the hub before any stop (ADR-0033).
- A skipped map falsifies score and placement, so the cup must not continue past the failure.
- A deterministic failure (for example a broken map) returns after a restart. A recovery must not turn into a restart loop.
- A crash and a planned cup restart must be told apart by the operator and by CloudNet.
- Results a player earned before the failure must not be lost because of our error.
- The tick logic is `private static` in the composition root and cannot be tested; the recovery must be testable.

## Considered options

- **(a) Exit cleanly after the first failure, with a failure status and a loop guard (chosen).**
- **(b) Skip the failed map and carry on.** Rejected: it falsifies score and placement.
- **(c) Keep the stopped cup and the running process (today).** Rejected: racers are stranded and the restart never comes.
- **(d) Reset the cup in process and continue.** Rejected for the reason ADR-0047 gives for its option (c): the failed state is
  spread over the heap, the instances and the threads, and a reset that misses one of them hides the defect.

## Decision outcome

Chosen: option **(a)**. After the first `RuntimeException` in the tick:

1. `session.stop()` runs, and one ERROR is logged with the stack trace and the state: cup, map index and racer count. After the
   process stops, `/race` can no longer report it, so the log line is the record.
2. Each racer online is handed to the hub in its own `try`, so one failed hand-off does not strand the others.
3. The stop is requested from a separate one-shot task, never from the broken tick task.
4. The process exits with status 1. Today `ServiceShutdown` always ends with `System.exit(0)` (`VoyagerServer.java:343-347`); the
   failure path needs its own status, so a crash and a planned cup restart differ.
5. A hard limit of 20 s (level A range 20-30 s) from the stop request forces the exit. The clean stop spends up to 10 s on the
   statistics queue (`StatsBinding.SHUTDOWN_DRAIN`), so a limit of 15 s leaves no margin.
6. The tick logic moves out of the private static `scheduleTick` into a class a test can drive. A test injects the failure and
   expects the hand-offs, the exit status and the shutdown request.
7. The players read one message in both language bundles (message style guide): the server restarts and the results so far are
   kept. It names no apology and no reward.

Ruling on the two points the director left to the tech lead:

**Restart-loop guard.** A failure counter lives in the same directory as the rotation state file (ADR-0046,
`VOYAGER_CUP_ROTATION_STATE`), written atomically in the way `FileCupRotationStore` writes the armed cup. It holds the cup name
and the number of consecutive failure exits. The one-shot task of step 3 increments it before the stop is requested. A cup that
finishes normally resets it. At boot, when the armed cup has reached 3 consecutive failure exits, the rotation advances to the next
cup of the rotation (as it would after a finished cup), the server logs one ERROR naming the skipped cup, and the counter is
reset. The guard needs a rotation of at least two cups and the state file. Without them (one cup, or no state directory) the
server cannot skip anything: it logs one ERROR that the guard is inactive and starts the same cup. The loop is then bounded only by
CloudNet's own restart behaviour, which is the operator's to check.

**Results of maps finished before the failure.** They are kept, and nothing new is needed to keep them. `CupSession.recordRace` runs
when a map finishes (`CupSession.java:1124`), hands one completion to the `RaceRecorder` and returns without waiting
(`RaceRecorder.java`). The completion is already in the statistics queue before the next map starts. The stop path drains that
queue for up to 10 s (`VoyagerServer.java:651`, `StatsBinding.shutdown`). `recordCup` runs only on the tick that finishes the cup
(`CupSession.java:721`, inside `advancePhase`); a failed tick never reaches it, so the aborted cup has no cup placement and no cup
result. This holds only if the process reaches `StatsBinding.shutdown`: the forced exit must not be `Runtime.halt` before the drain
has had its time. The map that was running when the tick failed is not recorded either, because `recordRace` runs at its finish.
While `VOYAGER_PERSISTENCE` is off (ADR-0050) "kept" means the per-map log line the server already writes, not a stored statistic.

### Consequences

- Good, because racers end in the hub, and the restart that follows a finished cup is no longer blocked by a dead tick.
- Good, because the exit status separates a crash from a planned restart.
- Good, because a deterministic failure is bounded to 3 restarts, then the cup is skipped.
- Good, because the recovery is testable, which the private static method is not.
- Bad, because the guard needs the state file; without it the loop is not bounded in the server.
- Bad, because a skipped cup is a rotation change the players may notice; the ERROR line is its only record.
- Bad, because the map that was running at the failure is lost, and so is every racer's progress on it.
- Neutral, because whether a replacement service starts depends on the live task `ElytraRace` (`minServiceCount`). The repository
  contradicts itself (`docs/deployment/cloudnet-task.json:5` and `docs/reference/devops/cloudnet.md:23` against
  `docs/guides/how-to-deploy-on-cloudnet.md:219-220`). The decision stands for both values: with 0 the racers are at least in
  the hub. `voyager-ops-engineer` reads `local/tasks/ElytraRace.json` on the node; that is an open level A question.

## Confirmation

- A test drives the extracted tick class with an injected failure and expects: one ERROR, every racer handed off even when one
  hand-off throws, a shutdown request from a separate task, exit status 1, and no second request on later ticks.
- A test of the loop guard expects: the counter rises per failure exit, resets after a finished cup, and at 3 the rotation
  advances and one ERROR names the skipped cup. A second test expects the inactive-guard ERROR for one cup and for no state file.
- A test expects that the completions of finished maps reach the writer's queue before the exit and that no cup completion exists
  for the aborted cup.
- A review of the implementation checks that the forced exit does not run before the statistics drain has had its 10 s.

## Pros and cons of the options

### (a) Exit cleanly with a failure status and a loop guard (chosen)

- Good, because it ends the stranded state and lets the node start a fresh service.
- Bad, because it adds a counter file and a boot rule.

### (b) Skip the failed map

- Good, because racers stay in the cup.
- Bad, because score and placement are false, and the fault stays hidden.

### (c) Keep the stopped cup (today)

- Good, because nothing changes and `/race` still answers.
- Bad, because racers are stranded and the restart never comes.

### (d) Reset the cup in process

- Good, because no process restart is needed.
- Bad, because a missed piece of state is the original problem again, and it is hard to prove.

## More information

- [ADR-0047](0047-restart-service-after-cup.md) is **Proposed**, not accepted practice. This record reuses the shutdown path that the
  code already has (`ServiceShutdown`, `VoyagerServer.java:343-347`), and does not rely on ADR-0047 being accepted. The restart
  after a finished cup is ADR-0047's subject and is off by default.
- [ADR-0046](0046-cup-rotation-state.md): the rotation and its state file, which the loop guard shares.
- [ADR-0033](0033-lobby-cup-display-and-hub-handoff.md) names the rule that racers go to the hub first.
- [ADR-0050](0050-persistence-stays-off-until-erasure-and-retention.md): while persistence is off, the kept results are log lines.
- [Decision policy](../reference/decision-policy.md): level B, 48-hour veto.
