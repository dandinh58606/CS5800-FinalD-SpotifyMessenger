package songchat.messaging;

import java.util.List;
import java.util.NoSuchElementException;

/**
 * Concrete cursor that steps sequentially through visible (non-retracted) song posts
 * exchanged between two specific members.
 */
public class FriendThreadCursor implements ConversationCursor {
    private final List<SharedSongPost> threadPosts;
    private int currentIndex = 0;

    public FriendThreadCursor(List<SharedSongPost> inboxPosts, MusicMember owner, MusicMember friend) {
        if (inboxPosts == null || owner == null || friend == null) {
            this.threadPosts = List.of();
        } else {
            this.threadPosts = inboxPosts.stream()
                    .filter(post -> !post.isRetracted())
                    .filter(post -> post.involvesMembers(owner, friend))
                    .toList();
        }
    }

    @Override
    public boolean hasNext() {
        return currentIndex < threadPosts.size();
    }

    @Override
    public SharedSongPost next() {
        if (!hasNext()) {
            throw new NoSuchElementException("No more song posts in this conversation.");
        }
        return threadPosts.get(currentIndex++);
    }
}