package songchat.api;

/**
 * Serializes and deserializes SongActivityEvent objects into compact transport lines.
 */
public class SongEventSerializer {
    private static final String DELIMITER = "|";

    public String serialize(SongActivityEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("Event cannot be null.");
        }
        return String.join(
                DELIMITER,
                sanitize(event.getEventType()),
                sanitize(event.getActorUsername()),
                sanitize(event.getTargetUsername()),
                sanitize(event.getTrackId()),
                sanitize(event.getTrackTitle()),
                sanitize(event.getDetail())
        );
    }

    public SongActivityEvent deserialize(String rawPayload) {
        if (rawPayload == null || rawPayload.isBlank()) {
            throw new IllegalArgumentException("Payload cannot be null or blank.");
        }
        String[] parts = rawPayload.split("\\|", -1);
        String eventType = parts.length > 0 ? parts[0] : "UNKNOWN";
        String actor = parts.length > 1 ? parts[1] : "";
        String target = parts.length > 2 ? parts[2] : "";
        String trackId = parts.length > 3 ? parts[3] : "";
        String trackTitle = parts.length > 4 ? parts[4] : "";
        String detail = parts.length > 5 ? parts[5] : "";
        return new SongActivityEvent(eventType, actor, target, trackId, trackTitle, detail);
    }

    private String sanitize(String value) {
        return (value == null) ? "" : value.replace(DELIMITER, "/");
    }
}