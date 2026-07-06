# Stage 1: Build with Maven and JDK 21
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /build

# Install Maven
RUN apk add --no-cache maven

# Copy pom.xml and download dependencies first (layer caching)
COPY pom.xml .
RUN mvn dependency:go-offline -B --no-transfer-progress

# Copy source code and build
COPY src ./src
RUN mvn package -DskipTests -B --no-transfer-progress

# Stage 2: Runtime with JRE 21
FROM eclipse-temurin:21-jre-alpine AS runtime

WORKDIR /app

# Create non-root user
RUN addgroup -S gateway && adduser -S gateway -G gateway

# Copy JAR from builder stage
COPY --from=builder /build/target/*.jar app.jar

# Create directories for logs and temp files
RUN mkdir -p /app/logs /app/tmp && \
    chown -R gateway:gateway /app

# Switch to non-root user
USER gateway

# Set Java options
ENV JAVA_OPTS="-Xms256m -Xmx512m \
    -XX:+UseZGC \
    -XX:MaxMetaspaceSize=256m \
    -XX:+ExitOnOutOfMemoryError \
    -Djava.io.tmpdir=/app/tmp"

# Expose gateway port
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD wget -qO- http://localhost:8080/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
