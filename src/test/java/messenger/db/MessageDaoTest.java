package messenger.db;

import messenger.model.Message;
import messenger.model.Room;
import messenger.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MessageDaoTest {
    private static final String TEST_URL = System.getenv().getOrDefault(
            "MESSENGER_TEST_DB_URL", "jdbc:mysql://localhost:3306/messenger_test");
    private static final String DB_USER = System.getenv().getOrDefault("MESSENGER_DB_USER", "root");
    private static final String DB_PASSWORD = System.getenv().getOrDefault("MESSENGER_DB_PASSWORD", "");

    private Database db;
    private UserDao userDao;
    private RoomDao roomDao;
    private MessageDao messageDao;

    @BeforeEach
    void setUp() throws SQLException {
        db = new Database(TEST_URL, DB_USER, DB_PASSWORD);
        userDao = new UserDao(db);
        roomDao = new RoomDao(db);
        messageDao = new MessageDao(db);

        try (Connection conn = db.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("DELETE FROM messages");
            stmt.executeUpdate("DELETE FROM users");
            stmt.executeUpdate("DELETE FROM rooms WHERE name <> 'general'");
        }
    }

    @Test
    void saveRoomAndPrivateMessagesReturnIdSenderNameAndTime() throws Exception {
        User luka = userDao.register("luka", "1234");
        User nino = userDao.register("nino", "1234");
        Room general = roomDao.findByName("general");

        Message roomMsg = messageDao.saveRoomMessage(luka.getId(), general.getId(), "hey guys");
        assertNotNull(roomMsg);
        assertTrue(roomMsg.getId() > 0);
        assertEquals(luka.getId(), roomMsg.getSenderId());
        assertEquals("luka", roomMsg.getSenderName());
        assertEquals(general.getId(), roomMsg.getRoomId());
        assertNull(roomMsg.getReceiverId());
        assertFalse(roomMsg.isPrivate());
        assertEquals("hey guys", roomMsg.getText());
        assertNotNull(roomMsg.getSentAt());
        assertTrue(roomMsg.format().matches("\\[\\d{2}:\\d{2}] luka: hey guys"));

        Message privateMsg = messageDao.savePrivateMessage(luka.getId(), nino.getId(), "come to games!");
        assertNotNull(privateMsg);
        assertTrue(privateMsg.getId() > 0);
        assertEquals(luka.getId(), privateMsg.getSenderId());
        assertEquals("luka", privateMsg.getSenderName());
        assertNull(privateMsg.getRoomId());
        assertEquals(nino.getId(), privateMsg.getReceiverId());
        assertTrue(privateMsg.isPrivate());
        assertEquals("come to games!", privateMsg.getText());
        assertNotNull(privateMsg.getSentAt());

        assertEquals(2, messageDao.count());
        assertNull(messageDao.findById(-1));
    }

    @Test
    void findLastInRoomReturnsNewestLimitOldestFirst() throws Exception {
        User luka = userDao.register("luka", "1234");
        Room general = roomDao.findByName("general");

        for (int i = 1; i <= 25; i++) {
            messageDao.saveRoomMessage(luka.getId(), general.getId(), "msg " + i);
        }

        List<Message> last20 = messageDao.findLastInRoom(general.getId(), 20);
        assertEquals(20, last20.size());
        assertEquals("msg 6", last20.get(0).getText());
        assertEquals("msg 25", last20.get(19).getText());

        for (int i = 0; i < 20; i++) {
            assertEquals("msg " + (i + 6), last20.get(i).getText());
        }
    }

    @Test
    void findLastInRoomExcludesOtherRoomsAndPrivateMessages() throws Exception {
        User luka = userDao.register("luka", "1234");
        User nino = userDao.register("nino", "1234");
        Room general = roomDao.findByName("general");
        Room games = roomDao.create("games");

        messageDao.saveRoomMessage(luka.getId(), general.getId(), "in general");
        messageDao.saveRoomMessage(nino.getId(), games.getId(), "in games");
        messageDao.savePrivateMessage(luka.getId(), nino.getId(), "secret");

        List<Message> generalMsgs = messageDao.findLastInRoom(general.getId(), 20);
        assertEquals(1, generalMsgs.size());
        assertEquals("in general", generalMsgs.get(0).getText());

        List<Message> gamesMsgs = messageDao.findLastInRoom(games.getId(), 20);
        assertEquals(1, gamesMsgs.size());
        assertEquals("in games", gamesMsgs.get(0).getText());

        Room emptyRoom = roomDao.create("empty");
        assertTrue(messageDao.findLastInRoom(emptyRoom.getId(), 20).isEmpty());
    }
}
