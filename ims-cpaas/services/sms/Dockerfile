# =============================================================================
# IMS Cloud CPaaS - SMS Service Dockerfile
# Multi-stage build for optimized production image
# =============================================================================

# ---- Stage 1: Build ----
FROM eclipse-temurin:17-jdk-alpine AS builder

WORKDIR /build

# Install Maven
RUN apk add --no-cache maven

# Copy project files
COPY pom.xml .
COPY src ./src

# Build the application (skip tests for speed, tests run in CI)
RUN mvn clean package -DskipTests -DskipITs -B -q

# ---- Stage 2: Extract layers for optimized startup ----
FROM builder AS layers

WORKDIR /layers

# Copy the built JAR
COPY --from=builder /build/target/*.jar app.jar

# Extract layers for Spring Boot 3.3+ Docker layering support
RUN java -Djarmode=layertools -jar app.jar extract --destination /layers

# ---- Stage 3: Runtime ----
FROM eclipse-temurin:17-jre-alpine

# Install runtime utilities for debugging and health checks
RUN apk add --no-cache curl tini dumb-init

# Create non-root user
RUN addgroup -S sms && adduser -S sms -G sms

WORKDIR /app

# Copy extracted layers in order of stability (least -> most frequently changing)
COPY --from=layers /layers/dependencies/ ./
COPY --from=layers /layers/spring-boot-loader/ ./
COPY --from=layers /layers/snapshot-dependencies/ ./
COPY --from=layers /layers/application/ ./

# Set ownership
RUN chown -R sms:sms /app

USER sms

# Environment variables with defaults
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseZGC -XX:MaxGCPauseMillis=50 -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/tmp/heapdump.hprof" \
    SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/sms_service \
    SPRING_DATASOURCE_USERNAME=sms_user \
    SPRING_DATASOURCE_PASSWORD=sms_pass \
    KAFKA_BOOTSTRAP_SERVERS=localhost:9092 \
    REDIS_HOST=localhost \
    REDIS_PORT=6379 \
    EUREKA_SERVER_URL=http://localhost:8761/eureka \
    OTEL_EXPORTER_OTLP_ENDPOINT=http://localhost:4318

# Expose application port
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD curl -sf http://localhost:8080/actuator/health || exit 1

# Use dumb-init to handle signals properly and run as PID 1
ENTRYPOINT ["/usr/bin/dumb-init", "--"]

CMD ["sh", "-c", "exec java ${JAVA_OPTS} \
    -Djava.security.egd=file:/dev/./urandom \
    -Dotel.service.name=sms-service \
    -Dotel.resource.attributes=service.name=sms-service,deployment.environment=${SPRING_PROFILES_ACTIVE} \
    org.springframework.boot.loader.launch.JarLauncher"]
