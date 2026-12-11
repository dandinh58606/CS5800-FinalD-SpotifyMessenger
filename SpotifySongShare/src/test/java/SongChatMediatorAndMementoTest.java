import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

class SongChatMediatorAndMementoTest {

    private SongChatRoomMediator mediator;
    private SongUser alice;
    private SongUser bob;
    private SongUser charlie;

    private UserNotificationListener aliceListener;
    private UserNotificationListener bobListener;
    private UserNotificationListener charlieListener;

    private SongTrack midnightCity;
    private SongTrack nights;

    @BeforeEach
    void setUp() {
        mediator = new SongChatRoomMediator();
        alice = new SongUser("Alice", mediator);
        bob = new SongUser("Bob", mediator);
        charlie = new SongUser("Charlie", mediator);

        mediator.registerUser(alice);
        mediator.registerUser(bob);
        mediator.registerUser(charlie);

        aliceListener = new UserNotificationListener("Alice");
        bobListener = new UserNotificationListener("Bob");
        charlieListener = new UserNotificationListener("Charlie");

        mediator.addObserver(aliceListener);
        mediator.addObserver(bobListener);
        mediator.addObserver(charlieListener);

        midnightCity = new SongTrack("sp-001", "Midnight City", "M83", "Hurry Up, We're Dreaming", "Synthpop", 243000, "spotify:track:sp-001");
        nights = new SongTrack("sp-002", "Nights", "Frank Ocean", "Blonde", "R&B", 307000, "spotify:track:sp-002");
    }

    @Test
    void sharesSongOneOnOneAndNotifiesRecipientObserver() {
        alice.shareSong(bob, midnightCity, "Late night drive vibe");

        assertEquals(1, alice.getHistory().getVisibleMessages().size());
        assertEquals(1, bob.getHistory().getVisibleMessages().size());
        assertEquals(0, charlie.getHistory().getVisibleMessages().size());
        assertEquals(1, bobListener.getNotificationLog().size());
        assertTrue(bobListener.getNotificationLog().get(0).contains("Midnight City"));
    }

    @Test
    void unsendLastSongHidesSongFromSenderAndRecipients() {
        alice.shareSong(Arrays.asList(bob, charlie), nights, "Oops wrong group");
        assertEquals(1, bob.getHistory().getVisibleMessages().size());
        assertEquals(1, charlie.getHistory().getVisibleMessages().size());

        boolean undone = alice.unsendLastSong();
        assertTrue(undone);

        // Hidden from visible views for sender and all recipients
        assertEquals(0, alice.getHistory().getVisibleMessages().size());
        assertEquals(0, bob.getHistory().getVisibleMessages().size());
        assertEquals(0, charlie.getHistory().getVisibleMessages().size());

        // Still preserved in underlying recipient history as marked unsent (soft-retracted)
        assertEquals(1, bob.getHistory().getAllMessages().size());
        assertTrue(bob.getHistory().getAllMessages().get(0).isUnsent());
    }

    @Test
    void blockedUserDoesNotDeliverAndNotifiesSender() {
        bob.blockUser(charlie);
        charlie.shareSong(Arrays.asList(alice, bob), midnightCity, "Check this out!");

        // Delivered to Alice, blocked from Bob
        assertEquals(1, alice.getHistory().getVisibleMessages().size());
        assertEquals(0, bob.getHistory().getVisibleMessages().size());

        // Charlie receives explicit delivery-blocked alert
        assertEquals(1, charlieListener.getNotificationLog().size());
        assertTrue(charlieListener.getNotificationLog().get(0).contains("Delivery blocked"));
        assertTrue(charlieListener.getNotificationLog().get(0).contains("Bob"));
    }
}