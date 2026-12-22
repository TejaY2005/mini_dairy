import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public class StockBatchDAO {

    public void addStockBatch(int productId, int quantity, LocalDate expiryDate) {
        String sql = "INSERT INTO stock_batches (product_id, quantity, expiry_date) VALUES (?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, productId);
            stmt.setInt(2, quantity);
            stmt.setDate(3, Date.valueOf(expiryDate));

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                System.out.println("Added stock batch: Product ID " + productId + ", Qty " + quantity);
            }
        } catch (SQLException e) {
            System.out.println("Error adding stock batch: " + e.getMessage());
        }
    }

    public void updateBatchQuantity(int batchId, int newQuantity) {
        String sql = "UPDATE stock_batches SET quantity = ? WHERE batch_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, newQuantity);
            stmt.setInt(2, batchId);

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                System.out.println("Updated Batch ID " + batchId + " quantity to " + newQuantity);
            } else {
                System.out.println("No batch found with ID " + batchId);
            }
        } catch (SQLException e) {
            System.out.println("Error updating batch quantity: " + e.getMessage());
        }
    }

    public void deleteBatch(int batchId) {
        String sql = "DELETE FROM stock_batches WHERE batch_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, batchId);

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                System.out.println("Deleted Batch ID " + batchId);
            } else {
                System.out.println("No batch found with ID " + batchId);
            }
        } catch (SQLException e) {
            System.out.println("Error deleting batch: " + e.getMessage());
        }
    }

    public void listStockBatches() {
        String sql = "SELECT sb.batch_id, p.name, sb.quantity, sb.expiry_date " +
                     "FROM stock_batches sb " +
                     "JOIN products p ON sb.product_id = p.product_id " +
                     "ORDER BY sb.expiry_date ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            System.out.println("Batch ID | Product | Qty | Expiry Date");
            System.out.println("----------------------------------------------");

            while (rs.next()) {
                System.out.printf("%d | %s | %d | %s%n",
                    rs.getInt("batch_id"),
                    rs.getString("name"),
                    rs.getInt("quantity"),
                    rs.getDate("expiry_date")
                );
            }
        } catch (SQLException e) {
            System.out.println("Error fetching stock batches: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        StockBatchDAO batchDAO = new StockBatchDAO();
        batchDAO.updateBatchQuantity(1, 45);
        batchDAO.deleteBatch(2);
        batchDAO.listStockBatches();
    }
}
