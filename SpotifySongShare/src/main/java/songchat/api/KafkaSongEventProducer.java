package songchat.api;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Publishes SongActivityEvent messages to Apache Kafka when a broker is reachable,
 * and seamlessly passes through to local consumers when no broker is running.
 */
public class KafkaSongEventProducer implements SongEventPublisher {
    public static final String DEFAULT_TOPIC = "songchat.activity.events";
    public static final String DEFAULT_BOOTSTRAP_SERVERS = "localhost:9092";

    private final String topic;
    private final String bootstrapServers;
    private final boolean liveBrokerEnabled;
    private final SongEventSerializer serializer;
    private final List<SongActivityEvent> publishedEvents = new ArrayList<>();
    private final List<KafkaSongEventConsumer> attachedConsumers = new ArrayList<>();

    public KafkaSongEventProducer() {
        this(DEFAULT_TOPIC, DEFAULT_BOOTSTRAP_SERVERS, true);
    }

    public KafkaSongEventProducer(String topic, String bootstrapServers) {
        this(topic, bootstrapServers, true);
    }

    public KafkaSongEventProducer(String topic, String bootstrapServers, boolean liveBrokerEnabled) {
        if (topic == null || topic.isBlank()) {
            throw new IllegalArgumentException("Kafka topic cannot be null or blank.");
        }
        this.topic = topic.trim();
        this.bootstrapServers = (bootstrapServers == null || bootstrapServers.isBlank())
                ? DEFAULT_BOOTSTRAP_SERVERS
                : bootstrapServers.trim();
        this.liveBrokerEnabled = liveBrokerEnabled;
        this.serializer = new SongEventSerializer();
    }

    public String getTopic() {
        return topic;
    }

    public String getBootstrapServers() {
        return bootstrapServers;
    }

    public boolean isBrokerReachable() {
        if (!liveBrokerEnabled) {
            return false;
        }
        String[] parts = bootstrapServers.split(",");
        String firstHostPort = parts[0].trim();
        int colonIndex = firstHostPort.lastIndexOf(':');
        String host = (colonIndex > 0) ? firstHostPort.substring(0, colonIndex) : firstHostPort;
        int port = 9092;
        if (colonIndex > 0) {
            try {
                port = Integer.parseInt(firstHostPort.substring(colonIndex + 1).trim());
            } catch (NumberFormatException ignored) {
                port = 9092;
            }
        }

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 200);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    public Properties buildKafkaProducerProperties() {
        Properties props = new Properties();
        props.put("bootstrap.servers", bootstrapServers);
        props.put("key.serializer", "org.apache.kafka.common.serialization.StringSerializer");
        props.put("value.serializer", "org.apache.kafka.common.serialization.StringSerializer");
        props.put("acks", "all");
        props.put("max.block.ms", "1000");
        props.put("request.timeout.ms", "1000");
        props.put("delivery.timeout.ms", "2000");
        return props;
    }

    public void attachLocalConsumer(KafkaSongEventConsumer consumer) {
        if (consumer != null && !attachedConsumers.contains(consumer)) {
            attachedConsumers.add(consumer);
        }
    }

    @Override
    public void publish(SongActivityEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("Event cannot be null.");
        }
        publishedEvents.add(event);
        String encodedPayload = serializer.serialize(event);

        // Pass directly to attached local consumers if live broker is off or unreachable
        if (!isBrokerReachable() || !trySendToLiveKafkaBroker(encodedPayload)) {
            for (KafkaSongEventConsumer consumer : attachedConsumers) {
                consumer.receiveSerializedEvent(encodedPayload);
            }
        }
    }

    public List<SongActivityEvent> getPublishedEvents() {
        return Collections.unmodifiableList(publishedEvents);
    }

    private boolean trySendToLiveKafkaBroker(String serializedEvent) {
        Object kafkaProducer = null;
        try {
            Class<?> producerClass = Class.forName("org.apache.kafka.clients.producer.KafkaProducer");
            Class<?> recordClass = Class.forName("org.apache.kafka.clients.producer.ProducerRecord");

            kafkaProducer = producerClass.getConstructor(Properties.class).newInstance(buildKafkaProducerProperties());
            Object record = recordClass
                    .getConstructor(String.class, Object.class, Object.class)
                    .newInstance(topic, Integer.toString(serializedEvent.hashCode()), serializedEvent);

            var sendMethod = producerClass.getMethod("send", recordClass);
            Future<?> future = (Future<?>) sendMethod.invoke(kafkaProducer, record);
            future.get(1000, TimeUnit.MILLISECONDS);
            return true;
        } catch (Exception ignored) {
            return false;
        } finally {
            if (kafkaProducer != null) {
                try {
                    kafkaProducer.getClass()
                            .getMethod("close", Duration.class)
                            .invoke(kafkaProducer, Duration.ofMillis(300));
                } catch (Exception ignoredClose) {
                    // Best-effort cleanup
                }
            }
        }
    }
}