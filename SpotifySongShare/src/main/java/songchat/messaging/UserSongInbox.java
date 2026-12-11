package songchat.messaging;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Stores a member's sent and received song posts along with undo snapshots for retracting sent posts.
 */
public class UserSongInbox {
    private final List<SharedSongPost> allPosts = new ArrayList<>();
    private final Deque<SharedSongSnapshot> undoStack = new ArrayDeque<>();

    public void recordSentPost(SharedSongPost post) {
        if (post == null) {
            throw new IllegalArgumentException("Post cannot be null.");
        }
        allPosts.add(post);
        undoStack.push(new SharedSongSnapshot(post));
    }

    public void recordReceivedPost(SharedSongPost post) {
        if (post == null) {
            throw new IllegalArgumentException("Post cannot be null.");
        }
        allPosts.add(post);
    }

    public boolean canUndoLastSentPost() {
        return !undoStack.isEmpty();
    }

    public SharedSongPost popLastSentPostForUndo() {
        if (undoStack.isEmpty()) {
            return null;
        }
        SharedSongSnapshot snapshot = undoStack.pop();
        SharedSongPost post = snapshot.getTargetPost();
        post.markRetracted();
        return post;
    }

    public List<SharedSongPost> getVisiblePosts() {
        return allPosts.stream()
                .filter(post -> !post.isRetracted())
                .collect(Collectors.toList());
    }

    public List<SharedSongPost> getAllPostsIncludingRetracted() {
        return Collections.unmodifiableList(allPosts);
    }
}