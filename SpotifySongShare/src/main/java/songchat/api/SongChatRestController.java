package songchat.api;

import songchat.catalog.MusicCatalogService;
import songchat.catalog.SongTrack;
import songchat.messaging.ChatRoomRouter;
import songchat.messaging.MusicMember;
import songchat.messaging.SharedSongPost;
import songchat.recommendations.SongDiscoveryEngine;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * REST-style API controller exposing song search, song sharing, unsend,
 * conversation history, and personalized recommendation endpoints.
 */
public class SongChatRestController {
    private final MusicCatalogService catalog;
    private final ChatRoomRouter chatRouter;
    private final SongDiscoveryEngine discoveryEngine;
    private final SongEventPublisher eventPublisher;
    private final Map<String, MusicMember> membersByUsername = new LinkedHashMap<>();

    public SongChatRestController(
            MusicCatalogService catalog,
            ChatRoomRouter chatRouter,
            SongDiscoveryEngine discoveryEngine,
            SongEventPublisher eventPublisher
    ) {
        if (catalog == null || chatRouter == null || discoveryEngine == null || eventPublisher == null) {
            throw new IllegalArgumentException("Catalog, chatRouter, discoveryEngine, and eventPublisher are required.");
        }
        this.catalog = catalog;
        this.chatRouter = chatRouter;
        this.discoveryEngine = discoveryEngine;
        this.eventPublisher = eventPublisher;
    }

    public MusicMember registerUser(String username) {
        MusicMember member = new MusicMember(username, chatRouter);
        chatRouter.registerMember(member);
        membersByUsername.put(member.getUsername().toLowerCase(), member);
        return member;
    }

    public List<SongTrack> searchCatalog(String query) {
        return catalog.searchTracks(query);
    }

    public ApiResponse shareSong(String senderUsername, String recipientUsername, String trackId, String caption) {
        MusicMember sender = requireMember(senderUsername);
        MusicMember recipient = requireMember(recipientUsername);
        SongTrack track = catalog.findTrackById(trackId);
        if (track == null) {
            return new ApiResponse(404, "Track not found: " + trackId);
        }

        sender.shareSong(recipient, track, caption);
        eventPublisher.publish(new SongActivityEvent(
                "SONG_SHARED",
                sender.getUsername(),
                recipient.getUsername(),
                track.getTrackId(),
                track.getTitle(),
                caption
        ));
        return new ApiResponse(200, "Shared " + track.getTitle() + " from " + sender.getUsername() + " to " + recipient.getUsername());
    }

    public ApiResponse unsendLastSong(String senderUsername) {
        MusicMember sender = requireMember(senderUsername);
        boolean unsent = sender.unsendLastSharedSong();
        if (!unsent) {
            return new ApiResponse(409, "No shared song available to unsend for " + sender.getUsername());
        }
        eventPublisher.publish(new SongActivityEvent(
                "SONG_RETRACTED",
                sender.getUsername(),
                "",
                "",
                "",
                "Last shared song retracted"
        ));
        return new ApiResponse(200, "Unsent last shared song for " + sender.getUsername());
    }

    public List<SongTrack> getRecommendations(String username, int limit) {
        MusicMember member = requireMember(username);
        List<SongTrack> recs = discoveryEngine.generateRecommendations(member, limit);
        eventPublisher.publish(new SongActivityEvent(
                "RECOMMENDATIONS_GENERATED",
                "SYSTEM",
                member.getUsername(),
                "",
                "",
                discoveryEngine.getAlgorithm().getAlgorithmName()
        ));
        return recs;
    }

    public List<SharedSongPost> getVisibleInbox(String username) {
        return requireMember(username).getInbox().getVisiblePosts();
    }

    private MusicMember requireMember(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username cannot be null or blank.");
        }
        MusicMember member = membersByUsername.get(username.trim().toLowerCase());
        if (member == null) {
            throw new IllegalArgumentException("Unknown user: " + username);
        }
        return member;
    }

    public record ApiResponse(int statusCode, String message) {
    }
}