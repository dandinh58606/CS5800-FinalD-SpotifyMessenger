import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class GenreAffinityStrategy implements RecommendationStrategy {

    @Override
    public List<SongTrack> recommend(
            SongUser targetUser,
            List<SongTrack> catalog,
            List<SongMessage> visibleHistory,
            int limit
    ) {
        if (limit <= 0 || catalog == null || catalog.isEmpty()) {
            return List.of();
        }

        Set<String> alreadyHeardTrackIds = new HashSet<>();
        Set<String> preferredGenres = new LinkedHashSet<>();

        for (SongMessage msg : visibleHistory) {
            SongTrack track = msg.getSong();
            alreadyHeardTrackIds.add(track.getTrackId());
            preferredGenres.add(track.getGenre().toLowerCase());
        }

        List<SongTrack> recommendations = new ArrayList<>();
        // First pass: unseen catalog tracks matching genres in the user's visible history
        for (SongTrack candidate : catalog) {
            if (recommendations.size() >= limit) {
                break;
            }
            if (!alreadyHeardTrackIds.contains(candidate.getTrackId())
                    && preferredGenres.contains(candidate.getGenre().toLowerCase())) {
                recommendations.add(candidate);
            }
        }

        // Second pass: fill remaining slots with any unseen catalog tracks
        for (SongTrack candidate : catalog) {
            if (recommendations.size() >= limit) {
                break;
            }
            if (!alreadyHeardTrackIds.contains(candidate.getTrackId())
                    && !recommendations.contains(candidate)) {
                recommendations.add(candidate);
            }
        }

        return recommendations;
    }

    @Override
    public String getStrategyName() {
        return "GenreAffinityStrategy";
    }
}