package songchat.messaging;

/**
 * Snapshot capturing a single SharedSongPost so the sender can retract (unsend) it later.
 */
public final class SharedSongSnapshot {
    private final SharedSongPost targetPost;

    public SharedSongSnapshot(SharedSongPost targetPost) {
        if (targetPost == null) {
            throw new IllegalArgumentException("Target post cannot be null.");
        }
        this.targetPost = targetPost;
    }

    public SharedSongPost getTargetPost() {
        return targetPost;
    }
}