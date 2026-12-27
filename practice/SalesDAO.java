import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SalesDAO {

    // 1. Record a sale using FIFO (earliest-expiring non-expired batch first)
    public void recordSaleFIFO(int productId, int qtyToSell) {
        if (qtyToSell <= 0) {
            System.out.println("Quantity must be greater than 0.");
            return;
        }

        String productSql = "SELECT name, price FROM products WHERE product_id = ?";
        String batchSql = "SELECT batch_id, quantity, expiry_date FROM stock_batches "
                        + "WHERE product_id = ? AND quantity > 0 AND expiry_date >= CURDATE() "
                        + "ORDER BY expiry_date ASC, batch_id ASC";
        String updateBatchSql = "UPDATE stock_batches SET quantity = quantity - ? WHERE batch_id = ?";
        String insertSaleSql = "INSERT INTO sales (product_id, quantity, unit_price, total_amount) VALUES (?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            try {
                // Step A: Fetch product name and price
                String productName;
                double unitPrice;
                try (PreparedStatement ps = conn.prepareStatement(productSql)) {
                    ps.setInt(1, productId);
                    ResultSet rs = ps.executeQuery();
                    if (!rs.next()) {
                        System.out.println("Product ID " + productId + " not found.");
                        conn.rollback();
                        return;
                    }
                    productName = rs.getString("name");
                    unitPrice = rs.getDouble("price");
                }

                // Step B: Fetch usable batches in FIFO order and check total stock
                List<int[]> batches = new ArrayList<>();
                int totalAvailable = 0;
                try (PreparedStatement ps = conn.prepareStatement(batchSql)) {
                    ps.setInt(1, productId);
                    ResultSet rs = ps.executeQuery();
                    while (rs.next()) {
                        int batchId = rs.getInt("batch_id");
                        int batchQty = rs.getInt("quantity");
                        batches.add(new int[]{batchId, batchQty});
                        totalAvailable += batchQty;
                    }
                }

                if (totalAvailable < qtyToSell) {
                    System.out.printf("Insufficient usable stock for %s. Available: %d, Requested: %d%n",
                            productName, totalAvailable, qtyToSell);
                    conn.rollback();
                    return;
                }

                // Step C: Deduct stock from earliest-expiring batches
                int remaining = qtyToSell;
                try (PreparedStatement ps = conn.prepareStatement(updateBatchSql)) {
                    for (int[] batch : batches) {
                        if (remaining == 0) break;
                        int batchId = batch[0];
                        int batchQty = batch[1];
                        int deduct = Math.min(batchQty, remaining);

                        ps.setInt(1, deduct);
                        ps.setInt(2, batchId);
                        ps.executeUpdate();
                        remaining -= deduct;
                    }
                }

                // Step D: Record the sale
                double totalAmount = unitPrice * qtyToSell;
                try (PreparedStatement ps = conn.prepareStatement(insertSaleSql)) {
                    ps.setInt(1, productId);
                    ps.setInt(2, qtyToSell);
                    ps.setDouble(3, unitPrice);
                    ps.setDouble(4, totalAmount);
                    ps.executeUpdate();
                }

                conn.commit();
                System.out.println("\n--- SALE RECEIPT ---");
                System.out.printf("Product : %s%n", productName);
                System.out.printf("Quantity: %d%n", qtyToSell);
                System.out.printf("Price   : Rs. %.2f%n", unitPrice);
                System.out.printf("Total   : Rs. %.2f%n", totalAmount);
                System.out.println("Stock deducted via FIFO and sale recorded!");

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.out.println("Error recording sale: " + e.getMessage());
        }
    }

    // 2. Highest and Lowest Selling Products
    public void showTopAndLowestSellingProducts() {
        String sql = "SELECT p.product_id, p.name, "
                   + "COALESCE(SUM(s.quantity), 0) AS total_sold, "
                   + "COALESCE(SUM(s.total_amount), 0) AS total_revenue "
                   + "FROM products p "
                   + "LEFT JOIN sales s ON p.product_id = s.product_id "
                   + "GROUP BY p.product_id, p.name "
                   + "ORDER BY total_sold DESC, total_revenue DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            List<String> rows = new ArrayList<>();
            while (rs.next()) {
                String entry = String.format("%s (ID #%d) | Units Sold: %d | Revenue: Rs. %.2f",
                        rs.getString("name"),
                        rs.getInt("product_id"),
                        rs.getInt("total_sold"),
                        rs.getDouble("total_revenue"));
                rows.add(entry);
            }

            System.out.println("\n--- HIGHEST & LOWEST SELLING PRODUCTS ---");
            if (rows.isEmpty()) {
                System.out.println("No products found.");
                return;
            }

            System.out.println("Highest Selling : " + rows.get(0));
            System.out.println("Lowest Selling  : " + rows.get(rows.size() - 1));

        } catch (SQLException e) {
            System.out.println("Error fetching sales ranking: " + e.getMessage());
        }
    }

    // 3. Day-wise Sales Summary
    public void showDayWiseSummary() {
        String sql = "SELECT DATE(sale_date) AS sale_day, "
                   + "COUNT(*) AS total_orders, "
                   + "SUM(quantity) AS total_units, "
                   + "SUM(total_amount) AS total_revenue "
                   + "FROM sales "
                   + "GROUP BY DATE(sale_date) "
                   + "ORDER BY sale_day DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n--- DAY-WISE SALES SUMMARY ---");
            boolean found = false;
            while (rs.next()) {
                found = true;
                System.out.printf("Date: %s | Orders: %d | Units Sold: %d | Revenue: Rs. %.2f%n",
                        rs.getDate("sale_day"),
                        rs.getInt("total_orders"),
                        rs.getInt("total_units"),
                        rs.getDouble("total_revenue"));
            }

            if (!found) {
                System.out.println("No sales recorded yet.");
            }

        } catch (SQLException e) {
            System.out.println("Error fetching day-wise summary: " + e.getMessage());
        }
    }

    // 4. Last Month vs. This Month Comparison
    public void showMonthComparison() {
        String sql = "SELECT "
                   + "COALESCE(SUM(CASE WHEN YEAR(sale_date) = YEAR(CURDATE()) "
                   + "AND MONTH(sale_date) = MONTH(CURDATE()) THEN quantity ELSE 0 END), 0) AS this_month_units, "
                   + "COALESCE(SUM(CASE WHEN YEAR(sale_date) = YEAR(CURDATE()) "
                   + "AND MONTH(sale_date) = MONTH(CURDATE()) THEN total_amount ELSE 0 END), 0) AS this_month_rev, "
                   + "COALESCE(SUM(CASE WHEN YEAR(sale_date) = YEAR(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)) "
                   + "AND MONTH(sale_date) = MONTH(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)) THEN quantity ELSE 0 END), 0) AS last_month_units, "
                   + "COALESCE(SUM(CASE WHEN YEAR(sale_date) = YEAR(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)) "
                   + "AND MONTH(sale_date) = MONTH(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)) THEN total_amount ELSE 0 END), 0) AS last_month_rev "
                   + "FROM sales";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                int thisUnits = rs.getInt("this_month_units");
                double thisRev = rs.getDouble("this_month_rev");
                int lastUnits = rs.getInt("last_month_units");
                double lastRev = rs.getDouble("last_month_rev");

                double revDiff = thisRev - lastRev;

                System.out.println("\n--- MONTHLY SALES COMPARISON ---");
                System.out.printf("Last Month : %d units | Rs. %.2f%n", lastUnits, lastRev);
                System.out.printf("This Month : %d units | Rs. %.2f%n", thisUnits, thisRev);

                if (lastRev > 0) {
                    double pctChange = (revDiff / lastRev) * 100.0;
                    String trend = (revDiff >= 0) ? "UP" : "DOWN";
                    System.out.printf("Difference : %s by Rs. %.2f (%.1f%%)%n",
                            trend, Math.abs(revDiff), Math.abs(pctChange));
                } else {
                    System.out.printf("Difference : Rs. %.2f (No sales recorded last month for %% comparison)%n", revDiff);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error fetching monthly comparison: " + e.getMessage());
        }
    }
}
