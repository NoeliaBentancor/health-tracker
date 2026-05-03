# --- Build stage ---
FROM bellsoft/liberica-openjdk-alpine:21 AS builder
WORKDIR /build

# Copy Gradle wrapper and build scripts
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
COPY buildSrc buildSrc
COPY shared-contracts ../shared-contracts
COPY health-ingestor .

RUN chmod +x gradlew && ./gradlew bootJar --no-daemon -x test

# --- Runtime stage ---
FROM bellsoft/liberica-runtime-container:jre-21-musl
LABEL org.opencontainers.image.source="https://github.com/noeliabentancor/health-tracker"

RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser

WORKDIR /app

ARG JAR_FILE=build/libs/*.jar
COPY --from=builder /build/${JAR_FILE} app.jar

EXPOSE 8081

HEALTHCHECK --interval=30s --timeout=5s --retries=3 \
  CMD wget -qO- http://localhost:8081/actuator/health || exit 1

ENTRYPOINT ["java", \
  "-Dspring.threads.virtual.enabled=true", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
