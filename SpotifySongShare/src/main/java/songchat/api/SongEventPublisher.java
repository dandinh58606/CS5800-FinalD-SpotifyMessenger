package songchat.api;

/**
 * Publishes domain SongActivityEvent messages to a streaming broker or local queue.
 */
public interface SongEventPublisher {
    void publish(SongActivityEvent event);
}