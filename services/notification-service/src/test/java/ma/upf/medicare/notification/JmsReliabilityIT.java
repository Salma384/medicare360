package ma.upf.medicare.notification;

import jakarta.jms.*;
import org.apache.activemq.artemis.jms.client.ActiveMQConnectionFactory;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class JmsReliabilityIT {

    @Test
    void durableSubscriptionsAndRedelivery() throws Exception {

        try (GenericContainer<?> broker =
                new GenericContainer<>("apache/activemq-artemis@sha256:1bce124d2324faeb1253e2db4bb68d64decf46412ecfd8d9ef46c08b1b4af5b4")
                    .withExposedPorts(61616)
                    .withEnv("ARTEMIS_USER", "medicare")
                    .withEnv("ARTEMIS_PASSWORD", "medicare")
                    .waitingFor(Wait.forListeningPort()
                        .withStartupTimeout(Duration.ofSeconds(60)))) {

            broker.start();

            String url = "tcp://" + broker.getHost()
                + ":" + broker.getMappedPort(61616);

            try (ActiveMQConnectionFactory factory =
                    new ActiveMQConnectionFactory(url);
                 JMSContext publisher = factory.createContext(
                    "medicare", "medicare", JMSContext.AUTO_ACKNOWLEDGE);
                 JMSContext billing = factory.createContext(
                    "medicare", "medicare", JMSContext.AUTO_ACKNOWLEDGE)) {

                Topic topic = publisher.createTopic("medicare.events");

                try (JMSContext notification = factory.createContext(
                        "medicare", "medicare", JMSContext.AUTO_ACKNOWLEDGE);
                     JMSConsumer billingConsumer =
                        billing.createSharedDurableConsumer(
                            topic, "billing-medicare-events")) {

                    try (JMSConsumer notificationConsumer =
                            notification.createSharedDurableConsumer(
                                topic, "notification-medicare-events")) {

                        publisher.createProducer()
                            .setDeliveryMode(DeliveryMode.PERSISTENT)
                            .send(topic, "EVENT-001");

                        assertThat(billingConsumer.receiveBody(
                            String.class, 10000)).isEqualTo("EVENT-001");

                        assertThat(notificationConsumer.receiveBody(
                            String.class, 10000)).isEqualTo("EVENT-001");
                    }

                    publisher.createProducer()
                        .setDeliveryMode(DeliveryMode.PERSISTENT)
                        .send(topic, "EVENT-OFFLINE");

                    assertThat(billingConsumer.receiveBody(
                        String.class, 10000)).isEqualTo("EVENT-OFFLINE");

                    try (JMSConsumer reconnected =
                            notification.createSharedDurableConsumer(
                                topic, "notification-medicare-events")) {

                        assertThat(reconnected.receiveBody(
                            String.class, 10000))
                            .isEqualTo("EVENT-OFFLINE");
                    }
                }

                Queue queue = publisher.createQueue("stock.alerts");

                publisher.createProducer()
                    .setDeliveryMode(DeliveryMode.PERSISTENT)
                    .send(queue, "STOCK-001");

                try (JMSContext transaction = factory.createContext(
                        "medicare", "medicare",
                        JMSContext.SESSION_TRANSACTED);
                     JMSConsumer consumer =
                        transaction.createConsumer(queue)) {

                    Message first = consumer.receive(10000);

                    assertThat(first).isNotNull();
                    assertThat(first.getBody(String.class))
                        .isEqualTo("STOCK-001");

                    transaction.rollback();

                    Message retried = consumer.receive(10000);

                    assertThat(retried).isNotNull();
                    assertThat(retried.getJMSRedelivered()).isTrue();
                    assertThat(retried.getBody(String.class))
                        .isEqualTo("STOCK-001");

                    transaction.commit();

                    Queue dlq = transaction.createQueue("DLQ");

                    publisher.createProducer()
                        .setDeliveryMode(DeliveryMode.PERSISTENT)
                        .send(queue, "STOCK-FAILED-001");

                    int attempts = 0;

                    for (int i = 0; i < 20; i++) {
                        Message failed = consumer.receive(2000);

                        if (failed == null) {
                            break;
                        }

                        assertThat(failed.getBody(String.class))
                            .isEqualTo("STOCK-FAILED-001");

                        attempts++;
                        transaction.rollback();
                    }

                    assertThat(attempts).isGreaterThan(1);

                    try (JMSConsumer deadLetters =
                            transaction.createConsumer(dlq)) {

                        Message dead = deadLetters.receive(10000);

                        assertThat(dead).isNotNull();
                        assertThat(dead.getBody(String.class))
                            .isEqualTo("STOCK-FAILED-001");

                        transaction.commit();
                    }
                }
            }
        }
    }
}
