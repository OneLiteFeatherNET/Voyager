# Tasks

## 1. Precondition

- [ ] 1.1 Record the game director's answers to Q1 to Q4 in `design.md` and in the spec's scenarios that cite them (a follow-up change to this proposal; the code PR carries no file under `openspec/`) (`docs(openspec)`)

## 2. Outline geometry (voyager-race)

- [ ] 2.1 Write failing tests for `RingOutline` from the scenarios "Circle outline", "Tilted ring", "Oval outline" and "Same count for a small and a large ring" (`feat(platform)`)
- [ ] 2.2 Implement `net.elytrarace.voyager.race.cue.RingOutline` and its `package-info.java` with `@NotNullByDefault`, until 2.1 passes (`feat(platform)`)

## 3. Renderer (voyager-platform)

- [ ] 3.1 Write failing tests for the choice of rings and points: upcoming cued rings only, STANDARD per Q1, finished run and no run draw nothing, points beyond the reach are dropped, the look of each type differs, the refresh interval is at most half the shortest life and at most 6 ticks (`feat(platform)`)
- [ ] 3.2 Implement `RingCueStyle` (exhaustive over `RingType`, no `default`) and `RingCueRenderer` in `net.elytrarace.voyager.platform.render`, cache the outline per map, and call the renderer from `CupSession.raceTick` after `lines.render`. Run `heavy ./gradlew :voyager:fitness:test --max-workers=2` and confirm `ApiPurityTest`, `NullabilityConventionTest` and `FitnessCoverageTest` pass without a new rule (`feat(platform)`)
- [ ] 3.3 Write a failing test that the same racer flying the same course has the same run result, scored rings, effects and finish time with and without cues (`feat(platform)`)
- [ ] 3.4 Write the budget test for sixteen racers on the shipped 35-ring map with line and cues together, asserting at most 30,000 packets per second in total and 2,000 for one racer, with the reaches applied and the cues' cost added to the line's (`feat(platform)`)
- [ ] 3.5 Read the shortest particle life of the chosen cue particles from a source the code can reach; if it is not readable keep the 6-tick cap (`feat(platform)`)

## 4. Documentation

- [ ] 4.1 Add to `docs/reference/map-and-cup-files.md`, under the ring `type` field, a line saying what a racer sees for each type, with the look the director chose (`docs`)
- [ ] 4.2 Add the cue to the player-facing description of a race in `docs/guides/how-to-run-a-playtest.md` if that page describes the racing line (`docs`)

## 5. Verify

- [ ] 5.1 Run `heavy ./gradlew :voyager:race:test :voyager:platform:test :voyager:fitness:test --max-workers=2` and confirm they pass (`test`)
- [ ] 5.2 Run `heavy ./gradlew build --max-workers=2` on both trees (`test`)

## 6. Ship

- [ ] 6.1 Open the code pull request under the title `feat(platform): draw a cue at each ring by its type`, branched from the remote main branch that contains this merged proposal, with no file under `openspec/`. Fill the sections of `.github/pull_request_template.md` in English from a racer's point of view (a racer who could not tell a BOOST ring from a CHECKPOINT ring now can), list the commands and the failing tests of 2.1, 3.1, 3.3 and 3.4, state the packet budget result, and end with the referral line of the repository's pull request rule. Do not add a session link (`feat(platform)`)
