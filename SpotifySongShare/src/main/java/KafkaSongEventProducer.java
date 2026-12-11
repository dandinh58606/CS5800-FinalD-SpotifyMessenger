import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class KafkaSongEventProducer implements SongChatEventPublisher {
    public static final String DEFAULT_TOPIC = "song-chat-events";

    private final String topic;
    private final boolean liveKafkaEnabled;
    private final KafkaProducer<String, String> producer;
    private final List<SongChatEvent> publishedEvents = new CopyOnWriteArrayList<>();
    private final List<Consumer<SongChatEvent>> localSubscribers = new CopyOnWriteArrayList<>();

    public KafkaSongEventProducer(String bootstrapServers, String topic) {
        this.topic = (topic == null || topic.isBlank()) ? DEFAULT_TOPIC : topic.trim();
        if (bootstrapServers != null && !bootstrapServers.isBlank()) {
            this.liveKafkaEnabled = true;
            Properties props = new Properties();
            props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers.trim());
            props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
            props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
            props.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, 2000);
            this.producer = new KafkaProducer<>(props);
        } else {
            this.liveKafkaEnabled = false;
            this.producer = null;
        }
    }

    public static KafkaSongEventProducer inMemoryFallback() {
        return new KafkaSongEventProducer("", DEFAULT_TOPIC);
    }

    @Override
    public void subscribe(Consumer<SongChatEvent> subscriber) {
        if (subscriber != null) {
            localSubscribers.add(subscriber);
        }
    }

    @Override
    public void publish(SongChatEvent event) {
        if (event == null) {
            return;
        }
        publishedEvents.add(event);

        if (liveKafkaEnabled && producer != null) {
            try {
                producer.send(new ProducerRecord<>(topic, event.getSenderUsername(), event.serialize())).get();
            } catch (Exception ignored) {
                // Fall through to local subscriber dispatch if Kafka broker is offline
            }
        }

        for (Consumer<SongChatEvent> subscriber : localSubscribers) {
            subscriber.accept(event);
        }
    }

    @Override
    public List<SongChatEvent> getPublishedEvents() {
        return new ArrayList<>(publishedEvents);
    }

    public boolean isLiveKafkaEnabled() {
        return liveKafkaEnabled;
    }

    @Override
    public void close() {
        if (producer != null) {
            producer.close();
        }
    }
}