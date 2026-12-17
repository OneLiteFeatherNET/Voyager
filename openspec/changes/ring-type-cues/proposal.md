# Proposal

**Type and scope:** `feat(platform)`. Ships as one code change under this title. The slice is the race's rendering of a
course (`race/ring-type-cues`, a new capability next to `race/racing-line-display`). The pure outline geometry lives in
`voyager-race` and the particles in `voyager-platform`; both ship in the one code pull request, and the type is `feat`
because a racer sees something new. No decision of the greenfield design spec is altered.

## Why

In the old server every ring was drawn as a circle of particles, and the particle told a racer what the ring does
before they reach it: fire for BOOST, snow for SLOW, green for CHECKPOINT, magic for BONUS
(`legacy/server/src/main/java/net/elytrarace/server/ecs/system/RingVisualizationSystem.java:21-33`, `:117-125`). The rebuild
draws only the racing line (`voyager/platform/src/main/java/net/elytrarace/voyager/platform/render/GuideLineRenderer.java`,
`openspec/specs/race/racing-line-display/spec.md`, ADR-0030). A racer in the rebuild sees a line of dots through the course
and cannot tell a BOOST ring from a CHECKPOINT ring until they fly through it, or after it. A racer who wants to line up for
a boost, or to know that the next ring is the one they are sent back to, has nothing to read.

The owner decided on 2026-12-17 (level C) that the per-ring cue from the old server is kept in the rebuild.

## What Changes

- Each ring that has an effect or a role is drawn as an outline of particles in the ring's own plane, so a racer sees where
  the ring is and what kind it is before they reach it.
- The outline follows the ring's shape: a circle, or an oval with its major axis, and it follows the ring's tilt, because
  the points lie in the ring's plane and not in a vertical one.
- The type decides the look: BOOST, SLOW and CHECKPOINT each get their own cue style. What the styles are is for the game
  director to decide (open questions Q1 and Q2 in `design.md`); the old server's choices are listed there as the starting
  point.
- The cue is sent per racer, like the racing line, and only for rings within a visibility distance of that racer.
- The cue is presentation only. It changes no crossing, score, boost, physics or result.
- The cue is counted into the packet budget the racing line already has (ADR-0030): the line and the cues together stay
  inside 30,000 packets per second in total and 2,000 for one racer on the shipped 35-ring map.

## Capabilities

### New Capabilities

- `race/ring-type-cues`: which rings are drawn, the outline in the ring's plane, the cue per type, the visibility distance,
  the refresh and the budget.

### Modified Capabilities

None. `race/racing-line-display` keeps its requirements; its budget requirement is shared, and the new capability states the
combined limit (design D6).

## Open questions for the game director

These are level B and are not decided here. They are listed in `design.md` with the budget each choice costs.

1. **Colours and shapes per type.** Which particle, colour and outline for BOOST, SLOW and CHECKPOINT, and whether a STANDARD
   ring is drawn at all (the old server drew STANDARD as END_ROD, which is also the racing line's particle).
2. **Visibility distance.** How far from the racer a ring cue is sent. It decides the packet cost (design D6).
3. **Passed rings.** Whether a ring the racer has passed fades, stays or disappears. The racing line hides the flown part by
   the owner's decision (ADR-0030); the cue has no such decision yet.
4. **BONUS.** The old server had a fifth type, BONUS. The rebuild's `RingType` has no BONUS. Adding a type is a new
   mechanic and not part of this change.

## Out of scope

- A new ring type, including BONUS, and any change to what a ring does (`race/ring-effects`).
- Changes to the racing line, its modes, particles, colour or refresh (`race/racing-line-display`).
- The setup server's ring preview (`setup/ring-preview`), which shows the builder a block display, not particles.
- Cues for computer racers' view; they have no client.
- A per-map or per-player setting to turn cues off. A client with reduced particles is overridden, as for the line (design D4).
- Sound, text or a HUD marker for a ring.
