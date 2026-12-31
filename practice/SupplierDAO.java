import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

public class SupplierDAO {

    public void listAllSuppliers() {
        String sql = "SELECT supplier_id, name, phone, email, address "
                   + "FROM suppliers ORDER BY supplier_id ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\nID | Supplier Name | Phone | Email | Address");
            System.out.println("--------------------------------------------------------------------------------");
            boolean found = false;

            while (rs.next()) {
                found = true;
                String email = rs.getString("email");
                String address = rs.getString("address");
                System.out.printf("%d | %s | %s | %s | %s%n",
                        rs.getInt("supplier_id"),
                        rs.getString("name"),
                        rs.getString("phone"),
                        email != null && !email.isEmpty() ? email : "N/A",
                        address != null && !address.isEmpty() ? address : "N/A");
            }

            if (!found) {
                System.out.println("No suppliers registered yet.");
            }

        } catch (SQLException e) {
            System.out.println("Error listing suppliers: " + e.getMessage());
        }
    }

    public boolean addSupplier(String name, String phone, String email, String address) {
        if (name == null || name.isEmpty() || phone == null || phone.isEmpty()) {
            System.out.println("Supplier name and phone number are required.");
            return false;
        }

        String sql = "INSERT INTO suppliers (name, phone, email, address) VALUES (?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, name);
            ps.setString(2, phone);
            ps.setString(3, email == null || email.isEmpty() ? null : email);
            ps.setString(4, address == null || address.isEmpty() ? null : address);
            ps.executeUpdate();
            System.out.println("Supplier '" + name + "' added successfully!");
            return true;

        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                System.out.println("Supplier '" + name + "' already exists.");
            } else {
                System.out.println("Error adding supplier: " + e.getMessage());
            }
            return false;
        }
    }

    public boolean recordPurchaseOrder(int supplierId, int productId, int quantity, double costPerUnit, LocalDate expiryDate) {
        if (quantity <= 0) {
            System.out.println("Quantity must be greater than 0.");
            return false;
        }
        if (costPerUnit < 0) {
            System.out.println("Cost per unit cannot be negative.");
            return false;
        }
        if (expiryDate.isBefore(LocalDate.now())) {
            System.out.println("Expiry date cannot be in the past (" + expiryDate + ").");
            return false;
        }

        String supplierSql = "SELECT name FROM suppliers WHERE supplier_id = ?";
        String productSql = "SELECT name, price_per_unit FROM products WHERE product_id = ?";
        String insertBatchSql = "INSERT INTO stock_batches (product_id, quantity, expiry_date) VALUES (?, ?, ?)";
        String insertPoSql = "INSERT INTO purchase_orders "
                           + "(supplier_id, product_id, batch_id, quantity, cost_per_unit, total_cost, expiry_date) "
                           + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            try {
                String supplierName;
                try (PreparedStatement supPs = conn.prepareStatement(supplierSql)) {
                    supPs.setInt(1, supplierId);
                    try (ResultSet supRs = supPs.executeQuery()) {
                        if (!supRs.next()) {
                            System.out.println("Supplier ID " + supplierId + " not found.");
                            conn.rollback();
                            return false;
                        }
                        supplierName = supRs.getString("name");
                    }
                }

                String productName;
                double sellingPrice;
                try (PreparedStatement prodPs = conn.prepareStatement(productSql)) {
                    prodPs.setInt(1, productId);
                    try (ResultSet prodRs = prodPs.executeQuery()) {
                        if (!prodRs.next()) {
                            System.out.println("Product ID " + productId + " not found.");
                            conn.rollback();
                            return false;
                        }
                        productName = prodRs.getString("name");
                        sellingPrice = prodRs.getDouble("price_per_unit");
                    }
                }

                int createdBatchId;
                try (PreparedStatement batchPs = conn.prepareStatement(insertBatchSql, Statement.RETURN_GENERATED_KEYS)) {
                    batchPs.setInt(1, productId);
                    batchPs.setInt(2, quantity);
                    batchPs.setDate(3, Date.valueOf(expiryDate));
                    batchPs.executeUpdate();
                    try (ResultSet batchKeys = batchPs.getGeneratedKeys()) {
                        if (!batchKeys.next()) {
                            throw new SQLException("Failed to retrieve generated batch ID.");
                        }
                        createdBatchId = batchKeys.getInt(1);
                    }
                }

                double totalCost = quantity * costPerUnit;
                int createdPoId;
                try (PreparedStatement poPs = conn.prepareStatement(insertPoSql, Statement.RETURN_GENERATED_KEYS)) {
                    poPs.setInt(1, supplierId);
                    poPs.setInt(2, productId);
                    poPs.setInt(3, createdBatchId);
                    poPs.setInt(4, quantity);
                    poPs.setDouble(5, costPerUnit);
                    poPs.setDouble(6, totalCost);
                    poPs.setDate(7, Date.valueOf(expiryDate));
                    poPs.executeUpdate();
                    try (ResultSet poKeys = poPs.getGeneratedKeys()) {
                        if (!poKeys.next()) {
                            throw new SQLException("Failed to retrieve generated purchase order ID.");
                        }
                        createdPoId = poKeys.getInt(1);
                    }
                }

                conn.commit();

                double unitMargin = sellingPrice - costPerUnit;
                System.out.println("\n--- PURCHASE ORDER RECEIPT ---");
                System.out.println("PO ID       : #" + createdPoId);
                System.out.println("Supplier    : " + supplierName);
                System.out.println("Product     : " + productName);
                System.out.println("Batch Added : #" + createdBatchId + " (Exp: " + expiryDate + ")");
                System.out.println("Quantity    : " + quantity);
                System.out.printf("Cost/Unit   : Rs. %.2f (Sell: Rs. %.2f | Margin: Rs. %.2f)%n",
                        costPerUnit, sellingPrice, unitMargin);
                System.out.printf("Total Cost  : Rs. %.2f%n", totalCost);
                System.out.println("Purchase order recorded and stock batch added!");
                return true;

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.out.println("Error recording purchase order: " + e.getMessage());
            return false;
        }
    }

    public void showPurchaseHistory(int limit) {
        int safeLimit = limit <= 0 ? 20 : Math.min(limit, 200);
        String sql = "SELECT po.po_id, s.name AS supplier_name, p.name AS product_name, "
                   + "po.batch_id, po.quantity, po.cost_per_unit, po.total_cost, po.expiry_date, "
                   + "DATE_FORMAT(po.purchase_date, '%Y-%m-%d %H:%i:%s') AS po_date "
                   + "FROM purchase_orders po "
                   + "JOIN suppliers s ON po.supplier_id = s.supplier_id "
                   + "JOIN products p ON po.product_id = p.product_id "
                   + "ORDER BY po.purchase_date DESC, po.po_id DESC "
                   + "LIMIT ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, safeLimit);

            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("\n--- PURCHASE ORDER HISTORY (LATEST " + safeLimit + ") ---");
                System.out.println("PO | Date | Supplier | Product | Batch | Qty | Cost/Unit | Total | Expiry");
                System.out.println("----------------------------------------------------------------------------------------");
                boolean found = false;

                while (rs.next()) {
                    found = true;
                    int batchId = rs.getInt("batch_id");
                    String batchText = rs.wasNull() ? "Cleared" : "#" + batchId;
                    System.out.printf("#%d | %s | %s | %s | %s | %d | Rs. %.2f | Rs. %.2f | %s%n",
                            rs.getInt("po_id"),
                            rs.getString("po_date"),
                            rs.getString("supplier_name"),
                            rs.getString("product_name"),
                            batchText,
                            rs.getInt("quantity"),
                            rs.getDouble("cost_per_unit"),
                            rs.getDouble("total_cost"),
                            rs.getDate("expiry_date"));
                }

                if (!found) {
                    System.out.println("No purchase orders recorded yet.");
                }
            }

        } catch (SQLException e) {
            System.out.println("Error fetching purchase history: " + e.getMessage());
        }
    }

    public void showSupplierSpendSummary() {
        String sql = "SELECT s.supplier_id, s.name, "
                   + "COUNT(po.po_id) AS total_orders, "
                   + "COALESCE(SUM(po.quantity), 0) AS total_units, "
                   + "COALESCE(SUM(po.total_cost), 0) AS total_spend "
                   + "FROM suppliers s "
                   + "LEFT JOIN purchase_orders po ON s.supplier_id = po.supplier_id "
                   + "GROUP BY s.supplier_id, s.name "
                   + "ORDER BY total_spend DESC, s.name ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n--- SUPPLIER SPEND SUMMARY ---");
            System.out.println("ID | Supplier | Orders | Units Supplied | Total Spend");
            System.out.println("----------------------------------------------------------------");
            boolean found = false;

            while (rs.next()) {
                found = true;
                System.out.printf("%d | %s | %d | %d | Rs. %.2f%n",
                        rs.getInt("supplier_id"),
                        rs.getString("name"),
                        rs.getInt("total_orders"),
                        rs.getInt("total_units"),
                        rs.getDouble("total_spend"));
            }

            if (!found) {
                System.out.println("No suppliers registered yet.");
            }

        } catch (SQLException e) {
            System.out.println("Error fetching supplier spend summary: " + e.getMessage());
        }
    }
}
