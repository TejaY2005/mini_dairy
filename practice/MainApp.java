import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

public class MainApp {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        AuthDAO authDAO = new AuthDAO();
        AuditDAO auditDAO = new AuditDAO();
        DashboardDAO dashboardDAO = new DashboardDAO();
        ProductDAO productDAO = new ProductDAO();
        StockBatchDAO batchDAO = new StockBatchDAO();
        AlertDAO alertDAO = new AlertDAO();
        SalesDAO salesDAO = new SalesDAO();
        WastageDAO wastageDAO = new WastageDAO();
        SupplierDAO supplierDAO = new SupplierDAO();
        ReportExporter exporter = new ReportExporter();
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-M-d");
        DateTimeFormatter fileFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

        while (true) {
            Integer currentUserId = null;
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
                    currentUserId = Integer.parseInt(userInfo[0]);
                    currentFullName = userInfo[1];
                    currentRole = userInfo[2];
                    auditDAO.logAction(currentUserId, currentFullName, currentRole,
                            "LOGIN_SUCCESS", "Logged into Mini Dairy Inventory");
                    System.out.println("Login successful! Welcome, " + currentFullName + " [" + currentRole + "]");
                    break;
                }
                auditDAO.logAction(null, loginInput, "UNKNOWN",
                        "LOGIN_FAILED", "Failed login attempt " + attempts + "/3");
                System.out.println("Invalid credentials. Attempts left: " + (3 - attempts));
            }

            if (currentRole == null) {
                System.out.println("Too many failed attempts. Exiting.");
                sc.close();
                return;
            }

            boolean loggedIn = true;
            while (loggedIn) {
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
                System.out.println("18. View Audit Logs (Admin)");
                System.out.println("19. Store Dashboard & Net Summary");
                System.out.println("20. Logout (Switch User)");
                System.out.println("21. View All Suppliers");
                System.out.println("22. Add New Supplier (Admin)");
                System.out.println("23. Record Purchase Order / Restock (Admin)");
                System.out.println("24. Purchase History & Supplier Spend");
                System.out.println("0. Exit");
                System.out.print("Choose an option: ");

                int choice;
                try {
                    choice = Integer.parseInt(sc.nextLine().trim());
                } catch (NumberFormatException e) {
                    System.out.println("Invalid input. Enter a number from 0 to 24.");
                    continue;
                }

                switch (choice) {
                    case 1:
                        productDAO.listAllProducts();
                        break;

                    case 2:
                        if (!currentRole.equals("ADMIN")) {
                            auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                    "ACCESS_DENIED", "Attempted Option 2 (Add New Product)");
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
                            auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                    "PRODUCT_ADDED", name + " (" + category + ", Rs. " + price + ")");
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid number entered.");
                        }
                        break;

                    case 3:
                        if (!currentRole.equals("ADMIN")) {
                            auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                    "ACCESS_DENIED", "Attempted Option 3 (Update Product Price)");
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
                            auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                    "PRICE_UPDATED", "Product ID " + productId + " -> Rs. " + newPrice);
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid number entered.");
                        }
                        break;

                    case 4:
                        batchDAO.listStockBatches();
                        break;

                    case 5:
                        try {
                            productDAO.listAllProducts();
                            System.out.print("Enter Product ID: ");
                            int prodId = Integer.parseInt(sc.nextLine().trim());
                            System.out.print("Enter Quantity: ");
                            int qty = Integer.parseInt(sc.nextLine().trim());
                            System.out.print("Enter Expiry Date (YYYY-MM-DD): ");
                            LocalDate expiry = LocalDate.parse(sc.nextLine().trim(), dateFormatter);
                            batchDAO.addStockBatch(prodId, qty, expiry);
                            auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                    "BATCH_ADDED", "Product ID " + prodId + ", Qty " + qty + ", Exp " + expiry);
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid number entered.");
                        } catch (DateTimeParseException e) {
                            System.out.println("Invalid date format. Use YYYY-MM-DD.");
                        }
                        break;

                    case 6:
                        try {
                            batchDAO.listStockBatches();
                            System.out.print("Enter Batch ID to update: ");
                            int batchId = Integer.parseInt(sc.nextLine().trim());
                            System.out.print("Enter new quantity: ");
                            int newQty = Integer.parseInt(sc.nextLine().trim());
                            batchDAO.updateBatchQuantity(batchId, newQty);
                            auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                    "BATCH_QTY_UPDATED", "Batch ID " + batchId + " -> Qty " + newQty);
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid number entered.");
                        }
                        break;

                    case 7:
                        if (!currentRole.equals("ADMIN")) {
                            auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                    "ACCESS_DENIED", "Attempted Option 7 (Delete Stock Batch)");
                            System.out.println("Access Denied: Admin privileges required.");
                            break;
                        }
                        try {
                            batchDAO.listStockBatches();
                            System.out.print("Enter Batch ID to delete: ");
                            int deleteId = Integer.parseInt(sc.nextLine().trim());
                            batchDAO.deleteBatch(deleteId);
                            auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                    "BATCH_DELETED", "Deleted Batch ID " + deleteId);
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid number entered.");
                        }
                        break;

                    case 8:
                        try {
                            System.out.print("Show batches expiring within how many days? (e.g., 3): ");
                            int days = Integer.parseInt(sc.nextLine().trim());
                            alertDAO.showExpiringBatches(days);
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid number entered.");
                        }
                        break;

                    case 9:
                        alertDAO.showLowStockProducts();
                        break;

                    case 10:
                        try {
                            productDAO.listAllProducts();
                            System.out.print("Enter Product ID to sell: ");
                            int sellProdId = Integer.parseInt(sc.nextLine().trim());
                            System.out.print("Enter Quantity to sell: ");
                            int sellQty = Integer.parseInt(sc.nextLine().trim());
                            salesDAO.recordSaleFIFO(sellProdId, sellQty);
                            auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                    "SALE_REQUESTED", "Product ID " + sellProdId + ", Qty " + sellQty);
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid number entered.");
                        }
                        break;

                    case 11:
                        salesDAO.showTopAndLowestSellingProducts();
                        break;

                    case 12:
                        salesDAO.showDayWiseSummary();
                        break;

                    case 13:
                        salesDAO.showMonthComparison();
                        break;

                    case 14:
                        if (!currentRole.equals("ADMIN")) {
                            auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                    "ACCESS_DENIED", "Attempted Option 14 (Clear Expired Stock)");
                            System.out.println("Access Denied: Admin privileges required.");
                            break;
                        }
                        wastageDAO.clearExpiredStock();
                        auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                "EXPIRED_STOCK_CLEARED", "Ran expired stock cleanup and wastage logging");
                        break;

                    case 15:
                        wastageDAO.showWastageReport();
                        break;

                    case 16:
                        if (!currentRole.equals("ADMIN")) {
                            auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                    "ACCESS_DENIED", "Attempted Option 16 (Export CSV)");
                            System.out.println("Access Denied: Admin privileges required.");
                            break;
                        }
                        String fileName = "sales_report_" + LocalDateTime.now().format(fileFormatter) + ".csv";
                        exporter.exportSalesToCSV(fileName);
                        auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                "SALES_CSV_EXPORTED", "Exported " + fileName);
                        break;

                    case 17:
                        if (!currentRole.equals("ADMIN")) {
                            auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                    "ACCESS_DENIED", "Attempted Option 17 (Register New User)");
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
                        boolean created = authDAO.registerUser(newFullName, newUser, newPass, newRole);
                        if (created) {
                            auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                    "USER_REGISTERED", newFullName + " (" + newUser + ", " + newRole.toUpperCase() + ")");
                        }
                        break;

                    case 18:
                        if (!currentRole.equals("ADMIN")) {
                            auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                    "ACCESS_DENIED", "Attempted Option 18 (View Audit Logs)");
                            System.out.println("Access Denied: Admin privileges required.");
                            break;
                        }
                        try {
                            System.out.print("How many recent logs to view? (Press Enter for 20): ");
                            String limitInput = sc.nextLine().trim();
                            int limit = limitInput.isEmpty() ? 20 : Integer.parseInt(limitInput);
                            auditDAO.showRecentLogs(limit);
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid number entered.");
                        }
                        break;

                    case 19:
                        dashboardDAO.showStoreDashboard();
                        alertDAO.showLowStockProducts();
                        break;

                    case 20:
                        auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                "LOGOUT", "Logged out to switch user");
                        System.out.println("Logged out successfully.\n");
                        loggedIn = false;
                        break;

                    case 21:
                        supplierDAO.listAllSuppliers();
                        break;

                    case 22:
                        if (!currentRole.equals("ADMIN")) {
                            auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                    "ACCESS_DENIED", "Attempted Option 22 (Add New Supplier)");
                            System.out.println("Access Denied: Admin privileges required.");
                            break;
                        }
                        System.out.print("Supplier Name: ");
                        String supName = sc.nextLine().trim();
                        System.out.print("Phone Number: ");
                        String supPhone = sc.nextLine().trim();
                        System.out.print("Email (optional, press Enter to skip): ");
                        String supEmail = sc.nextLine().trim();
                        System.out.print("Address (optional, press Enter to skip): ");
                        String supAddress = sc.nextLine().trim();
                        boolean added = supplierDAO.addSupplier(supName, supPhone, supEmail, supAddress);
                        if (added) {
                            auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                    "SUPPLIER_ADDED", supName + " (" + supPhone + ")");
                        }
                        break;

                    case 23:
                        if (!currentRole.equals("ADMIN")) {
                            auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                    "ACCESS_DENIED", "Attempted Option 23 (Record Purchase Order)");
                            System.out.println("Access Denied: Admin privileges required.");
                            break;
                        }
                        try {
                            supplierDAO.listAllSuppliers();
                            System.out.print("Enter Supplier ID: ");
                            int supId = Integer.parseInt(sc.nextLine().trim());
                            productDAO.listAllProducts();
                            System.out.print("Enter Product ID to restock: ");
                            int poProdId = Integer.parseInt(sc.nextLine().trim());
                            System.out.print("Enter Quantity: ");
                            int poQty = Integer.parseInt(sc.nextLine().trim());
                            System.out.print("Enter Cost per Unit (Rs.): ");
                            double poCost = Double.parseDouble(sc.nextLine().trim());
                            System.out.print("Enter Expiry Date (YYYY-MM-DD): ");
                            LocalDate poExpiry = LocalDate.parse(sc.nextLine().trim(), dateFormatter);
                            boolean recorded = supplierDAO.recordPurchaseOrder(supId, poProdId, poQty, poCost, poExpiry);
                            if (recorded) {
                                auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                        "PURCHASE_ORDER_CREATED",
                                        "Supplier ID " + supId + ", Product ID " + poProdId + ", Qty " + poQty + ", Cost Rs. " + poCost);
                            }
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid number entered.");
                        } catch (DateTimeParseException e) {
                            System.out.println("Invalid date format. Use YYYY-MM-DD.");
                        }
                        break;

                    case 24:
                        try {
                            System.out.print("How many recent purchase orders to view? (Press Enter for 20): ");
                            String poLimitInput = sc.nextLine().trim();
                            int poLimit = poLimitInput.isEmpty() ? 20 : Integer.parseInt(poLimitInput);
                            supplierDAO.showPurchaseHistory(poLimit);
                            supplierDAO.showSupplierSpendSummary();
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid number entered.");
                        }
                        break;

                    case 0:
                        auditDAO.logAction(currentUserId, currentFullName, currentRole,
                                "LOGOUT", "Exited Mini Dairy Inventory");
                        System.out.println("Exiting Mini Dairy Inventory.");
                        sc.close();
                        return;

                    default:
                        System.out.println("Invalid option. Choose between 0 and 24.");
                }
            }
        }
    }
}
