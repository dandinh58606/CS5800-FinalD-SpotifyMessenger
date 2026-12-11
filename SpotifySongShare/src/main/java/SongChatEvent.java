import java.time.Instant;
import java.util.List;

public class SongChatEvent {
    public enum EventType {
        SONG_SHARED,
        SONG_UNSENT,
        USER_BLOCKED
    }

    private final EventType eventType;
    private final String senderUsername;
    private final List<String> recipientUsernames;
    private final String trackId;
    private final String songTitle;
    private final String caption;
    private final Instant timestamp;

    public SongChatEvent(
            EventType eventType,
            String senderUsername,
            List<String> recipientUsernames,
            String trackId,
            String songTitle,
            String caption
    ) {
        this.eventType = eventType;
        this.senderUsername = senderUsername;
        this.recipientUsernames = (recipientUsernames == null) ? List.of() : List.copyOf(recipientUsernames);
        this.trackId = (trackId == null) ? "" : trackId;
        this.songTitle = (songTitle == null) ? "" : songTitle;
        this.caption = (caption == null) ? "" : caption;
        this.timestamp = Instant.now();
    }

    public EventType getEventType() {
        return eventType;
    }

    public String getSenderUsername() {
        return senderUsername;
    }

    public List<String> getRecipientUsernames() {
        return recipientUsernames;
    }

    public String getTrackId() {
        return trackId;
    }

    public String getSongTitle() {
        return songTitle;
    }

    public String getCaption() {
        return caption;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public String serialize() {
        return String.join("|",
                eventType.name(),
                senderUsername,
                String.join(",", recipientUsernames),
                trackId,
                songTitle.replace("|", "/"),
                caption.replace("|", "/")
        );
    }

    public static SongChatEvent deserialize(String payload) {
        String[] parts = payload.split("\\|", -1);
        EventType type = EventType.valueOf(parts[0]);
        String sender = parts[1];
        List<String> recipients = parts[2].isBlank() ? List.of() : List.of(parts[2].split(","));
        String trackId = parts.length > 3 ? parts[3] : "";
        String title = parts.length > 4 ? parts[4] : "";
        String caption = parts.length > 5 ? parts[5] : "";
        return new SongChatEvent(type, sender, recipients, trackId, title, caption);
    }
}