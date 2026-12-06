# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml pom.xml
COPY troviet-parent/pom.xml troviet-parent/pom.xml
COPY auth-service/pom.xml auth-service/pom.xml
COPY discovery-server/pom.xml discovery-server/pom.xml
COPY api-gateway/pom.xml api-gateway/pom.xml
COPY room-service/pom.xml room-service/pom.xml
COPY tenant-contract-service/pom.xml tenant-contract-service/pom.xml
COPY billing-service/pom.xml billing-service/pom.xml
COPY api-gateway/src api-gateway/src
RUN --mount=type=cache,target=/root/.m2/repository,sharing=locked \
    mvn -B -ntp -pl api-gateway -am package -DskipTests

FROM eclipse-temurin:21-jre-jammy AS runtime
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/application.jar"]

FROM runtime AS compose
COPY --from=build /workspace/api-gateway/target/*.jar /app/application.jar

FROM runtime AS image
COPY target/*.jar /app/application.jar
