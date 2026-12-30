# Tasks

## 1. Precondition

- [ ] 1.1 The game director's answers to Q1 to Q4 are recorded in `design.md` and in the spec's scenarios (this change; the code PR carries no file under `openspec/`) (`docs(openspec)`)

## 2. Outline geometry (voyager-race)

- [ ] 2.1 Write failing tests for `RingOutline` from the scenarios "Circle outline", "Tilted ring", "Oval outline" and "Same count for a small and a large ring" (`feat(platform)`)
- [ ] 2.2 Implement `net.elytrarace.voyager.race.cue.RingOutline` and its `package-info.java` with `@NotNullByDefault`, until 2.1 passes (`feat(platform)`)

## 3. Renderer (voyager-platform)

- [ ] 3.1 Write failing tests for the choice of rings and points: upcoming cued rings only, STANDARD has no cue, passed rings hidden, a missed ring visible until passed, cues redrawn after a reset that lowers the passed count, finished run and no run draw nothing, points beyond 120 blocks are dropped, the look of each type differs, the refresh interval is at most half the shortest life and costs at most 53.3 packets per second per ring (`feat(platform)`)
- [ ] 3.2 Implement `RingCueStyle` (exhaustive over `RingType`, no `default`) and `RingCueRenderer` in `net.elytrarace.voyager.platform.render`, cache the outline per map, and call the renderer from `CupSession.raceTick` after `lines.render`. Run `heavy ./gradlew :voyager:fitness:test --max-workers=2` and confirm `ApiPurityTest`, `NullabilityConventionTest` and `FitnessCoverageTest` pass without a new rule (`feat(platform)`)
- [ ] 3.3 Write a failing test that the same racer flying the same course has the same run result, scored rings, effects and finish time with and without cues (`feat(platform)`)
- [ ] 3.4 Write the budget test for sixteen racers on the shipped 35-ring map with line and cues together, asserting the cues against the reserve the line leaves, at most 300 packets per second for the worst racer and 14,900 in total (not against an estimate), and the line plus the cues at most 30,000 in total and 2,000 for one racer; a missed ring counts as visible in the cues-alone count (the combined limit with a missed ring is open, design Q6), the reach is 120 and the cues' cost is added to the line's (`feat(platform)`)
- [ ] 3.5 Read the shortest particle lives of `FLAME`, `SNOWFLAKE` and `HAPPY_VILLAGER` from decompiled vanilla (`voyager-vanilla-reference`), choose the refresh by the cost rule of design D4, and if a life forces a shorter refresh lower the points or the reach, never the budget (`feat(platform)`)

## 4. Documentation

- [ ] 4.1 Add to `docs/reference/map-and-cup-files.md`, under the ring `type` field, a line saying what a racer sees for each type, with the look the director chose (FLAME, SNOWFLAKE, HAPPY_VILLAGER; STANDARD has no cue) and a note that only `blue_and_red` has BOOST rings (`docs`)
- [ ] 4.2 Add the cue to the player-facing description of a race in `docs/guides/how-to-run-a-playtest.md` if that page describes the racing line (`docs`)

## 5. Playtest

- [ ] 5.1 Ask the playtesters: can racers tell the three types apart at 60 blocks (fewer than 80 per cent: raise the points toward 20 within the budget reserve), and is 120 blocks enough at boost speed (60 to 80 blocks per second gives about 1.5 to 2.0 seconds of sight); check hypothesis H1 and the trailing SLOW outline of design.md (`docs`)

## 6. Verify

- [ ] 6.1 Run `heavy ./gradlew :voyager:race:test :voyager:platform:test :voyager:fitness:test --max-workers=2` and confirm they pass (`test`)
- [ ] 6.2 Run `heavy ./gradlew build --max-workers=2` on both trees (`test`)

## 7. Ship

- [ ] 7.1 Open the code pull request under the title `feat(platform): draw a cue at each ring by its type`, branched from the remote main branch that contains this merged proposal, with no file under `openspec/`. Fill the sections of `.github/pull_request_template.md` in English from a racer's point of view (a racer who could not tell a BOOST ring from a CHECKPOINT ring now can), list the commands and the failing tests of 2.1, 3.1, 3.3 and 3.4, state the packet budget result, and end with the referral line of the repository's pull request rule. Do not add a session link (`feat(platform)`)
