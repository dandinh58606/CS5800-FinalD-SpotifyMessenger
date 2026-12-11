import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.Map;

public class Driver {
    public static void main(String[] args) throws Exception {
        // 1. Adapter + Caching Proxy (Public Spotify API + track-level cache)
        SpotifyApiAdapter spotifyAdapter = new SpotifyApiAdapter();
        CachingSongProxy catalogProxy = new CachingSongProxy(spotifyAdapter);

        // 2. Mediator + Users + Observers
        SongChatRoomMediator mediator = new SongChatRoomMediator();
        SongUser alice = new SongUser("Alice", mediator);
        SongUser bob = new SongUser("Bob", mediator);
        SongUser charlie = new SongUser("Charlie", mediator);

        mediator.registerUser(alice);
        mediator.registerUser(bob);
        mediator.registerUser(charlie);

        UserNotificationListener aliceListener = new UserNotificationListener("Alice");
        UserNotificationListener bobListener = new UserNotificationListener("Bob");
        UserNotificationListener charlieListener = new UserNotificationListener("Charlie");

        mediator.addObserver(aliceListener);
        mediator.addObserver(bobListener);
        mediator.addObserver(charlieListener);

        // 3. Strategy Recommendation Service
        SongRecommendationService recommendationService =
                new SongRecommendationService(catalogProxy, new GenreAffinityStrategy());
        recommendationService.addObserver(aliceListener);
        recommendationService.addObserver(bobListener);

        // 4. Kafka Producer & Consumer (uses KAFKA_BOOTSTRAP_SERVERS if configured, else in-memory stream)
        String kafkaServers = System.getenv("KAFKA_BOOTSTRAP_SERVERS");
        KafkaSongEventProducer producer = new KafkaSongEventProducer(kafkaServers, KafkaSongEventProducer.DEFAULT_TOPIC);
        KafkaSongEventConsumer consumer = new KafkaSongEventConsumer(kafkaServers, KafkaSongEventProducer.DEFAULT_TOPIC);

        consumer.addHandler(event -> System.out.println("[Kafka Consumer] " + event.getEventType()
                + " | from=" + event.getSenderUsername()
                + " | song=" + event.getSongTitle()));
        producer.subscribe(consumer::onEventReceived);

        // 5. Custom REST API Controller
        Map<String, SongUser> userDirectory = new LinkedHashMap<>();
        userDirectory.put("alice", alice);
        userDirectory.put("bob", bob);
        userDirectory.put("charlie", charlie);

        SongChatRestController restController = new SongChatRestController(
                0, catalogProxy, mediator, recommendationService, producer, userDirectory
        );
        restController.start();
        String baseUrl = "http://localhost:" + restController.getPort();
        HttpClient client = HttpClient.newHttpClient();

        try {
            System.out.println("=== 1. REST API Song Search (Proxy + Spotify Adapter) ===");
            HttpResponse<String> searchRes = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/songs/search?q=Daft")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            System.out.println("Search Response: " + searchRes.body());
            System.out.println("Proxy stats -> hits: " + catalogProxy.getCacheHits()
                    + ", misses: " + catalogProxy.getCacheMisses());

            System.out.println("\n=== 2. Sharing Songs via REST API -> Mediator -> Kafka ===");
            client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/chat/send?sender=Alice&to=Bob&trackId=sp-004&caption=Classic+electronic"))
                            .POST(HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/chat/send?sender=Bob&to=Alice&trackId=sp-002&caption=Late+night+vibe"))
                            .POST(HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.ofString()
            );

            System.out.println("\n=== 3. Undoing Last Shared Song (Memento Soft-Retract) ===");
            client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/chat/send?sender=Alice&to=Bob,Charlie&trackId=sp-001&caption=Wrong+chat"))
                            .POST(HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            System.out.println("Charlie visible songs BEFORE undo: " + charlie.getHistory().getVisibleMessages().size());
            client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/chat/undo?sender=Alice"))
                            .POST(HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            System.out.println("Charlie visible songs AFTER undo: " + charlie.getHistory().getVisibleMessages().size());

            System.out.println("\n=== 4. Blocking User & Explicit Block Alert (Mediator + Observer) ===");
            client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/users/block?blocker=Bob&target=Charlie"))
                            .POST(HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/chat/send?sender=Charlie&to=Bob&trackId=sp-005&caption=Hey+Bob"))
                            .POST(HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            charlieListener.getNotificationLog().forEach(System.out::println);

            System.out.println("\n=== 5. Friend Conversation History (Iterator via REST API) ===");
            HttpResponse<String> historyRes = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/users/history?user=Alice&with=Bob")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            System.out.println("Alice <-> Bob History: " + historyRes.body());

            System.out.println("\n=== 6. Swappable Recommendations (Strategy via REST API) ===");
            HttpResponse<String> recRes = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/users/recommendations?user=Alice&strategy=genre&limit=1")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            System.out.println("Alice Genre Recommendations: " + recRes.body());

        } finally {
            restController.stop();
            producer.close();
            consumer.close();
        }
    }
}