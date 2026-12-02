package messenger.model;
import java.time.LocalDateTime;

public class User {
    private int id;
    private String username;
    private String password;
    private LocalDateTime createdAt;

    public User(int id, String username, String password, LocalDateTime createdAt) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.createdAt = createdAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getPassword() {
        return password;
    }

    public String getUsername() {
        return username;
    }

    public int getId() {
        return id;
    }
}
