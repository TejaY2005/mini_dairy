import java.util.Scanner;

public class Day1 {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        String name = "Milk 500 ml";
        int price = 30;

        System.out.println(name);
        System.out.print("Enter quantity in stock: ");
        int stock = sc.nextInt();

        System.out.print("Enter quantity required: ");
        int qty = sc.nextInt();

        int bill = price * qty;
        int left = stock - qty;

        System.out.println("Bill in rupees = " + bill);
        System.out.println("Packs left = " + left);

        sc.close();
    }
}
