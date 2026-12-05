package messenger.db;

import messenger.exception.UsernameTakenException;
import messenger.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class UserDaoTest {
    private static final String TEST_URL = System.getenv().getOrDefault(
            "MESSENGER_TEST_DB_URL", "jdbc:mysql://localhost:3306/messenger_test");
    private static final String DB_USER = System.getenv().getOrDefault("MESSENGER_DB_USER", "root");
    private static final String DB_PASSWORD = System.getenv().getOrDefault("MESSENGER_DB_PASSWORD", "");

    private Database db;
    private UserDao userDao;

    @BeforeEach
    void setUp() throws SQLException {
        db = new Database(TEST_URL, DB_USER, DB_PASSWORD);
        userDao = new UserDao(db);

        try (Connection conn = db.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("DELETE FROM messages");
            stmt.executeUpdate("DELETE FROM users");
            stmt.executeUpdate("DELETE FROM rooms WHERE name <> 'general'");
        }
    }

    @Test
    void registerReturnsUserWithGeneratedId() throws Exception {
        User user = userDao.register("luka", "1234");

        assertNotNull(user);
        assertTrue(user.getId() > 0);
        assertEquals("luka", user.getUsername());
        assertEquals("1234", user.getPassword());
        assertNotNull(user.getCreatedAt());
    }

    @Test
    void registerDuplicateUsernameThrowsUsernameTakenException() throws Exception {
        userDao.register("luka", "1234");

        UsernameTakenException ex = assertThrows(
                UsernameTakenException.class,
                () -> userDao.register("luka", "5678")
        );
        assertEquals("Username luka is taken", ex.getMessage());
    }

    @Test
    void findByUsernameReturnsNullForUnknownUser() throws Exception {
        assertNull(userDao.findByUsername("ghost"));
    }

    @Test
    void findByUsernameAndFindByIdReturnRegisteredUser() throws Exception {
        User created = userDao.register("nino", "pass123");

        User byName = userDao.findByUsername("nino");
        assertNotNull(byName);
        assertEquals(created.getId(), byName.getId());

        User byId = userDao.findById(created.getId());
        assertNotNull(byId);
        assertEquals("nino", byId.getUsername());

        assertNull(userDao.findById(-1));
    }

    @Test
    void checkLoginWorksForRightAndWrongPassword() throws Exception {
        userDao.register("gio", "secret");

        User ok = userDao.checkLogin("gio", "secret");
        assertNotNull(ok);
        assertEquals("gio", ok.getUsername());

        assertNull(userDao.checkLogin("gio", "wrong"));
        assertNull(userDao.checkLogin("nobody", "secret"));
    }
}
