# Messenger

Multi-client console chat application built with **Java 25**, **Maven**, **TCP Sockets**, **MySQL (JDBC)**, and **JUnit 5** (Mziuri Advanced Java — Project 1).

## Features

- User registration and authentication backed by MySQL
- Real-time multi-client messaging over TCP sockets (thread-per-client server)
- Persistent chat rooms (auto-created on `JOIN`, default `general` room)
- Room message history (last 20 messages on `LOGIN`, `JOIN`, or `HISTORY`)
- Online user presence (`USERS`) and room listing (`ROOMS`)
- Private messages / whispers (`W <username> <text>`) saved in MySQL
- Unit, DAO, and multi-client concurrency stress tests (`ManyClientsTest`: 10 concurrent clients × 100 messages)

## Tech Stack

- **Java 25**
- **Maven**
- **MySQL 8** + `mysql-connector-j` 9.1.0
- **JUnit 5** (`junit-jupiter` 5.11.3)

## Architecture & Diagrams

### ER Diagram
![ER Diagram](docs/er-diagram.png)

### Class Diagram
![Class Diagram](docs/class-diagram.png)

## Setup & Running

### 1. Database Setup

Make sure MySQL is running locally, then execute [`sql/schema.sql`](sql/schema.sql) to create both `messenger` and `messenger_test` databases, tables, constraints, and the default `general` room:

```bash
mysql -u root -p < sql/schema.sql
```

### 2. Environment Variables

Database credentials are read exclusively from environment variables (never hardcoded):

| Variable | Default | Purpose |
|---|---|---|
| `MESSENGER_DB_URL` | `jdbc:mysql://localhost:3306/messenger` | Production/run database URL |
| `MESSENGER_TEST_DB_URL` | `jdbc:mysql://localhost:3306/messenger_test` | Test database URL |
| `MESSENGER_DB_USER` | `root` | MySQL username |
| `MESSENGER_DB_PASSWORD` | *(empty)* | MySQL password |

Example (PowerShell):

```powershell
$env:MESSENGER_DB_URL = "jdbc:mysql://localhost:3306/messenger"
$env:MESSENGER_TEST_DB_URL = "jdbc:mysql://localhost:3306/messenger_test"
$env:MESSENGER_DB_USER = "root"
$env:MESSENGER_DB_PASSWORD = "your_password"
```

In IntelliJ IDEA, add `MESSENGER_DB_PASSWORD=your_password` (and any non-default variables) in **Run → Edit Configurations → Environment variables** for `ChatServer` and your test configurations.

### 3. Run the Server

Run `messenger.server.ChatServer` (listens on port `5000` by default):

- In IntelliJ IDEA: open `src/main/java/messenger/server/ChatServer.java` and click **Run** (with `MESSENGER_DB_PASSWORD` set in the run configuration).
- You should see:
  ```text
  Server started on port 5000
  ```

### 4. Run Multiple Clients

Run `messenger.client.ChatClient` (connects to `localhost:5000`):

- To run multiple clients simultaneously in IntelliJ IDEA:
  1. Open **Run → Edit Configurations...**
  2. Select the `ChatClient` run configuration.
  3. Click **Modify options** → enable **Allow multiple instances**.
  4. Click **OK**, then run `ChatClient` two or more times to open separate client consoles.

### 5. Run Tests

```bash
mvn test
```

To run the 10-client concurrency stress test specifically:

```bash
mvn test -Dtest=ManyClientsTest
```

## Commands

All commands are case-insensitive. Before logging in, only `REGISTER`, `LOGIN`, and `QUIT` are allowed.

| Command | Syntax | Description |
|---|---|---|
| `REGISTER` | `REGISTER <username> <password>` | Create a new account (`username`: 3–30 chars `A-Za-z0-9_`; `password`: min 4 chars) |
| `LOGIN` | `LOGIN <username> <password>` | Log in, join `general`, and receive the last 20 room messages |
| `MSG` | `MSG <text>` | Send a message (max 500 chars) to everyone in the current room |
| `HISTORY` | `HISTORY` | Show the last 20 messages in the current room |
| `USERS` | `USERS` | List all currently online users and their active rooms |
| `JOIN` | `JOIN <room>` | Switch to a room (creates it if it does not exist; 2–30 chars `a-z0-9-`) |
| `ROOMS` | `ROOMS` | List all existing rooms |
| `W` | `W <username> <text>` | Send a private message (whisper, max 500 chars) to an online user |
| `QUIT` | `QUIT` | Log out and close the connection cleanly |

## Screenshots

### Multi-Client Chat & Rooms
![Multi-Client Chat and Rooms](docs/screenshot-chat.png)

### Private Messaging (Whisper) & History
![Private Messaging and History](docs/screenshot-private.png)
