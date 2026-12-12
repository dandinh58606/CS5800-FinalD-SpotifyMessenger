package songchat.notifications;

import songchat.catalog.SongTrack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Per-member activity feed that records incoming alerts addressed to a specific user.
 */
public class MemberAlertFeed implements ActivityObserver {
    private final String ownerUsername;
    private final AlertFormatter formatter;
    private final List<String> alerts = new ArrayList<>();

    public MemberAlertFeed(String ownerUsername) {
        this(ownerUsername, new AlertFormatter());
    }

    public MemberAlertFeed(String ownerUsername, AlertFormatter formatter) {
        if (ownerUsername == null || ownerUsername.isBlank()) {
            throw new IllegalArgumentException("Owner username cannot be null or blank.");
        }
        if (formatter == null) {
            throw new IllegalArgumentException("AlertFormatter cannot be null.");
        }
        this.ownerUsername = ownerUsername.trim();
        this.formatter = formatter;
    }

    public String getOwnerUsername() {
        return ownerUsername;
    }

    public List<String> getAlerts() {
        return Collections.unmodifiableList(alerts);
    }

    @Override
    public void onSongShared(String senderName, String recipientName, SongTrack track, String caption) {
        if (!isIntendedForOwner(recipientName)) {
            return;
        }
        alerts.add(formatter.formatSongShared(ownerUsername, senderName, track, caption));
    }

    @Override
    public void onSongRetracted(String senderName, String recipientName, SongTrack track) {
        if (!isIntendedForOwner(recipientName)) {
            return;
        }
        alerts.add(formatter.formatSongRetracted(ownerUsername, senderName, track));
    }

    @Override
    public void onRecommendationsGenerated(String targetUsername, String algorithmName, List<SongTrack> recommendedTracks) {
        if (!isIntendedForOwner(targetUsername)) {
            return;
        }
        alerts.add(formatter.formatRecommendations(ownerUsername, algorithmName, recommendedTracks));
    }

    @Override
    public void onSystemAlert(String targetUsername, String alertMessage) {
        if (!isIntendedForOwner(targetUsername)) {
            return;
        }
        alerts.add(formatter.formatSystemAlert(ownerUsername, alertMessage));
    }

    private boolean isIntendedForOwner(String username) {
        return username != null && ownerUsername.equalsIgnoreCase(username.trim());
    }
}