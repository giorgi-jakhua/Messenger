package messenger.server;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ChatServiceTest {
    private ChatService chat;

    private static class FakeRecipient implements Recipient {
        private final String username;
        private String room;
        private final List<String> received = new ArrayList<>();

        FakeRecipient(String username, String room) {
            this.username = username;
            this.room = room;
        }

        @Override
        public String getUsername() {
            return username;
        }

        @Override
        public String getCurrentRoom() {
            return room;
        }

        @Override
        public void send(String line) {
            received.add(line);
        }

        List<String> getReceived() {
            return received;
        }
    }

    @BeforeEach
    void setUp() {
        chat = new ChatService();
    }

    @Test
    void addOnlineTwiceWithSameNameReturnsFalse() {
        FakeRecipient first = new FakeRecipient("luka", "general");
        FakeRecipient duplicate = new FakeRecipient("luka", "general");

        assertTrue(chat.addOnline(first));
        assertFalse(chat.addOnline(duplicate));
        assertTrue(chat.isOnline("luka"));
    }

    @Test
    void removeOnlineRemovesUserAndIgnoresUnknown() {
        FakeRecipient luka = new FakeRecipient("luka", "general");
        chat.addOnline(luka);

        chat.removeOnline("luka");
        assertFalse(chat.isOnline("luka"));

        chat.removeOnline("nobody");
        assertFalse(chat.isOnline("nobody"));
    }

    @Test
    void broadcastToRoomReachesOnlyThatRoomAndSkipsExceptUsername() {
        FakeRecipient luka = new FakeRecipient("luka", "general");
        FakeRecipient nino = new FakeRecipient("nino", "general");
        FakeRecipient gio = new FakeRecipient("gio", "games");

        chat.addOnline(luka);
        chat.addOnline(nino);
        chat.addOnline(gio);

        chat.broadcastToRoom("general", "INFO luka joined general", "luka");

        assertTrue(luka.getReceived().isEmpty());
        assertEquals(List.of("INFO luka joined general"), nino.getReceived());
        assertTrue(gio.getReceived().isEmpty());

        chat.broadcastToRoom("general", "MSG [14:05] luka: hi", null);

        assertEquals(List.of("MSG [14:05] luka: hi"), luka.getReceived());
        assertEquals(List.of("INFO luka joined general", "MSG [14:05] luka: hi"), nino.getReceived());
        assertTrue(gio.getReceived().isEmpty());
    }

    @Test
    void sendPrivateDeliversToOnlineUserAndReturnsFalseForOffline() {
        FakeRecipient nino = new FakeRecipient("nino", "games");
        chat.addOnline(nino);

        assertTrue(chat.sendPrivate("nino", "PRIVATE [14:07] luka: hi"));
        assertEquals(List.of("PRIVATE [14:07] luka: hi"), nino.getReceived());

        assertFalse(chat.sendPrivate("ghost", "PRIVATE [14:08] luka: hello"));
    }

    @Test
    void countInRoomCountsOnlyUsersInGivenRoom() {
        chat.addOnline(new FakeRecipient("luka", "general"));
        chat.addOnline(new FakeRecipient("nino", "general"));
        chat.addOnline(new FakeRecipient("gio", "games"));

        assertEquals(2, chat.countInRoom("general"));
        assertEquals(1, chat.countInRoom("games"));
        assertEquals(0, chat.countInRoom("empty"));
    }

    @Test
    void onlineUsersIsSortedAndReturnsDefensiveCopy() {
        chat.addOnline(new FakeRecipient("nino", "games"));
        chat.addOnline(new FakeRecipient("gio", "general"));
        chat.addOnline(new FakeRecipient("luka", "general"));

        List<String> list = chat.onlineUsers();
        assertEquals(List.of("gio (general)", "luka (general)", "nino (games)"), list);

        list.clear();
        list.add("hacked (room)");

        assertEquals(List.of("gio (general)", "luka (general)", "nino (games)"), chat.onlineUsers());
    }
}
