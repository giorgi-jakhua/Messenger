package messenger.server;

import messenger.db.MessageDao;
import messenger.db.RoomDao;
import messenger.db.UserDao;
import messenger.exception.InvalidCommandException;
import messenger.exception.UsernameTakenException;
import messenger.model.Message;
import messenger.model.Room;
import messenger.model.User;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ClientHandler implements Runnable, Recipient {
    private static final int HISTORY_LIMIT = 20;
    private static final int MAX_MESSAGE_LENGTH = 500;

    private final Socket socket;
    private final BufferedReader in;
    private final PrintWriter out;
    private final ChatService chat;
    private final UserDao users;
    private final RoomDao rooms;
    private final MessageDao messages;
    private final CommandParser parser = new CommandParser();

    private volatile User user;
    private volatile Room currentRoom;
    private boolean running = true;

    public ClientHandler(Socket socket, ChatService chat, UserDao users, RoomDao rooms, MessageDao messages) throws IOException {
        this.socket = socket;
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        this.out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        this.chat = chat;
        this.users = users;
        this.rooms = rooms;
        this.messages = messages;
    }

    @Override
    public void run() {
        try {
            String line;
            while (running && (line = in.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                handleLine(line);
            }
        } catch (IOException ignored) {
        } finally {
            logout();
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    private void handleLine(String line) {
        try {
            Command command = parser.parse(line);
            String name = command.getName();

            if (user == null && !name.equals("REGISTER") && !name.equals("LOGIN") && !name.equals("QUIT")) {
                send("ERROR Please log in first");
                return;
            }

            switch (name) {
                case "REGISTER" -> handleRegister(command);
                case "LOGIN" -> handleLogin(command);
                case "MSG" -> handleMsg(command);
                case "HISTORY" -> handleHistory(command);
                case "USERS" -> handleUsers(command);
                case "QUIT" -> handleQuit(command);
                case "JOIN" -> handleJoin(command);
                case "ROOMS" -> handleRooms(command);
                case "W" -> handleWhisper(command);
                default -> send("ERROR Unknown command: " + name);
            }
        } catch (InvalidCommandException e) {
            send("ERROR " + e.getMessage());
        } catch (SQLException e) {
            send("ERROR Database error");
        }
    }

    @Override
    public synchronized void send(String line) {
        out.println(line);
    }

    @Override
    public String getUsername() {
        return user == null ? null : user.getUsername();
    }

    @Override
    public String getCurrentRoom() {
        return currentRoom == null ? null : currentRoom.getName();
    }

    private void handleRegister(Command c) throws SQLException {
        if (user != null) {
            send("ERROR You are already logged in");
            return;
        }

        String username = c.getArg(0);
        String password = c.getArg(1);

        if (!username.matches("^[A-Za-z0-9_]{3,30}$")) {
            send("ERROR Username must be 3-30 letters, digits or _");
            return;
        }
        if (password.length() < 4) {
            send("ERROR Password must be at least 4 characters");
            return;
        }

        try {
            users.register(username, password);
            send("OK Registered. Please log in.");
        } catch (UsernameTakenException e) {
            send("ERROR " + e.getMessage());
        }
    }

    private void handleLogin(Command c) throws SQLException {
        if (user != null) {
            send("ERROR You are already logged in");
            return;
        }

        String username = c.getArg(0);
        String password = c.getArg(1);

        User found = users.checkLogin(username, password);
        if (found == null) {
            send("ERROR Wrong username or password");
            return;
        }

        Room general = rooms.findOrCreate("general");
        List<Message> history = messages.findLastInRoom(general.getId(), HISTORY_LIMIT);
        this.user = found;
        this.currentRoom = general;

        if (!chat.addOnline(this)) {
            this.user = null;
            this.currentRoom = null;
            send("ERROR " + username + " is already logged in");
            return;
        }

        int onlineCount = chat.countInRoom(general.getName());
        send("OK Welcome " + user.getUsername() + "! You are in " + general.getName() + ". " + onlineCount + " online here.");

        for (Message m : history) {
            send("MSG " + m.format());
        }

        chat.broadcastToRoom(general.getName(), "INFO " + user.getUsername() + " joined " + general.getName(), user.getUsername());
    }

    private void handleMsg(Command c) throws SQLException {
        String text = c.getArg(0);
        if (text.length() > MAX_MESSAGE_LENGTH) {
            send("ERROR Message is too long (max 500)");
            return;
        }

        Message saved = messages.saveRoomMessage(user.getId(), currentRoom.getId(), text);
        chat.broadcastToRoom(currentRoom.getName(), "MSG " + saved.format(), null);
    }

    private void handleHistory(Command c) throws SQLException {
        List<Message> history = messages.findLastInRoom(currentRoom.getId(), HISTORY_LIMIT);
        if (history.isEmpty()) {
            send("INFO No messages yet");
            return;
        }
        for (Message m : history) {
            send("MSG " + m.format());
        }
    }

    private void handleUsers(Command c) {
        List<String> online = chat.onlineUsers();
        send("OK Online: " + String.join(", ", online));
    }

    private void handleQuit(Command c) {
        send("OK Bye!");
        running = false;
    }

    private void logout() {
        if (user != null) {
            String username = user.getUsername();
            String roomName = currentRoom != null ? currentRoom.getName() : null;
            user = null;
            currentRoom = null;
            chat.removeOnline(username);
            if (roomName != null) {
                chat.broadcastToRoom(roomName, "INFO " + username + " left " + roomName, username);
            }
        }
    }

    private void handleJoin(Command c) throws SQLException {
        String roomName = c.getArg(0).toLowerCase(Locale.ROOT);

        if (!roomName.matches("^[a-z0-9-]{2,30}$")) {
            send("ERROR Room name must be 2-30 letters, digits or -");
            return;
        }
        if (currentRoom.getName().equals(roomName)) {
            send("ERROR You are already in " + roomName);
            return;
        }

        String oldRoomName = currentRoom.getName();
        Room newRoom = rooms.findOrCreate(roomName);
        List<Message> history = messages.findLastInRoom(newRoom.getId(), HISTORY_LIMIT);
        this.currentRoom = newRoom;

        chat.broadcastToRoom(oldRoomName, "INFO " + user.getUsername() + " left " + oldRoomName, user.getUsername());
        send("OK You are now in " + newRoom.getName());
        for (Message m : history) {
            send("MSG " + m.format());
        }
        chat.broadcastToRoom(newRoom.getName(), "INFO " + user.getUsername() + " joined " + newRoom.getName(), user.getUsername());
    }

    private void handleRooms(Command c) throws SQLException {
        List<Room> allRooms = rooms.findAll();
        List<String> names = new ArrayList<>();
        for (Room r : allRooms) {
            names.add(r.getName());
        }
        send("OK Rooms: " + String.join(", ", names));
    }

    private void handleWhisper(Command c) throws SQLException {
        String targetName = c.getArg(0);
        String text = c.getArg(1);

        if (user.getUsername().equals(targetName)) {
            send("ERROR You cannot message yourself");
            return;
        }

        User target = users.findByUsername(targetName);
        if (target == null) {
            send("ERROR User " + targetName + " not found");
            return;
        }

        if (!chat.isOnline(targetName)) {
            send("ERROR " + targetName + " is not online");
            return;
        }

        if (text.length() > MAX_MESSAGE_LENGTH) {
            send("ERROR Message is too long (max 500)");
            return;
        }

        Message saved = messages.savePrivateMessage(user.getId(), target.getId(), text);
        if (!chat.sendPrivate(targetName, "PRIVATE " + saved.format())) {
            send("ERROR " + targetName + " is not online");
            return;
        }
        send("OK Sent to " + targetName);
    }
}
