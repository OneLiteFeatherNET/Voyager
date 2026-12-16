# Proposal

**Type and scope:** `test(physics)`. The change ships as one code pull request titled
`test(physics): fail the vanilla parity gate instead of skipping it`. Its commits are typed per commit (see `design.md`,
Commit types): test code is `test(physics)`, and the Gradle wiring is a separate `build(physics)` commit in the same pull
request, which the squash merge folds into the title. Open question Q3 decides whether that mixed pull request is accepted or
the wiring is split out first. The proposal pull request is titled `docs(openspec): propose guard-vanilla-parity-gate`.
Breaking: no.

**Slice:** none of the game slices (race, ring, cup, map setup). The change sits in the test sources of the `voyager-physics`
module (`voyager/physics/src/test/java/net/elytrarace/voyager/physics/trace/`) and in its test wiring
(`voyager/physics/build.gradle.kts` and a new `voyager/physics/parity-gate.gradle.kts`). It adds no production code.

**Decision altered:** none of the numbered decisions of `docs/superpowers/specs/2026-09-09-voyager-greenfield-design.md`.
It changes what the reference page `docs/reference/elytra-physics-26.2.md` says about the architecture guard
("skips with an explanation", lines 691-694). The E2b risk row at `docs/superpowers/specs/2026-09-09-voyager-greenfield-design.md:1371`
stays accurate and is not edited.

## Why

The Vanilla parity suite is the gate that says the rebuilt elytra port matches Vanilla bit for bit. Its architecture guard,
`requireTheArchitectureTheFixturesWereRecordedOn`, calls `assumeTrue` when the JVM's `Math.cos` fingerprint differs from the
recorded one (`voyager/physics/src/test/java/net/elytrarace/voyager/physics/trace/VanillaParityTest.java:86-99`, the
assumption at line 93). A failed assumption skips every test case of the class: three `@Test` methods and three parameterised
methods that together replay the nine recorded fixtures (26 cases). The suite then reports no failure while replaying no trace.
The CI matrix runs `./gradlew test` on `ubuntu-latest`, `windows-latest` and `macos-latest` (`.github/workflows/build.yml:33`
and `:56`), and the comment at `VanillaParityTest.java:59-64` records that the guard exists because of a platform where the
suite did not match, so a skip on that platform is the expected case. On that platform the gate passes without checking anything.

## What Changes

- The fingerprint check becomes a failing `@BeforeAll` guard. A mismatch fails the class with one class-level failure, no case
  runs, and the message names both fingerprints and the property (`VPG-01`).
- With the opt-out unset and a matching fingerprint, every parity case executes and none is skipped (`VPG-02`, `VPG-03`).
- Every parity test is tagged `vanilla-parity`. A verification step after `test` reads the JUnit XML report and checks each
  recorded fixture separately: it needs an executed, non-failed case for each replay method that fixture is expected to have
  (position and velocity for every fixture, free-running for every fixture except the carve-out). A deleted method therefore
  fails the build, and so does an empty or missing report (`VPG-04` to `VPG-07`).
- An explicit opt-out, `-Pvoyager.parity.unrecordedPlatform=true`, excludes the tagged tests, skips the count gate, and prints a
  lifecycle warning. An untagged `ArchitectureOptOutTest` refuses the opt-out on a JVM whose fingerprint matches the recording
  (`VPG-08`, `VPG-09`). The wiring of the opt-out is checked on every build by a nested Gradle test (`VPG-12`).
- The fixture inventory tests move to an untagged class, so they keep running under the opt-out (`VPG-10`).
- The gate's decisions and its failure message come from a pure policy, so they are unit-tested without the test machine's
  `Math.cos` (`VPG-11`).

## Capabilities

### New Capabilities

- `physics/vanilla-parity`: the gate that replays recorded Vanilla traces against the port, what it does when the platform
  differs, how it counts the traces it replays for each fixture, and how an explicit opt-out is checked.

**Why a new capability:** no capability under `openspec/specs/` describes physics or a test gate. `architecture/architecture-enforcement`
covers ArchUnit rules over code structure, and `message-fitness` covers message style. Neither describes replay of recorded
physics traces, so a MODIFIED requirement there would attach the parity rules to a capability they do not belong to.

## Impact

- Test sources: `VanillaParityTest.java` (assumption replaced, tag added, inventory tests moved out); new `ParityGatePolicy`,
  `ArchitectureFingerprint` and `ParityReportCount` in `net.elytrarace.voyager.physics.trace`; new untagged
  `FixtureInventoryTest` and `ArchitectureOptOutTest`; new tests `ParityGatePolicyTest` and `ParityReportCountTest`.
- Test wiring: `voyager/physics/build.gradle.kts` and `voyager/physics/parity-gate.gradle.kts` (opt-out property, tag exclusion,
  count gate, and a `parityWiringTest` source set attached to `check`). No `buildSrc` change.
- Documentation: `docs/reference/elytra-physics-26.2.md:691-694`, in a follow-up `docs(physics)` pull request (tasks, section 6).
- CI: none in this change. Setting the opt-out on a matrix leg is a `ci` change and needs its own pull request.

## Out of Scope

- Re-recording the fixtures on another architecture (a cost decision, open question Q2).
- Changing any bound. The per-tick and free-running bounds stay exactly `0` (`VanillaParityTest.java:22-34`).
- Switching the port to `StrictMath`. `docs/reference/elytra-physics-26.2.md:691-692` records that this was tried and turns
  the suite red on amd64.
- Any CI matrix change, including setting the opt-out on the macOS or Windows legs (open question Q1).
- Any change to physics behaviour or to the fixture files under `voyager/physics/src/test/resources/traces/`.
- Ticking tasks or archiving the change. Both happen only in a follow-up pull request on the maintainer's request.

## Gates and Risk

- The proposal pull request merges first. The code pull request is opened only after it merges, and only when Q1 and Q3 are
  decided (task 5.1 is the gate).
- The code pull request turns the `macos-latest` leg red, because its fingerprint does not match the recording. This is the
  intended effect: the gate no longer passes silently there. Keeping the leg green needs the opt-out set on that leg by a `ci`
  change (Q1).
- Whether `ubuntu-latest` matches the recording is not verified (see `design.md`, Unverified claims). If it does not, the gate
  fails there too, and Q2 applies.
