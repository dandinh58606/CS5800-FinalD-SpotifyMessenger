import java.util.ArrayList;
import java.util.List;

public class SongRecommendationService {
    private final SongCatalogClient catalogClient;
    private RecommendationStrategy strategy;
    private final List<SongChatObserver> observers = new ArrayList<>();

    public SongRecommendationService(SongCatalogClient catalogClient, RecommendationStrategy initialStrategy) {
        if (catalogClient == null) {
            throw new IllegalArgumentException("SongCatalogClient cannot be null.");
        }
        if (initialStrategy == null) {
            throw new IllegalArgumentException("Initial RecommendationStrategy cannot be null.");
        }
        this.catalogClient = catalogClient;
        this.strategy = initialStrategy;
    }

    public void setStrategy(RecommendationStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("RecommendationStrategy cannot be null.");
        }
        this.strategy = strategy;
    }

    public RecommendationStrategy getStrategy() {
        return strategy;
    }

    public void addObserver(SongChatObserver observer) {
        if (observer != null) {
            observers.add(observer);
        }
    }

    public List<SongTrack> generateRecommendations(SongUser user, int limit) {
        if (user == null) {
            throw new IllegalArgumentException("SongUser cannot be null.");
        }
        List<SongTrack> catalog = catalogClient.getCatalogTracks();
        List<SongMessage> visibleHistory = user.getHistory().getVisibleMessages();
        List<SongTrack> picks = strategy.recommend(user, catalog, visibleHistory, limit);

        for (SongChatObserver observer : observers) {
            observer.onRecommendationGenerated(user, picks, strategy.getStrategyName());
        }
        return picks;
    }
}