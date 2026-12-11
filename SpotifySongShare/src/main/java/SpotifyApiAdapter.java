import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SpotifyApiAdapter implements SongCatalogClient {
    private static final String TOKEN_ENDPOINT = "https://accounts.spotify.com/api/token";
    private static final String API_BASE_URL = "https://api.spotify.com/v1";
    private static final Properties LOCAL_PROPERTIES = loadLocalProperties();

    private final String appClientId;
    private final String appClientSecret;
    private final HttpClient httpClient;
    private final Map<String, SongTrack> fallbackCatalog = new LinkedHashMap<>();

    private String accessToken;
    private long tokenExpiresAtEpochMs = 0L;
    private boolean available = true;

    public SpotifyApiAdapter() {
        this(
                resolveConfig("SPOTIFY_CLIENT_ID"),
                resolveConfig("SPOTIFY_CLIENT_SECRET")
        );
    }

    public SpotifyApiAdapter(String appClientId, String appClientSecret) {
        this.appClientId = (appClientId == null) ? "" : appClientId.trim();
        this.appClientSecret = (appClientSecret == null) ? "" : appClientSecret.trim();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        seedFallbackCatalog();
    }

    private static Properties loadLocalProperties() {
        Properties props = new Properties();
        try (InputStream input = new FileInputStream("spotify.properties")) {
            props.load(input);
        } catch (IOException ignored) {
            // File is optional; falls back to env vars or offline catalog
        }
        return props;
    }

    private static String resolveConfig(String key) {
        String sysProp = System.getProperty(key);
        if (sysProp != null && !sysProp.isBlank()) {
            return sysProp.trim();
        }
        String env = System.getenv(key);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        String fileProp = LOCAL_PROPERTIES.getProperty(key);
        return (fileProp != null && !fileProp.isBlank()) ? fileProp.trim() : "";
    }

    private void seedFallbackCatalog() {
        List<SongTrack> defaults = List.of(
                new SongTrack("sp-001", "Midnight City", "M83", "Hurry Up, We're Dreaming", "Synthpop", 243000, "spotify:track:sp-001"),
                new SongTrack("sp-002", "Nights", "Frank Ocean", "Blonde", "R&B", 307000, "spotify:track:sp-002"),
                new SongTrack("sp-003", "Let It Happen", "Tame Impala", "Currents", "Psychedelic Pop", 466000, "spotify:track:sp-003"),
                new SongTrack("sp-004", "Veridis Quo", "Daft Punk", "Discovery", "Electronic", 345000, "spotify:track:sp-004"),
                new SongTrack("sp-005", "Redbone", "Childish Gambino", "Awaken, My Love!", "Funk", 326000, "spotify:track:sp-005"),
                new SongTrack("sp-006", "Instant Crush", "Daft Punk", "Random Access Memories", "Electronic", 337000, "spotify:track:sp-006")
        );
        for (SongTrack track : defaults) {
            fallbackCatalog.put(track.getTrackId(), track);
        }
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    @Override
    public SongTrack searchTrackById(String trackId) {
        ensureServiceAvailable();
        if (trackId == null || trackId.isBlank()) {
            throw new IllegalArgumentException("Track ID cannot be null or blank.");
        }

        if (hasLiveCredentials()) {
            try {
                ensureAppToken();
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(API_BASE_URL + "/tracks/" + URLEncoder.encode(trackId.trim(), StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + accessToken)
                        .GET()
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200) {
                    return parseSingleTrackJson(response.body(), trackId.trim());
                }
            } catch (Exception ignored) {
                // Fall back gracefully to local catalog if network/token fails
            }
        }

        return fallbackCatalog.get(trackId.trim());
    }

    @Override
    public List<SongTrack> searchTracksByQuery(String query) {
        ensureServiceAvailable();
        if (query == null || query.isBlank()) {
            return List.of();
        }
        String normalized = query.trim().toLowerCase();

        if (hasLiveCredentials()) {
            try {
                ensureAppToken();
                String encodedQuery = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8);
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(API_BASE_URL + "/search?q=" + encodedQuery + "&type=track&limit=5"))
                        .header("Authorization", "Bearer " + accessToken)
                        .GET()
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200) {
                    List<SongTrack> parsed = parseSearchResultsJson(response.body());
                    if (!parsed.isEmpty()) {
                        return parsed;
                    }
                }
            } catch (Exception ignored) {
                // Fall back gracefully to local catalog if network/token fails
            }
        }

        List<SongTrack> matches = new ArrayList<>();
        for (SongTrack track : fallbackCatalog.values()) {
            if (track.getTitle().toLowerCase().contains(normalized)
                    || track.getArtist().toLowerCase().contains(normalized)
                    || track.getGenre().toLowerCase().contains(normalized)) {
                matches.add(track);
            }
        }
        return matches;
    }

    @Override
    public List<SongTrack> getCatalogTracks() {
        ensureServiceAvailable();
        return Collections.unmodifiableList(new ArrayList<>(fallbackCatalog.values()));
    }

    private boolean hasLiveCredentials() {
        return !appClientId.isBlank()
                && !appClientSecret.isBlank()
                && !appClientId.equals("your_spotify_client_id_here")
                && !appClientSecret.equals("your_spotify_client_secret_here");
    }

    private void ensureServiceAvailable() {
        if (!available) {
            throw new IllegalStateException("Spotify catalog service is currently offline or unavailable.");
        }
    }

    private void ensureAppToken() throws Exception {
        if (accessToken != null && System.currentTimeMillis() < tokenExpiresAtEpochMs) {
            return;
        }
        String credentials = Base64.getEncoder()
                .encodeToString((appClientId + ":" + appClientSecret).getBytes(StandardCharsets.UTF_8));
        HttpRequest tokenRequest = HttpRequest.newBuilder()
                .uri(URI.create(TOKEN_ENDPOINT))
                .header("Authorization", "Basic " + credentials)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("grant_type=client_credentials"))
                .build();

        HttpResponse<String> response = httpClient.send(tokenRequest, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            String token = extractJsonString(response.body(), "access_token");
            if (!token.isBlank()) {
                this.accessToken = token;
                this.tokenExpiresAtEpochMs = System.currentTimeMillis() + 3000_000L;
            }
        }
    }

    private SongTrack parseSingleTrackJson(String json, String fallbackId) {
        String id = extractJsonString(json, "id");
        String title = extractJsonString(json, "name");
        String uri = extractJsonString(json, "uri");
        if (id.isBlank()) id = fallbackId;
        if (title.isBlank()) title = "Unknown Track";
        return new SongTrack(id, title, "Spotify Artist", "Spotify Album", "Pop", 210000, uri);
    }

    private List<SongTrack> parseSearchResultsJson(String json) {
        List<SongTrack> results = new ArrayList<>();
        Pattern itemPattern = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\".*?\"name\"\\s*:\\s*\"([^\"]+)\"", Pattern.DOTALL);
        Matcher matcher = itemPattern.matcher(json);
        while (matcher.find() && results.size() < 5) {
            String id = matcher.group(1);
            String title = matcher.group(2);
            results.add(new SongTrack(id, title, "Spotify Artist", "Spotify Single", "Pop", 210000, "spotify:track:" + id));
        }
        return results;
    }

    private String extractJsonString(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]+)\"");
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? matcher.group(1) : "";
    }
}