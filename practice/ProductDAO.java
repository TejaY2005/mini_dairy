import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ProductDAO {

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
        dao.listAllProducts();
    }
}

