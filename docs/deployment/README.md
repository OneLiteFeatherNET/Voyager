# Deployment Guide

## Local Development with Docker

### Prerequisites

- Docker and Docker Compose installed
- Java 25 (or compatible) for local builds without Docker

### Start Server + Database

From the project directory:

```bash
docker compose -f docker/compose.yml up -d
```

This starts:
- **Game Server** (rebuilt `voyager-server`, Minestom) on port `25565`, with the catalogue mounted from `docker/catalog` and the worlds from `docker/worlds`

The game server image is built from `:voyager:server:shadowJar` via multi-stage build. The build needs the
repository credentials as a BuildKit secret; see `docs/reference/devops/docker-images.md`.

Player statistics are off by default. To record them, start the optional PostgreSQL service as well:

```bash
export VOYAGER_LOCAL_DB_PASSWORD=...
VOYAGER_PERSISTENCE=on docker compose -f docker/compose.yml --profile persistence up -d --build
```

### Start Database Only

If only the database is needed (e.g., for local development with IDE):

```bash
docker compose -f docker/postgres/compose.yml up -d
```

### Environment Variables

The game server reads these environment variables (the full list is in `docs/guides/how-to-deploy-on-cloudnet.md`):

| Variable              | Description                                       | Default |
|-----------------------|---------------------------------------------------|---------|
| `VOYAGER_PERSISTENCE` | `on` records player statistics                    | `off`   |
| `VOYAGER_DB_URL`      | JDBC URL of the PostgreSQL database               | -       |
| `VOYAGER_DB_USER`     | Database user                                     | -       |
| `VOYAGER_DB_PASSWORD` | Database password (or `VOYAGER_DB_PASSWORD_FILE`) | -       |

## CloudNet v4 Deployment

### Set Up Task

1. Use the file `docs/deployment/cloudnet-task.json` as a template.
2. Create the task in CloudNet:
   ```
   tasks create task ElytraRace
   ```
3. Adjust the task configuration under `local/tasks/ElytraRace.json` accordingly. To end the service after each finished cup,
   set `VOYAGER_RESTART_AFTER_CUP=true`; the CloudNet guide's section "Restart after each cup" describes the requirements.
4. Copy the server JAR (shadow JAR from `:voyager:server:shadowJar`) into the template `ElytraRace/default`.

### Template Structure

```
ElytraRace/default/
  app.jar          # Shadow JAR of the server
  worlds/          # Anvil world directories
```

## JVM Flags Recommendation

The following JVM flags are recommended for production:

```
-XX:+UseZGC
-XX:+UseCompactObjectHeaders
-Xms256M
-Xmx512M
```

**ZGC** (Z Garbage Collector) provides low latencies and is ideal for Minecraft servers running at
20 TPS. `-XX:+UseCompactObjectHeaders` reduces object header size and yields approximately 10-20%
heap savings on Java 25+. Do not add `-XX:+ZGenerational` — it is the default in Java 25 and
passing it explicitly causes a deprecation warning.

Heap size can be adjusted based on player count:

| Player Count | Recommended Heap |
|--------------|------------------|
| 1-20         | 512M             |
| 20-50        | 1G               |
| 50+          | 2G               |

### View distance

The playtest server runs with a larger view distance than Minestom's default. Set these on the launch command:

```
-Dminestom.chunk-view-distance=16
-Dminestom.entity-view-distance=10
```

The code does not read them: Minestom reads them at start, and Voyager's own settings still come from avaje-config.
They set how far the chunks around a racer's spawn reach. A racer's placement on the next map loads every chunk within
their view distance of the spawn, which is up to 17 chunks in each direction at view distance 16 (1,225 chunks; 361 at
view distance 8). The load runs in the background over the wait before the map, so the server tick does not wait for it
(`race/async-arrival-preload`). Change either value only together with a playtest that records the longest server tick
during a placement.

## Guides

- [Local Testing](../guides/local-testing.md) — Build and run the game server locally against a world created by the Setup Server
- [Production Setup](../guides/production-setup.md) — Deploy to production with CloudNet v4
