import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CachingSongProxy implements SongCatalogClient {
    private final SongCatalogClient realCatalog;
    private final Map<String, SongTrack> trackCache = new LinkedHashMap<>();
    private boolean enabled = true;
    private int cacheHits = 0;
    private int cacheMisses = 0;

    public CachingSongProxy(SongCatalogClient realCatalog) {
        if (realCatalog == null) {
            throw new IllegalArgumentException("Real SongCatalogClient cannot be null.");
        }
        this.realCatalog = realCatalog;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public boolean isAvailable() {
        return enabled && realCatalog.isAvailable();
    }

    @Override
    public SongTrack searchTrackById(String trackId) {
        ensureProxyAvailable();
        if (trackId == null || trackId.isBlank()) {
            throw new IllegalArgumentException("Track ID cannot be null or blank.");
        }

        String normalizedId = trackId.trim();
        if (trackCache.containsKey(normalizedId)) {
            cacheHits++;
            return trackCache.get(normalizedId);
        }

        cacheMisses++;
        SongTrack fetched = realCatalog.searchTrackById(normalizedId);
        if (fetched != null) {
            trackCache.put(fetched.getTrackId(), fetched);
        }
        return fetched;
    }

    @Override
    public List<SongTrack> searchTracksByQuery(String query) {
        ensureProxyAvailable();
        if (query == null || query.isBlank()) {
            return List.of();
        }

        String normalizedQuery = query.trim().toLowerCase();
        List<SongTrack> cachedMatches = findMatchesInCache(normalizedQuery);
        if (!cachedMatches.isEmpty()) {
            cacheHits++;
            return cachedMatches;
        }

        cacheMisses++;
        List<SongTrack> fetchedTracks = realCatalog.searchTracksByQuery(query);
        for (SongTrack track : fetchedTracks) {
            if (track != null) {
                trackCache.put(track.getTrackId(), track);
            }
        }
        return fetchedTracks;
    }

    @Override
    public List<SongTrack> getCatalogTracks() {
        ensureProxyAvailable();
        List<SongTrack> catalog = realCatalog.getCatalogTracks();
        for (SongTrack track : catalog) {
            if (track != null) {
                trackCache.putIfAbsent(track.getTrackId(), track);
            }
        }
        return new ArrayList<>(trackCache.values());
    }

    public int getCacheHits() {
        return cacheHits;
    }

    public int getCacheMisses() {
        return cacheMisses;
    }

    public int getCachedTrackCount() {
        return trackCache.size();
    }

    @SuppressWarnings("unused")
    private void refreshCache() {
        trackCache.clear();
        cacheHits = 0;
        cacheMisses = 0;
    }

    private List<SongTrack> findMatchesInCache(String normalizedQuery) {
        List<SongTrack> matches = new ArrayList<>();
        for (SongTrack track : trackCache.values()) {
            if (track.getTitle().toLowerCase().contains(normalizedQuery)
                    || track.getArtist().toLowerCase().contains(normalizedQuery)
                    || track.getGenre().toLowerCase().contains(normalizedQuery)) {
                matches.add(track);
            }
        }
        return matches;
    }

    private void ensureProxyAvailable() {
        if (!enabled || !realCatalog.isAvailable()) {
            throw new IllegalStateException("Song catalog service is currently unavailable or offline. Please try again later.");
        }
    }
}
