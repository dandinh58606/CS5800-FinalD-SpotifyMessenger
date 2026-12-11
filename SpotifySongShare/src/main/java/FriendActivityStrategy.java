import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FriendActivityStrategy implements RecommendationStrategy {
    private final SongChatRoomMediator mediator;

    public FriendActivityStrategy(SongChatRoomMediator mediator) {
        if (mediator == null) {
            throw new IllegalArgumentException("SongChatRoomMediator cannot be null.");
        }
        this.mediator = mediator;
    }

    @Override
    public List<SongTrack> recommend(
            SongUser targetUser,
            List<SongTrack> catalog,
            List<SongMessage> visibleHistory,
            int limit
    ) {
        if (limit <= 0) {
            return List.of();
        }

        Set<String> alreadyHeardTrackIds = new HashSet<>();
        for (SongMessage msg : visibleHistory) {
            alreadyHeardTrackIds.add(msg.getSong().getTrackId());
        }

        List<SongTrack> recommendations = new ArrayList<>();
        // Inspect songs actively shared by other registered, non-blocked users
        for (SongUser otherUser : mediator.getRegisteredUsers()) {
            if (otherUser.getUsername().equalsIgnoreCase(targetUser.getUsername())) {
                continue;
            }
            if (mediator.isBlocked(targetUser, otherUser) || mediator.isBlocked(otherUser, targetUser)) {
                continue;
            }
            for (SongMessage friendMsg : otherUser.getHistory().getVisibleMessages()) {
                if (recommendations.size() >= limit) {
                    return recommendations;
                }
                SongUser originalSender = friendMsg.getSender();
                if (originalSender.getUsername().equalsIgnoreCase(targetUser.getUsername())
                        || mediator.isBlocked(targetUser, originalSender)
                        || mediator.isBlocked(originalSender, targetUser)) {
                    continue;
                }
                SongTrack track = friendMsg.getSong();
                if (!alreadyHeardTrackIds.contains(track.getTrackId())
                        && !recommendations.contains(track)) {
                    recommendations.add(track);
                }
            }
        }

        return recommendations;
    }

    @Override
    public String getStrategyName() {
        return "FriendActivityStrategy";
    }
}