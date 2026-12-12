import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import songchat.catalog.SongTrack;
import songchat.messaging.MusicMember;
import songchat.messaging.SongChatHub;
import songchat.notifications.MemberAlertFeed;

import static org.junit.jupiter.api.Assertions.*;

class SongMessagingAndPrivacyTest {

    private SongChatHub chatHub;
    private MusicMember alex;
    private MusicMember maya;
    private MusicMember liam;
    private MemberAlertFeed alexAlerts;
    private MemberAlertFeed mayaAlerts;
    private MemberAlertFeed liamAlerts;
    private SongTrack midnightCity;
    private SongTrack nights;

    @BeforeEach
    void setUp() {
        chatHub = new SongChatHub();
        alex = new MusicMember("alex", chatHub);
        maya = new MusicMember("maya", chatHub);
        liam = new MusicMember("liam", chatHub);

        chatHub.registerMember(alex);
        chatHub.registerMember(maya);
        chatHub.registerMember(liam);

        alexAlerts = new MemberAlertFeed("alex");
        mayaAlerts = new MemberAlertFeed("maya");
        liamAlerts = new MemberAlertFeed("liam");

        chatHub.addObserver(alexAlerts);
        chatHub.addObserver(mayaAlerts);
        chatHub.addObserver(liamAlerts);

        midnightCity = new SongTrack("sp-001", "Midnight City", "M83", "Synthpop", 243);
        nights = new SongTrack("sp-002", "Nights", "Frank Ocean", "R&B", 307);
    }

    @Test
    void sharesSongBetweenFriendsAndNotifiesRecipient() {
        alex.shareSong(maya, midnightCity, "Late night study track");

        assertEquals(1, alex.getInbox().getVisiblePosts().size());
        assertEquals(1, maya.getInbox().getVisiblePosts().size());
        assertEquals(0, liam.getInbox().getVisiblePosts().size());
        assertFalse(mayaAlerts.getAlerts().isEmpty());
        assertTrue(mayaAlerts.getAlerts().get(0).contains("Midnight City"));
    }

    @Test
    void unsendLastSharedSongHidesPostFromVisibleInboxWhilePreservingRecord() {
        alex.shareSong(maya, nights, "Oops wrong song");
        assertEquals(1, maya.getInbox().getVisiblePosts().size());

        boolean unsent = alex.unsendLastSharedSong();
        assertTrue(unsent);
        assertEquals(0, alex.getInbox().getVisiblePosts().size());
        assertEquals(0, maya.getInbox().getVisiblePosts().size());
        assertEquals(1, maya.getInbox().getAllPostsIncludingRetracted().size());
        assertTrue(maya.getInbox().getAllPostsIncludingRetracted().get(0).isRetracted());
    }

    @Test
    void blockingSenderPreventsDeliveryAndAlertsSender() {
        liam.blockMember(alex);
        alex.shareSong(liam, midnightCity, "Check this out");

        assertEquals(0, liam.getInbox().getVisiblePosts().size());
        assertFalse(alexAlerts.getAlerts().isEmpty());
        assertTrue(alexAlerts.getAlerts().get(0).toLowerCase().contains("blocked"));
    }
}