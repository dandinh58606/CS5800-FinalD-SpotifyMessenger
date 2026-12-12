import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import songchat.catalog.CachedMusicCatalog;
import songchat.catalog.SongTrack;
import songchat.catalog.SpotifyCatalogClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SongCatalogAndCachingTest {

    private SpotifyCatalogClient catalogClient;
    private CachedMusicCatalog cachedCatalog;

    @BeforeEach
    void setUp() {
        catalogClient = new SpotifyCatalogClient("", "");
        cachedCatalog = new CachedMusicCatalog(catalogClient);
    }

    @Test
    void findsTrackByIdAndServesSubsequentLookupFromCache() {
        SongTrack firstLookup = cachedCatalog.findTrackById("sp-001");
        assertNotNull(firstLookup);
        assertEquals("Midnight City", firstLookup.getTitle());
        assertEquals(1, catalogClient.getApiRequestCount());
        assertEquals(0, cachedCatalog.getCacheHits());

        SongTrack secondLookup = cachedCatalog.findTrackById("sp-001");
        assertSame(firstLookup, secondLookup);
        assertEquals(1, catalogClient.getApiRequestCount());
        assertEquals(1, cachedCatalog.getCacheHits());
    }

    @Test
    void searchQueryPopulatesCacheForDirectTrackIdLookups() {
        List<SongTrack> matches = cachedCatalog.searchTracks("Daft Punk");
        assertEquals(2, matches.size());
        assertEquals(1, catalogClient.getApiRequestCount());

        SongTrack track = cachedCatalog.findTrackById("sp-004");
        assertNotNull(track);
        assertEquals("Veridis Quo", track.getTitle());
        assertEquals(1, catalogClient.getApiRequestCount());
        assertEquals(1, cachedCatalog.getCacheHits());
    }

    @Test
    void returnsFeaturedTracksAndHandlesBlankQueriesGracefully() {
        List<SongTrack> featured = cachedCatalog.getFeaturedTracks();
        assertFalse(featured.isEmpty());

        assertTrue(cachedCatalog.searchTracks("   ").isEmpty());
        assertNull(cachedCatalog.findTrackById("   "));
    }
}