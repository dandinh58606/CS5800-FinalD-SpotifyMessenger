import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import songchat.catalog.CachedMusicCatalog;
import songchat.catalog.SongTrack;
import songchat.catalog.SpotifyCatalogClient;
import songchat.messaging.MusicMember;
import songchat.messaging.SongChatHub;
import songchat.notifications.MemberAlertFeed;
import songchat.recommendations.FriendActivityAlgorithm;
import songchat.recommendations.GenreMatchAlgorithm;
import songchat.recommendations.SongDiscoveryEngine;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SongRecommendationsAndAlertsTest {

    private CachedMusicCatalog catalog;
    private SongChatHub chatHub;
    private MusicMember alex;
    private MusicMember maya;
    private MusicMember liam;
    private MemberAlertFeed alexAlerts;
    private SongDiscoveryEngine discoveryEngine;

    @BeforeEach
    void setUp() {
        catalog = new CachedMusicCatalog(new SpotifyCatalogClient("", ""));
        chatHub = new SongChatHub();

        alex = new MusicMember("alex", chatHub);
        maya = new MusicMember("maya", chatHub);
        liam = new MusicMember("liam", chatHub);

        chatHub.registerMember(alex);
        chatHub.registerMember(maya);
        chatHub.registerMember(liam);

        alexAlerts = new MemberAlertFeed("alex");
        chatHub.addObserver(alexAlerts);

        discoveryEngine = new SongDiscoveryEngine(catalog, chatHub, new GenreMatchAlgorithm());
        discoveryEngine.addObserver(alexAlerts);
    }

    @Test
    void genreMatchGeneratesRecommendationsAndNotifiesObserver() {
        SongTrack nights = catalog.findTrackById("sp-002");
        maya.shareSong(alex, nights, "Smooth R&B");

        List<SongTrack> picks = discoveryEngine.generateRecommendations(alex, 2);
        assertFalse(picks.isEmpty());
        assertTrue(picks.stream().noneMatch(t -> "sp-002".equalsIgnoreCase(t.getTrackId())));
        assertFalse(alexAlerts.getAlerts().isEmpty());
    }

    @Test
    void friendActivityAlgorithmSkipsBlockedMembers() {
        SongTrack nights = catalog.findTrackById("sp-002");
        SongTrack redbone = catalog.findTrackById("sp-005");
        assertNotNull(nights);
        assertNotNull(redbone);

        MusicMember sam = new MusicMember("sam", chatHub);
        chatHub.registerMember(sam);

        // 'nights' is in Maya's visible inbox; 'redbone' is only in Liam's and Sam's inboxes
        liam.shareSong(maya, nights, "For Maya");
        liam.shareSong(sam, redbone, "For Sam");

        // Alex blocks both Liam and Sam, leaving Maya as the only unblocked peer with visible posts
        alex.blockMember(liam);
        alex.blockMember(sam);

        discoveryEngine.setAlgorithm(new FriendActivityAlgorithm());
        assertEquals("FRIEND_ACTIVITY", discoveryEngine.getAlgorithm().getAlgorithmName());

        List<SongTrack> friendPicks = discoveryEngine.generateRecommendations(alex, 3);
        assertTrue(
                friendPicks.stream().anyMatch(t -> "sp-002".equals(t.getTrackId())),
                "Expected track from unblocked friend Maya to be recommended"
        );
        assertFalse(
                friendPicks.stream().anyMatch(t -> "sp-005".equals(t.getTrackId())),
                "Expected track from blocked member Liam to be excluded"
        );
    }

    @Test
    void coldStartReturnsFeaturedTracksWithoutDuplicates() {
        List<SongTrack> picks = discoveryEngine.generateRecommendations(alex, 2);
        assertEquals(2, picks.size());
        assertNotEquals(picks.get(0).getTrackId(), picks.get(1).getTrackId());
    }
}