package songchat.messaging;

import songchat.catalog.SongTrack;
import songchat.notifications.ActivityObserver;

import java.util.ArrayList;
import java.util.List;

/**
 * Central chat hub that coordinates song delivery, unsend retractions, and block enforcement.
 */
public class SongChatHub implements ChatRoomRouter {
    private final MemberDirectory directory = new MemberDirectory();
    private final ChatNotificationDispatcher dispatcher = new ChatNotificationDispatcher();

    public void addObserver(ActivityObserver observer) {
        dispatcher.addObserver(observer);
    }

    public void removeObserver(ActivityObserver observer) {
        dispatcher.removeObserver(observer);
    }

    @Override
    public void registerMember(MusicMember member) {
        directory.register(member);
    }

    @Override
    public void deliverSong(MusicMember sender, List<MusicMember> recipients, SongTrack track, String caption) {
        if (sender == null || track == null || recipients == null || recipients.isEmpty()) {
            throw new IllegalArgumentException("Sender, recipients, and track are required.");
        }
        directory.requireRegistered(sender);

        List<MusicMember> validRecipients = filterAllowedRecipients(sender, recipients);
        if (validRecipients.isEmpty()) {
            return;
        }

        SharedSongPost post = new SharedSongPost(sender, validRecipients, track, caption);
        sender.getInbox().recordSentPost(post);

        for (MusicMember recipient : validRecipients) {
            recipient.getInbox().recordReceivedPost(post);
            dispatcher.notifySongShared(sender.getUsername(), recipient.getUsername(), track, caption);
        }
    }

    @Override
    public boolean retractLastSharedSong(MusicMember sender) {
        if (sender == null) {
            return false;
        }
        SharedSongPost retractedPost = sender.getInbox().popLastSentPostForUndo();
        if (retractedPost == null) {
            return false;
        }

        for (MusicMember recipient : retractedPost.getRecipients()) {
            dispatcher.notifySongRetracted(sender.getUsername(), recipient.getUsername(), retractedPost.getTrack());
        }
        return true;
    }

    @Override
    public void blockMember(MusicMember blocker, MusicMember blockedMember) {
        directory.block(blocker, blockedMember);
    }

    @Override
    public boolean isBlocked(MusicMember recipient, MusicMember sender) {
        return directory.isBlocked(recipient, sender);
    }

    @Override
    public List<MusicMember> getRegisteredMembers() {
        return directory.getAllMembers();
    }

    private List<MusicMember> filterAllowedRecipients(MusicMember sender, List<MusicMember> recipients) {
        List<MusicMember> allowed = new ArrayList<>();
        for (MusicMember recipient : recipients) {
            if (recipient == null) {
                continue;
            }
            directory.requireRegistered(recipient);
            if (recipient.getUsername().equalsIgnoreCase(sender.getUsername())) {
                continue;
            }
            if (directory.isBlocked(recipient, sender)) {
                dispatcher.notifySystemAlert(
                        sender.getUsername(),
                        "Delivery blocked: " + recipient.getUsername()
                                + " has blocked messages from " + sender.getUsername() + "."
                );
                continue;
            }
            allowed.add(recipient);
        }
        return allowed;
    }
}