package songchat.notifications;

import songchat.catalog.SongTrack;

import java.util.List;

/**
 * Listener notified when songs are shared, unsent, recommended, or trigger system alerts.
 */
public interface ActivityObserver {
    void onSongShared(String senderName, String recipientName, SongTrack track, String caption);
    void onSongRetracted(String senderName, String recipientName, SongTrack track);
    void onRecommendationsGenerated(String targetUsername, String algorithmName, List<SongTrack> recommendedTracks);
    void onSystemAlert(String targetUsername, String alertMessage);
}