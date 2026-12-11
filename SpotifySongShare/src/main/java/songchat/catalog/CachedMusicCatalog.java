package songchat.catalog;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Caching proxy around MusicCatalogService that stores looked-up tracks in memory
 * and guards callers during simulated or real API outages.
 */
public class CachedMusicCatalog implements MusicCatalogService {
    private final MusicCatalogService underlyingCatalog;
    private final Map<String, SongTrack> cachedTracksById = new HashMap<>();
    private final Map<String, List<SongTrack>> cachedSearchesByQuery = new HashMap<>();
    private boolean outageSimulated = false;
    private int cacheHits = 0;
    private int cacheMisses = 0;

    public CachedMusicCatalog(MusicCatalogService underlyingCatalog) {
        if (underlyingCatalog == null) {
            throw new IllegalArgumentException("Underlying MusicCatalogService cannot be null.");
        }
        this.underlyingCatalog = underlyingCatalog;
    }

    public void setOutageSimulated(boolean outageSimulated) {
        this.outageSimulated = outageSimulated;
    }

    public int getCacheHits() {
        return cacheHits;
    }

    public int getCacheMisses() {
        return cacheMisses;
    }

    @Override
    public SongTrack findTrackById(String trackId) {
        if (trackId == null || trackId.isBlank()) {
            return null;
        }
        String normalizedId = trackId.trim().toLowerCase();
        if (cachedTracksById.containsKey(normalizedId)) {
            cacheHits++;
            return cachedTracksById.get(normalizedId);
        }

        cacheMisses++;
        ensureCatalogAvailable();

        SongTrack track = underlyingCatalog.findTrackById(trackId);
        if (track != null) {
            cachedTracksById.put(normalizedId, track);
        }
        return track;
    }

    @Override
    public List<SongTrack> searchTracks(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        String normalizedQuery = query.trim().toLowerCase();
        if (cachedSearchesByQuery.containsKey(normalizedQuery)) {
            cacheHits++;
            return cachedSearchesByQuery.get(normalizedQuery);
        }

        cacheMisses++;
        ensureCatalogAvailable();

        List<SongTrack> matches = underlyingCatalog.searchTracks(query);
        for (SongTrack track : matches) {
            cachedTracksById.put(track.getTrackId().toLowerCase(), track);
        }
        cachedSearchesByQuery.put(normalizedQuery, matches);
        return matches;
    }

    @Override
    public List<SongTrack> getFeaturedTracks() {
        ensureCatalogAvailable();
        List<SongTrack> featured = underlyingCatalog.getFeaturedTracks();
        for (SongTrack track : featured) {
            cachedTracksById.putIfAbsent(track.getTrackId().toLowerCase(), track);
        }
        return featured;
    }

    private void ensureCatalogAvailable() {
        if (outageSimulated) {
            throw new IllegalStateException("Spotify catalog is temporarily unavailable.");
        }
    }
}