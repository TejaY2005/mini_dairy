import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ProductDAO {

    public void addProduct(String name, String category, String unit, double price, int minStock) {
        String sql = "INSERT INTO products (name, category, unit, price_per_unit, min_stock_threshold) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, name);
            stmt.setString(2, category);
            stmt.setString(3, unit);
            stmt.setDouble(4, price);
            stmt.setInt(5, minStock);

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                System.out.println("Added product: " + name);
            }
        } catch (SQLException e) {
            System.out.println("Error adding product: " + e.getMessage());
        }
    }

    public void updateProductPrice(int productId, double newPrice) {
        String sql = "UPDATE products SET price_per_unit = ? WHERE product_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setDouble(1, newPrice);
            stmt.setInt(2, productId);

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                System.out.println("Updated price for Product ID " + productId + " to " + newPrice);
            } else {
                System.out.println("No product found with ID " + productId);
            }
        } catch (SQLException e) {
            System.out.println("Error updating product price: " + e.getMessage());
        }
    }

    public void listAllProducts() {
        String sql = "SELECT product_id, name, category, unit, price_per_unit, min_stock_threshold FROM products";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            System.out.println("ID | Name | Category | Unit | Price | Min Stock");
            System.out.println("--------------------------------------------------------");

            while (rs.next()) {
                System.out.printf("%d | %s | %s | %s | %.2f | %d%n",
                    rs.getInt("product_id"),
                    rs.getString("name"),
                    rs.getString("category"),
                    rs.getString("unit"),
                    rs.getDouble("price_per_unit"),
                    rs.getInt("min_stock_threshold")
                );
            }
        } catch (SQLException e) {
            System.out.println("Error fetching products: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        ProductDAO dao = new ProductDAO();
        dao.updateProductPrice(1, 68.00);
        dao.listAllProducts();
    }
}


