import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import static org.junit.jupiter.api.Assertions.*;

class ConversationSongIteratorTest {

    private SongChatRoomMediator mediator;
    private SongUser alice;
    private SongUser bob;
    private SongUser charlie;

    private SongTrack track1;
    private SongTrack track2;
    private SongTrack track3;

    @BeforeEach
    void setUp() {
        mediator = new SongChatRoomMediator();
        alice = new SongUser("Alice", mediator);
        bob = new SongUser("Bob", mediator);
        charlie = new SongUser("Charlie", mediator);

        mediator.registerUser(alice);
        mediator.registerUser(bob);
        mediator.registerUser(charlie);

        track1 = new SongTrack("sp-001", "Midnight City", "M83", "Hurry Up, We're Dreaming", "Synthpop", 243000, "spotify:track:sp-001");
        track2 = new SongTrack("sp-002", "Nights", "Frank Ocean", "Blonde", "R&B", 307000, "spotify:track:sp-002");
        track3 = new SongTrack("sp-003", "Let It Happen", "Tame Impala", "Currents", "Psychedelic Pop", 466000, "spotify:track:sp-003");
    }

    @Test
    void iteratesOnlyMessagesWithSpecifiedFriendInBothDirections() {
        alice.shareSong(bob, track1, "For Bob");
        bob.shareSong(alice, track2, "Reply to Alice");
        alice.shareSong(charlie, track3, "Only for Charlie");

        SongMessageIterator aliceWithBob = alice.iterator(bob);
        List<String> titles = new ArrayList<>();
        while (aliceWithBob.hasNext()) {
            titles.add(aliceWithBob.next().getSong().getTitle());
        }

        assertEquals(List.of("Midnight City", "Nights"), titles);
        assertThrows(NoSuchElementException.class, aliceWithBob::next);
    }

    @Test
    void skipsUnsentSongsWhenIteratingConversation() {
        alice.shareSong(bob, track1, "Keep this one");
        alice.shareSong(bob, track2, "Retract this one");
        alice.unsendLastSong();

        SongMessageIterator bobWithAlice = bob.iterator(alice);
        assertTrue(bobWithAlice.hasNext());
        assertEquals("Midnight City", bobWithAlice.next().getSong().getTitle());
        assertFalse(bobWithAlice.hasNext());
    }
}