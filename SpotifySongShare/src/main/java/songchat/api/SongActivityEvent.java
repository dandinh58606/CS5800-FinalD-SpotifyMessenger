package songchat.api;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable event record published when a song is shared, unsent, or recommended.
 */
public final class SongActivityEvent {
    private final String eventType;
    private final String actorUsername;
    private final String targetUsername;
    private final String trackId;
    private final String trackTitle;
    private final String detail;
    private final Instant occurredAt;

    public SongActivityEvent(
            String eventType,
            String actorUsername,
            String targetUsername,
            String trackId,
            String trackTitle,
            String detail
    ) {
        if (eventType == null || eventType.isBlank()) {
            throw new IllegalArgumentException("Event type cannot be null or blank.");
        }
        this.eventType = eventType.trim().toUpperCase();
        this.actorUsername = (actorUsername == null) ? "" : actorUsername.trim();
        this.targetUsername = (targetUsername == null) ? "" : targetUsername.trim();
        this.trackId = (trackId == null) ? "" : trackId.trim();
        this.trackTitle = (trackTitle == null) ? "" : trackTitle.trim();
        this.detail = (detail == null) ? "" : detail.trim();
        this.occurredAt = Instant.now();
    }

    public String getEventType() {
        return eventType;
    }

    public String getActorUsername() {
        return actorUsername;
    }

    public String getTargetUsername() {
        return targetUsername;
    }

    public String getTrackId() {
        return trackId;
    }

    public String getTrackTitle() {
        return trackTitle;
    }

    public String getDetail() {
        return detail;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof SongActivityEvent that)) return false;
        return Objects.equals(eventType, that.eventType)
                && Objects.equals(actorUsername, that.actorUsername)
                && Objects.equals(targetUsername, that.targetUsername)
                && Objects.equals(trackId, that.trackId)
                && Objects.equals(trackTitle, that.trackTitle)
                && Objects.equals(detail, that.detail);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventType, actorUsername, targetUsername, trackId, trackTitle, detail);
    }
}