package songchat.messaging;

import songchat.catalog.SongTrack;

import java.util.List;

/**
 * Represents an application member who shares songs, unsends recent posts, and browses friend threads.
 */
public class MusicMember {
    private final String username;
    private final ChatRoomRouter chatRouter;
    private final UserSongInbox inbox;

    public MusicMember(String username, ChatRoomRouter chatRouter) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username cannot be null or blank.");
        }
        if (chatRouter == null) {
            throw new IllegalArgumentException("ChatRoomRouter cannot be null.");
        }
        this.username = username.trim();
        this.chatRouter = chatRouter;
        this.inbox = new UserSongInbox();
    }

    public String getUsername() {
        return username;
    }

    public UserSongInbox getInbox() {
        return inbox;
    }

    public void shareSong(MusicMember recipient, SongTrack track, String caption) {
        shareSong(List.of(recipient), track, caption);
    }

    public void shareSong(List<MusicMember> recipients, SongTrack track, String caption) {
        chatRouter.deliverSong(this, recipients, track, caption);
    }

    public boolean unsendLastSharedSong() {
        return chatRouter.retractLastSharedSong(this);
    }

    public void blockMember(MusicMember memberToBlock) {
        chatRouter.blockMember(this, memberToBlock);
    }

    public ConversationCursor openConversationWith(MusicMember friend) {
        return new FriendThreadCursor(inbox.getVisiblePosts(), this, friend);
    }
}