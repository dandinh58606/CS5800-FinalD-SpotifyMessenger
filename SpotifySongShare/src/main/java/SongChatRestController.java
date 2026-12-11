import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SongChatRestController {
    private final HttpServer server;
    private final CachingSongProxy catalogProxy;
    private final SongChatRoomMediator mediator;
    private final SongRecommendationService recommendationService;
    private final SongChatEventPublisher eventPublisher;
    private final Map<String, SongUser> userDirectory;

    public SongChatRestController(
            int port,
            CachingSongProxy catalogProxy,
            SongChatRoomMediator mediator,
            SongRecommendationService recommendationService,
            SongChatEventPublisher eventPublisher,
            Map<String, SongUser> userDirectory
    ) throws IOException {
        this.catalogProxy = catalogProxy;
        this.mediator = mediator;
        this.recommendationService = recommendationService;
        this.eventPublisher = eventPublisher;
        this.userDirectory = userDirectory;

        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        registerRoutes();
    }

    private void registerRoutes() {
        server.createContext("/api/songs/search", this::handleSongSearch);
        server.createContext("/api/chat/send", this::handleSendSong);
        server.createContext("/api/chat/undo", this::handleUndoSong);
        server.createContext("/api/users/block", this::handleBlockUser);
        server.createContext("/api/users/history", this::handleConversationHistory);
        server.createContext("/api/users/recommendations", this::handleRecommendations);
    }

    public void start() {
        server.start();
    }

    public void stop() {
        server.stop(0);
    }

    public int getPort() {
        return server.getAddress().getPort();
    }

    private void handleSongSearch(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());
        String query = params.getOrDefault("q", "");
        try {
            List<SongTrack> tracks = catalogProxy.searchTracksByQuery(query);
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < tracks.size(); i++) {
                SongTrack t = tracks.get(i);
                if (i > 0) json.append(",");
                json.append(String.format("{\"trackId\":\"%s\",\"title\":\"%s\",\"artist\":\"%s\",\"genre\":\"%s\"}",
                        escapeJson(t.getTrackId()), escapeJson(t.getTitle()), escapeJson(t.getArtist()), escapeJson(t.getGenre())));
            }
            json.append("]");
            sendJson(exchange, 200, json.toString());
        } catch (IllegalStateException ex) {
            sendJson(exchange, 503, "{\"error\":\"" + escapeJson(ex.getMessage()) + "\"}");
        }
    }

    private void handleSendSong(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());
        SongUser sender = userDirectory.get(params.getOrDefault("sender", "").toLowerCase());
        String[] toNames = params.getOrDefault("to", "").split(",");
        String trackId = params.getOrDefault("trackId", "");
        String caption = params.getOrDefault("caption", "");

        if (sender == null || trackId.isBlank()) {
            sendJson(exchange, 400, "{\"error\":\"Missing valid sender or trackId\"}");
            return;
        }

        List<SongUser> recipients = new ArrayList<>();
        List<String> recipientNames = new ArrayList<>();
        for (String name : toNames) {
            SongUser r = userDirectory.get(name.trim().toLowerCase());
            if (r != null) {
                recipients.add(r);
                recipientNames.add(r.getUsername());
            }
        }

        SongTrack track = catalogProxy.searchTrackById(trackId);
        if (track == null || recipients.isEmpty()) {
            sendJson(exchange, 404, "{\"error\":\"Track or recipients not found\"}");
            return;
        }

        sender.shareSong(recipients, track, caption);
        eventPublisher.publish(new SongChatEvent(
                SongChatEvent.EventType.SONG_SHARED,
                sender.getUsername(),
                recipientNames,
                track.getTrackId(),
                track.getTitle(),
                caption
        ));

        sendJson(exchange, 202, "{\"status\":\"shared\",\"track\":\"" + escapeJson(track.getTitle()) + "\"}");
    }

    private void handleUndoSong(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());
        SongUser sender = userDirectory.get(params.getOrDefault("sender", "").toLowerCase());
        if (sender == null) {
            sendJson(exchange, 400, "{\"error\":\"Unknown sender\"}");
            return;
        }
        boolean undone = sender.unsendLastSong();
        if (undone) {
            eventPublisher.publish(new SongChatEvent(
                    SongChatEvent.EventType.SONG_UNSENT,
                    sender.getUsername(),
                    List.of(),
                    "",
                    "",
                    "Last shared song retracted"
            ));
        }
        sendJson(exchange, 200, "{\"undone\":" + undone + "}");
    }

    private void handleBlockUser(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());
        SongUser blocker = userDirectory.get(params.getOrDefault("blocker", "").toLowerCase());
        SongUser target = userDirectory.get(params.getOrDefault("target", "").toLowerCase());
        if (blocker == null || target == null) {
            sendJson(exchange, 400, "{\"error\":\"Invalid blocker or target\"}");
            return;
        }
        blocker.blockUser(target);
        eventPublisher.publish(new SongChatEvent(
                SongChatEvent.EventType.USER_BLOCKED,
                blocker.getUsername(),
                List.of(target.getUsername()),
                "",
                "",
                blocker.getUsername() + " blocked " + target.getUsername()
        ));
        sendJson(exchange, 200, "{\"blocked\":\"" + escapeJson(target.getUsername()) + "\"}");
    }

    private void handleConversationHistory(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());
        SongUser user = userDirectory.get(params.getOrDefault("user", "").toLowerCase());
        SongUser friend = userDirectory.get(params.getOrDefault("with", "").toLowerCase());
        if (user == null || friend == null) {
            sendJson(exchange, 400, "{\"error\":\"Invalid user or friend\"}");
            return;
        }

        SongMessageIterator iterator = user.iterator(friend);
        StringBuilder json = new StringBuilder("[");
        boolean first = true;
        while (iterator.hasNext()) {
            SongMessage msg = iterator.next();
            if (!first) json.append(",");
            first = false;
            json.append(String.format("{\"sender\":\"%s\",\"title\":\"%s\",\"caption\":\"%s\"}",
                    escapeJson(msg.getSender().getUsername()),
                    escapeJson(msg.getSong().getTitle()),
                    escapeJson(msg.getCaption())));
        }
        json.append("]");
        sendJson(exchange, 200, json.toString());
    }

    private void handleRecommendations(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        Map<String, String> params = parseQueryParams(exchange.getRequestURI().getRawQuery());
        SongUser user = userDirectory.get(params.getOrDefault("user", "").toLowerCase());
        if (user == null) {
            sendJson(exchange, 400, "{\"error\":\"Invalid user\"}");
            return;
        }
        String strategyParam = params.getOrDefault("strategy", "genre").toLowerCase();
        if ("friends".equals(strategyParam)) {
            recommendationService.setStrategy(new FriendActivityStrategy(mediator));
        } else {
            recommendationService.setStrategy(new GenreAffinityStrategy());
        }
        int limit = Integer.parseInt(params.getOrDefault("limit", "2"));
        List<SongTrack> picks = recommendationService.generateRecommendations(user, limit);

        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < picks.size(); i++) {
            SongTrack t = picks.get(i);
            if (i > 0) json.append(",");
            json.append(String.format("{\"trackId\":\"%s\",\"title\":\"%s\",\"artist\":\"%s\"}",
                    escapeJson(t.getTrackId()), escapeJson(t.getTitle()), escapeJson(t.getArtist())));
        }
        json.append("]");
        sendJson(exchange, 200, json.toString());
    }

    private Map<String, String> parseQueryParams(String rawQuery) {
        Map<String, String> result = new HashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) {
            return result;
        }
        for (String pair : rawQuery.split("&")) {
            String[] kv = pair.split("=", 2);
            String key = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String value = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            result.put(key, value);
        }
        return result;
    }

    private void sendJson(HttpExchange exchange, int statusCode, String jsonBody) throws IOException {
        byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private String escapeJson(String input) {
        return input == null ? "" : input.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}