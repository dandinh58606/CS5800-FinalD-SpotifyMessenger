package songchat.messaging;

import songchat.catalog.SongTrack;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Represents a song post shared by a sender to one or more recipients with an optional caption.
 */
public class SharedSongPost {
    private final String postId;
    private final MusicMember sender;
    private final List<MusicMember> recipients;
    private final SongTrack track;
    private final String caption;
    private final Instant sentAt;
    private boolean retracted;

    public SharedSongPost(MusicMember sender, List<MusicMember> recipients, SongTrack track, String caption) {
        if (sender == null) {
            throw new IllegalArgumentException("Sender cannot be null.");
        }
        if (recipients == null || recipients.isEmpty()) {
            throw new IllegalArgumentException("At least one recipient is required.");
        }
        if (track == null) {
            throw new IllegalArgumentException("Song track cannot be null.");
        }
        this.postId = UUID.randomUUID().toString();
        this.sender = sender;
        this.recipients = List.copyOf(recipients);
        this.track = track;
        this.caption = (caption == null) ? "" : caption.trim();
        this.sentAt = Instant.now();
        this.retracted = false;
    }

    public String getPostId() {
        return postId;
    }

    public MusicMember getSender() {
        return sender;
    }

    public List<MusicMember> getRecipients() {
        return recipients;
    }

    public SongTrack getTrack() {
        return track;
    }

    public String getCaption() {
        return caption;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public boolean isRetracted() {
        return retracted;
    }

    public void markRetracted() {
        this.retracted = true;
    }

    public boolean involvesMembers(MusicMember first, MusicMember second) {
        String firstName = first.getUsername();
        String secondName = second.getUsername();

        boolean firstToSecond = sender.getUsername().equalsIgnoreCase(firstName)
                && recipients.stream().anyMatch(r -> r.getUsername().equalsIgnoreCase(secondName));
        boolean secondToFirst = sender.getUsername().equalsIgnoreCase(secondName)
                && recipients.stream().anyMatch(r -> r.getUsername().equalsIgnoreCase(firstName));

        return firstToSecond || secondToFirst;
    }
}