package messenger.db;

import messenger.model.Room;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class RoomDaoTest {
    private static final String TEST_URL = System.getenv().getOrDefault(
            "MESSENGER_TEST_DB_URL", "jdbc:mysql://localhost:3306/messenger_test");
    private static final String DB_USER = System.getenv().getOrDefault("MESSENGER_DB_USER", "root");
    private static final String DB_PASSWORD = System.getenv().getOrDefault("MESSENGER_DB_PASSWORD", "");

    private Database db;
    private RoomDao roomDao;

    @BeforeEach
    void setUp() throws SQLException {
        db = new Database(TEST_URL, DB_USER, DB_PASSWORD);
        roomDao = new RoomDao(db);

        try (Connection conn = db.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("DELETE FROM messages");
            stmt.executeUpdate("DELETE FROM users");
            stmt.executeUpdate("DELETE FROM rooms WHERE name <> 'general'");
        }
    }

    @Test
    void generalRoomExists() throws SQLException {
        Room general = roomDao.findByName("general");

        assertNotNull(general);
        assertTrue(general.getId() > 0);
        assertEquals("general", general.getName());
        assertNotNull(general.getCreatedAt());
    }

    @Test
    void findByNameReturnsNullWhenMissing() throws SQLException {
        assertNull(roomDao.findByName("nonexistent"));
    }

    @Test
    void findOrCreateTwiceCreatesOnlyOneRoom() throws SQLException {
        Room first = roomDao.findOrCreate("games");
        Room second = roomDao.findOrCreate("games");

        assertNotNull(first);
        assertEquals(first.getId(), second.getId());
        assertEquals("games", second.getName());
        assertEquals(2, roomDao.findAll().size());
    }

    @Test
    void findAllReturnsRoomsSortedAlphabetically() throws SQLException {
        roomDao.create("zebra");
        roomDao.create("alpha");
        roomDao.create("homework");

        List<Room> rooms = roomDao.findAll();
        List<String> names = rooms.stream().map(Room::getName).toList();

        assertEquals(List.of("alpha", "general", "homework", "zebra"), names);
    }
}
