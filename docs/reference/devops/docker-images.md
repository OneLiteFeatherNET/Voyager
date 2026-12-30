# Docker image recipes

This page describes how to build a production image for a Voyager server.

## Current state

`docker/server/Dockerfile` builds the rebuilt game server: it runs `:voyager:server:shadowJar` in a JDK 25 stage and copies the jar into a JRE 25 stage that runs as the non-root user `voyager`. `docker/compose.yml` uses that Dockerfile. Production runs the rebuilt servers on CloudNet (see [CloudNet v4 deployment](cloudnet.md)), so the image is for local or non-CloudNet use.

## Build

The build resolves from the authenticated OneLiteFeather repository, so it needs a secret: a `gradle.properties` file that holds `OneLiteFeatherRepositoryUsername` and `OneLiteFeatherRepositoryPassword`. BuildKit mounts it for one step; it never lands in a layer.

```bash
docker build -f docker/server/Dockerfile \
  --secret id=gradle_properties,src=/path/to/gradle.properties \
  --build-arg VERSION=<version> --build-arg REVISION=$(git rev-parse HEAD) \
  -t voyager-server .
```

The image expects the catalogue at `/app/catalog` and the worlds at `/app/worlds` (the server's relative defaults). Mount both; `docker/compose.yml` mounts `docker/catalog` and `docker/worlds`.

## Multi-stage build

The Dockerfile builds in a JDK stage and copies only the jar into a JRE stage. Its rules:

- Run as a non-root user.
- Use the cache mount for the Gradle caches so rebuilds stay fast.
- OCI labels (`org.opencontainers.image.source`, `.version`, `.revision`) come from build arguments.
- Never copy secrets into a layer, not even in an intermediate stage.
- `.dockerignore` keeps `.git`, `.claude`, `run/`, build output and key files out of the build context.

## JVM flags

| Flag | Note |
|---|---|
| `-XX:+UseZGC` | Generational ZGC is the default on Java 25. Do not add `-XX:+ZGenerational`, because it triggers a deprecation warning. |
| `-XX:+UseCompactObjectHeaders` | Smaller object headers, less heap. |
| `-XX:MaxRAMPercentage` | Container-aware heap size. Do not combine it with `-Xmx`. |
| `-XX:+ExitOnOutOfMemoryError` | Lets the orchestrator restart the process instead of leaving it hung. |

The flags that the CloudNet task uses are in `docs/deployment/cloudnet-task.json`. Size the heap with the table in `docs/deployment/README.md`.

## Image choice

| Image | C library | Shell | Use when |
|---|---|---|---|
| `eclipse-temurin:25-jre-alpine` | musl | yes | Default. Minestom is pure Java, and a shell allows a TCP health check. |
| `eclipse-temurin:25-jre-noble` | glibc | yes | A native dependency needs glibc. |
| A distroless Java image | glibc | no | Smallest attack surface. The health check then needs a binary in the image. |

Pin the base image by digest in production and let Renovate update it. Never use `latest` in production.

## Compose hardening

```yaml
services:
  game-server:
    security_opt:
      - no-new-privileges:true
    cap_drop: [ALL]
    read_only: true
    tmpfs:
      - /tmp:noexec,nosuid,size=64m
```

The game server writes under its data path, so mount that path as a volume when you set `read_only: true`. Compose runs the optional `postgres` service (profile `persistence`, ADR-0037) on a pinned tag; statistics stay off unless `VOYAGER_PERSISTENCE=on` (ADR-0050).
