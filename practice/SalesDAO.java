import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SalesDAO {

    // Option 10: Record a sale using FIFO (earliest expiry batch sold first)
    public void recordSaleFIFO(int productId, int quantityToSell) {
        if (quantityToSell <= 0) {
            System.out.println("Quantity must be greater than 0.");
            return;
        }

        String productSql = "SELECT name, price_per_unit FROM products WHERE product_id = ?";
        String batchSql = "SELECT batch_id, quantity FROM stock_batches "
                        + "WHERE product_id = ? AND quantity > 0 AND expiry_date >= CURDATE() "
                        + "ORDER BY expiry_date ASC, batch_id ASC FOR UPDATE";
        String updateBatchSql = "UPDATE stock_batches SET quantity = quantity - ? WHERE batch_id = ?";
        String insertSaleSql = "INSERT INTO sales (product_id, quantity, unit_price, total_amount) "
                             + "VALUES (?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            try {
                // Step A: Fetch product name and price
                String productName;
                double unitPrice;

                try (PreparedStatement productPs = conn.prepareStatement(productSql)) {
                    productPs.setInt(1, productId);
                    try (ResultSet rs = productPs.executeQuery()) {
                        if (!rs.next()) {
                            System.out.println("Product ID " + productId + " not found.");
                            conn.rollback();
                            return;
                        }
                        productName = rs.getString("name");
                        unitPrice = rs.getDouble("price_per_unit");
                    }
                }

                // Step B: Fetch non-expired batches in FIFO order
                List<int[]> batches = new ArrayList<>();
                int totalAvailable = 0;

                try (PreparedStatement batchPs = conn.prepareStatement(batchSql)) {
                    batchPs.setInt(1, productId);
                    try (ResultSet batchRs = batchPs.executeQuery()) {
                        while (batchRs.next()) {
                            int batchId = batchRs.getInt("batch_id");
                            int qty = batchRs.getInt("quantity");
                            batches.add(new int[]{batchId, qty});
                            totalAvailable += qty;
                        }
                    }
                }

                if (totalAvailable < quantityToSell) {
                    System.out.println("Insufficient non-expired stock for " + productName
                            + ". Available: " + totalAvailable + ", Requested: " + quantityToSell);
                    conn.rollback();
                    return;
                }

                // Step C: Deduct stock batch-by-batch (FIFO)
                int remaining = quantityToSell;
                System.out.println("\n--- SALE DEDUCTION (FIFO) ---");

                try (PreparedStatement updatePs = conn.prepareStatement(updateBatchSql)) {
                    for (int[] batch : batches) {
                        if (remaining == 0) {
                            break;
                        }
                        int batchId = batch[0];
                        int batchQty = batch[1];
                        int deduct = Math.min(remaining, batchQty);

                        updatePs.setInt(1, deduct);
                        updatePs.setInt(2, batchId);
                        updatePs.executeUpdate();

                        System.out.println("Deducted " + deduct + " unit(s) from Batch #" + batchId);
                        remaining -= deduct;
                    }
                }

                // Step D: Record sale
                double totalAmount = quantityToSell * unitPrice;
                try (PreparedStatement salePs = conn.prepareStatement(insertSaleSql)) {
                    salePs.setInt(1, productId);
                    salePs.setInt(2, quantityToSell);
                    salePs.setDouble(3, unitPrice);
                    salePs.setDouble(4, totalAmount);
                    salePs.executeUpdate();
                }

                conn.commit();

                System.out.println("\n--- SALE RECEIPT ---");
                System.out.println("Product   : " + productName);
                System.out.println("Quantity  : " + quantityToSell);
                System.out.printf("Unit Price: Rs. %.2f%n", unitPrice);
                System.out.printf("Total     : Rs. %.2f%n", totalAmount);
                System.out.println("Sale recorded successfully!");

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

    // Option 11: Highest and lowest selling products
    public void showTopAndLowestSellingProducts() {
        String sql = "SELECT p.name, SUM(s.quantity) AS total_sold, "
                   + "SUM(s.total_amount) AS total_revenue "
                   + "FROM sales s "
                   + "JOIN products p ON s.product_id = p.product_id "
                   + "GROUP BY p.product_id, p.name "
                   + "ORDER BY total_sold DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n--- PRODUCT SALES RANKING ---");
            String topProduct = null;
            int topSold = 0;
            String lowestProduct = null;
            int lowestSold = 0;

            while (rs.next()) {
                String name = rs.getString("name");
                int sold = rs.getInt("total_sold");
                double revenue = rs.getDouble("total_revenue");

                if (topProduct == null) {
                    topProduct = name;
                    topSold = sold;
                }
                lowestProduct = name;
                lowestSold = sold;

                System.out.printf("%s | Total Sold: %d | Revenue: Rs. %.2f%n",
                        name, sold, revenue);
            }

            if (topProduct == null) {
                System.out.println("No sales recorded yet.");
            } else {
                System.out.println("\nHighest Selling: " + topProduct + " (" + topSold + " units)");
                System.out.println("Lowest Selling : " + lowestProduct + " (" + lowestSold + " units)");
            }

        } catch (SQLException e) {
            System.out.println("Error fetching sales ranking: " + e.getMessage());
        }
    }

    // Option 12: Day-wise sales summary
    public void showDayWiseSummary() {
        String sql = "SELECT DATE(sale_date) AS sale_day, COUNT(*) AS total_orders, "
                   + "SUM(quantity) AS total_units, SUM(total_amount) AS total_revenue "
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
                System.out.printf("%s | Orders: %d | Units: %d | Revenue: Rs. %.2f%n",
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

    // Option 13: Last month vs this month comparison
    public void showMonthComparison() {
        String sql = "SELECT "
                   + "COALESCE(SUM(CASE WHEN YEAR(sale_date) = YEAR(CURDATE()) "
                   + "AND MONTH(sale_date) = MONTH(CURDATE()) "
                   + "THEN total_amount ELSE 0 END), 0) AS this_month_revenue, "
                   + "COALESCE(SUM(CASE WHEN YEAR(sale_date) = YEAR(CURDATE()) "
                   + "AND MONTH(sale_date) = MONTH(CURDATE()) "
                   + "THEN quantity ELSE 0 END), 0) AS this_month_units, "
                   + "COALESCE(SUM(CASE WHEN YEAR(sale_date) = YEAR(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)) "
                   + "AND MONTH(sale_date) = MONTH(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)) "
                   + "THEN total_amount ELSE 0 END), 0) AS last_month_revenue, "
                   + "COALESCE(SUM(CASE WHEN YEAR(sale_date) = YEAR(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)) "
                   + "AND MONTH(sale_date) = MONTH(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)) "
                   + "THEN quantity ELSE 0 END), 0) AS last_month_units "
                   + "FROM sales";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n--- LAST MONTH VS THIS MONTH ---");
            if (rs.next()) {
                double thisRev = rs.getDouble("this_month_revenue");
                int thisUnits = rs.getInt("this_month_units");
                double lastRev = rs.getDouble("last_month_revenue");
                int lastUnits = rs.getInt("last_month_units");
                double diff = thisRev - lastRev;

                System.out.printf("Last Month : %d unit(s) | Rs. %.2f%n", lastUnits, lastRev);
                System.out.printf("This Month : %d unit(s) | Rs. %.2f%n", thisUnits, thisRev);
                System.out.printf("Difference : Rs. %.2f%n", diff);

                if (lastRev > 0) {
                    double pct = (diff / lastRev) * 100.0;
                    System.out.printf("Change     : %.2f%%%n", pct);
                } else {
                    System.out.println("Change     : N/A (no sales recorded last month)");
                }
            }

        } catch (SQLException e) {
            System.out.println("Error fetching month comparison: " + e.getMessage());
        }
    }
}
