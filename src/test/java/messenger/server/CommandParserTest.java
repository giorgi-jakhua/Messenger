package messenger.server;

import messenger.exception.InvalidCommandException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CommandParserTest {
    private final CommandParser parser = new CommandParser();

    @Test
    void parsesAllValidCommandsWithRightNameAndArgs() throws InvalidCommandException {
        Command register = parser.parse("REGISTER luka 1234");
        assertEquals("REGISTER", register.getName());
        assertEquals(List.of("luka", "1234"), register.getArgs());
        assertEquals("luka", register.getArg(0));
        assertEquals("1234", register.getArg(1));

        Command login = parser.parse("LOGIN luka 1234");
        assertEquals("LOGIN", login.getName());
        assertEquals(List.of("luka", "1234"), login.getArgs());

        Command msg = parser.parse("MSG hello");
        assertEquals("MSG", msg.getName());
        assertEquals(List.of("hello"), msg.getArgs());

        Command history = parser.parse("HISTORY");
        assertEquals("HISTORY", history.getName());
        assertTrue(history.getArgs().isEmpty());

        Command users = parser.parse("USERS");
        assertEquals("USERS", users.getName());
        assertTrue(users.getArgs().isEmpty());

        Command quit = parser.parse("QUIT");
        assertEquals("QUIT", quit.getName());
        assertTrue(quit.getArgs().isEmpty());

        Command join = parser.parse("JOIN games");
        assertEquals("JOIN", join.getName());
        assertEquals(List.of("games"), join.getArgs());

        Command rooms = parser.parse("ROOMS");
        assertEquals("ROOMS", rooms.getName());
        assertTrue(rooms.getArgs().isEmpty());

        Command whisper = parser.parse("W nino hi");
        assertEquals("W", whisper.getName());
        assertEquals(List.of("nino", "hi"), whisper.getArgs());
    }

    @Test
    void commandNameIsCaseInsensitive() throws InvalidCommandException {
        Command login = parser.parse("login luka 1234");
        assertEquals("LOGIN", login.getName());
        assertEquals(List.of("luka", "1234"), login.getArgs());

        Command join = parser.parse("jOiN Games");
        assertEquals("JOIN", join.getName());
        assertEquals("Games", join.getArg(0));

        Command whisper = parser.parse("w nino hello there");
        assertEquals("W", whisper.getName());
        assertEquals(List.of("nino", "hello there"), whisper.getArgs());
    }

    @Test
    void msgAndWhisperPreserveSpacesInText() throws InvalidCommandException {
        Command msg = parser.parse("MSG hello everyone how are you");
        assertEquals("MSG", msg.getName());
        assertEquals(1, msg.getArgs().size());
        assertEquals("hello everyone how are you", msg.getArg(0));

        Command whisper = parser.parse("W nino come to games right now!");
        assertEquals("W", whisper.getName());
        assertEquals(2, whisper.getArgs().size());
        assertEquals("nino", whisper.getArg(0));
        assertEquals("come to games right now!", whisper.getArg(1));
    }

    @Test
    void emptyAndWhitespaceLinesThrowInvalidCommandException() {
        InvalidCommandException exEmpty = assertThrows(InvalidCommandException.class, () -> parser.parse(""));
        assertEquals("Empty command", exEmpty.getMessage());

        InvalidCommandException exBlank = assertThrows(InvalidCommandException.class, () -> parser.parse("   \t  "));
        assertEquals("Empty command", exBlank.getMessage());

        InvalidCommandException exNull = assertThrows(InvalidCommandException.class, () -> parser.parse(null));
        assertEquals("Empty command", exNull.getMessage());
    }

    @Test
    void unknownCommandThrowsInvalidCommandException() {
        InvalidCommandException ex = assertThrows(InvalidCommandException.class, () -> parser.parse("HELLO"));
        assertEquals("Unknown command: HELLO", ex.getMessage());

        InvalidCommandException exLower = assertThrows(InvalidCommandException.class, () -> parser.parse("hello world"));
        assertEquals("Unknown command: HELLO", exLower.getMessage());
    }

    @Test
    void tooFewArgsThrowInvalidCommandException() {
        InvalidCommandException exLogin = assertThrows(InvalidCommandException.class, () -> parser.parse("LOGIN luka"));
        assertEquals("Usage: LOGIN <username> <password>", exLogin.getMessage());

        assertThrows(InvalidCommandException.class, () -> parser.parse("REGISTER luka"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("MSG"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("MSG   "));
        assertThrows(InvalidCommandException.class, () -> parser.parse("JOIN"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("W"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("W nino"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("W nino   "));
    }

    @Test
    void tooManyArgsThrowInvalidCommandException() {
        assertThrows(InvalidCommandException.class, () -> parser.parse("LOGIN luka 1234 extra"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("REGISTER luka 1234 extra"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("JOIN games extra"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("HISTORY 10"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("USERS all"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("QUIT now"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("ROOMS list"));
    }
}
