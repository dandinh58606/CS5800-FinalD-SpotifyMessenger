package songchat.catalog;

import java.util.Objects;

/**
 * Immutable representation of a Spotify song track used across chat messages and recommendations.
 */
public final class SongTrack {
    private final String trackId;
    private final String title;
    private final String artist;
    private final String genre;
    private final int durationSeconds;

    public SongTrack(String trackId, String title, String artist, String genre, int durationSeconds) {
        if (trackId == null || trackId.isBlank()) {
            throw new IllegalArgumentException("Track ID cannot be null or blank.");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Track title cannot be null or blank.");
        }
        this.trackId = trackId.trim();
        this.title = title.trim();
        this.artist = (artist == null || artist.isBlank()) ? "Unknown Artist" : artist.trim();
        this.genre = (genre == null || genre.isBlank()) ? "General" : genre.trim();
        this.durationSeconds = Math.max(0, durationSeconds);
    }

    public String getTrackId() {
        return trackId;
    }

    public String getTitle() {
        return title;
    }

    public String getArtist() {
        return artist;
    }

    public String getGenre() {
        return genre;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public String formatTrackLabel() {
        int minutes = durationSeconds / 60;
        int seconds = durationSeconds % 60;
        return String.format("\"%s\" by %s [%s, %d:%02d]", title, artist, genre, minutes, seconds);
    }

    @Override
    public String toString() {
        return formatTrackLabel();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof SongTrack that)) return false;
        return Objects.equals(trackId, that.trackId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(trackId);
    }
}