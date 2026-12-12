package songchat.catalog;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
Addimport java.time.Duration;
import java.util.Base64;
import java.util.List;

/**
 * Adapter that connects to the Spotify Web API and translates responses into SongTrack objects.
 * Automatically falls back to SampleSongLibrary when API credentials are omitted, timed out, or offline.
 */
public class SpotifyCatalogClient implements MusicCatalogService {
    private static final String TOKEN_ENDPOINT = "https://accounts.spotify.com/api/token";
    private static final String API_BASE_URL = "https://api.spotify.com/v1";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(2);

    private final String clientId;
    private final String clientSecret;
    private final HttpClient httpClient;
    private final SpotifyJsonParser jsonParser;
    private final SampleSongLibrary fallbackLibrary;
    private int apiRequestCount = 0;

    public SpotifyCatalogClient() {
        this(System.getenv("SPOTIFY_CLIENT_ID"), System.getenv("SPOTIFY_CLIENT_SECRET"));
    }

    public SpotifyCatalogClient(String clientId, String clientSecret) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .build();
        this.jsonParser = new SpotifyJsonParser();
        this.fallbackLibrary = new SampleSongLibrary();
    }

    public boolean hasLiveCredentials() {
        return clientId != null && !clientId.isBlank()
                && clientSecret != null && !clientSecret.isBlank();
    }

    public int getApiRequestCount() {
        return apiRequestCount;
    }

    @Override
    public SongTrack findTrackById(String trackId) {
        if (trackId == null || trackId.isBlank()) {
            return null;
        }
        apiRequestCount++;
        String trimmedId = trackId.trim();

        if (hasLiveCredentials()) {
            SongTrack liveTrack = fetchLiveTrackById(trimmedId);
            if (liveTrack != null) {
                return liveTrack;
            }
        }
        return fallbackLibrary.findById(trimmedId);
    }

    @Override
    public List<SongTrack> searchTracks(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        apiRequestCount++;
        String trimmedQuery = query.trim();

        if (hasLiveCredentials()) {
            List<SongTrack> liveMatches = searchLiveTracks(trimmedQuery);
            if (!liveMatches.isEmpty()) {
                return liveMatches;
            }
        }
        return fallbackLibrary.search(trimmedQuery);
    }

    @Override
    public List<SongTrack> getFeaturedTracks() {
        return fallbackLibrary.getAllTracks();
    }

    private SongTrack fetchLiveTrackById(String trackId) {
        try {
            String token = fetchAccessToken();
            String encodedId = URLEncoder.encode(trackId, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_BASE_URL + "/tracks/" + encodedId))
                    .header("Authorization", "Bearer " + token)
                    .timeout(REQUEST_TIMEOUT)
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                return jsonParser.parseTrackByIdResponse(trackId, response.body());
            }
        } catch (Exception ignored) {
            // Fall back to offline sample library
        }
        return null;
    }

    private List<SongTrack> searchLiveTracks(String query) {
        try {
            String token = fetchAccessToken();
            String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_BASE_URL + "/search?q=" + encodedQuery + "&type=track&limit=5"))
                    .header("Authorization", "Bearer " + token)
                    .timeout(REQUEST_TIMEOUT)
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                return jsonParser.parseSearchResponse(response.body());
            }
        } catch (Exception ignored) {
            // Fall back to offline sample library
        }
        return List.of();
    }

    private String fetchAccessToken() throws Exception {
        String encodedAuth = Base64.getEncoder()
                .encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(TOKEN_ENDPOINT))
                .header("Authorization", "Basic " + encodedAuth)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .timeout(REQUEST_TIMEOUT)
                .POST(HttpRequest.BodyPublishers.ofString("grant_type=client_credentials"))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        return jsonParser.extractAccessToken(response.body());
    }
}