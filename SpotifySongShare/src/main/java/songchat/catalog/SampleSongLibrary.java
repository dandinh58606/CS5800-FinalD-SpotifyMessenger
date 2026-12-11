package songchat.catalog;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Built-in library of sample tracks used when live Spotify API credentials are not configured.
 */
public class SampleSongLibrary {
    private final Map<String, SongTrack> tracksById = new LinkedHashMap<>();

    public SampleSongLibrary() {
        addTrack(new SongTrack("sp-001", "Midnight City", "M83", "Synthpop", 243));
        addTrack(new SongTrack("sp-002", "Nights", "Frank Ocean", "R&B", 307));
        addTrack(new SongTrack("sp-003", "Blinding Lights", "The Weeknd", "Synthpop", 200));
        addTrack(new SongTrack("sp-004", "Veridis Quo", "Daft Punk", "Electronic", 345));
        addTrack(new SongTrack("sp-005", "Redbone", "Childish Gambino", "Funk", 326));
        addTrack(new SongTrack("sp-006", "Instant Crush", "Daft Punk", "Electronic", 337));
    }

    private void addTrack(SongTrack track) {
        tracksById.put(track.getTrackId().toLowerCase(), track);
    }

    public SongTrack findById(String trackId) {
        if (trackId == null || trackId.isBlank()) {
            return null;
        }
        return tracksById.get(trackId.trim().toLowerCase());
    }

    public List<SongTrack> search(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        String lowerQuery = query.trim().toLowerCase();
        List<SongTrack> matches = new ArrayList<>();
        for (SongTrack track : tracksById.values()) {
            boolean matchesTitle = track.getTitle().toLowerCase().contains(lowerQuery);
            boolean matchesArtist = track.getArtist().toLowerCase().contains(lowerQuery);
            boolean matchesGenre = track.getGenre().toLowerCase().contains(lowerQuery);
            if (matchesTitle || matchesArtist || matchesGenre) {
                matches.add(track);
            }
        }
        return matches;
    }

    public List<SongTrack> getAllTracks() {
        return new ArrayList<>(tracksById.values());
    }
}