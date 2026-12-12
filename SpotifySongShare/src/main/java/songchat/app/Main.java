package songchat.app;

import songchat.api.KafkaSongEventConsumer;
import songchat.api.KafkaSongEventProducer;
import songchat.api.SongChatRestController;
import songchat.catalog.SongTrack;
import songchat.messaging.ConversationCursor;
import songchat.messaging.MusicMember;
import songchat.messaging.SharedSongPost;
import songchat.notifications.MemberAlertFeed;
import songchat.recommendations.FriendActivityAlgorithm;

import java.time.Duration;
import java.util.List;

/**
 * Everyday walkthrough of SongChat: friends sharing songs, unsending a mistaken share,
 * reading a chat thread, blocking unwanted messages, and getting song recommendations.
 */
public class Main {
    public static void main(String[] args) {
        SongChatServiceAssembler services = new SongChatServiceAssembler();
        SongChatRestController api = services.getRestController();
        KafkaSongEventProducer producer = services.getEventProducer();
        KafkaSongEventConsumer consumer = services.getEventConsumer();

        MusicMember alex = api.registerUser("alex");
        MusicMember maya = api.registerUser("maya");
        MusicMember liam = api.registerUser("liam");

        MemberAlertFeed alexAlerts = new MemberAlertFeed("alex");
        MemberAlertFeed mayaAlerts = new MemberAlertFeed("maya");
        MemberAlertFeed liamAlerts = new MemberAlertFeed("liam");

        services.getChatHub().addObserver(alexAlerts);
        services.getChatHub().addObserver(mayaAlerts);
        services.getChatHub().addObserver(liamAlerts);
        services.getDiscoveryEngine().addObserver(alexAlerts);
        consumer.addObserver(mayaAlerts);

        System.out.println("=== SongChat: Friday Music Hangout ===\n");

        // Alex looks for synthpop tracks and sends one to Maya
        List<SongTrack> synthpopSongs = api.searchCatalog("Synthpop");
        if (!synthpopSongs.isEmpty()) {
            SongTrack pickForMaya = synthpopSongs.get(0);
            api.shareSong("alex", "maya", pickForMaya.getTrackId(), "Good song for late-night studying");
            System.out.println("Alex sent Maya: " + pickForMaya.formatTrackLabel() + " — \"Good song for late-night studying\"");
        }

        // Maya replies with a track she's been playing
        api.shareSong("maya", "alex", "sp-002", "Been on repeat all week");
        System.out.println("Maya sent Alex: \"Nights\" by Frank Ocean — \"Been on repeat all week\"");

        // Alex accidentally shares a track meant for someone else, then unsends it
        api.shareSong("alex", "maya", "sp-004", "Wrong chat!");
        boolean unsent = api.unsendLastSong("alex").statusCode() == 200;
        System.out.println("Alex shared a song by mistake and unsent it: " + (unsent ? "done" : "nothing to unsend"));

        // Alex opens the chat thread with Maya to see what's currently visible
        System.out.println("\nChat thread between Alex and Maya:");
        ConversationCursor thread = alex.openConversationWith(maya);
        while (thread.hasNext()) {
            SharedSongPost post = thread.next();
            String captionPart = post.getCaption().isBlank() ? "" : " (\"" + post.getCaption() + "\")";
            System.out.println("  " + post.getSender().getUsername() + ": " + post.getTrack().formatTrackLabel() + captionPart);
        }

        // Liam blocks Alex so he doesn't get unwanted song pings
        liam.blockMember(alex);
        alex.shareSong(liam, new SongTrack("sp-005", "Redbone", "Childish Gambino", "Funk", 326), "You have to hear this");
        System.out.println("\nLiam blocked Alex — messages from Alex won't land in Liam's inbox ("
                + liam.getInbox().getVisiblePosts().size() + " visible songs in Liam's inbox).");

        // Alex checks song recommendations based on taste first, then what friends are sharing
        System.out.println("\nRecommended for Alex (based on genres Alex likes):");
        for (SongTrack track : api.getRecommendations("alex", 2)) {
            System.out.println("  - " + track.formatTrackLabel());
        }

        services.getDiscoveryEngine().setAlgorithm(new FriendActivityAlgorithm());
        System.out.println("\nRecommended for Alex (based on what friends are sharing):");
        for (SongTrack track : api.getRecommendations("alex", 2)) {
            System.out.println("  - " + track.formatTrackLabel());
        }

        // Poll Kafka only if a live broker is actually listening on localhost:9092
        if (producer.isBrokerReachable()) {
            consumer.pollFromBroker(Duration.ofMillis(500));
        }

        // Show recent notifications Maya and Alex received
        System.out.println("\nMaya's recent notifications:");
        for (String alert : mayaAlerts.getAlerts()) {
            System.out.println("  * " + alert);
        }

        System.out.println("\nAlex's recent notifications:");
        for (String alert : alexAlerts.getAlerts()) {
            System.out.println("  * " + alert);
        }
    }
}