import java.util.List;

public interface SongChatMediator {
    void registerUser(SongUser user);
    void unregisterUser(SongUser user);
    void addObserver(SongChatObserver observer);
    void sendSong(SongUser sender, List<SongUser> recipients, SongTrack song, String caption);
    boolean unsendLastSong(SongUser sender);
    void blockUser(SongUser blocker, SongUser blocked);
    void unblockUser(SongUser blocker, SongUser blocked);
    boolean isBlocked(SongUser blocker, SongUser candidate);
}