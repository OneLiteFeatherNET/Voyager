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

The starting point, for the director to confirm or replace (Q1): the old server's table, minus `BONUS`.

| Type | Old server's particle |
|---|---|
| BOOST | `FLAME` |
| SLOW | `SNOWFLAKE` |
| CHECKPOINT | `COMPOSTER` |
| STANDARD | `END_ROD` (the racing line's own default particle) |

### D4. Refresh and client flags follow the line

The refresh is the rule the line already uses: at most half the shortest life of the particle, and at most 6 ticks. The shortest
lives of `FLAME`, `SNOWFLAKE` and `COMPOSTER` are not known to this change (the same gap as END_ROD in ADR-0030 D4), so the cap
of 6 ticks is the value budgeted below, and the code PR reads the lives before it uses a longer interval. The long-distance and
override-limiter flags are on, for the reason the line gives: a racer who cannot see the cue cannot use it
(`GuideLineRenderer.java:93-104`).

The old server's 20-tick interval is not kept: a particle that lives less than 20 ticks would show a gap.

### D5. Which rings, which points

Per redraw, for a racer with `passedCount` rings passed, the renderer takes the rings with index `>= passedCount` and a type with
a style, computes (and caches per map, like `linesByMap`, `GuideLineRenderer.java`) each ring's outline, and sends only the points
within the cue reach. What is drawn for rings with index `< passedCount` is Q3 and is not decided here. A finished run or no run
draws nothing.

### D6. Packet budget

The owner's budget (ADR-0030, 2026-10-13) is at most 30,000 packets per second in total and 2,000 for one racer at sixteen
racers on the 35-ring map. The line alone measured 15,083 in total and 1,700 for the worst racer
(`docs/research/2026-10-13-full-course-guide-line-budget.md`). The headroom is therefore about **14,900 in total** and about
**300 for the worst racer**.

One cued ring costs `points x 20 / refresh` packets per second to a racer who has it in reach: 16 points at 6 ticks is 53 per
second; at 4 ticks it is 80.

The estimate below places sixteen racers at the centres of rings 0, 2, ..., 30 of `blue_and_red` and counts the rings whose
centre is within the reach of the racer's position, 16 points, 6-tick refresh. It is an estimate from centre distances
(whole outlines are slightly nearer or farther); the code PR replaces it with the test of task 3.4.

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
  not fit; STANDARD within a short reach might, and that is part of Q1.
- DUST particles refresh every 4 ticks and cost 1.5 times a 6-tick particle.

The spec states the combined limit as a requirement and the proposal leaves the reach to the director (Q2); the table is the
cost of each answer.

### D7. Layering and fitness

Dependency direction: `voyager-platform` (`render.RingCueRenderer`, `render.RingCueStyle`) depends on `voyager-race`
(`race.cue.RingOutline`), which depends on `voyager-api` (`Ring`, `RingShape`, `Vec3`). Nothing in `race` or `api` names
Minestom or a particle. The platform-to-race edge already exists (`GuideLineRenderer` imports `race.line.RacingLine`).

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

## Open questions

| ID | Question | Level | Who |
|---|---|---|---|
| Q1 | Colour, particle and shape per type: which look for BOOST, SLOW and CHECKPOINT; whether STANDARD gets a cue (old server: yes, END_ROD; budget table above: not at reach 160); whether a large ring's 16 points are enough or the count grows with the radius, within a stated cap. Starting point: the table in D3. | B | game director |
| Q2 | Visibility distance of a cue, up to 160 blocks. It decides the cost in D6. | B | game director |
| Q3 | Rings already passed: fade, stay or disappear. The line hides the flown part by the owner's 2026-10-13 decision (ADR-0030); no such decision exists for the cue. The budget table shows "shown" costs about 1.7 times "hidden". | B | game director |
| Q4 | BONUS: the old server's fifth type is absent from the rebuild. Adding a type is a mechanic, not a cue. This change does not add it. If it is added, `RingCueStyle` fails to compile until it has an entry (D3). | B | game director |
| Q5 | The cue refresh of 6 ticks is a cap until the shortest life of each chosen particle is read. The code PR reads it from a source it can reach, or keeps 6. | A | spec writer, then the developer |
| Q6 | The budget limits (30,000 and 2,000) hold for line and cues together. If the director's answers cannot fit, raising the limits is a cost question. | C | owner |
| Q7 | Whether a racer may switch cues off in their own settings. Not asked for and out of scope; the line has no such switch either. | A | producer, if a player asks |

## Risks / Trade-offs

- The cost estimate uses ring-centre distances and racers placed at the centres of even rings; a test with real outlines may land
  10 to 15 per cent either way. Mitigation: task 3.4 asserts the limits and fails the build if the cues push the line over.
- A cue of 16 points on a ring of radius 32 is sparse and may not read as a ring. Mitigation: Q1 asks the director, and the
  count is one constant.
- Particles' client load: cue points are short-lived and few (at most about 16 per ring in reach), small next to the line's live
  particles (ADR-0030 consequences).
