FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /build

RUN apk add --no-cache openssl

COPY pom.xml .
COPY src ./src

RUN --mount=type=cache,target=/root/.m2 \
    mvn clean package -DskipTests -Dspring.profiles.active=production -q

RUN java -Djarmode=layertools -jar target/auth-service-*.jar extract --destination extracted

FROM eclipse-temurin:21-jre-alpine AS runtime

RUN addgroup -S auth && adduser -S auth -G auth

RUN apk add --no-cache openssl curl tzdata

WORKDIR /app

ENV TZ=UTC \
    JAVA_OPTS="-XX:+UseZGC -XX:MaxRAMPercentage=75.0 -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/tmp/heapdump.hprof" \
    JWT_PRIVATE_KEY_PATH=/app/config/keys/private.pem \
    JWT_PUBLIC_KEY_PATH=/app/config/keys/public.pem

COPY --from=builder --chown=auth:auth /build/extracted/dependencies/ ./
COPY --from=builder --chown=auth:auth /build/extracted/spring-boot-loader/ ./
COPY --from=builder --chown=auth:auth /build/extracted/snapshot-dependencies/ ./
COPY --from=builder --chown=auth:auth /build/extracted/application/ ./

RUN mkdir -p /app/config/keys && \
    openssl genpkey -algorithm RSA -out /app/config/keys/private.pem -pkeyopt rsa_keygen_bits:4096 2>/dev/null && \
    openssl rsa -pubout -in /app/config/keys/private.pem -out /app/config/keys/public.pem 2>/dev/null && \
    chmod 600 /app/config/keys/private.pem && \
    chmod 644 /app/config/keys/public.pem && \
    chown -R auth:auth /app/config

EXPOSE 8081

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=5 \
    CMD curl -sf http://localhost:8081/api/v1/actuator/health || exit 1

USER auth

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher"]
