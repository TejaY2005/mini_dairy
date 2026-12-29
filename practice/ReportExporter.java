import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ReportExporter {

    public void exportSalesToCSV(String filePath) {
        String sql = "SELECT s.sale_id, p.name, s.quantity, s.unit_price, s.total_amount, s.sale_date "
                   + "FROM sales s "
                   + "JOIN products p ON s.product_id = p.product_id "
                   + "ORDER BY s.sale_date DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery();
             PrintWriter writer = new PrintWriter(new FileWriter(filePath))) {

            writer.println("Sale ID,Product Name,Quantity,Unit Price,Total Amount,Sale Date");
            int rowCount = 0;

            while (rs.next()) {
                writer.printf("%d,\"%s\",%d,%.2f,%.2f,%s%n",
                        rs.getInt("sale_id"),
                        rs.getString("name"),
                        rs.getInt("quantity"),
                        rs.getDouble("unit_price"),
                        rs.getDouble("total_amount"),
                        rs.getTimestamp("sale_date").toString());
                rowCount++;
            }

            System.out.printf("Exported %d sales record(s) to %s%n", rowCount, filePath);

        } catch (SQLException e) {
            System.out.println("Database error during export: " + e.getMessage());
        } catch (IOException e) {
            System.out.println("File error during export: " + e.getMessage());
        }
    }
}

