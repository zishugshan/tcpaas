FROM maven:3.9.6-eclipse-temurin-17 AS builder
WORKDIR /build
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
COPY protos ./protos
RUN mvn package -DskipTests -B

FROM eclipse-temurin:17-jre-alpine
RUN apk add --no-cache tzdata ca-certificates netcat-openbsd && \
    addgroup -S ims && adduser -S ims -G ims && \
    mkdir -p /app/config /app/logs /app/certs && \
    chown -R ims:ims /app
COPY --from=builder /build/target/*.jar /app/ims-adapter.jar
COPY --from=builder /build/src/main/resources/application.yml /app/config/
USER ims
EXPOSE 8080 50051 5060 5061 5062 3868
VOLUME ["/app/config", "/app/logs", "/app/certs"]
WORKDIR /app
ENTRYPOINT ["java", \
    "-XX:+UseZGC", \
    "-XX:MaxRAMPercentage=75.0", \
    "-XX:+ExitOnOutOfMemoryError", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-Dspring.config.location=file:/app/config/application.yml", \
    "-jar", "/app/ims-adapter.jar"]
