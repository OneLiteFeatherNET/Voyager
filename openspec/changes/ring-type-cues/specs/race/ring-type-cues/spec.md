# Spec Delta

## Purpose

A racer sees, before they reach it, where a ring is and what kind it is. Each ring that is not a plain STANDARD ring is drawn
as an outline of particles in the ring's own plane, in a look that belongs to its type. The cue is presentation for the racer
and changes nothing in the race.

## ADDED Requirements

### Requirement: A racer is shown the cue of each upcoming ring of a cued type
**Priority:** MoSCoW Must

WHILE a racer has an unfinished run on a map, THE SYSTEM SHALL draw that racer the cue of every ring of type `BOOST`, `SLOW` or
`CHECKPOINT` that the racer has not passed and that lies within the cue reach of the racer. THE SYSTEM SHALL send the cue to that
racer only. What is drawn for a ring the racer has already passed is open question Q3 in design.md, and this requirement says
nothing about it.

#### Scenario: Upcoming BOOST ring in reach
- **WHEN** a racer has passed two rings of a map and ring 5, a BOOST ring, is within the cue reach of the racer
- **THEN** the racer is sent the cue points of ring 5, and no other racer is sent them because of this racer

#### Scenario: STANDARD ring has no cue
- **WHEN** an upcoming ring in reach is of type `STANDARD`
- **THEN** no cue point is sent for that ring (open question Q1 in design.md: whether STANDARD is drawn)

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
- **THEN** their looks (particle, colour or both) are pairwise different

#### Scenario: Same look on two maps
- **WHEN** two maps each hold a BOOST ring
- **THEN** both rings are drawn in the same look

#### Scenario: Look is not the racing line's
- **WHEN** a CHECKPOINT ring lies on the racing line of a map that uses `END_ROD`
- **THEN** the ring's look is distinguishable from the racing line's `END_ROD` dots (open question Q1 in design.md: which look)

### Requirement: Far rings are not sent
**Priority:** MoSCoW Must

THE SYSTEM SHALL NOT send a cue point to a racer when the point is farther from that racer than the cue reach. The cue reach
SHALL NOT exceed 160 blocks, the reach of the racing line (`race/racing-line-display`). The value of the reach below that bound
is open question Q2 in design.md.

#### Scenario: Ring beyond the reach
- **WHEN** a BOOST ring has every point farther from the racer than the cue reach
- **THEN** no point of that ring is sent to that racer on that redraw

#### Scenario: Ring partly in reach
- **WHEN** some points of a ring are within the cue reach and others are not
- **THEN** only the points within the reach are sent

### Requirement: The cue is redrawn often enough to show no gap
**Priority:** MoSCoW Must

THE SYSTEM SHALL redraw a ring's cue to a racer at an interval no longer than half the shortest life of the particle of that
cue, and no longer than 6 ticks, so that the outline shows no gap between two redraws.

#### Scenario: Interval for a cue particle
- **WHEN** the look of a type names a particle whose shortest life is 12 ticks or more
- **THEN** the cue is redrawn at least every 6 ticks

#### Scenario: Short-lived particle
- **WHEN** the look of a type names a particle whose shortest life is 8 ticks
- **THEN** the cue is redrawn at least every 4 ticks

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
cues together at most 30,000 per second in total and at most 2,000 per second for one racer. The limits are the owner's of
2026-10-13 (ADR-0030); this requirement does not raise them.

#### Scenario: Shipped course at full race size
- **WHEN** sixteen racers are spread along the shipped 35-ring map in FULL mode, each sent the line and the cues with their
  reaches applied
- **THEN** the total packets per second do not exceed 30,000, and no racer is sent more than 2,000 per second

#### Scenario: Cue cost is added to the line's
- **WHEN** the budget is computed for a racer
- **THEN** the racer's packets are the line's plus the cues', not the larger of the two
