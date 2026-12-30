# syntax=docker/dockerfile:1
# Builds the rebuilt game server (:voyager:server). Context is the repository root:
#   docker build -f docker/server/Dockerfile --secret id=gradle_properties,src=<file> .
# The build resolves from the authenticated OneLiteFeather repository, so the secret is a gradle.properties file with
# OneLiteFeatherRepositoryUsername and OneLiteFeatherRepositoryPassword. It is mounted for one step and never lands in a layer.
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /build
COPY . .
RUN --mount=type=cache,target=/root/.gradle/caches \
    --mount=type=secret,id=gradle_properties,target=/root/.gradle/gradle.properties \
    ./gradlew :voyager:server:shadowJar --no-daemon --max-workers=2

FROM eclipse-temurin:25-jre-alpine AS runtime
ARG VERSION=dev
ARG REVISION=unknown
LABEL org.opencontainers.image.source="https://github.com/OneLiteFeatherNET/Voyager" \
      org.opencontainers.image.version="${VERSION}" \
      org.opencontainers.image.revision="${REVISION}"
RUN addgroup -g 1001 -S voyager && adduser -u 1001 -S voyager -G voyager
WORKDIR /app
# The catalogue and the worlds are directories relative to the working directory: mount them at
# /app/catalog and /app/worlds.
RUN mkdir -p /app/catalog /app/worlds && chown -R voyager:voyager /app
COPY --from=build --chown=voyager:voyager /build/voyager/server/build/libs/voyager-server-*.jar app.jar
USER voyager:voyager
EXPOSE 25565/tcp
ENTRYPOINT ["java", "-XX:+UseZGC", "-XX:+UseCompactObjectHeaders", "-XX:MaxRAMPercentage=75", "-XX:+ExitOnOutOfMemoryError", "-jar", "app.jar"]
