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
            stmt.setString(2, category); // Must be: Milk, Curd, Ghee, Butter, or Paneer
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
        dao.addProduct("Fresh Paneer", "Paneer", "Pack", 95.00, 10);
        dao.listAllProducts();
    }
}

