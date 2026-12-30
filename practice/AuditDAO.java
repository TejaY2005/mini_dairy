import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;

public class AuditDAO {

    // Record an action in audit_logs (userId may be null for failed logins)
    public void logAction(Integer userId, String actorName, String role, String action, String details) {
        String sql = "INSERT INTO audit_logs (user_id, actor_name, role, action, details) "
                   + "VALUES (?, ?, ?, ?, ?)";

        String safeActor = truncate(actorName == null || actorName.isEmpty() ? "Unknown" : actorName, 100);
        String safeRole = truncate(role == null || role.isEmpty() ? "UNKNOWN" : role.toUpperCase(), 20);
        String safeAction = truncate(action == null ? "EVENT" : action, 60);
        String safeDetails = truncate(details == null ? "" : details, 255);

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (userId == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, userId);
            }
            ps.setString(2, safeActor);
            ps.setString(3, safeRole);
            ps.setString(4, safeAction);
            ps.setString(5, safeDetails);
            ps.executeUpdate();

        } catch (SQLException e) {
            System.out.println("Warning: Could not write audit log: " + e.getMessage());
        }
    }

    // View the most recent audit log entries (Admin only)
    public void showRecentLogs(int limit) {
        int safeLimit = limit <= 0 ? 20 : Math.min(limit, 200);
        String sql = "SELECT log_id, actor_name, role, action, details, created_at "
                   + "FROM audit_logs "
                   + "ORDER BY created_at DESC, log_id DESC "
                   + "LIMIT ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, safeLimit);

            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("\n--- RECENT AUDIT LOGS (LATEST " + safeLimit + ") ---");
                System.out.println("ID | Time | Actor (Role) | Action | Details");
                System.out.println("--------------------------------------------------------------------------------");
                boolean found = false;

                while (rs.next()) {
                    found = true;
                    Timestamp ts = rs.getTimestamp("created_at");
                    String timeStr = ts != null ? ts.toString() : "N/A";
                    System.out.printf("%d | %s | %s (%s) | %s | %s%n",
                            rs.getInt("log_id"),
                            timeStr,
                            rs.getString("actor_name"),
                            rs.getString("role"),
                            rs.getString("action"),
                            rs.getString("details"));
                }

                if (!found) {
                    System.out.println("No audit logs recorded yet.");
                }
            }

        } catch (SQLException e) {
            System.out.println("Error fetching audit logs: " + e.getMessage());
        }
    }

    private String truncate(String value, int maxLen) {
        return value.length() > maxLen ? value.substring(0, maxLen) : value;
    }
}
