import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class KafkaSongEventConsumer implements AutoCloseable {
    private final boolean liveKafkaEnabled;
    private final KafkaConsumer<String, String> consumer;
    private final List<SongChatEvent> consumedEvents = new CopyOnWriteArrayList<>();
    private final List<Consumer<SongChatEvent>> handlers = new CopyOnWriteArrayList<>();

    public KafkaSongEventConsumer(String bootstrapServers, String topic) {
        String resolvedTopic = (topic == null || topic.isBlank())
                ? KafkaSongEventProducer.DEFAULT_TOPIC
                : topic.trim();

        if (bootstrapServers != null && !bootstrapServers.isBlank()) {
            this.liveKafkaEnabled = true;
            Properties props = new Properties();
            props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers.trim());
            props.put(ConsumerConfig.GROUP_ID_CONFIG, "song-chat-group-" + UUID.randomUUID());
            props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
            props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
            props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
            this.consumer = new KafkaConsumer<>(props);
            this.consumer.subscribe(Collections.singletonList(resolvedTopic));
        } else {
            this.liveKafkaEnabled = false;
            this.consumer = null;
        }
    }

    public static KafkaSongEventConsumer inMemoryConsumer() {
        return new KafkaSongEventConsumer("", KafkaSongEventProducer.DEFAULT_TOPIC);
    }

    public void addHandler(Consumer<SongChatEvent> handler) {
        if (handler != null) {
            handlers.add(handler);
        }
    }

    public void onEventReceived(SongChatEvent event) {
        if (event == null) {
            return;
        }
        consumedEvents.add(event);
        for (Consumer<SongChatEvent> handler : handlers) {
            handler.accept(event);
        }
    }

    public void pollOnce() {
        if (!liveKafkaEnabled || consumer == null) {
            return;
        }
        ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(250));
        for (ConsumerRecord<String, String> record : records) {
            SongChatEvent event = SongChatEvent.deserialize(record.value());
            onEventReceived(event);
        }
    }

    public List<SongChatEvent> getConsumedEvents() {
        return new ArrayList<>(consumedEvents);
    }

    @Override
    public void close() {
        if (consumer != null) {
            consumer.close();
        }
    }
}