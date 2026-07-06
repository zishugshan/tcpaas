# Multi-stage build for Voice Service

# Stage 1: Build with Maven
FROM maven:3.9.6-eclipse-temurin-17-alpine AS builder

WORKDIR /build

# Copy parent POM and project POMs for dependency caching
COPY pom.xml ./
COPY ../../pom.xml ./../pom.xml 2>/dev/null || true

# Download dependencies first (layer caching)
RUN mvn dependency:go-offline -B -DskipTests -Dmaven.test.skip=true || true

# Copy source code
COPY src ./src

# Build the application
RUN mvn package -B -DskipTests -Dmaven.test.skip=true -Dnative -Dgraalvm-native

# Stage 2: Runtime with JRE
FROM eclipse-temurin:17-jre-alpine AS jre-runtime

RUN apk add --no-cache tzdata curl

WORKDIR /app

COPY --from=builder /build/target/*.jar app.jar

RUN addgroup -S appgroup && adduser -S appuser -G appgroup
RUN chown -R appuser:appgroup /app

USER appuser

EXPOSE 8085
EXPOSE 8081

HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
    CMD curl -sf http://localhost:8085/voice-service/actuator/health || exit 1

ENV SPRING_PROFILES_ACTIVE=docker
ENV JAVA_OPTS="-Xms256m -Xmx512m -XX:+UseZGC -XX:MaxRAMPercentage=75.0"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]

# Stage 3: Native runtime (GraalVM)
FROM alpine:3.19 AS native-runtime

RUN apk add --no-cache tzdata curl libstdc++

WORKDIR /app

COPY --from=builder /build/target/*-runner app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup
RUN chown -R appuser:appgroup /app

USER appuser

EXPOSE 8085
EXPOSE 8081

HEALTHCHECK --interval=30s --timeout=3s --start-period=30s --retries=3 \
    CMD curl -sf http://localhost:8085/voice-service/actuator/health || exit 1

ENV SPRING_PROFILES_ACTIVE=docker

ENTRYPOINT ["./app"]
