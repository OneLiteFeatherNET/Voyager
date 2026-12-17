# Production Setup Guide

This guide covers deploying Voyager to production using CloudNet v4 as the orchestrator.

## Architecture Overview

```
CloudNet v4
├── Task: ElytraRace   (voyager-server, a Minestom server — players connect here)
└── Task: ElytraSetup  (voyager-setup, a Minestom server — admin-only, map/cup creation)
```

CloudNet manages service lifecycle for both tasks. The game server reads its catalogue and
worlds from its template directory. Player statistics go to PostgreSQL only when persistence is
switched on (see "Player statistics database" in
[How to deploy the game and setup servers on CloudNet](how-to-deploy-on-cloudnet.md)). The Setup
Server writes world files that are then copied into the game server template.

## Prerequisites

- CloudNet v4 RC16 or newer installed and running
- Game server JAR built: `./gradlew :voyager:server:shadowJar`
- Optional: a PostgreSQL database, only if player statistics are switched on

## Step 1 — Create the CloudNet task

In the CloudNet console:

```
tasks create task ElytraRace
```

This creates `local/tasks/ElytraRace.json` with defaults. Replace its contents with the
template from `docs/deployment/cloudnet-task.json`:

```json
{
  "name": "ElytraRace",
  "runtime": "jvm",
  "javaCommand": "java",
  "minServiceCount": 0,
  "maintenance": false,
  "autoDeleteOnStop": true,
  "startPort": 44955,
  "processConfiguration": {
    "environment": "MINECRAFT_SERVER",
    "maxHeapMemorySize": 512,
    "jvmOptions": [
      "-XX:+UseZGC",
      "-XX:+UseCompactObjectHeaders",
      "-Xms256M",
      "-Xmx512M"
    ]
  },
  "templates": [
    {
      "prefix": "ElytraRace",
      "name": "default",
      "storage": "local"
    }
  ]
}
```

The `environment` field must be `"MINECRAFT_SERVER"`. CloudNet v4 RC16 removed the `MINESTOM`
environment type. Using the old value causes the task to fail at service start.

## Step 2 — Populate the template

CloudNet loads `ElytraRace/default/` as the working directory of each started service.

```
local/templates/ElytraRace/default/
  app.jar          # Shadow JAR renamed from voyager/server/build/libs/voyager-server-<version>.jar
  catalog/         # maps and cups
  worlds/          # Anvil world directories, one per map
    my-race-map/
      level.dat
      region/
```

Copy the JAR:

```bash
cp voyager/server/build/libs/voyager-server-*.jar \
  local/templates/ElytraRace/default/app.jar
```

Copy world directories exported from the Setup Server into `worlds/`. Each subdirectory must
be a valid Anvil world root (contains `region/`).

## Step 3 — Configure the environment

The node provides the Velocity secret, the proxy settings and, optionally, the database
credentials. The variables, their defaults and the way to keep secrets out of the task file are
in [How to deploy the game and setup servers on CloudNet](how-to-deploy-on-cloudnet.md).
Statistics stay off unless `VOYAGER_PERSISTENCE` is `on`; the schema and the database setup are
described in `docs/reference/database.md`.

## Step 4 — Start the service

In the CloudNet console:

```
service start ElytraRace
```

CloudNet picks a node, copies the template, and starts the JVM with the configured flags.
To verify the service came up:

```
service list
```

The ElytraRace service should appear with state `RUNNING`. Connect a Minecraft 26.2 client
to the reported address to confirm.

## JVM Flags Reference

| Flag                          | Purpose                                                      |
|-------------------------------|--------------------------------------------------------------|
| `-XX:+UseZGC`                 | Z Garbage Collector — sub-millisecond pauses, critical for 20 TPS |
| `-XX:+UseCompactObjectHeaders`| Reduces object header size, ~10-20% heap savings (Java 25+)  |
| `-Xms256M`                    | Initial heap — set equal to `-Xmx` to avoid resize pauses    |
| `-Xmx512M`                    | Maximum heap — increase based on player count (see table)    |

Do not add `-XX:+ZGenerational`. It is the default mode in Java 25 and specifying it
explicitly triggers a deprecation warning.

### Heap sizing

| Players | Recommended `-Xmx` |
|---------|--------------------|
| 1-20    | 512M               |
| 20-50   | 1G                 |
| 50+     | 2G                 |

Set `-Xms` to the same value as `-Xmx` to pre-allocate the full heap and prevent resizing
under load. Update `maxHeapMemorySize` in the CloudNet task JSON to match the `-Xmx` value
(in megabytes) so CloudNet can account for it in node memory scheduling.
