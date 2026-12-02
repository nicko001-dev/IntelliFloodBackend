FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine
WORKDIR /srv
RUN addgroup -S appgroup && adduser -S appuser -G appgroup && chown -R appuser:appgroup /srv
COPY --from=build /build/target/*.jar app.jar
USER appuser
EXPOSE 8000
HEALTHCHECK --interval=30s --timeout=5s --start-period=20s --retries=3 \
  CMD wget -qO- "http://localhost:${PORT:-8000}/api/v1/health" >/dev/null || exit 1
ENTRYPOINT ["sh", "-c", "exec java -jar /srv/app.jar --server.port=${PORT:-8000}"]
