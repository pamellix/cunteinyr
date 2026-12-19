ARG BUILDER=maven:3.9-eclipse-temurin-21
FROM ${BUILDER} AS base
WORKDIR /build
COPY pom.xml .
COPY catalog/pom.xml catalog/
COPY recommendations/pom.xml recommendations/

# Сборка одного сервиса
FROM base AS build
ARG SERVICE
COPY ${SERVICE}/src ${SERVICE}/src
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -ntp -pl ${SERVICE} package -DskipTests

# Отдельная стадия Jenkins запускает тесты обоих сервисов
FROM base AS tests
COPY catalog/src catalog/src
COPY recommendations/src recommendations/src
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -ntp test

# Запуск готового JAR
FROM eclipse-temurin:21-jre-alpine
ARG SERVICE
COPY --from=build /build/${SERVICE}/target/*.jar /app.jar
USER 10001
HEALTHCHECK --interval=5s --retries=12 CMD wget -qO- http://127.0.0.1:8080/actuator/health
ENTRYPOINT ["java", "-jar", "/app.jar"]
