import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AuthDAO {

    private String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = md.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hashBytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    // Login using either Full Name or Username + Password
    // Returns String[] { userId, fullName, role } on success, or null if invalid
    public String[] login(String fullNameOrUsername, String password) {
        String sql = "SELECT user_id, full_name, role FROM users "
                   + "WHERE (username = ? OR full_name = ?) AND password_hash = ?";
        String hashedPassword = hashPassword(password);

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, fullNameOrUsername);
            ps.setString(2, fullNameOrUsername);
            ps.setString(3, hashedPassword);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new String[]{
                        String.valueOf(rs.getInt("user_id")),
                        rs.getString("full_name"),
                        rs.getString("role")
                    };
                }
            }
        } catch (SQLException e) {
            System.out.println("Login error: " + e.getMessage());
        }
        return null;
    }

    // Register a new user with Full Name (Admin only); returns true if created
    public boolean registerUser(String fullName, String username, String password, String role) {
        String normalizedRole = role.toUpperCase();
        if (!normalizedRole.equals("ADMIN") && !normalizedRole.equals("STAFF")) {
            System.out.println("Invalid role. Use ADMIN or STAFF.");
            return false;
        }

        String sql = "INSERT INTO users (full_name, username, password_hash, role) VALUES (?, ?, ?, ?)";
        String hashedPassword = hashPassword(password);

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, fullName);
            ps.setString(2, username);
            ps.setString(3, hashedPassword);
            ps.setString(4, normalizedRole);
            ps.executeUpdate();
            System.out.println("User '" + fullName + "' (" + normalizedRole + ") created successfully!");
            return true;

        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                System.out.println("Username '" + username + "' already exists.");
            } else {
                System.out.println("Error creating user: " + e.getMessage());
            }
            return false;
        }
    }
}
