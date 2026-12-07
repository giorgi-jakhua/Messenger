CREATE DATABASE IF NOT EXISTS messenger_test;
USE messenger_test;

CREATE TABLE IF NOT EXISTS users (
	id INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(30) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    -- მომხმარებლის სახელი 3 სიმბოლოზე პატარა რომ არ იყოს
    CONSTRAINT chk_username_length CHECK (CHAR_LENGTH(username) >= 3),
    -- სახელში მხოლოდ დაშვებული სიმბოლოები (ასოები, ციფრები, _) რომ იყოს გამოყენებული და სფეისებმა ბრძანებები არ გააფუჭოს
    CONSTRAINT chk_username_characters CHECK (username REGEXP '^[A-Za-z0-9_]+$'),
    -- უსაფრთხოებისთვის, პაროლი მინიმუმ 4 სიმბოლო რომ იყოს
    CONSTRAINT chk_password_length CHECK (CHAR_LENGTH(password) >= 4)
);

CREATE TABLE IF NOT EXISTS rooms (
	id INT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(30) NOT NULL UNIQUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- ოთახის სახელი მინიმუმ 2 სიმბოლო რომ იყოს და ზედმეტად პატარა არ გამოვიდეს
    CONSTRAINT chk_name_length CHECK (CHAR_LENGTH(name) >= 2),
    -- ოთახის სახელი დაბალი რეგისტრის ასოებით რომ იყოს დაწერილი და 'Games' და 'games' ორ ცალკე ოთახად არ შეიქმნას
    CONSTRAINT chk_name_lowercase CHECK (name = LOWER(name)),
    -- ოთახის სახელში მხოლოდ დაშვებული სიმბოლოები (პატარა ასოები, ციფრები, -) რომ იყოს, ბრძანებებმა სწორად იმუშაოს
    CONSTRAINT chk_name_characters CHECK (name REGEXP '^[a-z0-9-]+$')
);

CREATE TABLE IF NOT EXISTS messages (
	id INT PRIMARY KEY AUTO_INCREMENT,
    sender_id INT NOT NULL,
    room_id INT NULL,
    receiver_id INT NULL,
    text VARCHAR(500) NOT NULL,
    sent_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_sender_id_users_id
		FOREIGN KEY (sender_id) REFERENCES users(id)
        -- RESTRICT, რადგან sender_id NULL ვერ იქნება (SET NULL გამორიცხულია), ხოლო CASCADE ჩატის ისტორიას წაშლიდა
        ON DELETE RESTRICT,

	CONSTRAINT fk_room_id_rooms_id
		FOREIGN KEY (room_id) REFERENCES rooms(id)
        -- RESTRICT, რადგან room_id-ის NULL-ად გადაქცევა XOR წესს დაარღვევდა, ხოლო CASCADE ოთახის მესიჯების ისტორიას წაშლიდა
        ON DELETE RESTRICT,

    CONSTRAINT fk_receiver_id_users_id
		FOREIGN KEY (receiver_id) REFERENCES users(id)
        -- RESTRICT, რადგან receiver_id-ის NULL-ად გადაქცევა XOR წესს დაარღვევდა, ხოლო CASCADE პირადი მესიჯების ისტორიას წაშლიდა
        ON DELETE RESTRICT,

    -- ვამოწმებთ, რომ მესიჯი ან ოთახშია გაგზავნილი ან პირად ჩატში, და არა ორივეში ან არცერთში
	CONSTRAINT chk_room_or_receiver_null CHECK ((room_id IS NULL) <> (receiver_id IS NULL)),
    -- ცარიელი მესიჯები რომ ვერ გავგზავნოთ
    CONSTRAINT chk_text_not_empty CHECK (CHAR_LENGTH(TRIM(text)) > 0),
    -- თავის თავს რომ ვერ მიწეროს მომხმარებელმა
    CONSTRAINT chk_self_message CHECK (receiver_id IS NULL OR sender_id <> receiver_id)
);

INSERT IGNORE INTO rooms (name) VALUES ('general');

CREATE DATABASE IF NOT EXISTS messenger;
USE messenger;

CREATE TABLE IF NOT EXISTS users (
	id INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(30) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    -- მომხმარებლის სახელი 3 სიმბოლოზე პატარა რომ არ იყოს
    CONSTRAINT chk_username_length CHECK (CHAR_LENGTH(username) >= 3),
    -- სახელში მხოლოდ დაშვებული სიმბოლოები (ასოები, ციფრები, _) რომ იყოს გამოყენებული და სფეისებმა ბრძანებები არ გააფუჭოს
    CONSTRAINT chk_username_characters CHECK (username REGEXP '^[A-Za-z0-9_]+$'),
    -- უსაფრთხოებისთვის, პაროლი მინიმუმ 4 სიმბოლო რომ იყოს
    CONSTRAINT chk_password_length CHECK (CHAR_LENGTH(password) >= 4)
);

CREATE TABLE IF NOT EXISTS rooms (
	id INT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(30) NOT NULL UNIQUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- ოთახის სახელი მინიმუმ 2 სიმბოლო რომ იყოს და ზედმეტად პატარა არ გამოვიდეს
    CONSTRAINT chk_name_length CHECK (CHAR_LENGTH(name) >= 2),
    -- ოთახის სახელი დაბალი რეგისტრის ასოებით რომ იყოს დაწერილი და 'Games' და 'games' ორ ცალკე ოთახად არ შეიქმნას
    CONSTRAINT chk_name_lowercase CHECK (name = LOWER(name)),
    -- ოთახის სახელში მხოლოდ დაშვებული სიმბოლოები (პატარა ასოები, ციფრები, -) რომ იყოს, ბრძანებებმა სწორად იმუშაოს
    CONSTRAINT chk_name_characters CHECK (name REGEXP '^[a-z0-9-]+$')
);

CREATE TABLE IF NOT EXISTS messages (
	id INT PRIMARY KEY AUTO_INCREMENT,
    sender_id INT NOT NULL,
    room_id INT NULL,
    receiver_id INT NULL,
    text VARCHAR(500) NOT NULL,
    sent_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_sender_id_users_id
		FOREIGN KEY (sender_id) REFERENCES users(id)
        -- RESTRICT, რადგან sender_id NULL ვერ იქნება (SET NULL გამორიცხულია), ხოლო CASCADE ჩატის ისტორიას წაშლიდა
        ON DELETE RESTRICT,

	CONSTRAINT fk_room_id_rooms_id
		FOREIGN KEY (room_id) REFERENCES rooms(id)
        -- RESTRICT, რადგან room_id-ის NULL-ად გადაქცევა XOR წესს დაარღვევდა, ხოლო CASCADE ოთახის მესიჯების ისტორიას წაშლიდა
        ON DELETE RESTRICT,

    CONSTRAINT fk_receiver_id_users_id
		FOREIGN KEY (receiver_id) REFERENCES users(id)
        -- RESTRICT, რადგან receiver_id-ის NULL-ად გადაქცევა XOR წესს დაარღვევდა, ხოლო CASCADE პირადი მესიჯების ისტორიას წაშლიდა
        ON DELETE RESTRICT,

    -- ვამოწმებთ, რომ მესიჯი ან ოთახშია გაგზავნილი ან პირად ჩატში, და არა ორივეში ან არცერთში
	CONSTRAINT chk_room_or_receiver_null CHECK ((room_id IS NULL) <> (receiver_id IS NULL)),
    -- ცარიელი მესიჯები რომ ვერ გავგზავნოთ
    CONSTRAINT chk_text_not_empty CHECK (CHAR_LENGTH(TRIM(text)) > 0),
    -- თავის თავს რომ ვერ მიწეროს მომხმარებელმა
    CONSTRAINT chk_self_message CHECK (receiver_id IS NULL OR sender_id <> receiver_id)
);

INSERT IGNORE INTO rooms (name) VALUES ('general');