FROM gradle:8.9-jdk17 AS build
WORKDIR /workspace
COPY . .
RUN gradle --no-daemon :platform-server:clean :platform-server:installDist

FROM eclipse-temurin:17-jre-jammy
RUN apt-get update \
    && apt-get install -y --no-install-recommends ca-certificates curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system pegados \
    && useradd --system --gid pegados --home-dir /opt/pegados --shell /usr/sbin/nologin pegados
WORKDIR /opt/pegados
RUN mkdir -p /var/lib/pegados && chown -R pegados:pegados /var/lib/pegados
COPY --from=build --chown=pegados:pegados /workspace/platform-server/build/install/platform-server/ ./
USER pegados:pegados
ENV PEGADOS_PORT=8080
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=15s --retries=3 \
  CMD curl --fail --silent http://127.0.0.1:8080/v1/system/health || exit 1
ENTRYPOINT ["./bin/platform-server"]
