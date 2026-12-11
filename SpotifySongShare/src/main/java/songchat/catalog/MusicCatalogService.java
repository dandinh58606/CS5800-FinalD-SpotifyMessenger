package songchat.catalog;

import java.util.List;

/**
 * Contract for looking up and searching songs in a music catalog.
 */
public interface MusicCatalogService {
    SongTrack findTrackById(String trackId);
    List<SongTrack> searchTracks(String query);
    List<SongTrack> getFeaturedTracks();
}