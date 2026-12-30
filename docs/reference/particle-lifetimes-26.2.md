# Particle lifetimes in Minecraft 26.2

This page lists how long the particles that Voyager draws as ring cues stay on a client. A redraw interval of at most
half the shortest life shows no gap.

The values are read from the decompiled Minecraft 26.2 client (obtained as the NeoForge `26.2.0.95` sources), package
`net.minecraft.client.particle`. `random` is a float in `[0, 1)`. The registration of each particle to its class is in
`ParticleResources`.

| Particle | Class | Lifetime in ticks | Shortest | Longest |
|---|---|---|---|---|
| `FLAME` | `RisingParticle`, through `FlameParticle` | `(int) (8.0 / (random * 0.8 + 0.2)) + 4` | 12 | 44 |
| `SNOWFLAKE` | `SnowflakeParticle` | `(int) (16.0 / (random * 0.8 + 0.2)) + 2` | 18 | 82 |
| `HAPPY_VILLAGER` | `SuspendedTownParticle`, `HappyVillagerProvider` | `(int) (20.0 / (random * 0.8 + 0.2))` | 20 | 100 |
| `COMPOSTER` | `SuspendedTownParticle`, `ComposterFillProvider` | `3 + nextInt(5)`, replaces the class value | 3 | 7 |

`HAPPY_VILLAGER` and `COMPOSTER` use the same sprite, `minecraft:glint`. `COMPOSTER` is listed because it is not used:
its life is too short for a cue.

`SnowflakeParticle` has a gravity of `0.225`, so a snowflake falls while it lives.
