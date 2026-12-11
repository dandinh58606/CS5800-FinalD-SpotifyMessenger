import java.util.List;
import java.util.NoSuchElementException;

public class ConversationSongIterator implements SongMessageIterator {
    private final List<SongMessage> messages;
    private final SongUser participant;
    private int currentIndex = 0;

    public ConversationSongIterator(List<SongMessage> messages, SongUser participant) {
        if (messages == null) {
            throw new IllegalArgumentException("Messages list cannot be null.");
        }
        if (participant == null) {
            throw new IllegalArgumentException("Participant cannot be null.");
        }
        this.messages = messages;
        this.participant = participant;
        advanceToNextVisibleMatch();
    }

    @Override
    public boolean hasNext() {
        return currentIndex < messages.size();
    }

    @Override
    public SongMessage next() {
        if (!hasNext()) {
            throw new NoSuchElementException("No more shared songs in conversation with " + participant.getUsername());
        }
        SongMessage match = messages.get(currentIndex);
        currentIndex++;
        advanceToNextVisibleMatch();
        return match;
    }

    private void advanceToNextVisibleMatch() {
        String targetName = participant.getUsername();
        while (currentIndex < messages.size()) {
            SongMessage candidate = messages.get(currentIndex);
            if (!candidate.isUnsent() && involvesUser(candidate, targetName)) {
                return;
            }
            currentIndex++;
        }
    }

    private boolean involvesUser(SongMessage message, String targetUsername) {
        if (message.getSender().getUsername().equalsIgnoreCase(targetUsername)) {
            return true;
        }
        for (SongUser recipient : message.getRecipients()) {
            if (recipient.getUsername().equalsIgnoreCase(targetUsername)) {
                return true;
            }
        }
        return false;
    }
}