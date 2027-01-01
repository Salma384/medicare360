FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies -DincludeScope=runtime

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
COPY --from=build /app/target/dependency ./lib
RUN mkdir data && chown app:app data
USER app
EXPOSE 8085
ENTRYPOINT ["java", "-cp", "app.jar:lib/*", "ma.upf.medicare.mutuelle.MutuelleSoapApplication"]
