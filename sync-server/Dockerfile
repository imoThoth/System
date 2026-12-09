# Runs the jar built by ./gradlew :sync-server:bootJar
FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 syncserver
COPY build/libs/sync-server.jar /app/sync-server.jar
USER syncserver
EXPOSE 8090
ENTRYPOINT ["java", "-jar", "/app/sync-server.jar"]