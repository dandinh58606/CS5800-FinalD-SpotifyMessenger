package songchat.recommendations;

import songchat.catalog.MusicCatalogService;
import songchat.catalog.SongTrack;
import songchat.messaging.ChatRoomRouter;
import songchat.messaging.MusicMember;
import songchat.messaging.SharedSongPost;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Recommends visible songs shared by other registered members who are not blocked by the target user.
 */
public class FriendActivityAlgorithm implements RecommendationAlgorithm {
    private final CandidateSongRanker ranker = new CandidateSongRanker();

    @Override
    public List<SongTrack> recommend(
            MusicMember targetMember,
            MusicCatalogService catalog,
            ChatRoomRouter chatRouter,
            int maxResults
    ) {
        if (targetMember == null || chatRouter == null || maxResults <= 0) {
            return List.of();
        }

        Set<String> knownTrackIds = ranker.collectKnownTrackIds(targetMember);
        List<SongTrack> friendTracks = new ArrayList<>();

        for (MusicMember peer : chatRouter.getRegisteredMembers()) {
            if (peer.getUsername().equalsIgnoreCase(targetMember.getUsername())) {
                continue;
            }
            if (chatRouter.isBlocked(targetMember, peer)) {
                continue;
            }
            for (SharedSongPost post : peer.getInbox().getVisiblePosts()) {
                friendTracks.add(post.getTrack());
            }
        }

        List<SongTrack> ranked = ranker.selectFreshTracks(friendTracks, knownTrackIds, maxResults);
        if (ranked.isEmpty() && catalog != null) {
            return ranker.selectFreshTracks(catalog.getFeaturedTracks(), knownTrackIds, maxResults);
        }
        return ranked;
    }

    @Override
    public String getAlgorithmName() {
        return "FRIEND_ACTIVITY";
    }
}