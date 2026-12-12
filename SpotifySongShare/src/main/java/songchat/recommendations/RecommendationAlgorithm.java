package songchat.recommendations;

import songchat.catalog.MusicCatalogService;
import songchat.catalog.SongTrack;
import songchat.messaging.ChatRoomRouter;
import songchat.messaging.MusicMember;

import java.util.List;

/**
 * Defines a pluggable algorithm for generating personalized song recommendations for a member.
 */
public interface RecommendationAlgorithm {
    List<SongTrack> recommend(
            MusicMember targetMember,
            MusicCatalogService catalog,
            ChatRoomRouter chatRouter,
            int maxResults
    );

    String getAlgorithmName();
}