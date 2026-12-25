import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AlertDAO {

    // Show expired batches and batches expiring within the next 'daysAhead' days
    public void showExpiringBatches(int daysAhead) {
        String sql = "SELECT sb.batch_id, p.name, sb.quantity, sb.expiry_date, "
                   + "DATEDIFF(sb.expiry_date, CURDATE()) AS days_left "
                   + "FROM stock_batches sb "
                   + "JOIN products p ON sb.product_id = p.product_id "
                   + "WHERE sb.quantity > 0 "
                   + "AND sb.expiry_date <= DATE_ADD(CURDATE(), INTERVAL ? DAY) "
                   + "ORDER BY sb.expiry_date ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, daysAhead);
            ResultSet rs = ps.executeQuery();

            System.out.println("\n--- EXPIRY ALERTS (Next " + daysAhead + " Days) ---");
            boolean found = false;

            while (rs.next()) {
                found = true;
                int batchId = rs.getInt("batch_id");
                String name = rs.getString("name");
                int qty = rs.getInt("quantity");
                String expiryDate = rs.getDate("expiry_date").toString();
                int daysLeft = rs.getInt("days_left");

                String status;
                if (daysLeft < 0) {
                    status = "EXPIRED (" + Math.abs(daysLeft) + " days ago)";
                } else if (daysLeft == 0) {
                    status = "EXPIRES TODAY";
                } else {
                    status = "Expires in " + daysLeft + " day(s)";
                }

                System.out.printf("Batch #%d | %s | Qty: %d | Expiry: %s | [%s]%n",
                        batchId, name, qty, expiryDate, status);
            }

            if (!found) {
                System.out.println("No expired or soon-to-expire batches found.");
            }

        } catch (SQLException e) {
            System.out.println("Error fetching expiry alerts: " + e.getMessage());
        }
    }

    // Show products whose usable (non-expired) stock is at or below min_stock
    public void showLowStockProducts() {
        String sql = "SELECT p.product_id, p.name, p.unit, p.min_stock, "
                   + "COALESCE(SUM(sb.quantity), 0) AS total_stock "
                   + "FROM products p "
                   + "LEFT JOIN stock_batches sb "
                   + "ON p.product_id = sb.product_id AND sb.expiry_date >= CURDATE() "
                   + "GROUP BY p.product_id, p.name, p.unit, p.min_stock "
                   + "HAVING total_stock <= p.min_stock "
                   + "ORDER BY total_stock ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n--- LOW-STOCK ALERTS ---");
            boolean found = false;

            while (rs.next()) {
                found = true;
                int productId = rs.getInt("product_id");
                String name = rs.getString("name");
                String unit = rs.getString("unit");
                int minStock = rs.getInt("min_stock");
                int totalStock = rs.getInt("total_stock");

                String tag = (totalStock == 0) ? "OUT OF STOCK" : "LOW STOCK";
                System.out.printf("Product #%d | %s | Usable Stock: %d %s (Min: %d) | [%s]%n",
                        productId, name, totalStock, unit, minStock, tag);
            }

            if (!found) {
                System.out.println("All products are above their minimum stock threshold.");
            }

        } catch (SQLException e) {
            System.out.println("Error fetching low-stock alerts: " + e.getMessage());
        }
    }
}

