import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class SongMessage {
    private final String messageId;
    private final SongUser sender;
    private final List<SongUser> recipients;
    private final SongTrack song;
    private final String caption;
    private final Instant timestamp;
    private boolean unsent;

    public SongMessage(SongUser sender, List<SongUser> recipients, SongTrack song, String caption) {
        this(UUID.randomUUID().toString(), sender, recipients, song, caption, Instant.now(), false);
    }

    private SongMessage(
            String messageId,
            SongUser sender,
            List<SongUser> recipients,
            SongTrack song,
            String caption,
            Instant timestamp,
            boolean unsent
    ) {
        if (sender == null) {
            throw new IllegalArgumentException("Sender cannot be null.");
        }
        if (recipients == null || recipients.isEmpty()) {
            throw new IllegalArgumentException("Recipients cannot be empty.");
        }
        if (song == null) {
            throw new IllegalArgumentException("SongTrack cannot be null.");
        }
        this.messageId = messageId;
        this.sender = sender;
        this.recipients = new ArrayList<>(recipients);
        this.song = song;
        this.caption = (caption == null) ? "" : caption.trim();
        this.timestamp = timestamp;
        this.unsent = unsent;
    }

    public SongMessage copy() {
        return new SongMessage(messageId, sender, recipients, song, caption, timestamp, unsent);
    }

    public String getMessageId() {
        return messageId;
    }

    public SongUser getSender() {
        return sender;
    }

    public List<SongUser> getRecipients() {
        return Collections.unmodifiableList(recipients);
    }

    public SongTrack getSong() {
        return song;
    }

    public String getCaption() {
        return caption;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public boolean isUnsent() {
        return unsent;
    }

    public void markUnsent() {
        this.unsent = true;
    }

    public String toDisplayString() {
        String recipientNames = recipients.stream()
                .map(SongUser::getUsername)
                .collect(Collectors.joining(", "));
        String noteSuffix = caption.isEmpty() ? "" : " — \"" + caption + "\"";
        return String.format("[%s -> %s] %s%s",
                sender.getUsername(), recipientNames, song.toDisplayString(), noteSuffix);
    }
}