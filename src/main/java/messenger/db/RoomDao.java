package messenger.db;

import messenger.model.Room;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class RoomDao {
    private Database db;
    public RoomDao(Database db) {
        this.db = db;
    }

    private Room mapRow(ResultSet rs) throws SQLException {
        return new Room(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getTimestamp("created_at").toLocalDateTime()
        );
    }

    public Room findByName(String name) throws SQLException {
        String sql = "SELECT id, name, created_at FROM rooms WHERE name = ?";

        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, name);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            }
        }
    }

    public Room create(String name) throws SQLException {
        String sql = "INSERT INTO rooms (name) VALUES (?)";

        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, name);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findByName(name);
                }
                throw new SQLException("Creating room failed, no ID obtained.");
            }
        }
    }

    public Room findOrCreate(String name) throws SQLException {
        Room existing = findByName(name);
        if (existing != null) {
            return existing;
        }
        return create(name);
    }

    public List<Room> findAll() throws SQLException {
        String sql = "SELECT id, name, created_at FROM rooms ORDER BY name ASC";
        List<Room> rooms = new ArrayList<>();

        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                rooms.add(mapRow(rs));
            }
        }
        return rooms;
    }

}
