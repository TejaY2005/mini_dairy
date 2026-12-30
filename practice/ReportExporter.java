import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ReportExporter {

    public void exportSalesToCSV(String filePath) {
        String sql = "SELECT s.sale_id, p.name, s.quantity, s.unit_price, s.total_amount, "
                   + "DATE_FORMAT(s.sale_date, '%Y-%m-%d %H:%i:%s') AS sale_date_formatted "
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
                String saleDate = rs.getString("sale_date_formatted");
                writer.printf("%d,\"%s\",%d,%.2f,%.2f,%s%n",
                        rs.getInt("sale_id"),
                        rs.getString("name"),
                        rs.getInt("quantity"),
                        rs.getDouble("unit_price"),
                        rs.getDouble("total_amount"),
                        saleDate != null ? saleDate : "");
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
