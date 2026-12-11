import java.util.Objects;

public class SongTrack {
    private final String trackId;
    private final String title;
    private final String artist;
    private final String album;
    private final String genre;
    private final int durationMs;
    private final String spotifyUri;

    public SongTrack(
            String trackId,
            String title,
            String artist,
            String album,
            String genre,
            int durationMs,
            String spotifyUri
    ) {
        if (trackId == null || trackId.isBlank()) {
            throw new IllegalArgumentException("Track ID cannot be null or blank.");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title cannot be null or blank.");
        }
        if (artist == null || artist.isBlank()) {
            throw new IllegalArgumentException("Artist cannot be null or blank.");
        }
        this.trackId = trackId.trim();
        this.title = title.trim();
        this.artist = artist.trim();
        this.album = (album == null || album.isBlank()) ? "Single" : album.trim();
        this.genre = (genre == null || genre.isBlank()) ? "General" : genre.trim();
        this.durationMs = Math.max(0, durationMs);
        this.spotifyUri = (spotifyUri == null || spotifyUri.isBlank())
                ? "spotify:track:" + this.trackId
                : spotifyUri.trim();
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

    public String getAlbum() {
        return album;
    }

    public String getGenre() {
        return genre;
    }

    public int getDurationMs() {
        return durationMs;
    }

    public String getSpotifyUri() {
        return spotifyUri;
    }

    public String toDisplayString() {
        int totalSeconds = durationMs / 1000;
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format("\"%s\" by %s [%s | %s | %d:%02d]",
                title, artist, album, genre, minutes, seconds);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SongTrack other)) return false;
        return trackId.equals(other.trackId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(trackId);
    }
}
