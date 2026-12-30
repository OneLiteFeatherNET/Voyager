# Spec Delta

## Purpose

Defines the Vanilla parity gate for the `voyager-physics` module: the suite that replays the recorded Vanilla traces against
the port. It fixes what the gate does on a JVM whose `Math.cos` differs from the one the traces were recorded on, how the
gate counts the traces it replays for each fixture, and how a platform is excluded explicitly. The bounds of the gate do not
change here.

Scenario IDs (`VPG-nn`) are stable. A scenario that changes meaning gets a new ID.

## ADDED Requirements

### Requirement: A fingerprint mismatch fails the parity gate
**Priority:** MoSCoW Must. WHEN the `Math.cos` fingerprint of the test JVM differs from the recorded fingerprint and the
Gradle property `voyager.parity.unrecordedPlatform` is not `true`, THE SYSTEM SHALL fail the Vanilla parity suite, and its
failure message SHALL name the observed fingerprint, the recorded fingerprint and the property.

#### Scenario: VPG-01 A mismatch without the opt-out fails the class
- **WHEN** the test JVM's fingerprint is not the recorded one and the opt-out is unset
- **THEN** the `@BeforeAll` guard fails the class: the report records one class-level failure for `VanillaParityTest`, no test
  case of that class executes, the failure message contains the observed fingerprint, the recorded fingerprint and
  `voyager.parity.unrecordedPlatform`, and the per-fixture count gate of the next requirement also fails, reporting the
  missing cases

#### Scenario: VPG-02 A matching fingerprint runs the whole suite
- **WHEN** the test JVM's fingerprint is the recorded one and the opt-out is unset
- **THEN** every case of the Vanilla parity suite executes, and none is reported as skipped

### Requirement: No parity test is skipped
**Priority:** MoSCoW Must. WHILE the Vanilla parity suite is gated, THE SYSTEM SHALL report every parity test case as
executed, and SHALL NOT skip a parity test case by an assumption or by a disabled annotation.

#### Scenario: VPG-03 A skipped parity case fails the build
- **WHEN** the JUnit XML report of the Vanilla parity suite records one or more skipped test cases
- **THEN** the verification task fails the build and names the first skipped test case

### Requirement: The gate counts the traces it replays for each fixture
**Priority:** MoSCoW Must. WHEN the `test` task of `voyager-physics` finishes and the opt-out is unset, THE SYSTEM SHALL
fail the build unless every recorded fixture has an executed case for each replay method it is expected to have, and no
parity case failed, errored or was skipped.

#### Scenario: VPG-04 The recorded fixtures pass the per-fixture floor
- **WHEN** the nine recorded fixtures are present, every fixture has an executed case for its position and velocity methods
  (the replay methods expected for every fixture),
  every fixture except `chained-boosts` has an executed case for its free-running method, and no case failed or was skipped
- **THEN** the verification task passes

#### Scenario: VPG-05 A tenth fixture is required without a gate code change
- **WHEN** a tenth `*.json` fixture is committed and the gate code is unchanged
- **THEN** the gate requires three executed cases for it (position, velocity and free-running), read from the fixture directory

#### Scenario: VPG-06 A missing per-fixture case fails the build
- **WHEN** the free-running replay method is deleted, so the report has no executed free-running case for `single-boost`
- **THEN** the verification task fails the build and names the fixture and the missing replay method

#### Scenario: VPG-07 A missing report or an empty suite fails the build
- **WHEN** the `test` task finishes and no JUnit XML report exists for the Vanilla parity suite, or the report records no
  parity case at all
- **THEN** the verification task fails the build, because the gate did not run

### Requirement: An explicit opt-out excludes the parity suite and says so
**Priority:** MoSCoW Must. WHERE the Gradle property `voyager.parity.unrecordedPlatform` is `true`, THE SYSTEM SHALL exclude
the test cases tagged `vanilla-parity` from the `test` task, SHALL print a lifecycle warning that names the property and states
that the Vanilla parity suite did not run, SHALL NOT run the per-fixture count gate, and SHALL NOT fail the build for that
exclusion alone.

#### Scenario: VPG-08 An opt-out is visible and the build stays green
- **WHEN** the property is `true`
- **THEN** no test tagged `vanilla-parity` executes, the lifecycle warning names `voyager.parity.unrecordedPlatform` and states
  that the Vanilla parity suite did not run, and the build passes, provided the test JVM's fingerprint differs from the recorded
  one (see VPG-09 for the matching case); the automated check for this scenario is VPG-12

#### Scenario: VPG-09 An opt-out on the recorded architecture is refused
- **WHEN** the property is `true` and the observed fingerprint equals the recorded one
- **THEN** the untagged `ArchitectureOptOutTest` fails the build with a message stating that the gate can run on this JVM and
  must not be opted out

#### Scenario: VPG-12 The opt-out wiring is checked by an automated build test
- **WHEN** `./gradlew build` runs the `check` task of `voyager-physics`
- **THEN** the `parityWiringTest` task runs a nested Gradle build of a temporary project that applies the same wiring script,
  with the property set, and asserts that the tagged case is not executed, that the warning is printed, and that the nested
  build succeeds, on any architecture

### Requirement: The fixture inventory runs on every architecture
**Priority:** MoSCoW Should. THE SYSTEM SHALL run the fixture inventory tests in every mode, including the opt-out, because
they read the fixture files and never call `Math.cos`.

#### Scenario: VPG-10 The inventory still runs under the opt-out
- **WHEN** the property `voyager.parity.unrecordedPlatform` is `true`
- **THEN** the fixture inventory tests execute and their results are reported, and no test tagged `vanilla-parity` executes

### Requirement: The gate outcome is decided by a pure function
**Priority:** MoSCoW Should. THE SYSTEM SHALL decide the outcome of the architecture check from the observed fingerprint, the
recorded fingerprint and the opt-out flag alone, and SHALL build the failure message from those same values, so that the
decision and the message are unit-tested without the test machine's `Math.cos`.

#### Scenario: VPG-11 The four outcomes are each covered by a unit test
- **WHEN** the policy is given a matching fingerprint without the opt-out, a mismatching one without it, a mismatching one
  with it, and a matching one with it
- **THEN** the results are `GATED_PASS`, `FAILS_ON_MISMATCH`, `OPTED_OUT` and `OPT_OUT_REFUSED`, and each is asserted by its own test
