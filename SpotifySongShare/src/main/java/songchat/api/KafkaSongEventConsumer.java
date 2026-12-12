package songchat.api;

import songchat.catalog.SongTrack;
import songchat.notifications.ActivityObserver;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

/**
 * Consumes SongActivityEvent messages from local queues or an Apache Kafka topic
 * and dispatches them to registered ActivityObserver listeners.
 */
public class KafkaSongEventConsumer {
    private final String topic;
    private final String bootstrapServers;
    private final String consumerGroupId;
    private final SongEventSerializer serializer;
    private final List<ActivityObserver> observers = new ArrayList<>();
    private final List<SongActivityEvent> receivedEvents = new ArrayList<>();

    public KafkaSongEventConsumer(String topic, String bootstrapServers, String consumerGroupId) {
        if (topic == null || topic.isBlank()) {
            throw new IllegalArgumentException("Kafka topic cannot be null or blank.");
        }
        this.topic = topic.trim();
        this.bootstrapServers = (bootstrapServers == null || bootstrapServers.isBlank())
                ? KafkaSongEventProducer.DEFAULT_BOOTSTRAP_SERVERS
                : bootstrapServers.trim();
        this.consumerGroupId = (consumerGroupId == null || consumerGroupId.isBlank())
                ? "songchat-consumer-group"
                : consumerGroupId.trim();
        this.serializer = new SongEventSerializer();
    }

    public String getTopic() {
        return topic;
    }

    public String getConsumerGroupId() {
        return consumerGroupId;
    }

    public Properties buildKafkaConsumerProperties() {
        Properties props = new Properties();
        props.put("bootstrap.servers", bootstrapServers);
        props.put("group.id", consumerGroupId);
        props.put("key.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
        props.put("value.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
        props.put("auto.offset.reset", "earliest");
        props.put("default.api.timeout.ms", "1500");
        props.put("request.timeout.ms", "1500");
        return props;
    }

    public void addObserver(ActivityObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void receiveSerializedEvent(String rawPayload) {
        SongActivityEvent event = serializer.deserialize(rawPayload);
        dispatchEvent(event);
    }

    public int pollFromBroker(Duration pollTimeout) {
        Duration effectiveTimeout = (pollTimeout == null || pollTimeout.isNegative())
                ? Duration.ofMillis(500)
                : pollTimeout;
        int consumedCount = 0;

        try {
            Class<?> consumerClass = Class.forName("org.apache.kafka.clients.consumer.KafkaConsumer");
            Object kafkaConsumer = consumerClass.getConstructor(Properties.class).newInstance(buildKafkaConsumerProperties());
            try {
                consumerClass.getMethod("subscribe", java.util.Collection.class)
                        .invoke(kafkaConsumer, List.of(topic));
                Object records = consumerClass.getMethod("poll", Duration.class)
                        .invoke(kafkaConsumer, effectiveTimeout);
                Iterable<?> iterable = (Iterable<?>) records;
                for (Object record : iterable) {
                    Object value = record.getClass().getMethod("value").invoke(record);
                    if (value instanceof String rawPayload && !rawPayload.isBlank()) {
                        receiveSerializedEvent(rawPayload);
                        consumedCount++;
                    }
                }
            } finally {
                consumerClass.getMethod("close", Duration.class)
                        .invoke(kafkaConsumer, Duration.ofMillis(500));
            }
        } catch (Exception ignored) {
            // Safe no-op when no broker is reachable or offline
        }
        return consumedCount;
    }

    public void dispatchEvent(SongActivityEvent event) {
        if (event == null) {
            return;
        }
        receivedEvents.add(event);

        SongTrack summaryTrack = new SongTrack(
                event.getTrackId().isBlank() ? "unknown-id" : event.getTrackId(),
                event.getTrackTitle().isBlank() ? "Untitled Track" : event.getTrackTitle(),
                "Spotify",
                "Stream",
                180
        );

        for (ActivityObserver observer : observers) {
            switch (event.getEventType()) {
                case "SONG_SHARED" -> observer.onSongShared(
                        event.getActorUsername(), event.getTargetUsername(), summaryTrack, event.getDetail()
                );
                case "SONG_RETRACTED" -> observer.onSongRetracted(
                        event.getActorUsername(), event.getTargetUsername(), summaryTrack
                );
                case "RECOMMENDATIONS_GENERATED" -> observer.onRecommendationsGenerated(
                        event.getTargetUsername(), event.getDetail(), List.of(summaryTrack)
                );
                default -> observer.onSystemAlert(event.getTargetUsername(), event.getDetail());
            }
        }
    }

    public List<SongActivityEvent> getReceivedEvents() {
        return Collections.unmodifiableList(receivedEvents);
    }
}