import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SongChatApiAndKafkaIntegrationTest {

    private CachingSongProxy catalogProxy;
    private SongChatRoomMediator mediator;
    private KafkaSongEventProducer producer;
    private KafkaSongEventConsumer consumer;
    private SongChatRestController restController;
    private HttpClient httpClient;
    private String baseUrl;

    @BeforeEach
    void setUp() throws Exception {
        SpotifyApiAdapter adapter = new SpotifyApiAdapter("", "");
        catalogProxy = new CachingSongProxy(adapter);

        mediator = new SongChatRoomMediator();
        SongUser alice = new SongUser("Alice", mediator);
        SongUser bob = new SongUser("Bob", mediator);
        mediator.registerUser(alice);
        mediator.registerUser(bob);

        SongRecommendationService recService =
                new SongRecommendationService(catalogProxy, new GenreAffinityStrategy());

        producer = KafkaSongEventProducer.inMemoryFallback();
        consumer = KafkaSongEventConsumer.inMemoryConsumer();
        producer.subscribe(consumer::onEventReceived);

        Map<String, SongUser> users = new LinkedHashMap<>();
        users.put("alice", alice);
        users.put("bob", bob);

        restController = new SongChatRestController(0, catalogProxy, mediator, recService, producer, users);
        restController.start();
        baseUrl = "http://localhost:" + restController.getPort();
        httpClient = HttpClient.newHttpClient();
    }

    @AfterEach
    void tearDown() {
        restController.stop();
        producer.close();
        consumer.close();
    }

    @Test
    void endToEndRestShareAndUndoPublishesAndConsumesEvents() throws Exception {
        HttpResponse<String> shareResponse = httpClient.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/chat/send?sender=Alice&to=Bob&trackId=sp-001&caption=Test"))
                        .POST(HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(202, shareResponse.statusCode());
        assertEquals(1, consumer.getConsumedEvents().size());
        assertEquals(SongChatEvent.EventType.SONG_SHARED, consumer.getConsumedEvents().get(0).getEventType());

        HttpResponse<String> historyBeforeUndo = httpClient.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/users/history?user=Bob&with=Alice")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertTrue(historyBeforeUndo.body().contains("Midnight City"));

        HttpResponse<String> undoResponse = httpClient.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/chat/undo?sender=Alice"))
                        .POST(HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, undoResponse.statusCode());
        assertEquals(2, consumer.getConsumedEvents().size());
        assertEquals(SongChatEvent.EventType.SONG_UNSENT, consumer.getConsumedEvents().get(1).getEventType());

        HttpResponse<String> historyAfterUndo = httpClient.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/users/history?user=Bob&with=Alice")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals("[]", historyAfterUndo.body());
    }
}