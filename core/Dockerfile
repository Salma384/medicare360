FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B package -DskipTests

FROM quay.io/wildfly/wildfly:42.0.1.Final-jdk21
ADD --chown=jboss https://repo1.maven.org/maven2/org/postgresql/postgresql/42.7.4/postgresql-42.7.4.jar /tmp/postgresql.jar
RUN printf '%s\n' 'embed-server' \
  'module add --name=org.postgresql --resources=/tmp/postgresql.jar --dependencies=javax.api,jakarta.transaction.api' \
  '/subsystem=datasources/jdbc-driver=postgresql:add(driver-name=postgresql,driver-module-name=org.postgresql)' \
  'data-source add --name=MedicareDS --jndi-name=java:jboss/datasources/MedicareDS --driver-name=postgresql --connection-url=jdbc:postgresql://postgres:5432/core_db --user-name=${env.POSTGRES_USER:medicare} --password=${env.POSTGRES_PASSWORD:change_me}' \
  '/subsystem=undertow/application-security-domain=other:write-attribute(name=integrated-jaspi,value=false)' \
  'stop-embedded-server' > /tmp/setup.cli \
  && /opt/jboss/wildfly/bin/jboss-cli.sh --file=/tmp/setup.cli \
  && rm -rf /opt/jboss/wildfly/standalone/configuration/standalone_xml_history /opt/jboss/wildfly/bin/client
COPY --from=build /app/target/medicare.war /opt/jboss/wildfly/standalone/deployments/
USER jboss
