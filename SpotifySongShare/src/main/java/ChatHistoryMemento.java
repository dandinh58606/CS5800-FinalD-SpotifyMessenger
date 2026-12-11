import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChatHistoryMemento {
    private final List<SongMessage> savedMessages;
    private final String lastSentMessageId;
    private final Instant snapshotTime;

    public ChatHistoryMemento(List<SongMessage> messages, String lastSentMessageId) {
        List<SongMessage> copy = new ArrayList<>();
        for (SongMessage msg : messages) {
            copy.add(msg.copy());
        }
        this.savedMessages = Collections.unmodifiableList(copy);
        this.lastSentMessageId = lastSentMessageId;
        this.snapshotTime = Instant.now();
    }

    public List<SongMessage> getSavedMessages() {
        return savedMessages;
    }

    public String getLastSentMessageId() {
        return lastSentMessageId;
    }

    public Instant getSnapshotTime() {
        return snapshotTime;
    }
}