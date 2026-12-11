import java.util.List;
import java.util.function.Consumer;

public interface SongChatEventPublisher extends AutoCloseable {
    void publish(SongChatEvent event);
    void subscribe(Consumer<SongChatEvent> subscriber);
    List<SongChatEvent> getPublishedEvents();

    @Override
    default void close() {
        // Default no-op for in-memory or lightweight publishers
    }
}