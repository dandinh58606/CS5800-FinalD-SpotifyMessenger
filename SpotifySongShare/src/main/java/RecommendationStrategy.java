import java.util.List;

public interface RecommendationStrategy {
    List<SongTrack> recommend(
            SongUser targetUser,
            List<SongTrack> catalog,
            List<SongMessage> visibleHistory,
            int limit
    );

    String getStrategyName();
}