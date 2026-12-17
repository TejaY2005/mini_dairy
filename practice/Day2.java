import java.util.Scanner;

public class Day2 {
    static boolean canSell(int stock, int qty, boolean expired) {
        return qty > 0 && qty <= stock && !expired;
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        String name = "Milk 500 ml";
        int price = 30;

        System.out.println(name);
        System.out.print("Enter quantity in stock: ");
        int stock = sc.nextInt();

        System.out.print("Enter quantity required: ");
        int qty = sc.nextInt();

        System.out.print("Is the batch expired? (true/false): ");
        boolean expired = sc.nextBoolean();

        if (canSell(stock, qty, expired)) {
            int bill = price * qty;
            int left = stock - qty;
            System.out.println("Sale allowed");
            System.out.println("Bill in rupees = " + bill);
            System.out.println("Packs left = " + left);
        } else {
            System.out.println("Sale rejected");
        }

        sc.close();
    }
}
