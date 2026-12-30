# Design

## Context

- The rebuild draws the racing line per racer from `CupSession.raceTick`, after the run is advanced
  (`voyager/platform/src/main/java/net/elytrarace/voyager/platform/cup/CupSession.java:993`), through one `GuideLineRenderer`
  held by the session (`CupSession.java:229`). Nothing is broadcast; every packet goes to the one racer
  (`GuideLineRenderer.java:133`).
- Every particle is one `ParticlePacket`, sent with the long-distance and override-limiter flags on
  (`GuideLineRenderer.java:102-104`, `:204`). The line's reach is 160 blocks (`:69`), its refresh 6 ticks for END_ROD and 4 for
  DUST (`:79`, `:85`).
- A ring is `Ring(index, center, normal, shape, points, type)` (`voyager/api/src/main/java/net/elytrarace/voyager/api/race/Ring.java:14`).
  `shape` is a `Circle(radius)` or an `Ellipse(radius, radiusMinor, majorAxis)` with the axis in the ring's plane
  (`RingShape.java`). The normal is any unit vector, so a ring may be tilted.
- The rebuild's `RingType` has four values: `STANDARD`, `BOOST`, `SLOW`, `CHECKPOINT`
  (`voyager/api/src/main/java/net/elytrarace/voyager/api/race/RingType.java:8-12`). It has no `BONUS`.
- The old server drew every ring, every 20 ticks, as 16 particles on a circle, one particle type per ring type, and sent
  each packet to every online player (`legacy/server/src/main/java/net/elytrarace/server/ecs/system/RingVisualizationSystem.java:40`, `:43`, `:82-113`, `:117-125`).
  Its `RingType` had `BONUS`. The old `SplineVisualizationSystem` drew the racing line, which the rebuild already has
  (`ADR-0030`).
- The four shipped maps hold circles only. Types per map: `blue_and_red` 28 STANDARD, 4 CHECKPOINT, 3 BOOST (35 rings);
  `dragon_lobby` 26 STANDARD, 3 CHECKPOINT; `memoria` 23, 3 CHECKPOINT; `palm_beach` 22, 3 CHECKPOINT
  (`voyager/server/src/main/resources/maps/*.json`). No shipped map has a SLOW ring or an oval, but the model allows both and
  `edit-ring-shape-and-type` lets a builder make them, so the cue handles both.

## Goals / Non-Goals

Goals:

- A racer sees where an upcoming BOOST, SLOW or CHECKPOINT ring is, and which it is, before they reach it.
- The cue is the ring's outline in the ring's plane, for a circle, an oval and a tilted ring.
- The combined packet cost of line and cues has a stated bound before the code is written.

Non-goals: see `proposal.md`. In short: no new ring type, no change to the line, no sound or HUD, no setup preview.

## Decisions

### D1. Per racer, in the platform, next to the line

A new `RingCueRenderer` in `net.elytrarace.voyager.platform.render` is called from `CupSession.raceTick` right after
`lines.render(...)`, with the same racer, map, passed count and game tick. It sends to the one racer with
`Player.sendPackets`, as the line does.

*Alternative:* one broadcast per world, as the old server did. Rejected: it sends every ring to every racer at any distance,
which is the cost the reach exists to avoid (ADR-0030, option 5). It would also make a passed-ring rule (Q3) impossible,
because racers are at different rings.

### D2. The outline is pure geometry in `voyager-race`

`net.elytrarace.voyager.race.cue.RingOutline` computes the points of a ring's outline from a `Ring` and a point count, with no
Minestom type, next to `race.line.RacingLine` (a pure package, `race/line/package-info.java`). It returns `List<Vec3>`.

- Circle: build two unit vectors in the ring's plane from the normal, then `center + r (cos t u + sin t v)`.
- Oval: `u` is the ring's `majorAxis`, `v` is `normal × majorAxis` (the same basis `Ring.contains` uses,
  `Ring.java:64-80`), then `center + a cos t u + b sin t v`.
- The point count is a constant, 16 as in the old server, the same for every ring. Cost then depends on the number of rings,
  not on their size. A ring of radius 32 has its points about 12.6 blocks apart; whether that reads as an outline is part of Q1.

This is the half a test can reach with no server: the points are decidable by arithmetic (scenarios "Circle outline", "Tilted
ring", "Oval outline", "Same count for a small and a large ring").

### D3. The look of a type is one table in the platform

A `RingCueStyle` maps `BOOST`, `SLOW` and `CHECKPOINT` to a Minestom particle (and a colour when the particle takes one), in
one place in `voyager-platform`, so a new look is one entry. `STANDARD` has no entry. The table is exhaustive over `RingType`
through a `switch` without a `default`, so a new ring type fails to compile until the table says what it looks like.

Decided by the game director on 2026-12-17 (Q1): the old server's table for the three cued types, no cue for `STANDARD`,
and `BONUS` left out. Amended on 2026-12-30 (level B, after consulting the game designer): CHECKPOINT uses
`HAPPY_VILLAGER`, not `COMPOSTER`. In the decompiled 26.2 client `COMPOSTER` lives only 3 to 7 ticks, so at the 6-tick
refresh the cost rule of D4 requires it blinks. `HAPPY_VILLAGER` has the same particle class (`SuspendedTownParticle`), is
green and lives at least 20 ticks. The designer's view: players separate the cues by colour at 60 blocks, and green is
distinct from FLAME's orange, SNOWFLAKE's pale cyan and the white `END_ROD` racing line.

| Type | Particle |
|---|---|
| BOOST | `FLAME` |
| SLOW | `SNOWFLAKE` |
| CHECKPOINT | `HAPPY_VILLAGER` |
| STANDARD | no cue |

The 16 points per ring stay (Q1). Points per ring is a level A value in the range 16 to 20; this change ships 16. 24 is out:
it breaks the 300 packets per second reserve of the worst racer (D6).

### D4. Refresh follows the cost rule

The refresh is not capped at a fixed number of ticks. The rule is the cost of one ring to one racer:

`points x 20 / refresh_ticks <= 53.3` packets per second per ring.

With 16 points that is a refresh of 6 ticks or more (16 x 20 / 6 = 53.3). The refresh must also be at most half the shortest
life of the particle, so the outline shows no gap. If a particle's life forces a refresh shorter than the rule allows, the
points per ring or the reach is lowered; the budget (D6) is never raised for it.

The shortest lives, read from the decompiled 26.2 client by PR #449 (task 3.5), are at least 12 ticks for `FLAME`, 18 for
`SNOWFLAKE` and 20 for `HAPPY_VILLAGER`, so a 6-tick refresh with 16 points shows no gap. `COMPOSTER` lives 3 to 7 ticks and
was dropped for that reason (D3). The long-distance and override-limiter flags are on, for the reason the line gives: a racer who cannot see the cue
cannot use it (`GuideLineRenderer.java:93-104`).

The old server's 20-tick interval is not kept: a particle that lives less than 20 ticks would show a gap.

### D5. Which rings, which points

Per redraw, for a racer with `passedCount` rings passed, the renderer takes the rings with index `>= passedCount` and a type with
a style, computes (and caches per map, like `linesByMap`, `GuideLineRenderer.java`) each ring's outline, and sends only the points
within the cue reach. Decided (Q3): a ring with index `< passedCount` is hidden, with no fade. A ring the racer flew past without passing it
(missed) has index `>= passedCount`, so it stays visible until the racer passes it, and it counts in the budget test (task
3.4). The cues follow the counter, not the position: after a reset that lowers `passedCount`, the rings in front of the racer
are drawn again. A finished run or no run draws nothing.

### D6. Packet budget

The owner's budget (ADR-0030, 2026-10-13) is at most 30,000 packets per second in total and 2,000 for one racer at sixteen
racers on the 35-ring map. The line alone measured 15,083 in total and 1,700 for the worst racer
(`docs/research/2026-10-13-full-course-guide-line-budget.md`). The headroom is therefore about **14,900 in total** and about
**300 for the worst racer**.

One cued ring costs `points x 20 / refresh` packets per second to a racer who has it in reach: 16 points at 6 ticks is 53 per
second; at 4 ticks it is 80.

Decided (Q2): the cue reach is 120 blocks (level A range 96 to 128), cued types only, passed rings hidden. The reach was 128
until the implementation measured it: at 128 the line and the cues together sent the worst of sixteen racers on
`blue_and_red` 2,006 packets per second, over the limit of 2,000. At boost speed (60 to 80 blocks per second) 120 blocks give
1.5 to 2.0 seconds of sight (128 gave 1.6 to 2.1), enough for about 0.2 seconds of reaction and 0.8 seconds of planning.

From PR #449 (`blue_and_red`, 16 racers, reach 120, packets per second). `RingCueBudgetTest` asserts the cues-alone and the line-and-cues rows; the line-alone row was read from the line's own count and the missed-ring row is a calculation, neither is asserted by a test:

| Case | Worst racer | Total | Limit (worst / total) |
|---|---|---|---|
| Line alone | 1,793 | 16,324 | 2,000 / 30,000 |
| Cues alone, one missed ring each | 193 | 1,651 | 300 / 14,900 |
| Line and cues | 1,976 | 17,762 | 2,000 / 30,000 |
| Line and cues, one missed ring each | 2,143 | 19,276 | 2,000 / 30,000 |

The line alone is 1,793 for the worst racer, not the 1,700 assumed above, so the room left for one racer is about 200, not 300.
The last row is over the per-racer limit and no test asserts it: it is a hand calculation on top of a measured line figure.
The line alone already sends 1,960 in that case, so no reach in the range fixes it (Q6).

The estimate below was made before the code and is kept as the cost of the alternatives. It places sixteen racers at the centres of rings 0, 2, ..., 30 of `blue_and_red` and counts the rings whose
centre is within the reach of the racer's position, 16 points, 6-tick refresh. It is an estimate from centre distances
(whole outlines are slightly nearer or farther); the measured figures above replace it for the shipped choice.

| Reach | Rings drawn | Passed rings | Total, 16 racers | Worst racer |
|---|---|---|---|---|
| 160 | BOOST, SLOW, CHECKPOINT | hidden | 2,240 | 267 |
| 160 | BOOST, SLOW, CHECKPOINT | shown | 3,893 | 320 |
| 128 | BOOST, SLOW, CHECKPOINT | hidden | 1,547 | 213 |
| 96 | BOOST, SLOW, CHECKPOINT | hidden | 800 | 107 |
| 160 | all, STANDARD too | hidden | 10,187 | 1,227 |
| 160 | all, STANDARD too | shown | 18,987 | 1,600 |
| 96 | all, STANDARD too | shown | 7,253 | 853 |

Reading it:

- Cued types only, passed rings hidden, any reach up to 160: inside the headroom in total, and the worst racer is about 267,
  inside 300.
- Passed rings shown at reach 160 puts the worst racer at about 320, over the 300 headroom, if the worst line racer and the worst
  cue racer are the same. The test of task 3.4 decides.
- Drawing STANDARD too at reach 160 with passed rings shown (the old server's behaviour) is 18,987 in total, over the 14,900
  headroom, and 1,600 for one racer, which with the line's 1,700 is far over 2,000. STANDARD at the old server's behaviour does
  not fit; Q1 decided that STANDARD has no cue.
- DUST particles refresh every 4 ticks and cost 1.5 times a 6-tick particle.

The spec states the combined limit as a requirement. The shipped choice is reach 120 with passed rings hidden, between the
third and fourth rows of the estimate. The table stays as the cost of the other answers, should a later change reopen them.
Task 3.4 asserts the cues against the reserve (300 for the worst racer, 14,900 in total) and the line plus the cues against
the limits, not against an estimate.

A cue particle already sent keeps living in the client, up to about 5 seconds after its ring is passed: the server stops
sending and the particles fade out. This linger is accepted (playtest hypothesis H1).

### D7. Layering and fitness

Dependency direction: the outline geometry (`race.cue.RingOutline`) lives in `voyager-race` and depends on `voyager-api`
(`Ring`, `RingShape`, `Vec3`). Fitness rule R3 forbids `platform.render` from depending on `voyager-race`, so the renderer
(`render.RingCueRenderer`, `render.RingCueStyle`) does not import `RingOutline`: `CupSession`, which already sees both, hands
the renderer the outline function. Nothing in `race` or `api` names Minestom or a particle. (Amended 2026-12-30 after the
implementation; the earlier text assumed a platform-to-race edge that R3 does not allow for `render`.)

Existing fitness rules cover the new boundary: `voyager-race` is held free of Minestom by `ApiPurityTest`
(`voyager/fitness/src/test/java/net/elytrarace/fitness/ApiPurityTest.java:120-139`), and the platform slices are held free of cycles
(`SliceBoundaryRulesTest`, rule `r4_platformSlicesAreFreeOfCycles`). The new `race.cue` package gets a `package-info.java` with
`@NotNullByDefault`, which `NullabilityConventionTest` checks. No new fitness rule is added; task 3.2 confirms this.

No ADR: the choice follows ADR-0030's approach (per racer, reach, refresh by particle life, a stated budget) and decides
nothing that ADR does not. If the director's answers change the budget the owner set, that is a level C change and gets its own
record.

### D8. File format

None. The look is a server constant per type, not a map field, so no map file changes, no `schemaVersion` changes, and a map
that loads today loads to the same course. A per-map look would be a new decision (not asked for).

## Decisions of the game director (level B, 2026-12-17)

Taken after consulting the game designer and the red team.

| ID | Question | Answer |
|---|---|---|
| Q1 | Look per type, STANDARD, point count | BOOST `FLAME`, SLOW `SNOWFLAKE`, CHECKPOINT `HAPPY_VILLAGER` (amended 2026-12-30, D3). STANDARD gets no cue. 16 points per ring (level A range 16 to 20; 24 breaks the 300 reserve). |
| Q2 | Visibility distance | 120 blocks (level A range 96 to 128; amended 2026-12-30, D6). |
| Q3 | Rings already passed | Hidden, no fade. A missed ring stays visible until passed. After a reset that lowers `passedCount` the cues follow the counter. |
| Q4 | BONUS | Out of this change. A new type is a new mechanic and gets its own proposal. |

The former Q5 (refresh capped at 6 ticks) is replaced by the cost rule in D4: no cap, a cost per ring, and the particle lives
read in the code PR.

**Amendments of 2026-12-30** (game director, level B, after consulting the game designer): the CHECKPOINT particle (D3) and
the cue reach (D6), both found by the implementation in PR #449. The owner can veto them within 48 hours of the daily report
that lists them (`docs/reference/decision-policy.md`).

**Owner note.** Only `blue_and_red` has BOOST rings, so on the other three shipped maps a racer sees CHECKPOINT cues only.
STANDARD cues and the 20-tick interval of the old server are not kept.

**Playtest questions** (answered by a playtest, not by this change):

- Can racers tell the three types apart at 60 blocks? If fewer than 80 per cent can, raise the points toward 20.
- Is 120 blocks enough at boost speed? At 60 to 80 blocks per second it gives about 1.5 to 2.0 seconds of sight.
- H1: On self-crossing maps, no player turns toward a ring they already passed. If this fails, the fix is a map-author rule
  (no checkpoint within about 60 blocks of a later section of the line), not a particle change.
- `SNOWFLAKE` falls, so SLOW outlines trail downwards. No shipped map has a SLOW ring yet; watch for it once one does.

## Open questions

| ID | Question | Level | Who |
|---|---|---|---|
| Q6 | Does the limit of 2,000 packets per second for one racer also hold for a racer with a missed ring (2,143 today, D6), or does the line get cheaper? Recommended: the line gets cheaper, in a separate change. Raising either limit, also for more points or reach after a playtest, is a cost question. | C | owner |
| Q7 | Whether a racer may switch cues off in their own settings. Not asked for and out of scope; the line has no such switch either. | A | producer, if a player asks |

## Risks / Trade-offs

- The worst racer has little room: line and cues measure 1,976 of 2,000, and 2,143 with a missed ring (Q6). Mitigation: task
  3.4 asserts the reserve (300 for the worst racer, 14,900 in total) and the combined limits, and fails the build if they break.
- A cue of 16 points on a ring of radius 32 is sparse and may not read as a ring. Mitigation: the count is one constant, and the
  playtest question on telling the types apart at 60 blocks decides whether it rises toward 20.
- Particles' client load: cue points are short-lived and few (at most about 16 per ring in reach), small next to the line's live
  particles (ADR-0030 consequences).
