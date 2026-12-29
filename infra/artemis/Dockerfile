# Artemis avec l'agent JMX de Prometheus : expose la taille des files (D-13)
FROM apache/activemq-artemis:2.37.0-alpine
ADD --chmod=644 https://repo1.maven.org/maven2/io/prometheus/jmx/jmx_prometheus_javaagent/1.0.1/jmx_prometheus_javaagent-1.0.1.jar /opt/jmx-agent.jar
COPY --chmod=644 jmx.yml /opt/jmx.yml
ENV JAVA_ARGS_APPEND="-javaagent:/opt/jmx-agent.jar=9404:/opt/jmx.yml"
