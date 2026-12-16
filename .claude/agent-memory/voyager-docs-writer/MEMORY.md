# voyager-docs-writer memory

Merged on 2026-12-16 from the memories of the retired voyager-tech-writer and voyager-scientist agents.

## From voyager-tech-writer

- [docs-structure](docs_structure.md) — layout of docs/ in the Voyager repo and which directories currently exist
- [ecs-system-registration](ecs_system_registration.md) — canonical steps and ordering rules for registering a new ECS system in GameOrchestrator
- [elytra-authority-model](elytra_authority_model.md) — client-authority model for elytra flight; which systems actually push velocity to the client, and the blocks/tick vs blocks/second unit boundary
- [gamemode-and-scoring-decisions](gamemode-and-scoring-decisions.md) — ADRs 0003/0004/0005: Race bracket scoring, Practice Mode redesign, GameMode enum
- [adr-0011-flyway](adr-0011-flyway.md) — ADR-0011: Flyway as sole DDL authority, Hibernate set to validate, baseline V1__initial_schema.sql

## From voyager-scientist

- [ECS migration doc pattern](project_ecs_migration_pattern.md) — thread-ownership table + pre/post comparison + ordering justification for Netty→ECS migrations
- [Authority-model divergence pattern](project_authority_divergence_pattern.md) — 5-finding skeleton (vanilla authority, platform API, player movement, drift algebra, external-force carve-out) for client/server authority switches
