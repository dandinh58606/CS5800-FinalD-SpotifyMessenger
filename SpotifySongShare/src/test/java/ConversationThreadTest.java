import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import songchat.catalog.SongTrack;
import songchat.messaging.ConversationCursor;
import songchat.messaging.MusicMember;
import songchat.messaging.SongChatHub;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

class ConversationThreadTest {

    private SongChatHub chatHub;
    private MusicMember alex;
    private MusicMember maya;
    private MusicMember liam;
    private SongTrack track1;
    private SongTrack track2;
    private SongTrack track3;

    @BeforeEach
    void setUp() {
        chatHub = new SongChatHub();
        alex = new MusicMember("alex", chatHub);
        maya = new MusicMember("maya", chatHub);
        liam = new MusicMember("liam", chatHub);

        chatHub.registerMember(alex);
        chatHub.registerMember(maya);
        chatHub.registerMember(liam);

        track1 = new SongTrack("sp-001", "Midnight City", "M83", "Synthpop", 243);
        track2 = new SongTrack("sp-002", "Nights", "Frank Ocean", "R&B", 307);
        track3 = new SongTrack("sp-003", "Let It Happen", "Tame Impala", "Psychedelic Pop", 466);
    }

    @Test
    void iteratesOnlyTwoWayPostsBetweenSelectedFriends() {
        alex.shareSong(maya, track1, "For Maya");
        maya.shareSong(alex, track2, "Reply to Alex");
        alex.shareSong(liam, track3, "Only for Liam");

        ConversationCursor cursor = alex.openConversationWith(maya);
        List<String> titles = new ArrayList<>();
        while (cursor.hasNext()) {
            titles.add(cursor.next().getTrack().getTitle());
        }

        assertEquals(List.of("Midnight City", "Nights"), titles);
        assertThrows(NoSuchElementException.class, cursor::next);
    }

    @Test
    void skipsRetractedSongsWhenIteratingThread() {
        alex.shareSong(maya, track1, "Keep this one");
        alex.shareSong(maya, track2, "Retract this one");
        alex.unsendLastSharedSong();

        ConversationCursor cursor = maya.openConversationWith(alex);
        assertTrue(cursor.hasNext());
        assertEquals("Midnight City", cursor.next().getTrack().getTitle());
        assertFalse(cursor.hasNext());
    }
}