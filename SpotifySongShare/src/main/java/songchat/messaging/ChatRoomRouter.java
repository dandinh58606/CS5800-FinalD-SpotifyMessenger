package songchat.messaging;

import songchat.catalog.SongTrack;

import java.util.List;

/**
 * Coordinates song sharing, post retraction, and member blocking without direct coupling between users.
 */
public interface ChatRoomRouter {
    void registerMember(MusicMember member);
    void deliverSong(MusicMember sender, List<MusicMember> recipients, SongTrack track, String caption);
    boolean retractLastSharedSong(MusicMember sender);
    void blockMember(MusicMember blocker, MusicMember blockedMember);
    boolean isBlocked(MusicMember recipient, MusicMember sender);
    List<MusicMember> getRegisteredMembers();
}