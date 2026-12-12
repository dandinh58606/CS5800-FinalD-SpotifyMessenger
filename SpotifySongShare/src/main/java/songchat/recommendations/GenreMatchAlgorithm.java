package songchat.recommendations;

import songchat.catalog.MusicCatalogService;
import songchat.catalog.SongTrack;
import songchat.messaging.ChatRoomRouter;
import songchat.messaging.MusicMember;
import songchat.messaging.SharedSongPost;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Recommends catalog tracks matching genres found in the member's shared or received song history.
 */
public class GenreMatchAlgorithm implements RecommendationAlgorithm {
    private final CandidateSongRanker ranker = new CandidateSongRanker();

    @Override
    public List<SongTrack> recommend(
            MusicMember targetMember,
            MusicCatalogService catalog,
            ChatRoomRouter chatRouter,
            int maxResults
    ) {
        if (targetMember == null || catalog == null || maxResults <= 0) {
            return List.of();
        }

        Set<String> preferredGenres = collectPreferredGenres(targetMember);
        Set<String> knownTrackIds = ranker.collectKnownTrackIds(targetMember);

        List<SongTrack> matchingCandidates = new ArrayList<>();
        for (String genre : preferredGenres) {
            matchingCandidates.addAll(catalog.searchTracks(genre));
        }

        List<SongTrack> ranked = ranker.selectFreshTracks(matchingCandidates, knownTrackIds, maxResults);
        if (ranked.isEmpty()) {
            return ranker.selectFreshTracks(catalog.getFeaturedTracks(), knownTrackIds, maxResults);
        }
        return ranked;
    }

    @Override
    public String getAlgorithmName() {
        return "GENRE_MATCH";
    }

    private Set<String> collectPreferredGenres(MusicMember member) {
        Set<String> genres = new HashSet<>();
        for (SharedSongPost post : member.getInbox().getVisiblePosts()) {
            genres.add(post.getTrack().getGenre().toLowerCase());
        }
        return genres;
    }
}