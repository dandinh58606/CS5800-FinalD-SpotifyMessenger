package songchat.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts OAuth tokens and SongTrack objects from raw Spotify Web API JSON responses.
 */
public class SpotifyJsonParser {
    private static final Pattern ACCESS_TOKEN_PATTERN = Pattern.compile("\"access_token\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern TRACK_ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*\"([a-zA-Z0-9]{22})\"");
    private static final Pattern NAME_PATTERN = Pattern.compile("\"name\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern DURATION_PATTERN = Pattern.compile("\"duration_ms\"\\s*:\\s*(\\d+)");

    public String extractAccessToken(String tokenJson) {
        Matcher matcher = ACCESS_TOKEN_PATTERN.matcher(tokenJson);
        if (matcher.find()) {
            return matcher.group(1);
        }
        throw new IllegalStateException("Spotify response did not contain an access_token.");
    }

    public SongTrack parseTrackByIdResponse(String trackId, String trackJson) {
        Matcher nameMatcher = NAME_PATTERN.matcher(trackJson);
        Matcher durationMatcher = DURATION_PATTERN.matcher(trackJson);

        String title = nameMatcher.find() ? nameMatcher.group(1) : null;
        if (title == null) {
            return null;
        }
        String artist = nameMatcher.find() ? nameMatcher.group(1) : "Spotify Artist";
        int durationSeconds = durationMatcher.find()
                ? Integer.parseInt(durationMatcher.group(1)) / 1000
                : 180;

        return new SongTrack(trackId, title, artist, "Spotify", durationSeconds);
    }

    public List<SongTrack> parseSearchResponse(String searchJson) {
        List<SongTrack> tracks = new ArrayList<>();
        Matcher idMatcher = TRACK_ID_PATTERN.matcher(searchJson);
        Matcher nameMatcher = NAME_PATTERN.matcher(searchJson);

        while (idMatcher.find() && nameMatcher.find()) {
            String id = idMatcher.group(1);
            String title = nameMatcher.group(1);
            String artist = nameMatcher.find() ? nameMatcher.group(1) : "Spotify Artist";
            tracks.add(new SongTrack(id, title, artist, "Spotify", 200));
        }
        return tracks;
    }
}