import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

public class MainApp {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        AuthDAO authDAO = new AuthDAO();
        ProductDAO productDAO = new ProductDAO();
        StockBatchDAO batchDAO = new StockBatchDAO();
        AlertDAO alertDAO = new AlertDAO();
        SalesDAO salesDAO = new SalesDAO();
        WastageDAO wastageDAO = new WastageDAO();
        ReportExporter exporter = new ReportExporter();

        String currentRole = null;
        String currentFullName = null;

        System.out.println("=== MINI DAIRY INVENTORY LOGIN ===");
        for (int attempts = 1; attempts <= 3; attempts++) {
            System.out.print("Full Name or Username: ");
            String loginInput = sc.nextLine().trim();
            System.out.print("Password: ");
            String password = sc.nextLine().trim();

            String[] userInfo = authDAO.login(loginInput, password);
            if (userInfo != null) {
                currentFullName = userInfo[0];
                currentRole = userInfo[1];
                System.out.println("Login successful! Welcome, " + currentFullName + " [" + currentRole + "]");
                break;
            }
            System.out.println("Invalid credentials. Attempts left: " + (3 - attempts));
        }

        if (currentRole == null) {
            System.out.println("Too many failed attempts. Exiting.");
            sc.close();
            return;
        }

        while (true) {
            System.out.println("\n=== MINI DAIRY INVENTORY (" + currentFullName + " - " + currentRole + ") ===");
            System.out.println("1. View All Products");
            System.out.println("2. Add New Product (Admin)");
            System.out.println("3. Update Product Price (Admin)");
            System.out.println("4. View All Stock Batches");
            System.out.println("5. Add New Stock Batch");
            System.out.println("6. Update Stock Batch Quantity");
            System.out.println("7. Delete Stock Batch (Admin)");
            System.out.println("8. View Expiry Alerts");
            System.out.println("9. View Low-Stock Alerts");
            System.out.println("10. Record Sale (FIFO Billing)");
            System.out.println("11. Highest & Lowest Selling Products");
            System.out.println("12. Day-wise Sales Summary");
            System.out.println("13. Last Month vs This Month Comparison");
            System.out.println("14. Clear Expired Stock & Log Wastage (Admin)");
            System.out.println("15. View Wastage Loss Report");
            System.out.println("16. Export Sales Report to CSV (Admin)");
            System.out.println("17. Register New User (Admin)");
            System.out.println("0. Exit");
            System.out.print("Choose an option: ");

            int choice;
            try {
                choice = Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Enter a number from 0 to 17.");
                continue;
            }

            switch (choice) {
                case 1 -> productDAO.listAllProducts();

                case 2 -> {
                    if (!currentRole.equals("ADMIN")) {
                        System.out.println("Access Denied: Admin privileges required.");
                        break;
                    }
                    try {
                        System.out.print("Product Name: ");
                        String name = sc.nextLine().trim();
                        System.out.print("Category (Milk/Curd/Ghee/Butter/Paneer): ");
                        String category = sc.nextLine().trim();
                        System.out.print("Unit (Litre/Pack/Kg): ");
                        String unit = sc.nextLine().trim();
                        System.out.print("Price per unit: ");
                        double price = Double.parseDouble(sc.nextLine().trim());
                        System.out.print("Minimum stock threshold: ");
                        int minStock = Integer.parseInt(sc.nextLine().trim());
                        productDAO.addProduct(name, category, unit, price, minStock);
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid number entered.");
                    }
                }

                case 3 -> {
                    if (!currentRole.equals("ADMIN")) {
                        System.out.println("Access Denied: Admin privileges required.");
                        break;
                    }
                    try {
                        productDAO.listAllProducts();
                        System.out.print("Enter Product ID to update: ");
                        int productId = Integer.parseInt(sc.nextLine().trim());
                        System.out.print("Enter new price: ");
                        double newPrice = Double.parseDouble(sc.nextLine().trim());
                        productDAO.updateProductPrice(productId, newPrice);
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid number entered.");
                    }
                }

                case 4 -> batchDAO.listStockBatches();

                case 5 -> {
                    try {
                        productDAO.listAllProducts();
                        System.out.print("Enter Product ID: ");
                        int prodId = Integer.parseInt(sc.nextLine().trim());
                        System.out.print("Enter Quantity: ");
                        int qty = Integer.parseInt(sc.nextLine().trim());
                        System.out.print("Enter Expiry Date (YYYY-MM-DD): ");
                        LocalDate expiry = LocalDate.parse(sc.nextLine().trim());
                        batchDAO.addStockBatch(prodId, qty, expiry);
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid number entered.");
                    } catch (DateTimeParseException e) {
                        System.out.println("Invalid date format. Use YYYY-MM-DD.");
                    }
                }

                case 6 -> {
                    try {
                        batchDAO.listStockBatches();
                        System.out.print("Enter Batch ID to update: ");
                        int batchId = Integer.parseInt(sc.nextLine().trim());
                        System.out.print("Enter new quantity: ");
                        int newQty = Integer.parseInt(sc.nextLine().trim());
                        batchDAO.updateBatchQuantity(batchId, newQty);
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid number entered.");
                    }
                }

                case 7 -> {
                    if (!currentRole.equals("ADMIN")) {
                        System.out.println("Access Denied: Admin privileges required.");
                        break;
                    }
                    try {
                        batchDAO.listStockBatches();
                        System.out.print("Enter Batch ID to delete: ");
                        int deleteId = Integer.parseInt(sc.nextLine().trim());
                        batchDAO.deleteBatch(deleteId);
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid number entered.");
                    }
                }

                case 8 -> {
                    try {
                        System.out.print("Show batches expiring within how many days? (e.g., 3): ");
                        int days = Integer.parseInt(sc.nextLine().trim());
                        alertDAO.showExpiringBatches(days);
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid number entered.");
                    }
                }

                case 9 -> alertDAO.showLowStockProducts();

                case 10 -> {
                    try {
                        productDAO.listAllProducts();
                        System.out.print("Enter Product ID to sell: ");
                        int sellProdId = Integer.parseInt(sc.nextLine().trim());
                        System.out.print("Enter Quantity to sell: ");
                        int sellQty = Integer.parseInt(sc.nextLine().trim());
                        salesDAO.recordSaleFIFO(sellProdId, sellQty);
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid number entered.");
                    }
                }

                case 11 -> salesDAO.showTopAndLowestSellingProducts();

                case 12 -> salesDAO.showDayWiseSummary();

                case 13 -> salesDAO.showMonthComparison();

                case 14 -> {
                    if (!currentRole.equals("ADMIN")) {
                        System.out.println("Access Denied: Admin privileges required.");
                        break;
                    }
                    wastageDAO.clearExpiredStock();
                }

                case 15 -> wastageDAO.showWastageReport();

                case 16 -> {
                    if (!currentRole.equals("ADMIN")) {
                        System.out.println("Access Denied: Admin privileges required.");
                        break;
                    }
                    exporter.exportSalesToCSV("sales_report.csv");
                }

                case 17 -> {
                    if (!currentRole.equals("ADMIN")) {
                        System.out.println("Access Denied: Admin privileges required.");
                        break;
                    }
                    System.out.print("Full Name: ");
                    String newFullName = sc.nextLine().trim();
                    System.out.print("New Username: ");
                    String newUser = sc.nextLine().trim();
                    System.out.print("New Password: ");
                    String newPass = sc.nextLine().trim();
                    System.out.print("Role (ADMIN/STAFF): ");
                    String newRole = sc.nextLine().trim();
                    authDAO.registerUser(newFullName, newUser, newPass, newRole);
                }

                case 0 -> {
                    System.out.println("Exiting Mini Dairy Inventory.");
                    sc.close();
                    return;
                }

                default -> System.out.println("Invalid option. Choose between 0 and 17.");
            }
        }
    }
}
