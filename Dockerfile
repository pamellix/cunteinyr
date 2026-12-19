# На флешке BUILDER указывает на Maven с готовыми зависимостями.
ARG BUILDER=maven:3.9-eclipse-temurin-21
FROM ${BUILDER} AS build
WORKDIR /build
ARG SERVICE
COPY pom.xml .
COPY catalog/pom.xml catalog/
COPY recommendations/pom.xml recommendations/
COPY ${SERVICE}/src ${SERVICE}/src
# Docker сохраняет библиотеки Maven между сборками.
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -ntp -pl ${SERVICE} package

FROM eclipse-temurin:21-jre-alpine
ARG SERVICE
COPY --from=build /build/${SERVICE}/target/*.jar /app.jar
USER 10001
HEALTHCHECK --interval=5s --retries=12 CMD wget -qO- http://127.0.0.1:8080/actuator/health
ENTRYPOINT ["java", "-jar", "/app.jar"]
