FROM gradle:8.7-jdk17 AS build
ARG SERVICE_MODULE
WORKDIR /workspace
COPY --chown=gradle:gradle . .
RUN gradle --no-daemon :${SERVICE_MODULE}:bootJar \
    && SERVICE_JAR="$(find "${SERVICE_MODULE}/build/libs" -maxdepth 1 -type f -name '*.jar' ! -name '*-plain.jar' -print -quit)" \
    && test -n "$SERVICE_JAR" \
    && cp "$SERVICE_JAR" /tmp/app.jar

FROM eclipse-temurin:17-jre-jammy AS runtime
ARG SERVICE_PORT=8080
WORKDIR /app
RUN mkdir -p /app/uploads && chown -R 10001:10001 /app
COPY --from=build --chown=10001:10001 /tmp/app.jar /app/app.jar
USER 10001:10001
EXPOSE ${SERVICE_PORT}
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
