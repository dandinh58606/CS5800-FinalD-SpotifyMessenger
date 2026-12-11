import java.util.Collections;
import java.util.List;

public class SongUser implements IterableBySongUser{
    private final String username;
    private final SongChatMediator mediator;
    private final ChatHistory history = new ChatHistory();

    public SongUser(String username, SongChatMediator mediator) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username cannot be null or blank.");
        }
        if (mediator == null) {
            throw new IllegalArgumentException("SongChatMediator cannot be null.");
        }
        this.username = username.trim();
        this.mediator = mediator;
    }

    public String getUsername() {
        return username;
    }

    public ChatHistory getHistory() {
        return history;
    }

    public void shareSong(SongUser recipient, SongTrack song, String caption) {
        shareSong(Collections.singletonList(recipient), song, caption);
    }

    public void shareSong(List<SongUser> recipients, SongTrack song, String caption) {
        mediator.sendSong(this, recipients, song, caption);
    }

    public boolean unsendLastSong() {
        return mediator.unsendLastSong(this);
    }

    public void blockUser(SongUser target) {
        mediator.blockUser(this, target);
    }

    public void unblockUser(SongUser target) {
        mediator.unblockUser(this, target);
    }

    public void receiveSong(SongMessage message) {
        history.addReceivedMessage(message);
    }

    public void markSongUnsent(String messageId) {
        history.markMessageUnsent(messageId);
    }

    @Override
    public SongMessageIterator iterator(SongUser participant) {
        return history.iterator(participant);
    }
}