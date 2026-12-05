package messenger.server;

import messenger.exception.InvalidCommandException;

import java.util.List;
import java.util.Locale;

public class CommandParser {
    public Command parse(String line) throws InvalidCommandException {
        if (line == null || line.trim().isEmpty()) {
            throw new InvalidCommandException("Empty command");
        }

        String trimmed = line.trim();
        String[] firstSplit = trimmed.split("\\s+", 2);
        String name = firstSplit[0].toUpperCase(Locale.ROOT);
        String rest = firstSplit.length > 1 ? firstSplit[1] : "";

        return switch (name) {
            case "REGISTER" -> parseExactArgs(name, rest, 2, "Usage: REGISTER <username> <password>");
            case "LOGIN" -> parseExactArgs(name, rest, 2, "Usage: LOGIN <username> <password>");
            case "MSG" -> parseRestOfLine(name, rest, "Usage: MSG <text>");
            case "HISTORY" -> parseNoArgs(name, rest, "Usage: HISTORY");
            case "USERS" -> parseNoArgs(name, rest, "Usage: USERS");
            case "QUIT" -> parseNoArgs(name, rest, "Usage: QUIT");
            case "JOIN" -> parseExactArgs(name, rest, 1, "Usage: JOIN <room>");
            case "ROOMS" -> parseNoArgs(name, rest, "Usage: ROOMS");
            case "W" -> parseWhisper(name, rest);
            default -> throw new InvalidCommandException("Unknown command: " + name);
        };
    }

    private Command parseNoArgs(String name, String rest, String usage) throws InvalidCommandException {
        if (!rest.isEmpty()) {
            throw new InvalidCommandException(usage);
        }
        return new Command(name, List.of());
    }

    private Command parseExactArgs(String name, String rest, int expectedCount, String usage) throws InvalidCommandException {
        if (rest.isEmpty()) {
            throw new InvalidCommandException(usage);
        }
        String[] tokens = rest.split("\\s+");
        if (tokens.length != expectedCount) {
            throw new InvalidCommandException(usage);
        }
        return new Command(name, List.of(tokens));
    }

    private Command parseRestOfLine(String name, String rest, String usage) throws InvalidCommandException {
        if (rest.isEmpty()) {
            throw new InvalidCommandException(usage);
        }
        return new Command(name, List.of(rest));
    }

    private Command parseWhisper(String name, String rest) throws InvalidCommandException {
        if (rest.isEmpty()) {
            throw new InvalidCommandException("Usage: W <username> <text>");
        }
        String[] parts = rest.split("\\s+", 2);
        if (parts.length < 2 || parts[1].isEmpty()) {
            throw new InvalidCommandException("Usage: W <username> <text>");
        }
        return new Command(name, List.of(parts[0], parts[1]));
    }
}
