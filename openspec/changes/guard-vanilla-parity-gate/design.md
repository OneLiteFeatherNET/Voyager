# Design

## Current behaviour (evidence)

| Fact | Where |
|---|---|
| The recorded fingerprint is a constant, `-5789642536773738251L`, from the amd64 JVM. | `voyager/physics/src/test/java/net/elytrarace/voyager/physics/trace/VanillaParityTest.java:66` |
| The fingerprint is computed over `Math.cos` at every half-degree lean from -90 to 90 degrees, in `@BeforeAll`. | `VanillaParityTest.java:86-92` |
| A mismatch calls `assumeTrue(...)`, which skips the class. The message says "Re-record on this architecture to gate it." | `VanillaParityTest.java:93-98`, import at `:20` |
| Parity cases: three `@ParameterizedTest` methods (position, velocity, free-running), nine, nine and eight fixtures, plus three `@Test` methods. Twenty-six parameterised cases and three plain ones, twenty-nine in all. | `VanillaParityTest.java:115`, `:144`, `:177`, `:200`, `:218`, `:247` |
| The free-running form runs only on accountable fixtures (eight of nine; `chained-boosts` is excluded). | `VanillaParityTest.java:111-113`, `:178` |
| Two javadoc links name methods that move in task 2.4. | `VanillaParityTest.java:53-54` (`#theRecordedProfilesAreAllOnTheClasspath`), `:108-109` (`#theOnlyUnaccountableBoostWindowIsTheOneWithASecondIgnition`) |
| The comment says the first version of the guard "let the suite fail on macos-arm64 exactly as before". | `VanillaParityTest.java:59-64` |
| The bounds are exactly zero, by design. | `VanillaParityTest.java:22-34` |
| Fixtures are discovered from `/traces/`. A missing or empty directory is refused, not passed. | `voyager/physics/src/test/java/net/elytrarace/voyager/physics/trace/TraceFixtures.java:37-42`, `:52-54` |
| Nine fixtures are committed. | `voyager/physics/src/test/resources/traces/*.json` |
| The physics test task has no configuration beyond the convention's JUnit Platform setup. | `buildSrc/src/main/kotlin/voyager.java-conventions.gradle.kts:20-22`; `voyager/physics/build.gradle.kts` has no `test` block |
| `buildSrc` has no test source set, no test dependency and no test task wired into any build. Its build file applies only `kotlin-dsl`. | `buildSrc/build.gradle.kts` |
| CI runs `./gradlew build -x test` (`check` minus `test`), then `./gradlew test`, on three operating systems. | `.github/workflows/build.yml:33` (matrix), `:50` (build), `:56` (test) |
| The `ubuntu-latest`-only persistence job runs `:voyager:persistence:integrationTest` and no `buildSrc` test. | `.github/workflows/build.yml:103` |
| The shared PR workflow runs tests too, through an external workflow pinned to `v2.9.1`. | `.github/workflows/build-pr.yml:14` |
| The JUnit version lives in the root version catalog, which the physics build script reads as `libs`. | `settings.gradle.kts:78` (`version("junit", "6.1.2")`) |
| Opt-in precedent: `voyager.requireDocker` defaults to `false` and is passed through as a system property; CI sets it to `true` so a missing precondition fails rather than skips. | `voyager/persistence/build.gradle.kts:52-53`, `.github/workflows/build.yml:103`, `voyager/persistence/src/integrationTest/java/net/elytrarace/voyager/persistence/DockerRequirement.java:9,18` |
| The physics build script says `ApiPurityTest` analyses production classes only. | `voyager/physics/build.gradle.kts:10-13` |
| The reference page says the guard "skips with an explanation", which this change makes false. | `docs/reference/elytra-physics-26.2.md:691-694` |

The silent pass has one cause: a skipped JUnit case is not a failed case, so a build that replays nothing is green.

## Options

**A. Fail on any mismatch, everywhere, with no opt-in.** Replace `assumeTrue` with an assertion. This is the smallest change
and honest. Rejected for now: the `macos-latest` leg would fail on every pull request, and that leg is a required check by
name (`.github/workflows/build.yml:1-12`). Making it red is possible, but it is a merge-blocking policy change and an owner-level
decision, not something this change should decide by default.

**B. Fail on skip only in CI, through a property set by the workflow.** Copy the `voyager.requireDocker` pattern. Rejected: it
keeps the silent pass for every local run, and it still needs a per-leg decision in `build.yml`, which is the same macOS
question as option A in a `ci` change.

**C. A minimum-count assertion inside the suite.** Rejected as the sole mechanism: a skipped test does not run, so an in-suite
count is skipped with it, and a count test that replays the fixtures itself would fail on the mismatched platform, which is
option A again.

**D. Fail closed by default, with an explicit and visible opt-out, plus a report-level per-fixture gate. Chosen.**
- The mismatch is a `@BeforeAll` failure (`VPG-01`). Nothing in the default path can pass without replaying.
- A count gate reads the JUnit XML after `test` and checks each fixture for each replay method it is expected to have, and for
  any failed or skipped case (`VPG-03` to `VPG-07`). It catches a skip however it was produced, including a stray `@Disabled`,
  and it catches a deleted replay method, which an aggregate count does not.
- A developer or CI leg that knowingly runs on another architecture sets `-Pvoyager.parity.unrecordedPlatform=true`. Tagged
  cases are excluded rather than skipped, the count gate does not run, a lifecycle warning is printed, and the build passes
  (`VPG-08`).
- The opt-out is itself checked: an untagged test fails on a JVM whose fingerprint matches (`VPG-09`), and a nested Gradle test
  checks the exclusion and the warning on every build (`VPG-12`).

Why D: the default cannot pass silently; the legitimate platform difference is named in the build rather than hidden in a test;
and the decision about which CI legs opt out is left as an explicit open question (Q1) instead of being made by test code.

## Decisions

1. **The gate decides in a pure policy.** `ParityGatePolicy` has two entry points: `decide(observed, recorded, optedOut)`
   returns one of `GATED_PASS`, `FAILS_ON_MISMATCH`, `OPTED_OUT`, `OPT_OUT_REFUSED`; and `requireRecorded(observed, recorded)`
   throws `AssertionError` with the message required by `VPG-01`, which names both fingerprints and the property. Neither reads
   a system property nor calls `Math.cos`. `VanillaParityTest`'s `@BeforeAll` calls `requireRecorded`, and
   `ArchitectureOptOutTest` calls `decide`, so the refusal logic exists once.
2. **`OPTED_OUT` is reached in two places, and neither is the only check.** In the physics build, the opt-out is handled by Gradle
   exclusion, so the physics module reaches `OPTED_OUT` only on a JVM whose fingerprint differs. `ParityGatePolicyTest` covers
   `OPTED_OUT` as a pure outcome on every machine. `parityWiringTest` (`VPG-12`) covers the exclusion and the warning on every
   machine, because its nested project does not depend on the fingerprint. The local machine matches the recording, so
   `OPTED_OUT` end to end is verified only on a mismatching runner (task 4.3).
3. **The count gate lives in physics test sources, not in `buildSrc`.** `ParityReportCount` is a Java class in
   `net.elytrarace.voyager.physics.trace` with a `main` method. The Gradle verification task runs it as a `JavaExec` on the test
   runtime classpath. Reason: the root `./gradlew test` and `./gradlew build -x test` (`build.yml:50`, `:56`) run the physics
   tests but never `buildSrc` tests, so a `buildSrc` test would never run in CI. A check that never runs is the failure this change
   exists to remove. Keeping the logic in the physics test sources puts `ParityReportCountTest` in the normal `test` task, and it
   needs no second JUnit dependency and no second version pin.
4. **The count is per fixture and per replay method.** `ParityReportCount` reads every `*.json` in the fixture directory. For each
   fixture it requires one executed case for the position method and one for the velocity method, and one for the free-running
   method unless the fixture is in `UNACCOUNTABLE_PROFILES` (`chained-boosts`). It matches a case to a method and a fixture by
   name. The set `UNACCOUNTABLE_PROFILES` duplicates the carve-out that `FixtureInventoryTest` pins
   (`theOnlyUnaccountableBoostWindowIsTheOneWithASecondIgnition`, `VanillaParityTest.java:218` before the move). That
   duplication is deliberate and checked: `FixtureInventoryTest` asserts the two sets are equal, so the two cannot drift apart
   silently.
5. **The name format is measured, not assumed.** The case names in a Gradle JUnit XML report for parameterised methods are not
   verified here. Task 4.1 captures a real report and the Red sample in `ParityReportCountTest` must match it. If the report
   does not carry the method name, the three replay methods change their `@ParameterizedTest(name = ...)` so that it does, as
   test-code work inside task 2.3, which is reopened for it.
6. **The wiring is a script plugin.** `voyager/physics/parity-gate.gradle.kts` holds the property read, the system property for the
   test JVM, the tag exclusion, the warning, the `verifyVanillaParity` task and its `finalizedBy` link. `build.gradle.kts` applies
   it. Making it a separate file lets `parityWiringTest` apply the same script to a temporary project, so the test exercises the real
   wiring rather than a copy.
7. **`parityWiringTest` runs in `check`, not in `test`.** It is a source set `src/parityWiringTest/java` with `gradleTestKit()`,
   attached to `check`. It starts nested Gradle builds, so it is slow and is an integration check, which F.I.R.S.T. allows to
   relax Fast. It is attached to `check` so that `./gradlew build` (CI's `build -x test` step, `build.yml:50`) runs it on all
   three legs. Its nested project has no dependencies except the JUnit version passed from `libs.versions.junit`, so it needs no
   version pin of its own.
8. **No bound changes.** The per-tick and free-running bounds stay `0`, and the fixtures are untouched.

## Commit types

Every task names its type in `tasks.md`. In short:

- Test sources (Red tests, policy, count gate, moved inventory, tag): `test(physics)`.
- The Gradle wiring (`voyager/physics/build.gradle.kts`, `parity-gate.gradle.kts`, the `parityWiringTest` source set and task):
  `build(physics)`, its own commit.
- Documentation: `docs(physics)`, its own follow-up pull request, never in the code pull request.

A squash merge keeps only the pull request title. So the code pull request's title is `test(physics)`, and the `build(physics)`
commit is folded into it. That is the mixed type `openspec/config.yaml:33-34` warns about. Q3 asks the maintainer to accept that
or to split the wiring into its own `build(physics)` change first.

## Dependency direction and fitness

- The new types are test-only: `ParityGatePolicy`, `ArchitectureFingerprint`, `ParityReportCount`, `FixtureInventoryTest`,
  `ArchitectureOptOutTest` in `net.elytrarace.voyager.physics.trace`, compiled in `voyager/physics/src/test`. The wiring script
  and `parityWiringTest` are build logic. No production module depends on any of them.
- `voyager-fitness` is not extended. Its rules analyse production classes (`voyager/physics/build.gradle.kts:10-13`), so a rule
  over test sources would be a new kind of rule, and this change does not need one.
- No MADR ADR is proposed. This is a test-gate behaviour, not an architecture decision. The rule goes into the reference page
  through the docs task.

## Requirements and tasks

The requirements are in `specs/physics/vanilla-parity/spec.md` (`VPG-01` to `VPG-12`). Every Red test in `tasks.md` cites the
scenario it proves. Scenario IDs never change once written.

## Open questions

| # | Level | Question | Owner |
|---|---|---|---|
| Q1 | B | Which CI legs carry `-Pvoyager.parity.unrecordedPlatform=true`? Options: set it on `macos-latest` only, so that leg stays green with a visible warning; or keep `macos-latest` red until a recording exists on arm64. The choice is CI policy inside the director's remit. It needs a separate `ci` change and must be decided before the code pull request merges. Task 5.1 is gated on it. | `voyager-game-director`, after `voyager-tech-lead` and `voyager-red-team` |
| Q2 | C | Should the fixtures be re-recorded on arm64, and on any other gated architecture, so the parity suite gates there too? It costs a Paper 26.2 recording session on that architecture and a second fixture set. | Owner, through `decide` |
| Q3 | C | Accept a code pull request titled `test(physics)` that also carries one `build(physics)` commit for the Gradle wiring, or split the wiring into a `build(physics)` change that merges first? The config rule is "a change that mixes types is two changes". Task 5.1 is gated on it. | Owner, through `decide` |

## Unverified claims

- Whether the `ubuntu-latest` runner matches the recorded fingerprint. The local machine is `x86_64` (`uname -m`), and the
  fixtures were recorded on amd64 (`VanillaParityTest.java:72-73`), but no CI run was observed. If it does not match, the gate
  fails on Linux too, and Q2 applies.
- Whether `windows-latest` matches. Not measured.
- That `macos-latest` is an arm64 runner and does not match the recording. The only source is the comment at
  `VanillaParityTest.java:63-64`. It was not re-measured here; task 4.3 checks it on CI.
- The Gradle JUnit XML case-name format for parameterised methods (Decision 5). Measured in task 4.1, not here.
- That Gradle does not fail a build for skipped tests by default. Standard Gradle behaviour, not re-verified in this repository.
  The change does not depend on it, because the count gate makes the outcome explicit.
- The shared workflow `gradle-build-pr.yml@v2.9.1` (`build-pr.yml:14`) is not inspected. Its test command may also run the parity
  suite on three operating systems; this change does not change it.
