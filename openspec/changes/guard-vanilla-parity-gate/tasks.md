# Tasks

Every behaviour is written as a failing test before the production code (Red/Green TDD, `openspec/config.yaml:44`). Every test
is F.I.R.S.T.: no sleep, no system-time read, no shared static state, no order dependence, a fresh fixture per test. Each task
names its Conventional Commits type (`design.md`, Commit types). Scenario IDs in brackets are those of
`specs/physics/vanilla-parity/spec.md`.

## 1. Red: failing tests first

- [ ] 1.1 Red: `ParityGatePolicyTest` in `voyager/physics/src/test/java/net/elytrarace/voyager/physics/trace/`. One test per
  outcome of `ParityGatePolicy.decide`: a matching fingerprint without the opt-out gives `GATED_PASS`; a mismatch without it
  gives `FAILS_ON_MISMATCH`; a mismatch with it gives `OPTED_OUT`; a match with it gives `OPT_OUT_REFUSED` [VPG-11]. The test
  passes fingerprints as `long` literals and never calls `Math.cos`. Commit: `test(physics)`. Haiku effort: medium.
- [ ] 1.2 Red: in `ParityGatePolicyTest`, tests for `ParityGatePolicy.requireRecorded(observed, recorded)`. A mismatch throws
  `AssertionError` whose message contains both fingerprints and the text `voyager.parity.unrecordedPlatform`; a match returns
  normally [VPG-01]. Commit: `test(physics)`. Haiku effort: medium.
- [ ] 1.3 Red: `ParityReportCountTest`, over XML report strings and fixture directories created in `@TempDir`. Cases: a skipped
  case fails and the message names it [VPG-03]; nine fixtures with every per-fixture, per-method case executed pass
  [VPG-04]; a tenth fixture with no cases fails and names it, and the same tenth fixture with three cases passes [VPG-05];
  a fixture with its free-running case missing fails and names fixture and method [VPG-06]; a missing report and an empty
  suite each fail [VPG-07]. Commit: `test(physics)`. Haiku effort: medium.
- [ ] 1.4 Red: `ArchitectureOptOutTest`, untagged, in the same package. It reads the property with `Boolean.getBoolean` and asserts
  that `ParityGatePolicy.decide` does not return `OPT_OUT_REFUSED` when the property is `true` on a JVM whose fingerprint
  differs [VPG-09]. Run with the property on the matching local JVM it must fail (`VPG-09`). It does not compile until 2.1.
  Commit: `test(physics)`. Haiku effort: low.
- [ ] 1.5 Red: `parityWiringTest` in the new source set `voyager/physics/src/parityWiringTest/java/`, using `gradleTestKit()`.
  It creates a temporary project in `@TempDir` that applies the script at the path given by the system property
  `voyager.parity.script` (the real `voyager/physics/parity-gate.gradle.kts`), with one JUnit case tagged `vanilla-parity` and one
  untagged, and the JUnit version from the property `voyager.junit.version`. It runs the nested build with
  `-Pvoyager.parity.unrecordedPlatform=true` and asserts that the build succeeds, that the warning names the property and says the
  suite did not run, and that the tagged case is absent from the report [VPG-08, VPG-12]. It fails until 2.5. Commit: `test(physics)`.
  Haiku effort: medium.

## 2. Green: the smallest production code that passes

- [ ] 2.1 Green: add `ParityGatePolicy` (`decide`, `requireRecorded`, and `optOutRefusalMessage`, which names the observed and
  recorded fingerprints and the property) and `ArchitectureFingerprint` (the loop moved out of `VanillaParityTest.java:86-92`,
  with no arguments). Makes 1.1 and 1.2 pass. Commit: `test(physics)`. Haiku effort: medium.
- [ ] 2.2 Green: in `VanillaParityTest.java`, replace the `assumeTrue` at line 93 (import at line 20) with
  `ParityGatePolicy.requireRecorded(ArchitectureFingerprint.observed(), RECORDED_FINGERPRINT)` in `@BeforeAll`, and add
  `@Tag("vanilla-parity")` to the class. A matching fingerprint leaves every case running [VPG-01, VPG-02]. Commit:
  `test(physics)`. Haiku effort: medium.
- [ ] 2.3 Green: `ParityReportCount` in `net.elytrarace.voyager.physics.trace`, with a `main` method. It reads the report and the
  fixture directory, and holds `UNACCOUNTABLE_PROFILES = Set.of("chained-boosts")`. Makes 1.3 pass [VPG-03 to VPG-07]. Commit:
  `test(physics)`. Haiku effort: medium.
- [ ] 2.4 Green: move `theRecordedProfilesAreAllOnTheClasspath` (`VanillaParityTest.java:200`),
  `theOnlyUnaccountableBoostWindowIsTheOneWithASecondIgnition` (`:218`) and `onlyTheLandingFixtureStopsBeforeItsLastRecordedTick`
  (`:247`) into an untagged `FixtureInventoryTest.java`, with bodies unchanged [VPG-10]. In the carve-out test, add an assertion
  that the unaccountable profile set equals `ParityReportCount.UNACCOUNTABLE_PROFILES`, so the two cannot drift (`design.md`,
  Decision 4). Repoint the two dangling javadoc links at `VanillaParityTest.java:53-54` and `:108-109`. Commit: `test(physics)`.
  Haiku effort: medium.
- [ ] 2.5 Green: the Gradle wiring. Create `voyager/physics/parity-gate.gradle.kts`: read `voyager.parity.unrecordedPlatform`
  (default `false`) and pass it to the test JVM as a system property, following `voyager/persistence/build.gradle.kts:52-53`.
  When it is `true`, exclude the `vanilla-parity` tag, print the lifecycle warning, and disable `verifyVanillaParity`. Otherwise
  register `verifyVanillaParity` as a `JavaExec` of `ParityReportCount` on `sourceSets.test` and make `test` finalised by it.
  In `voyager/physics/build.gradle.kts`, apply the script, add the `src/parityWiringTest` source set with `gradleTestKit()`, the
  `voyager.junit.version` system property from `libs.versions.junit`, and a `parityWiringTest` task attached to `check`. Makes 1.5
  pass. Commit: `build(physics)`, a separate commit (Q3). Haiku effort: medium.
- [ ] 2.6 Green: `ArchitectureOptOutTest` passes without the property. With the property on a matching JVM it fails with the
  message from `optOutRefusalMessage`, which the test asserts. Makes 1.4 pass without duplicating `decide`. Commit: `test(physics)`.
  Haiku effort: low.

## 3. Refactor

- [ ] 3.1 Refactor: confirm no `assumeTrue` import or use remains in `voyager/physics/src/test`, and no `{@link}` points at a
  method that no longer exists in `VanillaParityTest`. No behaviour change. Commit: `test(physics)`. Haiku effort: low.

## 4. Verify

- [ ] 4.1 Run `heavy ./gradlew :voyager:physics:test` on the x86_64 machine after checking that `MemAvailable` is at least 4 GB.
  Expected: `VanillaParityTest` reports 26 executed cases (nine position, nine velocity, eight free-running), none skipped; the
  three moved cases pass in `FixtureInventoryTest`; `verifyVanillaParity` passes. Capture the real report and check the case-name
  format that `ParityReportCount` matches on. If the method name is missing from the name, reopen 2.3 and 2.4 (`design.md`,
  Decision 5). Record the counts in the code pull request. Haiku effort: low.
- [ ] 4.2 Run `heavy ./gradlew :voyager:physics:test -Pvoyager.parity.unrecordedPlatform=true` on the same machine. Expected:
  the build fails with the `VPG-09` message, and `FixtureInventoryTest` appears as executed [VPG-10]. This outcome assumes the
  local JVM matches the recording. If it ever does not, the expected result is a green build with the `OPTED_OUT` path, and the
  result must be read against that. Haiku effort: low.
- [ ] 4.3 CI, on the `macos-latest` leg of the code pull request's run: the class fails with the `VPG-01` message, and the count
  gate reports the shortfall. Also record the `ubuntu-latest` and `windows-latest` results, which measure the unverified match
  claims in `design.md`. Record all three legs in the pull request. The local machine cannot exercise the mismatch path.
  Haiku effort: low.
- [ ] 4.4 Run `./gradlew build` on both trees before the change is called done (`openspec/config.yaml`, apply guidance), through
  `heavy` with `--max-workers=2`. Haiku effort: low.

## 5. Ship

- [ ] 5.1 Gate: Q1 and Q3 are decided and recorded in `proposal.md` (Gates and Risk). Only then open the code pull request titled
  `test(physics): fail the vanilla parity gate instead of skipping it`, from remote `main` after the proposal pull request
  `docs(openspec): propose guard-vanilla-parity-gate` has merged. Its commits are the `test(physics)` commits of sections 1 to 3
  and the `build(physics)` commit of 2.5. It contains no file under `openspec/`. Its description states the `macos-latest`
  consequence (until Q1 is settled) and links this proposal. Haiku effort: low.

## 6. Follow-up (not part of the code pull request)

- [ ] 6.1 Documentation, as its own `docs(physics)` pull request, opened only after the code pull request has merged. Update
  `docs/reference/elytra-physics-26.2.md:691-694`: the architecture guard now fails instead of skipping, the opt-out property and
  its warning, and the per-fixture count gate. Written by `voyager-docs-writer`, on Sonnet, because the wording needs judgement.
