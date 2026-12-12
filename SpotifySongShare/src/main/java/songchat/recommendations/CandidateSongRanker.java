package songchat.recommendations;

import songchat.catalog.SongTrack;
import songchat.messaging.MusicMember;
import songchat.messaging.SharedSongPost;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Filters out songs a member has already sent or received and caps recommendations to a requested limit.
 */
public class CandidateSongRanker {

    public Set<String> collectKnownTrackIds(MusicMember member) {
        Set<String> knownIds = new HashSet<>();
        if (member == null) {
            return knownIds;
        }
        for (SharedSongPost post : member.getInbox().getAllPostsIncludingRetracted()) {
            knownIds.add(post.getTrack().getTrackId().toLowerCase());
        }
        return knownIds;
    }

    public List<SongTrack> selectFreshTracks(List<SongTrack> candidates, Set<String> excludedTrackIds, int maxResults) {
        if (candidates == null || candidates.isEmpty() || maxResults <= 0) {
            return List.of();
        }
        Set<String> seenInBatch = new HashSet<>();
        List<SongTrack> selected = new ArrayList<>();

        for (SongTrack track : candidates) {
            if (track == null) {
                continue;
            }
            String normalizedId = track.getTrackId().toLowerCase();
            if (excludedTrackIds.contains(normalizedId) || !seenInBatch.add(normalizedId)) {
                continue;
            }
            selected.add(track);
            if (selected.size() >= maxResults) {
                break;
            }
        }
        return selected;
    }
}