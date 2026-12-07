package messenger.server;

import messenger.db.Database;
import messenger.db.MessageDao;
import messenger.db.RoomDao;
import messenger.db.UserDao;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class ChatServer {
    private final int port;
    private final Database db;

    public ChatServer(int port, Database db) {
        this.port = port;
        this.db = db;
    }

    public void start() throws IOException {
        UserDao userDao = new UserDao(db);
        RoomDao roomDao = new RoomDao(db);
        MessageDao messageDao = new MessageDao(db);
        ChatService chat = new ChatService();

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Server started on port " + port);
            while (true) {
                Socket clientSocket = serverSocket.accept();
                try {
                    ClientHandler handler = new ClientHandler(clientSocket, chat, userDao, roomDao, messageDao);
                    new Thread(handler).start();
                } catch (IOException e) {
                    try {
                        clientSocket.close();
                    } catch (IOException ignored) {
                    }
                }
            }
        }
    }

    public static void main(String[] args) {
        String url = System.getenv().getOrDefault("MESSENGER_DB_URL", "jdbc:mysql://localhost:3306/messenger");
        String user = System.getenv().getOrDefault("MESSENGER_DB_USER", "root");
        String password = System.getenv().getOrDefault("MESSENGER_DB_PASSWORD", "");

        Database db = new Database(url, user, password);
        try {
            new ChatServer(5000, db).start();
        } catch (IOException e) {
            System.err.println("Could not start server on port 5000: " + e.getMessage());
        }
    }
}
