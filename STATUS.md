# Voyager status

Last updated: 2026-12-17

The rebuild (`voyager/*`) is the live server. The tree it replaced (`legacy/`) was removed on 2026-12-17 in #441.
This file records what works, how it is verified, and what is still open. Design authority is
[`docs/superpowers/specs/2026-09-09-voyager-greenfield-design.md`](docs/superpowers/specs/2026-09-09-voyager-greenfield-design.md);
accepted decisions live in [`docs/decisions/`](docs/decisions/) and active changes in [`openspec/changes/`](openspec/changes/).

## What works

- **Game server** (`:voyager:server`) builds as a shadow jar of about 73 MB, boots in about 6 s on Minestom `2026.12.05a-26.2`
  (Minecraft 26.2) with the cup `alpha_cup` armed, and shuts down cleanly.
- **Physics** (`:voyager:physics`) reproduces Vanilla elytra flight; the verified formulas are in
  [`docs/reference/elytra-physics-26.2.md`](docs/reference/elytra-physics-26.2.md).
- **Race and cup** (`:voyager:race`) run a full cup without a server.
- **Setup server** (`:voyager:setup`) authors maps on Minestom, without Paper (ADR-0018).
- **CloudNet bridge** (`:voyager:cloudnet-bridge`) is a Minestom extension for CloudNet 4.0.0-RC17, loaded from the node's
  `extensions/` and never bundled (ADR-0026).
- **Statistics persistence** (`:voyager:persistence`, PostgreSQL) exists and is off unless `VOYAGER_PERSISTENCE` is on
  (ADR-0037, ADR-0050).
- **Dependency injection** is avaje-inject, confined to the composition roots (ADR-0016).

## How it is verified (2026-12-17 smoke test)

| Check | Result |
|---|---|
| `CupPlaythroughTest` | 14 passed, 0 skipped |
| `VanillaParityTest` | 29 passed, 0 failed |
| `TraceReplayTest` | 28 passed, 0 failed |
| `:voyager:physics` tests | 201 |
| CI on `main`, 2026-12-16 | No skipped parity or trace tests on any OS |
| Architecture rules | `:voyager:fitness` runs ArchUnit over every rebuild module |

Pull requests build on Linux only; Windows and macOS build on `main`.
**No real player has joined the server yet.** Everything above runs in-process or from the shadow jar.

## Open

- **Ring type cues.** The spec is decided in the OpenSpec change `ring-type-cues`; the code is not written.
- **Exit after a tick failure.** [ADR-0054](docs/decisions/0054-exit-after-a-tick-failure.md) is Proposed and in the owner's veto window.
- **World storage.** The worlds for DragonLobby, Memoria and PalmBeach live outside the repository; where they are stored is an open ops item.
- **Visual cues per ring.** Not started.
- **Setup gaps E6.2 to E6.4.** Map editing tool, conversation API verification and cross-server Anvil compatibility.
- **Active OpenSpec changes:** `add-cloudnet-deployment`, `cup-authoring`, `edit-ring-shape-and-type`, `guard-vanilla-parity-gate`,
  `map-name-and-authors`, `publish-map-to-game`, `rework-agent-team`, `ring-type-cues`, `test-fly-draft-map`, `undo-draft-edits`.
  Task boxes are ticked in follow-up pull requests, so the boxes lag the code.

## Known risks

- Real-player behaviour is unproven: join, flight feel and the cup rotation under load have only run in tests.
- Plausibility thresholds must not reject legitimate fast pilots; measure before arming.
- Trace tolerances are assumptions until calibrated on more real traces.
- Statistics persistence must stay off until an erasure path and a retention rule exist (ADR-0050).

## Decisions that shaped the rebuild

Greenfield rebuild in the same repository (D1, D2); physics core first, then race loop (D3); parity proven by trace comparison
against real Vanilla flights (D4); client keeps movement authority and the server validates plausibility (D5); setup moves to
Minestom and Paper is dropped (D6); target Minecraft 26.2 (D7); no legacy data import (D11). Later decisions are the ADRs in
[`docs/decisions/`](docs/decisions/).
