package com.smartcart.dao;

import com.smartcart.config.DatabaseConnection;
import com.smartcart.model.CartItem;
import com.smartcart.model.Order;
import com.smartcart.model.OrderItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object (DAO) for order management.
 *
 * Key responsibilities:
 *   1. placeOrder()       — full JDBC transaction: stock check → INSERT order →
 *                           INSERT order_items → UPDATE stock → DELETE cart items.
 *                           Commits on success; rolls back entirely on any failure.
 *   2. getOrdersByUserId()— retrieves order history with line items for a given user.
 *
 * All SQL uses PreparedStatements. No Swing/AWT imports allowed here.
 *
 * Table columns used (confirmed from smartcart.sql):
 *   orders      : id, user_id, subtotal, product_discount, coupon_code, coupon_discount,
 *                 tax_amount, delivery_charge, final_payable, order_status, created_at
 *   order_items : id, order_id, product_id, quantity, unit_price, line_total
 *   products    : id, stock_quantity  (decremented on order)
 *   cart_items  : user_id, product_id (cleared on order)
 */
public class OrderDAO {

    // -------------------------------------------------------------------------
    // Place Order (full JDBC transaction)
    // -------------------------------------------------------------------------

    /**
     * Places an order inside a single JDBC transaction.
     *
     * Steps performed atomically:
     *   1. Verify each cart item has sufficient stock (re-read from DB, not UI cache).
     *   2. INSERT into orders → capture auto-generated order ID.
     *   3. For each cart item → INSERT into order_items.
     *   4. For each cart item → UPDATE products.stock_quantity -= quantity.
     *   5. DELETE all cart_items for this user.
     *   6. COMMIT — or ROLLBACK on any error.
     *
     * @param order      Order object carrying subtotal/discount/tax/delivery/final_payable.
     *                   order.getUserId() must be set before calling.
     * @param cartItems  The user's current cart items (loaded fresh from CartDAO).
     * @return           The auto-generated order ID assigned by MySQL.
     * @throws SQLException with a descriptive message on stock failure or DB error.
     *                      The transaction is rolled back before the exception is rethrown.
     */
    public int placeOrder(Order order, List<CartItem> cartItems) throws SQLException {
        if (cartItems == null || cartItems.isEmpty()) {
            throw new SQLException("Cannot place an order: the cart is empty.");
        }

        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false); // Begin transaction

            // --- Step 1: Stock verification (re-read from DB to avoid stale UI data) ---
            verifyStock(conn, cartItems);

            // --- Step 2: Insert the order header ---
            int generatedOrderId = insertOrder(conn, order);

            // --- Step 3: Insert order_items and Step 4: Reduce stock ---
            for (CartItem item : cartItems) {
                insertOrderItem(conn, generatedOrderId, item);
                decrementStock(conn, item.getProduct().getId(), item.getQuantity());
            }

            // --- Step 5: Clear the user's cart ---
            clearCart(conn, order.getUserId());

            // --- Step 6: Commit all changes ---
            conn.commit();
            return generatedOrderId;

        } catch (SQLException e) {
            // Rollback everything if any step fails
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    System.err.println("Rollback failed: " + rollbackEx.getMessage());
                }
            }
            throw e; // Re-throw so the UI can show the exact failure message

        } finally {
            // Restore auto-commit and close connection
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException closeEx) {
                    System.err.println("Warning: Could not close connection cleanly: " + closeEx.getMessage());
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Order History
    // -------------------------------------------------------------------------

    /**
     * Returns all orders placed by a user, newest first, each pre-loaded with its line items.
     *
     * @param userId the logged-in user's ID
     * @return list of Order objects, each with getItems() populated
     * @throws SQLException on database error
     */
    public List<Order> getOrdersByUserId(int userId) throws SQLException {
        String sql = "SELECT id, user_id, subtotal, product_discount, coupon_code, " +
                     "       coupon_discount, tax_amount, delivery_charge, " +
                     "       final_payable, order_status, created_at " +
                     "FROM orders " +
                     "WHERE user_id = ? " +
                     "ORDER BY created_at DESC, id DESC";

        List<Order> orders = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Order order = mapRowToOrder(rs);
                    // Load line items for each order
                    order.setItems(getOrderItems(conn, order.getId()));
                    orders.add(order);
                }
            }
        }
        return orders;
    }

    // -------------------------------------------------------------------------
    // Private transaction helpers
    // -------------------------------------------------------------------------

    /**
     * Re-reads stock quantities directly from the products table (not from UI cache)
     * and throws a descriptive SQLException if any item exceeds available stock.
     * This prevents overselling even if two users check out simultaneously.
     */
    private void verifyStock(Connection conn, List<CartItem> cartItems) throws SQLException {
        String sql = "SELECT stock_quantity, name FROM products WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (CartItem item : cartItems) {
                stmt.setInt(1, item.getProduct().getId());
                try (ResultSet rs = stmt.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException(
                            "Product not found in database: \"" + item.getProduct().getName() + "\".");
                    }
                    int availableStock = rs.getInt("stock_quantity");
                    String productName = rs.getString("name");
                    if (item.getQuantity() > availableStock) {
                        throw new SQLException(
                            "Insufficient stock for \"" + productName + "\".\n" +
                            "You requested " + item.getQuantity() +
                            " but only " + availableStock + " unit(s) are available.\n" +
                            "Please reduce the quantity in your cart and try again.");
                    }
                }
            }
        }
    }

    /**
     * Inserts the order header into the 'orders' table and returns the generated ID.
     * Uses RETURN_GENERATED_KEYS to capture the auto-increment PK assigned by MySQL.
     */
    private int insertOrder(Connection conn, Order order) throws SQLException {
        String sql = "INSERT INTO orders " +
                     "(user_id, subtotal, product_discount, coupon_code, coupon_discount, " +
                     " tax_amount, delivery_charge, final_payable, order_status) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'PLACED')";

        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, order.getUserId());
            stmt.setDouble(2, order.getSubtotal());
            stmt.setDouble(3, order.getProductDiscount());

            // coupon_code is nullable — use setNull if empty/null
            if (order.getCouponCode() != null && !order.getCouponCode().isEmpty()) {
                stmt.setString(4, order.getCouponCode());
            } else {
                stmt.setNull(4, java.sql.Types.VARCHAR);
            }

            stmt.setDouble(5, order.getCouponDiscount());
            stmt.setDouble(6, order.getTaxAmount());
            stmt.setDouble(7, order.getDeliveryCharge());
            stmt.setDouble(8, order.getFinalPayable());
            stmt.executeUpdate();

            // Retrieve the auto-generated order ID
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new SQLException("Order insertion succeeded but no generated key was returned.");
            }
        }
    }

    /**
     * Inserts a single order_items row for the given cart item.
     * Captures unit_price as a price snapshot (not re-queried later).
     */
    private void insertOrderItem(Connection conn, int orderId, CartItem item) throws SQLException {
        String sql = "INSERT INTO order_items (order_id, product_id, quantity, unit_price, line_total) " +
                     "VALUES (?, ?, ?, ?, ?)";
        double unitPrice = item.getUnitPrice();  // effective price (after product discount)
        double lineTotal = item.getLineTotal();

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, orderId);
            stmt.setInt(2, item.getProduct().getId());
            stmt.setInt(3, item.getQuantity());
            stmt.setDouble(4, unitPrice);
            stmt.setDouble(5, lineTotal);
            stmt.executeUpdate();
        }
    }

    /**
     * Decrements a product's stock_quantity by the ordered amount.
     * Uses a WHERE clause guard (stock_quantity >= qty) to prevent negative stock,
     * and throws an exception if the update affected 0 rows (race condition defence).
     */
    private void decrementStock(Connection conn, int productId, int qty) throws SQLException {
        String sql = "UPDATE products SET stock_quantity = stock_quantity - ? " +
                     "WHERE id = ? AND stock_quantity >= ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, qty);
            stmt.setInt(2, productId);
            stmt.setInt(3, qty);
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new SQLException(
                    "Stock update failed for product ID " + productId +
                    ". Another order may have used the remaining stock. Please refresh your cart.");
            }
        }
    }

    /**
     * Deletes all cart_items rows for this user (called within the same transaction).
     */
    private void clearCart(Connection conn, int userId) throws SQLException {
        String sql = "DELETE FROM cart_items WHERE user_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.executeUpdate();
        }
    }

    // -------------------------------------------------------------------------
    // Private read helpers
    // -------------------------------------------------------------------------

    /** Maps a single ResultSet row from the 'orders' table to an Order object. */
    private Order mapRowToOrder(ResultSet rs) throws SQLException {
        Order order = new Order();
        order.setId(rs.getInt("id"));
        order.setUserId(rs.getInt("user_id"));
        order.setSubtotal(rs.getDouble("subtotal"));
        order.setProductDiscount(rs.getDouble("product_discount"));
        order.setCouponCode(rs.getString("coupon_code"));     // may be null
        order.setCouponDiscount(rs.getDouble("coupon_discount"));
        order.setTaxAmount(rs.getDouble("tax_amount"));
        order.setDeliveryCharge(rs.getDouble("delivery_charge"));
        order.setFinalPayable(rs.getDouble("final_payable"));
        order.setOrderStatus(rs.getString("order_status"));
        order.setCreatedAt(rs.getTimestamp("created_at"));
        return order;
    }

    /**
     * Fetches all order_items for a given order ID, joined with product name.
     * Uses the same Connection as the parent query (avoids a separate DB roundtrip).
     */
    private List<OrderItem> getOrderItems(Connection conn, int orderId) throws SQLException {
        String sql = "SELECT oi.id, oi.order_id, oi.product_id, p.name AS product_name, " +
                     "       oi.quantity, oi.unit_price, oi.line_total " +
                     "FROM order_items oi " +
                     "JOIN products p ON oi.product_id = p.id " +
                     "WHERE oi.order_id = ? " +
                     "ORDER BY oi.id ASC";

        List<OrderItem> items = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, orderId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    items.add(new OrderItem(
                        rs.getInt("id"),
                        rs.getInt("order_id"),
                        rs.getInt("product_id"),
                        rs.getString("product_name"),
                        rs.getInt("quantity"),
                        rs.getDouble("unit_price"),
                        rs.getDouble("line_total")
                    ));
                }
            }
        }
        return items;
    }
}
