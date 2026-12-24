FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B package -DskipTests

FROM quay.io/wildfly/wildfly:34.0.1.Final-jdk21
RUN printf '%s\n' 'embed-server' \
  '/subsystem=undertow/application-security-domain=other:write-attribute(name=integrated-jaspi,value=false)' \
  'stop-embedded-server' > /tmp/security.cli \
  && /opt/jboss/wildfly/bin/jboss-cli.sh --file=/tmp/security.cli \
  && rm -rf /opt/jboss/wildfly/standalone/configuration/standalone_xml_history
COPY --from=build /app/target/medicare.war /opt/jboss/wildfly/standalone/deployments/
USER jboss
