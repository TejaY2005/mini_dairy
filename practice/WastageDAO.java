import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class WastageDAO {

    // Clear all expired batches (quantity > 0) and record them in wastage_log
    public void clearExpiredStock() {
        // Note: If your price column in 'products' is named differently (e.g., unit_price), update 'p.price_per_unit' below
        String selectExpiredSql = "SELECT sb.batch_id, sb.product_id, p.name, sb.quantity, p.price_per_unit "
                                + "FROM stock_batches sb "
                                + "JOIN products p ON sb.product_id = p.product_id "
                                + "WHERE sb.quantity > 0 AND sb.expiry_date < CURDATE()";
        String insertWastageSql = "INSERT INTO wastage_log (batch_id, product_id, quantity_wasted, estimated_loss) "
                                + "VALUES (?, ?, ?, ?)";
        String zeroBatchSql = "UPDATE stock_batches SET quantity = 0 WHERE batch_id = ?";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement selectPs = conn.prepareStatement(selectExpiredSql);
                 ResultSet rs = selectPs.executeQuery();
                 PreparedStatement insertPs = conn.prepareStatement(insertWastageSql);
                 PreparedStatement updatePs = conn.prepareStatement(zeroBatchSql)) {

                int batchesCleared = 0;
                double totalLoss = 0.0;

                System.out.println("\n--- CLEARING EXPIRED STOCK ---");
                while (rs.next()) {
                    int batchId = rs.getInt("batch_id");
                    int productId = rs.getInt("product_id");
                    String name = rs.getString("name");
                    int qty = rs.getInt("quantity");
                    double price = rs.getDouble("price_per_unit");
                    double loss = qty * price;

                    // 1. Insert into wastage_log
                    insertPs.setInt(1, batchId);
                    insertPs.setInt(2, productId);
                    insertPs.setInt(3, qty);
                    insertPs.setDouble(4, loss);
                    insertPs.executeUpdate();

                    // 2. Set expired batch quantity to 0
                    updatePs.setInt(1, batchId);
                    updatePs.executeUpdate();

                    batchesCleared++;
                    totalLoss += loss;
                    System.out.printf("Cleared Batch #%d | %s | Wasted: %d | Loss: Rs. %.2f%n",
                            batchId, name, qty, loss);
                }

                conn.commit();

                if (batchesCleared == 0) {
                    System.out.println("No expired stock with remaining quantity found.");
                } else {
                    System.out.printf("Total Batches Cleared: %d | Total Estimated Loss: Rs. %.2f%n",
                            batchesCleared, totalLoss);
                }

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.out.println("Error clearing expired stock: " + e.getMessage());
        }
    }

    // Show summary of all logged wastage
    public void showWastageReport() {
        String sql = "SELECT p.name, SUM(w.quantity_wasted) AS total_wasted, "
                   + "SUM(w.estimated_loss) AS total_loss "
                   + "FROM wastage_log w "
                   + "JOIN products p ON w.product_id = p.product_id "
                   + "GROUP BY p.product_id, p.name "
                   + "ORDER BY total_loss DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n--- WASTAGE LOSS REPORT ---");
            boolean found = false;
            double grandTotalLoss = 0.0;

            while (rs.next()) {
                found = true;
                String name = rs.getString("name");
                int wasted = rs.getInt("total_wasted");
                double loss = rs.getDouble("total_loss");
                grandTotalLoss += loss;

                System.out.printf("%s | Total Wasted: %d | Total Loss: Rs. %.2f%n",
                        name, wasted, loss);
            }

            if (!found) {
                System.out.println("No wastage logged yet.");
            } else {
                System.out.printf("Grand Total Wastage Loss: Rs. %.2f%n", grandTotalLoss);
            }

        } catch (SQLException e) {
            System.out.println("Error fetching wastage report: " + e.getMessage());
        }
    }
}
