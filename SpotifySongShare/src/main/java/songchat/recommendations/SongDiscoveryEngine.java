package songchat.recommendations;

import songchat.catalog.MusicCatalogService;
import songchat.catalog.SongTrack;
import songchat.messaging.ChatRoomRouter;
import songchat.messaging.MusicMember;
import songchat.notifications.ActivityObserver;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates song discovery using a pluggable RecommendationAlgorithm and notifies observers
 * when fresh recommendations are produced.
 */
public class SongDiscoveryEngine {
    public static final int DEFAULT_MAX_RESULTS = 3;

    private final MusicCatalogService catalog;
    private final ChatRoomRouter chatRouter;
    private final List<ActivityObserver> observers = new ArrayList<>();
    private RecommendationAlgorithm algorithm;

    public SongDiscoveryEngine(MusicCatalogService catalog, ChatRoomRouter chatRouter) {
        this(catalog, chatRouter, new GenreMatchAlgorithm());
    }

    public SongDiscoveryEngine(
            MusicCatalogService catalog,
            ChatRoomRouter chatRouter,
            RecommendationAlgorithm initialAlgorithm
    ) {
        if (catalog == null) {
            throw new IllegalArgumentException("MusicCatalogService cannot be null.");
        }
        if (chatRouter == null) {
            throw new IllegalArgumentException("ChatRoomRouter cannot be null.");
        }
        if (initialAlgorithm == null) {
            throw new IllegalArgumentException("Initial RecommendationAlgorithm cannot be null.");
        }
        this.catalog = catalog;
        this.chatRouter = chatRouter;
        this.algorithm = initialAlgorithm;
    }

    public void addObserver(ActivityObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removeObserver(ActivityObserver observer) {
        observers.remove(observer);
    }

    public void setAlgorithm(RecommendationAlgorithm algorithm) {
        if (algorithm == null) {
            throw new IllegalArgumentException("RecommendationAlgorithm cannot be null.");
        }
        this.algorithm = algorithm;
    }

    public RecommendationAlgorithm getAlgorithm() {
        return algorithm;
    }

    public List<SongTrack> generateRecommendations(MusicMember targetMember) {
        return generateRecommendations(targetMember, DEFAULT_MAX_RESULTS);
    }

    public List<SongTrack> generateRecommendations(MusicMember targetMember, int maxResults) {
        if (targetMember == null) {
            throw new IllegalArgumentException("Target member cannot be null.");
        }
        List<SongTrack> suggestions = algorithm.recommend(targetMember, catalog, chatRouter, maxResults);
        for (ActivityObserver observer : observers) {
            observer.onRecommendationsGenerated(targetMember.getUsername(), algorithm.getAlgorithmName(), suggestions);
        }
        return suggestions;
    }
}