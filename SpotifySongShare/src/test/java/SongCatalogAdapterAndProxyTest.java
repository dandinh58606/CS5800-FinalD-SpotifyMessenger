import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class SongCatalogAdapterAndProxyTest {

    private SpotifyApiAdapter adapter;
    private CachingSongProxy proxy;

    @BeforeEach
    void setUp() {
        adapter = new SpotifyApiAdapter("", ""); // Uses deterministic fallback catalog when credentials are blank
        proxy = new CachingSongProxy(adapter);
    }

    @Test
    void searchesTrackByIdAndCachesOnSubsequentLookups() {
        SongTrack firstCall = proxy.searchTrackById("sp-001");
        assertNotNull(firstCall);
        assertEquals("Midnight City", firstCall.getTitle());
        assertEquals(1, proxy.getCacheMisses());
        assertEquals(0, proxy.getCacheHits());

        SongTrack secondCall = proxy.searchTrackById("sp-001");
        assertSame(firstCall, secondCall);
        assertEquals(1, proxy.getCacheMisses());
        assertEquals(1, proxy.getCacheHits());
    }

    @Test
    void searchQueryCachesIndividualTracksForLaterIdLookup() {
        List<SongTrack> daftPunkTracks = proxy.searchTracksByQuery("Daft Punk");
        assertEquals(2, daftPunkTracks.size());
        assertEquals(1, proxy.getCacheMisses());
        assertEquals(2, proxy.getCachedTrackCount());

        // Looking up one of those tracks by ID should now hit cache without calling adapter
        SongTrack veridisQuo = proxy.searchTrackById("sp-004");
        assertNotNull(veridisQuo);
        assertEquals("Veridis Quo", veridisQuo.getTitle());
        assertEquals(1, proxy.getCacheMisses());
        assertEquals(1, proxy.getCacheHits());
    }

    @Test
    void throwsWarningWhenProxyOrAdapterIsOffline() {
        proxy.setEnabled(false);
        IllegalStateException proxyDisabledEx = assertThrows(
                IllegalStateException.class,
                () -> proxy.searchTrackById("sp-001")
        );
        assertTrue(proxyDisabledEx.getMessage().contains("unavailable"));

        proxy.setEnabled(true);
        adapter.setAvailable(false);
        assertFalse(proxy.isAvailable());
        assertThrows(IllegalStateException.class, () -> proxy.searchTracksByQuery("Nights"));
    }
}
