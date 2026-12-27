FROM node:24-alpine AS ui
WORKDIR /ui
COPY ui/package*.json ./
RUN npm ci
COPY ui/ ./
RUN npm run build

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
COPY --from=ui /ui/dist ./ui/dist
RUN mvn -B package -DskipTests \
    && cp /root/.m2/repository/org/postgresql/postgresql/42.7.4/postgresql-42.7.4.jar /tmp/postgresql.jar \
    && echo '188976721ead8e8627eb6d8389d500dccc0c9bebd885268a3047180274a6031e  /tmp/postgresql.jar' | sha256sum -c -

FROM quay.io/wildfly/wildfly:42.0.1.Final-jdk21
COPY --from=build --chown=jboss /tmp/postgresql.jar /tmp/postgresql.jar
RUN printf '%s\n' 'embed-server' \
  'module add --name=org.postgresql --resources=/tmp/postgresql.jar --dependencies=javax.api,jakarta.transaction.api' \
  '/subsystem=datasources/jdbc-driver=postgresql:add(driver-name=postgresql,driver-module-name=org.postgresql)' \
  'data-source add --name=MedicareDS --jndi-name=java:jboss/datasources/MedicareDS --driver-name=postgresql --connection-url=jdbc:postgresql://postgres:5432/core_db --user-name=${env.POSTGRES_USER:medicare} --password=${env.POSTGRES_PASSWORD:change_me}' \
  '/subsystem=undertow/application-security-domain=other:write-attribute(name=integrated-jaspi,value=false)' \
  '/subsystem=undertow:write-attribute(name=statistics-enabled,value=true)' \
  '/subsystem=logging/json-formatter=json:add' \
  '/subsystem=logging/console-handler=CONSOLE:write-attribute(name=named-formatter,value=json)' \
  '/subsystem=undertow/server=default-server/http-listener=default:write-attribute(name=record-request-start-time,value=true)' \
  '/subsystem=metrics:write-attribute(name=security-enabled,value=false)' \
  '/subsystem=metrics:write-attribute(name=exposed-subsystems,value=["*"])' \
  '/subsystem=metrics:write-attribute(name=prefix,value=wildfly)' \
  '/subsystem=health:write-attribute(name=security-enabled,value=false)' \
  '/extension=org.wildfly.extension.messaging-activemq:add' \
  '/subsystem=messaging-activemq:add' \
  '/socket-binding-group=standard-sockets/remote-destination-outbound-socket-binding=artemis:add(host=${env.ARTEMIS_HOST:artemis},port=61616)' \
  '/subsystem=messaging-activemq/remote-connector=artemis:add(socket-binding=artemis)' \
  '/subsystem=messaging-activemq/pooled-connection-factory=medicare:add(entries=["java:/jms/MedicareCF"],connectors=[artemis],user="${env.ARTEMIS_USER:medicare}",password="${env.ARTEMIS_PASSWORD:change_me}",transaction=xa,enable-amq1-prefix=false)' \
  '/subsystem=messaging-activemq/external-jms-queue=lab.demandes:add(entries=["java:/jms/queue/lab.demandes"],enable-amq1-prefix=false)' \
  '/subsystem=messaging-activemq/external-jms-queue=lab.resultats:add(entries=["java:/jms/queue/lab.resultats"],enable-amq1-prefix=false)' \
  '/subsystem=ejb3:write-attribute(name=default-resource-adapter-name,value=medicare)' \
  '/subsystem=messaging-activemq/external-jms-topic=evenements:add(entries=["java:/jms/topic/evenements"],enable-amq1-prefix=false)' \
  'stop-embedded-server' > /tmp/setup.cli \
  && /opt/jboss/wildfly/bin/jboss-cli.sh --file=/tmp/setup.cli \
  && rm -rf /opt/jboss/wildfly/standalone/configuration/standalone_xml_history /opt/jboss/wildfly/bin/client
RUN mkdir -p /opt/jboss/uploads
COPY --from=build /app/target/medicare.war /opt/jboss/wildfly/standalone/deployments/
USER jboss
CMD ["/opt/jboss/wildfly/bin/standalone.sh", "-b", "0.0.0.0", "-bmanagement", "0.0.0.0"]
