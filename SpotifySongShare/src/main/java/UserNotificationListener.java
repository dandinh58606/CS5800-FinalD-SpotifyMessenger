import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class UserNotificationListener implements SongChatObserver {
    private final String ownerUsername;
    private final List<String> notificationLog = new ArrayList<>();

    public UserNotificationListener(String ownerUsername) {
        if (ownerUsername == null || ownerUsername.isBlank()) {
            throw new IllegalArgumentException("Owner username cannot be null or blank.");
        }
        this.ownerUsername = ownerUsername.trim();
    }

    public String getOwnerUsername() {
        return ownerUsername;
    }

    @Override
    public void onSongShared(SongMessage message) {
        boolean isRecipient = message.getRecipients().stream()
                .anyMatch(r -> r.getUsername().equalsIgnoreCase(ownerUsername));
        if (isRecipient) {
            String note = String.format("[%s] New song from %s: %s (%s)",
                    ownerUsername,
                    message.getSender().getUsername(),
                    message.getSong().toDisplayString(),
                    message.getCaption());
            notificationLog.add(note);
        }
    }

    @Override
    public void onSongUnsent(String messageId, SongUser sender) {
        String note = String.format("[%s] %s unsent a shared song (ID: %s) — removed from view.",
                ownerUsername, sender.getUsername(), messageId);
        notificationLog.add(note);
    }

    @Override
    public void onDeliveryBlocked(SongUser sender, SongUser blockedRecipient, SongTrack song) {
        if (sender.getUsername().equalsIgnoreCase(ownerUsername)) {
            String note = String.format("[%s] Delivery blocked: %s has blocked you and did not receive \"%s\".",
                    ownerUsername, blockedRecipient.getUsername(), song.getTitle());
            notificationLog.add(note);
        }
    }

    @Override
    public void onRecommendationGenerated(SongUser user, List<SongTrack> recommendations, String strategyName) {
        if (user.getUsername().equalsIgnoreCase(ownerUsername)) {
            String note = String.format("[%s] Generated %d song recommendation(s) using %s.",
                    ownerUsername, recommendations.size(), strategyName);
            notificationLog.add(note);
        }
    }

    public List<String> getNotificationLog() {
        return Collections.unmodifiableList(notificationLog);
    }
}