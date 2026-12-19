ARG BUILDER=maven:3.9-eclipse-temurin-21
FROM ${BUILDER} AS dependencies
WORKDIR /build
COPY pom.xml .
COPY catalog/pom.xml catalog/
COPY recommendations/pom.xml recommendations/
RUN mvn -B -ntp -Dmaven.repo.local=/deps test

FROM dependencies AS build
ARG SERVICE
COPY ${SERVICE}/src ${SERVICE}/src
RUN mvn -B -ntp -Dmaven.repo.local=/deps -pl ${SERVICE} package && cp ${SERVICE}/target/*.jar /app.jar

FROM maven:3.9-eclipse-temurin-21 AS offline
COPY --from=build /deps /deps

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app.jar .
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-Xmx192m", "-jar", "app.jar"]
