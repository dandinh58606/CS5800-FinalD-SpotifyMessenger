package songchat.app;

import songchat.api.KafkaSongEventConsumer;
import songchat.api.KafkaSongEventProducer;
import songchat.api.SongChatRestController;
import songchat.catalog.CachedMusicCatalog;
import songchat.catalog.MusicCatalogService;
import songchat.catalog.SpotifyCatalogClient;
import songchat.messaging.SongChatHub;
import songchat.recommendations.GenreMatchAlgorithm;
import songchat.recommendations.SongDiscoveryEngine;

/**
 * Wires together the catalog, messaging hub, recommendation engine, Kafka stream,
 * and REST controller for the SongChat application.
 */
public class SongChatServiceAssembler {
    private final MusicCatalogService catalog;
    private final SongChatHub chatHub;
    private final SongDiscoveryEngine discoveryEngine;
    private final KafkaSongEventProducer eventProducer;
    private final KafkaSongEventConsumer eventConsumer;
    private final SongChatRestController restController;

    public SongChatServiceAssembler() {
        SpotifyCatalogClient spotifyClient = new SpotifyCatalogClient();
        this.catalog = new CachedMusicCatalog(spotifyClient);
        this.chatHub = new SongChatHub();
        this.discoveryEngine = new SongDiscoveryEngine(catalog, chatHub, new GenreMatchAlgorithm());

        this.eventProducer = new KafkaSongEventProducer();
        this.eventConsumer = new KafkaSongEventConsumer(
                eventProducer.getTopic(),
                eventProducer.getBootstrapServers(),
                "songchat-app-group"
        );
        this.eventProducer.attachLocalConsumer(eventConsumer);

        this.restController = new SongChatRestController(catalog, chatHub, discoveryEngine, eventProducer);
    }

    public MusicCatalogService getCatalog() {
        return catalog;
    }

    public SongChatHub getChatHub() {
        return chatHub;
    }

    public SongDiscoveryEngine getDiscoveryEngine() {
        return discoveryEngine;
    }

    public KafkaSongEventProducer getEventProducer() {
        return eventProducer;
    }

    public KafkaSongEventConsumer getEventConsumer() {
        return eventConsumer;
    }

    public SongChatRestController getRestController() {
        return restController;
    }
}