# Spec Delta

## Purpose

A racer sees, before they reach it, where a ring is and what kind it is. Each ring that is not a plain STANDARD ring is drawn
as an outline of particles in the ring's own plane, in a look that belongs to its type. The cue is presentation for the racer
and changes nothing in the race.

## ADDED Requirements

### Requirement: A racer is shown the cue of each ring of a cued type they have not passed
**Priority:** MoSCoW Must

WHILE a racer has an unfinished run on a map, THE SYSTEM SHALL draw that racer the cue of every ring of type `BOOST`, `SLOW` or
`CHECKPOINT` whose index is at least the racer's passed count and that lies within the cue reach of the racer. THE SYSTEM SHALL
send the cue to that racer only. THE SYSTEM SHALL NOT send cue points of a ring whose index is below the racer's passed count,
and SHALL NOT fade it. Points already sent stay in the client until their particle's life ends (up to about 5 seconds); "not
drawn" means no further packets are sent.

#### Scenario: Upcoming BOOST ring in reach
- **WHEN** a racer has passed two rings of a map and ring 5, a BOOST ring, is within the cue reach of the racer
- **THEN** the racer is sent the cue points of ring 5, and no other racer is sent them because of this racer

#### Scenario: STANDARD ring has no cue
- **WHEN** an upcoming ring in reach is of type `STANDARD`
- **THEN** no cue point is sent for that ring

#### Scenario: Passed ring is hidden
- **WHEN** a racer has passed three rings and ring 1, a BOOST ring, is within the cue reach of the racer
- **THEN** no cue point of ring 1 is sent to that racer

#### Scenario: Missed ring stays until passed
- **WHEN** a racer has flown past a CHECKPOINT ring without passing it and the ring is still within the cue reach
- **THEN** the racer is still sent the cue points of that ring, and stops being sent them once the racer has passed it

#### Scenario: Reset lowers the passed count
- **WHEN** a racer's passed count is lowered by a reset from 6 to 4 and ring 5, a BOOST ring, is within the cue reach
- **THEN** the racer is sent the cue points of ring 5 again, because the cue follows the passed count and not the racer's position

#### Scenario: Finished run
- **WHEN** a racer's run is finished
- **THEN** no cue point is sent to that racer

#### Scenario: Racer without a run
- **WHEN** a player holds no run on the map
- **THEN** no cue point is sent to that player

### Requirement: The cue is the outline of the ring in the ring's plane
**Priority:** MoSCoW Must

THE SYSTEM SHALL place the points of a ring's cue on the outline of the ring's shape, in the plane through the ring's centre
perpendicular to the ring's normal: the circle of the ring's radius for a circle, and the ellipse of the semi-major and
semi-minor radii about the ring's major axis for an oval. THE SYSTEM SHALL send the same number of points for every ring,
whatever its radius.

#### Scenario: Circle outline
- **WHEN** the cue of a circle of radius 4 is computed
- **THEN** every point is 4 blocks from the ring's centre and has a zero component along the ring's normal

#### Scenario: Tilted ring
- **WHEN** the cue of a ring whose normal is `(0.6, 0, 0.8)` is computed
- **THEN** every point lies in the plane through the ring's centre with that normal, and no point lies in a vertical plane
  unless the ring's plane is vertical

#### Scenario: Oval outline
- **WHEN** the cue of an oval with semi-major radius 6, semi-minor radius 3 and a given major axis is computed
- **THEN** every point satisfies the ellipse equation of those radii about that axis, the farthest point is 6 blocks from the
  centre along the major axis and the nearest is 3 blocks from the centre

#### Scenario: Same count for a small and a large ring
- **WHEN** the cue of a ring of radius 0.5 and of a ring of radius 32 are computed
- **THEN** both have the same number of points

### Requirement: Each cued type has its own look
**Priority:** MoSCoW Must

THE SYSTEM SHALL draw the cue of `BOOST`, `SLOW` and `CHECKPOINT` rings each in a look that differs from the other two, so a
racer can tell the three apart from the cue alone. THE SYSTEM SHALL keep the look of a type the same on every map.

#### Scenario: Three different looks
- **WHEN** a BOOST, a SLOW and a CHECKPOINT ring are drawn
- **THEN** their looks are pairwise different: `FLAME` for BOOST, `SNOWFLAKE` for SLOW and `HAPPY_VILLAGER` for CHECKPOINT

#### Scenario: Same look on two maps
- **WHEN** two maps each hold a BOOST ring
- **THEN** both rings are drawn in the same look

#### Scenario: Look is not the racing line's
- **WHEN** a CHECKPOINT ring lies on the racing line of a map that uses `END_ROD`
- **THEN** the ring's `HAPPY_VILLAGER` look is distinguishable from the racing line's `END_ROD` dots

### Requirement: Far rings are not sent
**Priority:** MoSCoW Must

THE SYSTEM SHALL NOT send a cue point to a racer when the point is farther from that racer than the cue reach. The cue reach
SHALL be 120 blocks, below the 160 blocks of the racing line (`race/racing-line-display`).

#### Scenario: Ring beyond the reach
- **WHEN** a BOOST ring has every point farther from the racer than the cue reach
- **THEN** no point of that ring is sent to that racer on that redraw

#### Scenario: Ring partly in reach
- **WHEN** some points of a ring are within the cue reach and others are not
- **THEN** only the points within the reach are sent

#### Scenario: Point at exactly 120 blocks
- **WHEN** a point of a ring lies exactly 120 blocks from the racer
- **THEN** that point is sent, and a point farther than 120 blocks is not

### Requirement: The cue is redrawn often enough to show no gap, within the cost rule
**Priority:** MoSCoW Must

THE SYSTEM SHALL redraw a ring's cue at an interval no longer than half the shortest life of its particle, and so that one
ring costs a racer at most 53.3 packets per second (`points x 20 / refresh_ticks <= 53.3`). IF the particle's life forces a
shorter interval, THEN THE SYSTEM SHALL lower the points or the reach, and SHALL NOT raise the packet budget.

#### Scenario: Interval for a cue particle
- **WHEN** a cue has 16 points and the look names a particle whose shortest life is 12 ticks or more
- **THEN** the cue is redrawn every 6 ticks, which costs 53.3 packets per second per ring

#### Scenario: Short-lived particle
- **WHEN** the look names a particle whose shortest life is 8 ticks, so the interval cannot exceed 4 ticks
- **THEN** a ring of 16 points would cost 80 packets per second, which exceeds the cost rule, so the points per ring or the
  reach are lowered until the rule holds

#### Scenario: Particle lives are read from vanilla
- **WHEN** the refresh of `FLAME`, `SNOWFLAKE` and `HAPPY_VILLAGER` is chosen
- **THEN** it follows the shortest life of each particle as read from decompiled vanilla, not an assumed value

### Requirement: The cue is drawn for every racer's client setting
**Priority:** MoSCoW Should

THE SYSTEM SHALL draw the cue to a racer whose client is set to reduced particles, and SHALL draw it at a distance beyond the
client's default particle range, as the racing line does.

#### Scenario: Reduced particles
- **WHEN** a racer's client is set to minimal particles
- **THEN** the racer is still sent the cue points

### Requirement: Display choices do not change the race
**Priority:** MoSCoW Must

THE SYSTEM SHALL NOT change any ring crossing, score, boost, slow, reset, physics or run result because of a cue, its look, its
reach or its refresh. THE SYSTEM SHALL NOT use a cue point to decide whether a ring was passed.

#### Scenario: Same result with and without cues
- **WHEN** the same racer flies the same course once with cues drawn and once with cues switched off in a test
- **THEN** the run result, the scored rings, the effects applied and the finish time are the same

### Requirement: The racing line and the cues stay inside the packet budget together
**Priority:** MoSCoW Must

THE SYSTEM SHALL keep, for the shipped 35-ring map with sixteen racers, the particle packets of the racing line and of the ring
cues together at most 30,000 per second in total and at most 2,000 per second for one racer with no missed ring; whether the
per-racer limit also holds for a racer with a missed ring is open for the owner (design Q6). The limits are the owner's of
2026-10-13 (ADR-0030); this requirement does not raise them. The cues' share is bounded by the reserve the line leaves: at most
300 packets per second for the worst racer and at most 14,900 in total.

#### Scenario: Shipped course at full race size
- **WHEN** sixteen racers are spread along the shipped 35-ring map in FULL mode, each sent the line and the cues with their
  reaches applied and no ring missed
- **THEN** the total packets per second do not exceed 30,000, and no racer is sent more than 2,000 per second
- **AND** whether the per-racer limit also holds for a racer with a missed ring stays open for the owner (design Q6)

#### Scenario: Cues stay inside the reserve
- **WHEN** the cues alone are counted for the same sixteen racers, a missed ring counted as still visible and points per ring at 16
- **THEN** the cues cost the worst racer at most 300 packets per second and all racers at most 14,900 together

#### Scenario: Cue cost is added to the line's
- **WHEN** the budget is computed for a racer
- **THEN** the racer's packets are the line's plus the cues', not the larger of the two
