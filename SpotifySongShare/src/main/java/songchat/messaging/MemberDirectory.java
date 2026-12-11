package songchat.messaging;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tracks registered chat members and manages per-member block lists.
 */
public class MemberDirectory {
    private final Map<String, MusicMember> membersByUsername = new LinkedHashMap<>();
    private final Map<String, Set<String>> blockedUsersByMember = new HashMap<>();

    public void register(MusicMember member) {
        if (member == null) {
            throw new IllegalArgumentException("Member cannot be null.");
        }
        String key = member.getUsername().toLowerCase();
        membersByUsername.put(key, member);
        blockedUsersByMember.putIfAbsent(key, new HashSet<>());
    }

    public void requireRegistered(MusicMember member) {
        if (member == null || !membersByUsername.containsKey(member.getUsername().toLowerCase())) {
            String name = (member == null) ? "null" : member.getUsername();
            throw new IllegalStateException("Member is not registered in SongChatHub: " + name);
        }
    }

    public void block(MusicMember blocker, MusicMember target) {
        requireRegistered(blocker);
        requireRegistered(target);
        blockedUsersByMember
                .computeIfAbsent(blocker.getUsername().toLowerCase(), k -> new HashSet<>())
                .add(target.getUsername().toLowerCase());
    }

    public boolean isBlocked(MusicMember recipient, MusicMember sender) {
        if (recipient == null || sender == null) {
            return false;
        }
        Set<String> blockedSet = blockedUsersByMember.getOrDefault(
                recipient.getUsername().toLowerCase(), Collections.emptySet()
        );
        return blockedSet.contains(sender.getUsername().toLowerCase());
    }

    public List<MusicMember> getAllMembers() {
        return new ArrayList<>(membersByUsername.values());
    }
}