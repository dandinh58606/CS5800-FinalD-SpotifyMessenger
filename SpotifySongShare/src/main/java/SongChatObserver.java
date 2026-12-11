import java.util.List;

public interface SongChatObserver {
    void onSongShared(SongMessage message);
    void onSongUnsent(String messageId, SongUser sender);
    void onDeliveryBlocked(SongUser sender, SongUser blockedRecipient, SongTrack song);
    void onRecommendationGenerated(SongUser user, List<SongTrack> recommendations, String strategyName);
}