package songchat.notifications;

import songchat.catalog.SongTrack;

import java.util.List;

/**
 * Formats chat and recommendation activity events into readable notification lines.
 */
public class AlertFormatter {

    public String formatSongShared(String ownerUsername, String senderName, SongTrack track, String caption) {
        String note = (caption == null || caption.isBlank()) ? "" : " — \"" + caption + "\"";
        return "[" + ownerUsername + "] " + senderName + " shared " + track.formatTrackLabel() + note;
    }

    public String formatSongRetracted(String ownerUsername, String senderName, SongTrack track) {
        return "[" + ownerUsername + "] " + senderName + " unsent " + track.formatTrackLabel();
    }

    public String formatRecommendations(String ownerUsername, String algorithmName, List<SongTrack> recommendedTracks) {
        int count = (recommendedTracks == null) ? 0 : recommendedTracks.size();
        return "[" + ownerUsername + "] New recommendations (" + algorithmName + "): " + count + " track(s)";
    }

    public String formatSystemAlert(String ownerUsername, String alertMessage) {
        return "[" + ownerUsername + "] Alert: " + alertMessage;
    }
}