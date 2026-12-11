import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RecommendationStrategyAndObserverTest {

    private CachingSongProxy proxy;
    private SongChatRoomMediator mediator;
    private SongUser alice;
    private SongUser bob;
    private SongUser charlie;
    private UserNotificationListener aliceListener;
    private UserNotificationListener bobListener;
    private SongRecommendationService recommendationService;

    @BeforeEach
    void setUp() {
        SpotifyApiAdapter adapter = new SpotifyApiAdapter("", "");
        proxy = new CachingSongProxy(adapter);

        mediator = new SongChatRoomMediator();
        alice = new SongUser("Alice", mediator);
        bob = new SongUser("Bob", mediator);
        charlie = new SongUser("Charlie", mediator);

        mediator.registerUser(alice);
        mediator.registerUser(bob);
        mediator.registerUser(charlie);

        aliceListener = new UserNotificationListener("Alice");
        bobListener = new UserNotificationListener("Bob");
        mediator.addObserver(aliceListener);
        mediator.addObserver(bobListener);

        recommendationService = new SongRecommendationService(proxy, new GenreAffinityStrategy());
        recommendationService.addObserver(aliceListener);
        recommendationService.addObserver(bobListener);
    }

    @Test
    void genreAffinityStrategyRecommendsMatchingElectronicTrack() {
        // Alice shares an Electronic track (sp-004: Veridis Quo), so GenreAffinity recommends sp-006 (Instant Crush)
        SongTrack veridisQuo = proxy.searchTrackById("sp-004");
        alice.shareSong(bob, veridisQuo, "Classic Daft Punk");

        List<SongTrack> picks = recommendationService.generateRecommendations(alice, 1);
        assertEquals(1, picks.size());
        assertEquals("sp-006", picks.get(0).getTrackId());
        assertEquals("Instant Crush", picks.get(0).getTitle());

        // Observer verifies Alice got the recommendation log and Bob got the shared-song log
        assertEquals(1, aliceListener.getNotificationLog().size());
        assertTrue(aliceListener.getNotificationLog().get(0).contains("GenreAffinityStrategy"));
        assertEquals(1, bobListener.getNotificationLog().size());
        assertTrue(bobListener.getNotificationLog().get(0).contains("Veridis Quo"));
    }

    @Test
    void swapsToFriendActivityStrategyAndIgnoresBlockedFriends() {
        SongTrack nights = proxy.searchTrackById("sp-002");
        SongTrack redbone = proxy.searchTrackById("sp-005");

        // Bob shares Nights with Charlie; Charlie shares Redbone with Bob
        bob.shareSong(charlie, nights, "Late night track");
        charlie.shareSong(bob, redbone, "Funk classic");

        // Alice blocks Charlie, so FriendActivityStrategy recommends Bob's track (sp-002) and skips Charlie's (sp-005)
        alice.blockUser(charlie);
        recommendationService.setStrategy(new FriendActivityStrategy(mediator));
        assertEquals("FriendActivityStrategy", recommendationService.getStrategy().getStrategyName());

        List<SongTrack> friendPicks = recommendationService.generateRecommendations(alice, 2);
        assertEquals(1, friendPicks.size());
        assertEquals("sp-002", friendPicks.get(0).getTrackId());
    }

    @Test
    void genreAffinityFallsBackToUnheardCatalogTracksWhenHistoryIsEmpty() {
        List<SongTrack> coldStartPicks = recommendationService.generateRecommendations(alice, 2);
        assertEquals(2, coldStartPicks.size());
        assertEquals("sp-001", coldStartPicks.get(0).getTrackId());
        assertEquals("sp-002", coldStartPicks.get(1).getTrackId());
    }

    @Test
    void observerReceivesNotificationWhenSharedSongIsUnsent() {
        SongTrack midnightCity = proxy.searchTrackById("sp-001");
        alice.shareSong(bob, midnightCity, "Sending by mistake");
        alice.unsendLastSong();

        assertEquals(2, bobListener.getNotificationLog().size());
        assertTrue(bobListener.getNotificationLog().get(1).contains("unsent a shared song"));
    }
}