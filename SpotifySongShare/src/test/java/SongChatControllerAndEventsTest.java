import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import songchat.api.KafkaSongEventConsumer;
import songchat.api.KafkaSongEventProducer;
import songchat.api.SongActivityEvent;
import songchat.api.SongChatRestController;
import songchat.catalog.SongTrack;
import songchat.messaging.MusicMember;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SongChatControllerAndEventsTest {

    private KafkaSongEventProducer producer;
    private KafkaSongEventConsumer consumer;
    private SongChatRestController controller;
    private MusicMember alex;
    private MusicMember maya;

    @BeforeEach
    void setUp() {
        producer = new KafkaSongEventProducer("songchat.activity.events", "localhost:9092", false);
        consumer = new KafkaSongEventConsumer("songchat.activity.events", "localhost:9092", "test-group");
        producer.attachLocalConsumer(consumer);

        var catalog = new songchat.catalog.CachedMusicCatalog(
                new songchat.catalog.SpotifyCatalogClient("", "")
        );
        var hub = new songchat.messaging.SongChatHub();
        var engine = new songchat.recommendations.SongDiscoveryEngine(catalog, hub);

        controller = new SongChatRestController(catalog, hub, engine, producer);
        alex = controller.registerUser("alex");
        maya = controller.registerUser("maya");
    }

    @Test
    void shareAndUnsendSongUpdatesInboxAndPublishesEvents() {
        SongChatRestController.ApiResponse shareResp =
                controller.shareSong("alex", "maya", "sp-001", "Study beat");
        assertEquals(200, shareResp.statusCode());
        assertEquals(1, controller.getVisibleInbox("maya").size());
        assertEquals("Midnight City", controller.getVisibleInbox("maya").get(0).getTrack().getTitle());

        List<SongActivityEvent> receivedAfterShare = consumer.getReceivedEvents();
        assertEquals(1, receivedAfterShare.size());
        assertEquals("SONG_SHARED", receivedAfterShare.get(0).getEventType());

        SongChatRestController.ApiResponse unsendResp = controller.unsendLastSong("alex");
        assertEquals(200, unsendResp.statusCode());
        assertEquals(0, controller.getVisibleInbox("maya").size());

        List<SongActivityEvent> receivedAfterUnsend = consumer.getReceivedEvents();
        assertEquals(2, receivedAfterUnsend.size());
        assertEquals("SONG_RETRACTED", receivedAfterUnsend.get(1).getEventType());
    }

    @Test
    void returnsNotFoundForUnknownTrackAndGeneratesRecommendations() {
        SongChatRestController.ApiResponse missingTrack =
                controller.shareSong("alex", "maya", "nonexistent-id", "Nope");
        assertEquals(404, missingTrack.statusCode());

        assertNotNull(alex);
        assertNotNull(maya);
        List<SongTrack> recs = controller.getRecommendations("alex", 2);
        assertEquals(2, recs.size());
        assertEquals(1, producer.getPublishedEvents().stream()
                .filter(e -> "RECOMMENDATIONS_GENERATED".equals(e.getEventType()))
                .count());
    }
}