import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DashboardDAO {

    public void showStoreDashboard() {
        String productCountSql = "SELECT COUNT(*) AS total_products FROM products";
        String activeStockSql = "SELECT COALESCE(SUM(sb.quantity), 0) AS active_units, "
                              + "COALESCE(SUM(sb.quantity * p.price_per_unit), 0) AS stock_value, "
                              + "COALESCE(SUM(CASE WHEN sb.expiry_date <= DATE_ADD(CURDATE(), INTERVAL 3 DAY) "
                              + "THEN 1 ELSE 0 END), 0) AS expiring_soon_batches "
                              + "FROM stock_batches sb "
                              + "JOIN products p ON sb.product_id = p.product_id "
                              + "WHERE sb.quantity > 0 AND sb.expiry_date >= CURDATE()";
        String expiredStockSql = "SELECT COUNT(*) AS expired_batches, "
                               + "COALESCE(SUM(quantity), 0) AS expired_units "
                               + "FROM stock_batches "
                               + "WHERE quantity > 0 AND expiry_date < CURDATE()";
        String salesSql = "SELECT COALESCE(SUM(total_amount), 0) AS total_revenue, "
                        + "COALESCE(SUM(quantity), 0) AS total_units_sold, "
                        + "COALESCE(SUM(CASE WHEN DATE(sale_date) = CURDATE() THEN total_amount ELSE 0 END), 0) AS today_revenue, "
                        + "COALESCE(SUM(CASE WHEN DATE(sale_date) = CURDATE() THEN quantity ELSE 0 END), 0) AS today_units_sold "
                        + "FROM sales";
        String purchaseSql = "SELECT COALESCE(SUM(total_cost), 0) AS total_spend, "
                           + "COALESCE(SUM(quantity), 0) AS total_units_bought, "
                           + "COALESCE(SUM(CASE WHEN DATE(purchase_date) = CURDATE() THEN total_cost ELSE 0 END), 0) AS today_spend, "
                           + "COALESCE(SUM(CASE WHEN DATE(purchase_date) = CURDATE() THEN quantity ELSE 0 END), 0) AS today_units_bought "
                           + "FROM purchase_orders";
        String wastageSql = "SELECT COALESCE(SUM(estimated_loss), 0) AS total_loss, "
                          + "COALESCE(SUM(quantity_wasted), 0) AS total_wasted, "
                          + "COALESCE(SUM(CASE WHEN DATE(logged_date) = CURDATE() THEN estimated_loss ELSE 0 END), 0) AS today_loss "
                          + "FROM wastage_log";

        try (Connection conn = DBConnection.getConnection()) {
            int totalProducts = 0;
            int activeUnits = 0;
            double stockValue = 0.0;
            int expiringSoonBatches = 0;
            int expiredBatches = 0;
            int expiredUnits = 0;
            double totalRevenue = 0.0;
            int totalUnitsSold = 0;
            double todayRevenue = 0.0;
            int todayUnitsSold = 0;
            double totalSpend = 0.0;
            int totalUnitsBought = 0;
            double todaySpend = 0.0;
            int todayUnitsBought = 0;
            double totalLoss = 0.0;
            int totalWasted = 0;
            double todayLoss = 0.0;

            try (PreparedStatement ps = conn.prepareStatement(productCountSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalProducts = rs.getInt("total_products");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(activeStockSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    activeUnits = rs.getInt("active_units");
                    stockValue = rs.getDouble("stock_value");
                    expiringSoonBatches = rs.getInt("expiring_soon_batches");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(expiredStockSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    expiredBatches = rs.getInt("expired_batches");
                    expiredUnits = rs.getInt("expired_units");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(salesSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalRevenue = rs.getDouble("total_revenue");
                    totalUnitsSold = rs.getInt("total_units_sold");
                    todayRevenue = rs.getDouble("today_revenue");
                    todayUnitsSold = rs.getInt("today_units_sold");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(purchaseSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalSpend = rs.getDouble("total_spend");
                    totalUnitsBought = rs.getInt("total_units_bought");
                    todaySpend = rs.getDouble("today_spend");
                    todayUnitsBought = rs.getInt("today_units_bought");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(wastageSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalLoss = rs.getDouble("total_loss");
                    totalWasted = rs.getInt("total_wasted");
                    todayLoss = rs.getDouble("today_loss");
                }
            }

            double todayCashFlow = todayRevenue - todaySpend;
            double allTimeCashFlow = totalRevenue - totalSpend;

            System.out.println("\n================ MINI DAIRY STORE DASHBOARD ================");
            System.out.printf("Products Listed              : %d%n", totalProducts);
            System.out.printf("Active Non-Expired Stock     : %d unit(s) (Retail Value: Rs. %.2f)%n", activeUnits, stockValue);
            System.out.printf("Expiring Within 3 Days       : %d batch(es)%n", expiringSoonBatches);
            System.out.printf("Expired (Pending Clear)      : %d batch(es) (%d unit(s))%n", expiredBatches, expiredUnits);
            System.out.println("------------------------------------------------------------");
            System.out.printf("Today's Sales                : %d unit(s) | Rs. %.2f%n", todayUnitsSold, todayRevenue);
            System.out.printf("Today's Purchase Spend       : %d unit(s) | Rs. %.2f%n", todayUnitsBought, todaySpend);
            System.out.printf("Today's Cash Flow (S - P)    : Rs. %.2f%n", todayCashFlow);
            System.out.printf("Today's Wastage (Est. Retail): Rs. %.2f%n", todayLoss);
            System.out.println("------------------------------------------------------------");
            System.out.printf("All-Time Sales               : %d unit(s) | Rs. %.2f%n", totalUnitsSold, totalRevenue);
            System.out.printf("All-Time Purchase Spend      : %d unit(s) | Rs. %.2f%n", totalUnitsBought, totalSpend);
            System.out.printf("All-Time Cash Flow (S - P)   : Rs. %.2f%n", allTimeCashFlow);
            System.out.printf("All-Time Wastage (Est.Retail): %d unit(s) | Rs. %.2f%n", totalWasted, totalLoss);
            System.out.println("============================================================");

        } catch (SQLException e) {
            System.out.println("Error loading store dashboard: " + e.getMessage());
        }
    }
}
