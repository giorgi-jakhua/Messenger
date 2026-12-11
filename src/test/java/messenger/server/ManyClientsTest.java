package messenger.server;

import messenger.db.Database;
import messenger.db.MessageDao;
import messenger.db.UserDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ManyClientsTest {
    private static final String TEST_URL = System.getenv().getOrDefault(
            "MESSENGER_TEST_DB_URL", "jdbc:mysql://localhost:3306/messenger_test");
    private static final String DB_USER = System.getenv().getOrDefault("MESSENGER_DB_USER", "root");
    private static final String DB_PASSWORD = System.getenv().getOrDefault("MESSENGER_DB_PASSWORD", "");

    private static final int TEST_PORT = 5555;
    private static final int CLIENT_COUNT = 10;
    private static final int MESSAGES_PER_CLIENT = 100;
    private static final int EXPECTED_TOTAL = CLIENT_COUNT * MESSAGES_PER_CLIENT;

    private Database db;
    private UserDao userDao;
    private MessageDao messageDao;

    @BeforeEach
    void setUp() throws SQLException {
        db = new Database(TEST_URL, DB_USER, DB_PASSWORD);
        userDao = new UserDao(db);
        messageDao = new MessageDao(db);

        try (Connection conn = db.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("DELETE FROM messages");
            stmt.executeUpdate("DELETE FROM users");
            stmt.executeUpdate("DELETE FROM rooms WHERE name <> 'general'");
        }
    }

    @Test
    void tenClientsSendHundredMessagesEach() throws Exception {
        ChatServer server = new ChatServer(TEST_PORT, db);
        Thread serverThread = new Thread(() -> {
            try {
                server.start();
            } catch (IOException ignored) {
            }
        });
        serverThread.setDaemon(true);
        serverThread.start();

        waitForServerReady();

        for (int i = 0; i < CLIENT_COUNT; i++) {
            userDao.register("user" + i, "pass1234");
        }

        List<Socket> sockets = new ArrayList<>();
        List<BufferedReader> readers = new ArrayList<>();
        List<PrintWriter> writers = new ArrayList<>();
        AtomicInteger[] receivedCounts = new AtomicInteger[CLIENT_COUNT];
        CountDownLatch allReceived = new CountDownLatch(CLIENT_COUNT);
        List<Thread> readerThreads = new ArrayList<>();

        try {
            for (int i = 0; i < CLIENT_COUNT; i++) {
                Socket socket = new Socket("localhost", TEST_PORT);
                BufferedReader in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                PrintWriter out = new PrintWriter(
                        new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

                sockets.add(socket);
                readers.add(in);
                writers.add(out);
                receivedCounts[i] = new AtomicInteger(0);

                out.println("LOGIN user" + i + " pass1234");
                String response = in.readLine();
                assertNotNull(response, "Expected login response for user" + i);
                assertTrue(response.startsWith("OK Welcome user" + i), "Unexpected login response: " + response);

                final int clientIndex = i;
                Thread readerThread = new Thread(() -> {
                    try {
                        String line;
                        while ((line = in.readLine()) != null) {
                            if (line.startsWith("MSG ")) {
                                if (receivedCounts[clientIndex].incrementAndGet() == EXPECTED_TOTAL) {
                                    allReceived.countDown();
                                }
                            }
                        }
                    } catch (IOException ignored) {
                    }
                });
                readerThread.setDaemon(true);
                readerThread.start();
                readerThreads.add(readerThread);
            }

            CountDownLatch startGate = new CountDownLatch(1);
            List<Thread> senderThreads = new ArrayList<>();
            for (int i = 0; i < CLIENT_COUNT; i++) {
                final int clientIndex = i;
                PrintWriter out = writers.get(i);
                Thread sender = new Thread(() -> {
                    try {
                        startGate.await();
                        for (int m = 0; m < MESSAGES_PER_CLIENT; m++) {
                            out.println("MSG hello from user" + clientIndex + " #" + m);
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
                sender.start();
                senderThreads.add(sender);
            }

            startGate.countDown();

            for (Thread sender : senderThreads) {
                sender.join(10_000);
            }

            boolean completed = allReceived.await(10, TimeUnit.SECONDS);
            assertTrue(completed, "All clients should receive " + EXPECTED_TOTAL + " messages within 10 seconds");
            assertEquals(EXPECTED_TOTAL, messageDao.count());
            for (int i = 0; i < CLIENT_COUNT; i++) {
                assertEquals(EXPECTED_TOTAL, receivedCounts[i].get(),
                        "Client " + i + " should receive " + EXPECTED_TOTAL + " MSG lines");
            }
        } finally {
            for (PrintWriter out : writers) {
                try {
                    out.println("QUIT");
                } catch (Exception ignored) {
                }
            }
            for (Socket socket : sockets) {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
            for (Thread t : readerThreads) {
                t.join(1_000);
            }
        }
    }

    private void waitForServerReady() throws InterruptedException {
        long deadline = System.currentTimeMillis() + 3_000;
        while (System.currentTimeMillis() < deadline) {
            try (Socket probe = new Socket("localhost", TEST_PORT)) {
                return;
            } catch (IOException e) {
                Thread.sleep(50);
            }
        }
        throw new IllegalStateException("ChatServer did not start on port " + TEST_PORT + " in time");
    }
}
