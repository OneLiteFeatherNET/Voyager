# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Voyager is a Minecraft elytra racing minigame — fly through cups of maps, each map has rings that
give points. Multi-module Java project built with Gradle (version in `gradle/wrapper/gradle-wrapper.properties`).

**The repository currently contains two trees.** The greenfield rebuild is being built alongside the
tree it replaces; both build, both test, and `main` stays green throughout. The design that governs
the rebuild is `docs/superpowers/specs/2026-09-09-voyager-greenfield-design.md`, and it — not this
file — is the authority for the design rules until the rebuild lands.

### The rebuild (`voyager-*`)

The rebuild's modules live under `voyager/`. The artifact name (`voyager-*`) is unchanged; the Gradle path is `:voyager:<name>`.

| Module | Gradle path | Contents |
|---|---|---|
| `voyager-api` | `:voyager:api` | Interfaces, records, enums, exceptions. No implementation, no I/O. |
| `voyager-physics` | `:voyager:physics` | Elytra flight physics. |
| `voyager-race` | `:voyager:race` | Race, cup and scoring use cases. |
| `voyager-platform` | `:voyager:platform` | Minestom and Falco adapters, catalogue reader. |
| `voyager-server` | `:voyager:server` | Game server composition root. |
| `voyager-setup` | `:voyager:setup` | Setup server composition root. |
| `voyager-cloudnet-bridge` | `:voyager:cloudnet-bridge` | CloudNet bridge extension (Minestom extension, loaded from the node's `extensions/`). The only module that names `eu.cloudnetservice..`. Never bundled. ADR-0026. |
| `voyager-persistence` | `:voyager:persistence` | PostgreSQL player statistics: Hibernate entities, Flyway migrations and the stats writer. Off until erasure and retention exist (ADR-0037, ADR-0050). |
| `voyager-fitness` | `:voyager:fitness` | Test-only. ArchUnit over every rebuild module. |

### The tree being replaced

`legacy/server`, `legacy/plugins/game`, `legacy/plugins/setup`, `legacy/shared/common`, `legacy/shared/conversation-api`,
`legacy/shared/database`, `legacy/shared/spline`. Do not add features here. It is deleted in one cut once the
rebuild reaches a flyable build with a green Vanilla trace suite.

## Key Decisions

- **Java**: 25 for every `voyager-*` module. Vanilla itself requires Java 25 since Minecraft 26.1.
- **CloudNet**: 4.0.0-RC17, the release the owner's network runs (decided 2026-10-11; ADR-0026, design.md Decision 6). `voyager-cloudnet-bridge` is a Minestom extension loaded from the node's `extensions/`
  folder, compiled against CloudNet `compileOnly`, and never bundled into a fat jar (`verifyNoCloudNetInFatJars`).
- **Target**: Minecraft 26.2. The rebuild takes Minestom from `aonyx-bom` (`api(platform(libs.aonyx.bom))` in `voyager/platform/build.gradle.kts`,
  version in `settings.gradle.kts`), so check the resolved version with
  `./gradlew :voyager:platform:dependencyInsight --dependency net.minestom:minestom --configuration runtimeClasspath`
  instead of trusting a number written here. Mojang moved to calendar versioning in
  2026; there is no 1.22, it became 26.1. `settings.gradle.kts` pins the old tree to Minestom
  `2026.05.11-1.21.11` — that version applies only to `legacy/server`/`legacy/plugins/*`, not to the rebuild.
- **Dependency injection**: avaje-inject 12.7 (compile-time, no reflection) with jakarta.inject; DI annotations only in the composition roots (voyager-server, later voyager-setup) — see ADR-0016.
- **Commits**: Conventional Commits, no Co-Author line beyond the configured attribution.
- **Version Catalog**: declared programmatically in `settings.gradle.kts`. Do not add
  `gradle/libs.versions.toml`.

## Semantic Anchors

Prompts, specs, ADRs, agent definitions and OpenSpec artifacts name established concepts with their
exact catalog names (for example "Red/Green TDD"), and never paraphrase them. The list of anchors and
how Voyager applies each one lives in `docs/reference/semantic-anchors.md`; do not restate it here.

The architecture direction is "Vertical Slice Architecture (VSA)" combined with "Clean Architecture".

## Build Commands

```bash
./gradlew build                    # Everything, both trees
./gradlew :voyager:api:test        # The rebuild's API module
./gradlew :voyager:fitness:test    # Architecture rules over the whole rebuild
./gradlew :voyager:server:runServer      # Rebuilt game server, from the shadow JAR
./gradlew :voyager:server:validateCatalog # Checks the maps, cups and worlds; starts nothing
./gradlew :voyager:setup:runSetupDev     # Rebuilt setup server (map authoring), port 25566
```

The tree being replaced still has to build and still gets maintained until it is cut:

```bash
./gradlew :legacy:server:build            # Minestom game server
./gradlew :legacy:server:shadowJar        # Fat JAR -> legacy/server/build/libs/server-<version>.jar
./gradlew :legacy:server:runServer        # Build that JAR and run it from run/ (also runServerDev, -Debug, -Hotswap)
./gradlew :legacy:plugins:setup:runServer # Paper 1.21.8 test server with FAWE and VoidGen downloaded
```

`java -jar legacy/server/build/libs/server-<version>.jar [host] [port]` runs the same JAR outside Gradle;
both arguments are optional. `:legacy:plugins:game:shadowJar` and `:legacy:plugins:game:runServer` (Paper 1.21.5)
exist too, but `legacy/plugins/game` is the Paper game plugin the Minestom `server` module already replaced.

Tests use JUnit 6 with AssertJ across both trees. `legacy/server` adds Minestom Testing and Mockito;
`legacy/plugins/setup` has plain JUnit tests; `legacy/plugins/game` has no tests at all. Architecture rules for the
rebuild live in `voyager-fitness` and are declared with `allowEmptyShould(false)` — a rule that
passes because it matched nothing is a defect, not a pass.

## Architecture
The rebuild (`voyager-*`) is organised in Clean Architecture rings and Vertical Slices; see `docs/explanation/architecture.md` and ADR-0017. The subsections below describe the tree being replaced, except the Phase System, which the rebuild uses too.

### Entity-Component-System (ECS)
The game uses a custom ECS pattern in `legacy/shared/common` (`net.elytrarace.common.ecs`):
- `Entity` — UUID-identified container for components (stored as `Map<Class, Component>`)
- `Component` — Marker interface for data holders
- `System` — Declares required components and processes matching entities each tick
- `EntityManager` — Orchestrates entities and systems; `update(deltaTime)` drives the game loop at 20 TPS

Game-specific components are in `legacy/plugins/game/src/.../components/` (GameState, Phase, Cup, Map, World, Spline, Session). Systems are in `.../system/` (CollisionSystem, PhaseSystem, CupSystem, etc.).

### Phase System
Game phases (Lobby → Preparation → Game → End) are managed via [Xerus](https://github.com/OneLiteFeatherNET/Xerus) (`net.theevilreaper.xerus.api.phase.*`). Phases have start/finish lifecycle with callbacks. `LinearPhaseSeries` chains phases sequentially.

### Elytra velocity authority
Normal elytra flight is client-authoritative, matching vanilla Minecraft. `ElytraPhysicsSystem` (`server`) runs the vanilla formula every tick to keep a server-tracked velocity for ring collision and boost math, but it does NOT call `player.setVelocity()`. Velocity is only sent to the client for external forces: firework boost burns (`FireworkBoostSystem`), ring `BOOST`/`SLOW` effects (`RingEffectSystem`), and out-of-bounds resets (`OutOfBoundsSystem`). See [docs/elytra-physics-reference.md](docs/elytra-physics-reference.md) §7 for the formula as implemented here, and [docs/reference/elytra-physics-26.2.md](docs/reference/elytra-physics-26.2.md) for the decompiled-source-verified 26.2 formulas the rebuild targets. No ADR documents this decision yet.

### Data Flow
Map and cup definitions are stored as JSON files (via `GsonFileHandler`). The setup plugin uses a conversation-based wizard to create these configs. The game plugin loads them at runtime through `MapService`/`CupService`.

## Dependencies (via version catalog in settings.gradle.kts, old tree)

- **Minestom** 2026.05.11-1.21.11 — Standalone Minecraft server (server module, the tree being replaced). The rebuild's version is in Key Decisions.
- **Minestom Testing** — Test framework for Minestom (server module tests)
- **Paper API** 1.21.5 — Minecraft server API (plugins only)
- **Cloud** (Incendo) — Command framework
- **Hibernate ORM** + HikariCP — Database ORM
- **MariaDB** client — Database driver
- **FastAsyncWorldEdit** — World editing (setup plugin only)
- **Commons Geometry** — Euclidean geometry/spline calculations
- **ShadowJar** — Fat JAR packaging
- **plugin-yml** — Auto-generates plugin.yml from build config

## Local Development

A Docker Compose file for MariaDB is at `docker/mariadb/compose.yml`. Start with:
```bash
docker compose -f docker/mariadb/compose.yml up -d
```

## Code Conventions

- Base package: `net.elytrarace`
- UTF-8 source encoding
- Commits follow Conventional Commits (feat:, fix:, docs:, refactor:, test:, chore:, ci:) — no Co-Author line

### The rebuild (`voyager-*`)

- Packages live under `net.elytrarace.voyager..` (e.g. `voyager-api` at `net.elytrarace.voyager.api`).
  The tree being replaced owns `net.elytrarace.api`, `net.elytrarace.server` and `net.elytrarace.setup`,
  so the rebuild keeps its own sub-root and fitness rules stay unambiguous.
- Domain exceptions live in an `exception` subpackage next to the domain they belong to (e.g.
  `net.elytrarace.voyager.api.math.exception`, `net.elytrarace.voyager.api.physics.exception`), each
  with its own `package-info.java` — not one repo-wide exception package.
- Build exception messages and similar output with `String.formatted(...)`, not `+` concatenation.
- For everything else — when `sealed` is worth it, record vs. class, nullability, interface size,
  numeric types in physics code — load `.claude/skills/java-style/SKILL.md` rather than looking here;
  restating it here is the drift this rewrite exists to stop.

### The tree being replaced

- Java 25 with `--release 25` (server module), Java 21 with `--release 21` (plugins, shared)
- Interface + Impl pattern for services (e.g., `GameService` / `GameServiceImpl`, `CupService` / `CupServiceImpl`)
- Builder pattern for DTOs (e.g., `MapDTOBuilder`, `CupDTOBuilder`)
- Components are named `*Component`, systems are named `*System`
- User-facing strings use `Component.translatable("key", args)` backed by `.properties` files. Placeholders use MiniMessage `<arg:N>` syntax — never `{N}` (MessageFormat). The `{N}` form renders as literal text because `PluginTranslationRegistry` disables the MessageFormat path. See [docs/guides/how-to-add-a-translation.md](docs/guides/how-to-add-a-translation.md).

## Design Reference Rules (from ManisGame)

Ten rules, originally derived from [ManisGame](https://github.com/OneLiteFeatherNET/ManisGame),
apply across the whole project, not just to one tree — the design spec carries them forward in
full for the rebuild and applies them module by module. The rebuild is where they are actually
enforced today: mechanically where `voyager-fitness` already has a test for one (rules 5 and 9),
and as judgment calls in `.claude/skills/java-style/SKILL.md` otherwise, which also explains when a
rule legitimately doesn't apply. The tree being replaced is where they were written down without
being enforced — see the skill's baseline reality check for how far short `legacy/server` falls.

1. **Sealed interface hierarchy** — a domain interface needing a controlled extension point is
   `sealed … permits BaseX`, with a `non-sealed abstract BaseX` implementation.
2. **Factory as abstract utility class** — `abstract`, private constructor,
   `@ApiStatus.Internal`, `@Contract(pure = true, ...)` on every factory method.
3. **Provider/Registry as sealed interface** — `sealed` with a static `create()`, one `final
   Default*` implementation backed by `ConcurrentHashMap`, `@Unmodifiable` return collections.
4. **Components as records** — data components are `record`s; invariants live in the compact
   constructor; a static `of(Annotation)` factory enables annotation-driven creation.
5. **`@NotNullByDefault` on packages** — every package with sources declares it in a
   `package-info.java`; `@Nullable` is the deliberate exception. Checked by
   `NullabilityConventionTest` in `voyager-fitness`.
6. **Enum DSL pattern** — enums with an external representation cache `VALUES` and expose
   `byName()`/`byId()` returning `@Nullable`/`Optional`.
7. **Injectable Creator** — an abstract factory is exposed through a `@FunctionalInterface`
   Creator so tests can substitute a different implementation.
8. **Gson adapter naming** — deserializers are named `*Adapter`, live in an `adapter` subpackage
   (`adapter.component` for component adapters), and are `final`.
9. **Exception hierarchy** — domain exceptions extend `RuntimeException`, carry the `Exception`
   suffix, and use domain-specific names. Checked by `DesignRuleTest` in `voyager-fitness`.
10. **Module API boundary** — pure interfaces/records/enums/exceptions live in the API module
    with zero implementation; implementation code carries no platform-specific imports; platform
    code is isolated to its own module.

### Module Isolation

- `legacy/shared/common`, `legacy/shared/conversation-api`, `legacy/shared/spline` must NOT import `net.minestom.*`.
- `legacy/server` module must NOT import `org.bukkit.*` (Paper).
- `legacy/shared/database` must NOT import server- or game-specific classes.

The rebuild's isolation rules are not listed here: `voyager-fitness` enforces them (see ArchUnit Enforcement below).

### ArchUnit Enforcement

Rules for the rebuild live in `voyager/fitness/src/test/java/net/elytrarace/fitness/`. That module
depends on every `voyager-*` module carrying production sources, and `FitnessCoverageTest` holds each
of them to two conditions: ArchUnit imported at least one of its classes, and at least one declared
`@ArchTest` rule names its package prefix. A module added to the build without an entry in that
test's project-to-prefix map fails it, and an entry that is on the classpath but has no rule naming
it fails it too — the previous suite declared rules for four modules its classpath never contained,
so they never ran.

The old tree's rules remain in `legacy/server/src/test/java/net/elytrarace/arch/`, unchanged.

## Agent Team

Voyager is built by a studio of seventeen agents, led by a game director and a producer, that turns the owner's playtest feedback into specs, code and docs behind automated gates. Agent files live in `.claude/agents/`; `python3 scripts/check-agent-team.py` checks them. See `docs/guides/how-to-use-the-agent-team.md`.

| Agent | Use it for |
|---|---|
| `voyager-game-director` | Vision, product principles, level B decisions, the direction section of the daily report |
| `voyager-producer` | Feedback triage and ranking, decision levels, daily report status, release checklist, error-rate report |
| `voyager-game-designer` | Design brief: rules, scoring, balancing, core loop, player-psychology review |
| `voyager-level-designer` | Cups, map catalogue entries, ring values, reference times, player-facing texts |
| `voyager-spec-writer` | OpenSpec proposal, specs, design and tasks |
| `voyager-researcher` | Technical research with sources and confidence tiers |
| `voyager-genre-researcher` | How other racing games and minigames solve a problem, and why |
| `voyager-vanilla-reference` | Vanilla mechanics and protocol, cited from decompiled source |
| `voyager-player-insights` | Grouped feedback, recurring problems, evidence strength |
| `voyager-tech-lead` | Module boundaries, ADRs, fitness rules, technical feasibility |
| `voyager-gameplay-developer` | Race, ring, scoring, physics and cup code with tests |
| `voyager-platform-developer` | Minestom adapters, HUD, persistence, setup server, with tests |
| `voyager-test-engineer` | Game-rule tests, regression tests for feedback bugs, test quality |
| `voyager-ops-engineer` | CI, CloudNet deployment, tick budget, heap, JVM flags |
| `voyager-tech-reviewer` | Review of a document or diff against the code, each claim with `file:line` |
| `voyager-red-team` | Verdict per claim and finding: confirmed, refuted or unverifiable |
| `voyager-docs-writer` | Diátaxis docs, changelog, patch notes, community posts, team memory curation |

### Stage skills

| Skill | Runs when |
|---|---|
| `feedback` | The owner drops free-text feedback after a play session |
| `digest` | Once a day, at the end of a working session or on request; produces the daily report |
| `decide` | Level C questions are open, or the owner asks; presents them in one batch |
| `rnd-review` | A proposal, requirements document or story set is ready for review |
| `slice` | A proposal is merged, or a level A bug needs a fix; Red/Green TDD in a worktree |
| `release` | The main branch is release-ready |

### Model rule

Haiku works behind gates (tests, fitness rules, the agent check). Sonnet does the work where judgement decides and no gate exists. Opus runs only the red team, once per review, at the end.

### Team memory

`.claude/agent-memory/team/` holds lessons that no spec, ADR or reference page records. Every agent reads its `MEMORY.md` at the start of a task. Only `voyager-docs-writer` writes there; other agents end their output with "Lesson candidates".

### Decisions

`docs/reference/decision-policy.md` holds the vision, the red lines and the full policy. In short:

- **Level A:** the studio decides and a session merges once the gates are green (docs, tests, bug fixes inside a merged spec, tuning inside the director's ranges).
- **Level B:** the director decides after consulting game design, the tech lead and the red team; the owner may veto within 48 hours of the daily report that lists it (new features, mechanics, rule changes, a new map in a cup, cross-slice refactors).
- **Level C:** the owner decides, through `decide` (breaking releases, cost, privacy, public communication, vision, red lines, widening a level).

### Delegation

The main session delegates to the agents above, then reviews every diff and the test results before reporting. Work that changes code or specs follows the commit and PR rules of the global instructions.

### Skill creation

When a workflow repeats, suggest a skill in `.claude/skills/`. A new agent or skill needs the owner's approval first (level C).
