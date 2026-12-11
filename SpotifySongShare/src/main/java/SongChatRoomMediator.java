import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class SongChatRoomMediator implements SongChatMediator {
    private final Map<String, SongUser> users = new HashMap<>();
    private final Map<String, Set<String>> blockedByUser = new HashMap<>();
    private final List<SongChatObserver> observers = new ArrayList<>();

    @Override
    public void registerUser(SongUser user) {
        if (user == null) {
            throw new IllegalArgumentException("User cannot be null.");
        }
        String key = normalize(user.getUsername());
        users.put(key, user);
        blockedByUser.putIfAbsent(key, new HashSet<>());
    }

    @Override
    public void unregisterUser(SongUser user) {
        if (user == null) {
            return;
        }
        String key = normalize(user.getUsername());
        users.remove(key);
        blockedByUser.remove(key);
    }

    @Override
    public void addObserver(SongChatObserver observer) {
        if (observer != null) {
            observers.add(observer);
        }
    }

    @Override
    public void sendSong(SongUser sender, List<SongUser> recipients, SongTrack song, String caption) {
        ensureRegistered(sender);
        if (recipients == null || recipients.isEmpty()) {
            throw new IllegalArgumentException("At least one recipient is required.");
        }
        if (song == null) {
            throw new IllegalArgumentException("SongTrack cannot be null.");
        }

        List<SongUser> allowedRecipients = new ArrayList<>();
        for (SongUser recipient : recipients) {
            ensureRegistered(recipient);
            if (isBlocked(recipient, sender)) {
                notifyDeliveryBlocked(sender, recipient, song);
            } else {
                allowedRecipients.add(recipient);
            }
        }

        if (allowedRecipients.isEmpty()) {
            return;
        }

        SongMessage sharedMessage = new SongMessage(sender, allowedRecipients, song, caption);
        sender.getHistory().addSentMessage(sharedMessage);

        for (SongUser recipient : allowedRecipients) {
            recipient.receiveSong(sharedMessage);
        }

        for (SongChatObserver observer : observers) {
            observer.onSongShared(sharedMessage);
        }
    }

    @Override
    public boolean unsendLastSong(SongUser sender) {
        ensureRegistered(sender);
        Optional<String> retractedIdOpt = sender.getHistory().undoLastSent();
        if (retractedIdOpt.isEmpty()) {
            return false;
        }

        String retractedId = retractedIdOpt.get();
        for (SongUser user : users.values()) {
            if (!user.getUsername().equalsIgnoreCase(sender.getUsername())) {
                user.markSongUnsent(retractedId);
            }
        }

        for (SongChatObserver observer : observers) {
            observer.onSongUnsent(retractedId, sender);
        }
        return true;
    }

    @Override
    public void blockUser(SongUser blocker, SongUser blocked) {
        ensureRegistered(blocker);
        ensureRegistered(blocked);
        if (blocker.getUsername().equalsIgnoreCase(blocked.getUsername())) {
            throw new IllegalArgumentException("A user cannot block themselves.");
        }
        blockedByUser.computeIfAbsent(normalize(blocker.getUsername()), k -> new HashSet<>())
                .add(normalize(blocked.getUsername()));
    }

    @Override
    public void unblockUser(SongUser blocker, SongUser blocked) {
        ensureRegistered(blocker);
        ensureRegistered(blocked);
        Set<String> blockedSet = blockedByUser.get(normalize(blocker.getUsername()));
        if (blockedSet != null) {
            blockedSet.remove(normalize(blocked.getUsername()));
        }
    }

    @Override
    public boolean isBlocked(SongUser blocker, SongUser candidate) {
        if (blocker == null || candidate == null) {
            return false;
        }
        Set<String> blockedSet = blockedByUser.getOrDefault(
                normalize(blocker.getUsername()),
                Collections.emptySet()
        );
        return blockedSet.contains(normalize(candidate.getUsername()));
    }

    public List<SongUser> getRegisteredUsers() {
        return Collections.unmodifiableList(new ArrayList<>(users.values()));
    }

    private void notifyDeliveryBlocked(SongUser sender, SongUser blockedRecipient, SongTrack song) {
        for (SongChatObserver observer : observers) {
            observer.onDeliveryBlocked(sender, blockedRecipient, song);
        }
    }

    private void ensureRegistered(SongUser user) {
        if (user == null || !users.containsKey(normalize(user.getUsername()))) {
            throw new IllegalArgumentException("User is not registered with the chat mediator.");
        }
    }

    private String normalize(String username) {
        return username.trim().toLowerCase();
    }
}