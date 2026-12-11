import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class ChatHistory implements IterableBySongUser{
    private final List<SongMessage> messages = new ArrayList<>();
    private final Deque<ChatHistoryMemento> undoStack = new ArrayDeque<>();
    private String lastSentMessageId;

    public void addSentMessage(SongMessage message) {
        if (message == null) {
            throw new IllegalArgumentException("SongMessage cannot be null.");
        }
        undoStack.push(saveMemento());
        messages.add(message);
        lastSentMessageId = message.getMessageId();
    }

    public void addReceivedMessage(SongMessage message) {
        if (message == null) {
            throw new IllegalArgumentException("SongMessage cannot be null.");
        }
        messages.add(message);
    }

    public boolean markMessageUnsent(String messageId) {
        boolean updated = false;
        for (SongMessage msg : messages) {
            if (msg.getMessageId().equals(messageId) && !msg.isUnsent()) {
                msg.markUnsent();
                updated = true;
            }
        }
        return updated;
    }

    public Optional<String> undoLastSent() {
        if (undoStack.isEmpty() || lastSentMessageId == null) {
            return Optional.empty();
        }
        String retractedId = lastSentMessageId;
        ChatHistoryMemento previous = undoStack.pop();
        restore(previous);
        return Optional.of(retractedId);
    }

    public List<SongMessage> getVisibleMessages() {
        return messages.stream()
                .filter(msg -> !msg.isUnsent())
                .collect(Collectors.toList());
    }

    public List<SongMessage> getAllMessages() {
        return Collections.unmodifiableList(messages);
    }

    public ChatHistoryMemento saveMemento() {
        return new ChatHistoryMemento(messages, lastSentMessageId);
    }

    public void restore(ChatHistoryMemento memento) {
        if (memento == null) {
            throw new IllegalArgumentException("Memento cannot be null.");
        }
        messages.clear();
        for (SongMessage msg : memento.getSavedMessages()) {
            messages.add(msg.copy());
        }
        this.lastSentMessageId = memento.getLastSentMessageId();
    }

    @Override
    public SongMessageIterator iterator(SongUser participant) {
        return new ConversationSongIterator(getVisibleMessages(), participant);
    }
}