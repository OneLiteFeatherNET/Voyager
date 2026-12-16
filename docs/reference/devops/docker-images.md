# Docker image recipes

This page describes how to build a production image for a Voyager server.

## Current state

`docker/server/Dockerfile` builds the old tree: it runs `:legacy:server:shadowJar` and starts it with `-XX:+ZGenerational`. `docker/compose.yml` uses that Dockerfile and `mariadb:latest`. Neither targets the rebuild. Production runs the rebuilt servers on CloudNet (see [CloudNet v4 deployment](cloudnet.md)), so a new image is only needed for local or non-CloudNet use. The rebuilt game server is `:voyager:server`, and `:voyager:server:shadowJar` builds its fat jar.

## Multi-stage build

Build in a JDK stage and copy only the jar into a JRE stage:

```dockerfile
# syntax=docker/dockerfile:1
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /build
COPY . .
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew :voyager:server:shadowJar --no-daemon

FROM eclipse-temurin:25-jre-alpine AS runtime
RUN addgroup -g 1001 -S voyager && adduser -u 1001 -S voyager -G voyager
WORKDIR /app
COPY --from=build --chown=voyager:voyager /build/voyager/server/build/libs/voyager-server-*.jar app.jar
USER voyager:voyager
EXPOSE 25565/tcp
ENTRYPOINT ["java", "-XX:+UseZGC", "-XX:+UseCompactObjectHeaders", "-jar", "app.jar"]
```

Check the jar name against `voyager/server/build/libs/` before you copy the glob. If more than one jar matches, the `COPY` fails.

Rules:

- Run as a non-root user.
- Use the cache mount for the Gradle home so rebuilds stay fast.
- Add OCI labels (`org.opencontainers.image.source`, `.version`, `.revision`) through build arguments.
- Never copy secrets into a layer, not even in an intermediate stage.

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

## .dockerignore

Add a `.dockerignore` before `COPY . .` so `.git`, `.env`, key files and build output stay out of the build context. The repository has none today.

```
.git
.idea
.gradle
**/build
.env
*.env
*.key
docs
```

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

The game server writes under its data path, so mount that path as a volume when you set `read_only: true`. Pin `mariadb` to a version tag instead of `latest`.
