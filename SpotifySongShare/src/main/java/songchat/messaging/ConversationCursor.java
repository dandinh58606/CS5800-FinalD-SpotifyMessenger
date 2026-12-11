package songchat.messaging;

/**
 * Defines sequential traversal over song posts in a conversation thread.
 */
public interface ConversationCursor {
    boolean hasNext();
    SharedSongPost next();
}