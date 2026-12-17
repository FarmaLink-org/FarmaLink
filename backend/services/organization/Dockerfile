# syntax=docker/dockerfile:1.7

ARG SERVICE_NAME=organization
ARG JAVA_VERSION=21

FROM eclipse-temurin:${JAVA_VERSION}-jdk-jammy AS builder
ARG SERVICE_NAME
WORKDIR /workspace

COPY gradlew gradlew.bat settings.gradle build.gradle ./
COPY gradle ./gradle
COPY services/${SERVICE_NAME}/build.gradle ./services/${SERVICE_NAME}/build.gradle
COPY services/${SERVICE_NAME}/src ./services/${SERVICE_NAME}/src

RUN sed -i 's/\r$//' ./gradlew \
    && chmod +x ./gradlew \
    && ./gradlew :services:${SERVICE_NAME}:bootJar -x test --no-daemon \
    && mkdir -p /workspace/out \
    && JAR_FILE=$(find /workspace/services/${SERVICE_NAME}/build/libs -maxdepth 1 -type f -name '*.jar' ! -name '*-plain.jar' | head -n 1) \
    && test -n "$JAR_FILE" \
    && cp "$JAR_FILE" /workspace/out/app.jar

# --- Base runtime común (no-root + HEALTHCHECK) ---
FROM eclipse-temurin:${JAVA_VERSION}-jre-jammy AS runtime-base
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system --gid 10001 farmalink \
    && useradd --system --uid 10001 --gid 10001 --shell /usr/sbin/nologin farmalink

WORKDIR /app
COPY --from=builder --chown=farmalink:farmalink /workspace/out/app.jar /app/app.jar

ENV SERVER_PORT=8080 \
    JAVA_OPTS=""

USER farmalink:farmalink
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
    CMD curl -fsS http://localhost:${SERVER_PORT}/actuator/health/liveness || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]

# --- Target QA: 100% traces ---
FROM runtime-base AS runtime-qa
ENV OTEL_TRACES_SAMPLER=parentbased_traceidratio \
    OTEL_TRACES_SAMPLER_ARG=1.0 \
    MANAGEMENT_TRACING_SAMPLING_PROBABILITY=1.0

# --- Target PROD: 10% traces, sin detalles en /actuator/health ---
FROM runtime-base AS runtime-prod
ENV OTEL_TRACES_SAMPLER=parentbased_traceidratio \
    OTEL_TRACES_SAMPLER_ARG=0.1 \
    MANAGEMENT_TRACING_SAMPLING_PROBABILITY=0.1 \
    MANAGEMENT_ENDPOINT_HEALTH_SHOW_DETAILS=never \
    MANAGEMENT_ENDPOINT_HEALTH_SHOW_COMPONENTS=never