FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /build

RUN apk add --no-cache maven

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests -DskipITs -B -q

FROM builder AS layers

WORKDIR /layers

COPY --from=builder /build/target/*.jar app.jar

RUN java -Djarmode=layertools -jar app.jar extract --destination /layers

FROM eclipse-temurin:21-jre-alpine

RUN apk add --no-cache curl tini dumb-init

RUN addgroup -S number && adduser -S number -G number

WORKDIR /app

COPY --from=layers /layers/dependencies/ ./
COPY --from=layers /layers/spring-boot-loader/ ./
COPY --from=layers /layers/snapshot-dependencies/ ./
COPY --from=layers /layers/application/ ./

RUN chown -R number:number /app

USER number

ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseZGC -XX:MaxGCPauseMillis=50 -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/tmp/heapdump.hprof" \
    DB_URL=jdbc:postgresql://localhost:5432/number_service \
    DB_USERNAME=number_user \
    DB_PASSWORD=number_pass \
    KAFKA_BOOTSTRAP_SERVERS=localhost:9092 \
    REDIS_HOST=localhost \
    REDIS_PORT=6379 \
    EUREKA_SERVER_URL=http://localhost:8761/eureka \
    OTEL_EXPORTER_OTLP_ENDPOINT=http://localhost:4318

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD curl -sf http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["/usr/bin/dumb-init", "--"]

CMD ["sh", "-c", "exec java ${JAVA_OPTS} \
    -Djava.security.egd=file:/dev/./urandom \
    -Dotel.service.name=number-service \
    -Dotel.resource.attributes=service.name=number-service,deployment.environment=${SPRING_PROFILES_ACTIVE} \
    org.springframework.boot.loader.launch.JarLauncher"]
