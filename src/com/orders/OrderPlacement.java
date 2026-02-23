package com.orders;
import java.sql.*;
import java.util.Scanner;

public class OrderPlacement {

    static final String URL = "jdbc:postgresql://localhost:5432/jdbcweekend";
    static final String USER = "postgres";
    static final String PASS = "root";

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);
        Connection con = null;

        try {
            con = DriverManager.getConnection(URL, USER, PASS);
            con.setAutoCommit(false); 

            int choice;
            do {
                System.out.println("\n===== MENU =====");
                System.out.println("1. Insert Product");
                System.out.println("2. Place Order");
                System.out.println("3. View Products");
                System.out.println("4. View Orders");
                System.out.println("5. Exit");
                System.out.print("Enter choice: ");
                choice = sc.nextInt();
                sc.nextLine(); 
                switch (choice) {
                    case 1:
                        insertProduct(sc, con);
                        break;
                    case 2:
                        placeOrder(sc, con);
                        break;
                    case 3:
                        viewProducts(con);
                        break;
                    case 4:
                        viewOrders(con);
                        break;
                    case 5:
                        System.out.println("Exiting...");
                        break;
                    default:
                        System.out.println("Invalid choice!");
                }

            } while (choice != 5);

        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            try {
                if (con != null) con.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
            sc.close();
        }
    }

   
    private static void insertProduct(Scanner sc, Connection con) {
        try {
            System.out.print("Enter Product Name: ");
            String name = sc.nextLine();

            System.out.print("Enter Stock Quantity: ");
            int stock = sc.nextInt();
            sc.nextLine();

            String insertSQL = "INSERT INTO product(prod_name, stock) VALUES (?, ?)";
            PreparedStatement ps = con.prepareStatement(insertSQL);
            ps.setString(1, name);
            ps.setInt(2, stock);
            ps.executeUpdate();

            con.commit();
            System.out.println("Product inserted successfully!");

        } catch (SQLException e) {
            try { con.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            e.printStackTrace();
        }
    }

   
    private static void placeOrder(Scanner sc, Connection con) {
        try {
            viewProducts(con);

            System.out.print("Enter Product ID to order: ");
            int prodId = sc.nextInt();

            System.out.print("Enter Quantity: ");
            int quantity = sc.nextInt();
            sc.nextLine();

            
            String checkSQL = "SELECT stock FROM product WHERE prod_id = ?";
            PreparedStatement psCheck = con.prepareStatement(checkSQL);
            psCheck.setInt(1, prodId);
            ResultSet rs = psCheck.executeQuery();

            if (!rs.next()) {
                System.out.println("Product does not exist!");
                con.rollback();
                return;
            }

            int stock = rs.getInt("stock");

            
            String dupSQL = "SELECT 1 FROM orders WHERE prod_id = ? AND order_time >= NOW() - INTERVAL '5 minutes'";
            PreparedStatement psDup = con.prepareStatement(dupSQL);
            psDup.setInt(1, prodId);
            ResultSet rsDup = psDup.executeQuery();
            if (rsDup.next()) {
                System.out.println("Cannot place order: duplicate order within 5 minutes!");
                con.rollback();
                return;
            }

          
            if (stock < quantity) {
                System.out.println("Insufficient stock!");
                con.rollback();
                return;
            }

            
            String updateStockSQL = "UPDATE product SET stock = stock - ? WHERE prod_id = ?";
            PreparedStatement psUpdate = con.prepareStatement(updateStockSQL);
            psUpdate.setInt(1, quantity);
            psUpdate.setInt(2, prodId);
            psUpdate.executeUpdate();

            
            String insertOrderSQL = "INSERT INTO orders(prod_id, quantity) VALUES (?, ?)";
            PreparedStatement psInsert = con.prepareStatement(insertOrderSQL);
            psInsert.setInt(1, prodId);
            psInsert.setInt(2, quantity);
            psInsert.executeUpdate();

            con.commit();
            System.out.println("Order placed successfully!");

        } catch (SQLException e) {
            try { con.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            e.printStackTrace();
        }
    }

    
    private static void viewProducts(Connection con) {
        try {
            String sql = "SELECT prod_id, prod_name, stock FROM product";
            PreparedStatement ps = con.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();

            System.out.println("\nAvailable Products:");
            while (rs.next()) {
                System.out.println(rs.getInt("prod_id") + " | "
                        + rs.getString("prod_name") + " | Stock: "
                        + rs.getInt("stock"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private static void viewOrders(Connection con) {
        try {
            String sql = "SELECT order_id, prod_id, quantity, order_time FROM orders";
            PreparedStatement ps = con.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();

            System.out.println("\nOrders:");
            while (rs.next()) {
                System.out.println(rs.getInt("order_id") + " | Product ID: "
                        + rs.getInt("prod_id") + " | Qty: "
                        + rs.getInt("quantity") + " | Time: "
                        + rs.getTimestamp("order_time"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}