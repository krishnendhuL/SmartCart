package com.smartcart.dao;

import com.smartcart.config.DatabaseConnection;
import com.smartcart.model.CartItem;
import com.smartcart.model.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object (DAO) for the shopping cart.
 * Interacts with the 'cart_items' table using PreparedStatements.
 * Keeps all database queries strictly isolated from Swing UI components.
 */
public class CartDAO {

    /**
     * Retrieves all cart items for a given user, joined with products and categories.
     */
    public List<CartItem> getCartItemsByUserId(int userId) throws SQLException {
        String sql = "SELECT ci.id AS cart_item_id, ci.user_id, ci.quantity, " +
                     "       p.id AS product_id, p.category_id, c.name AS category_name, " +
                     "       p.name AS product_name, p.description, p.price, " +
                     "       p.discount_percent, p.stock_quantity, p.is_active " +
                     "FROM cart_items ci " +
                     "JOIN products p ON ci.product_id = p.id " +
                     "JOIN categories c ON p.category_id = c.id " +
                     "WHERE ci.user_id = ? " +
                     "ORDER BY ci.added_at ASC, ci.id ASC";

        List<CartItem> items = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    items.add(mapResultSetToCartItem(rs));
                }
            }
        }
        return items;
    }

    /**
     * Checks if a specific product is already present in the user's cart.
     * Used by the Duplicate Purchase Detector and quantity controllers.
     */
    public CartItem getCartItem(int userId, int productId) throws SQLException {
        String sql = "SELECT ci.id AS cart_item_id, ci.user_id, ci.quantity, " +
                     "       p.id AS product_id, p.category_id, c.name AS category_name, " +
                     "       p.name AS product_name, p.description, p.price, " +
                     "       p.discount_percent, p.stock_quantity, p.is_active " +
                     "FROM cart_items ci " +
                     "JOIN products p ON ci.product_id = p.id " +
                     "JOIN categories c ON p.category_id = c.id " +
                     "WHERE ci.user_id = ? AND ci.product_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            stmt.setInt(2, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToCartItem(rs);
                }
            }
        }
        return null;
    }

    /**
     * Adds an item to the cart or increments its quantity if it already exists,
     * preventing duplicate rows in compliance with the (user_id, product_id) unique constraint.
     */
    public void addToCart(int userId, int productId, int quantity) throws SQLException {
        CartItem existing = getCartItem(userId, productId);
        if (existing != null) {
            updateQuantity(userId, productId, existing.getQuantity() + quantity);
        } else {
            String sql = "INSERT INTO cart_items (user_id, product_id, quantity) VALUES (?, ?, ?)";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, userId);
                stmt.setInt(2, productId);
                stmt.setInt(3, quantity);
                stmt.executeUpdate();
            }
        }
    }

    /**
     * Updates the quantity of an existing cart item.
     */
    public void updateQuantity(int userId, int productId, int newQuantity) throws SQLException {
        String sql = "UPDATE cart_items SET quantity = ? WHERE user_id = ? AND product_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, newQuantity);
            stmt.setInt(2, userId);
            stmt.setInt(3, productId);
            stmt.executeUpdate();
        }
    }

    /**
     * Removes a single product from the user's cart.
     */
    public void removeFromCart(int userId, int productId) throws SQLException {
        String sql = "DELETE FROM cart_items WHERE user_id = ? AND product_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, productId);
            stmt.executeUpdate();
        }
    }

    /**
     * Clears all items from the user's cart.
     */
    public void clearCart(int userId) throws SQLException {
        String sql = "DELETE FROM cart_items WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.executeUpdate();
        }
    }

    /**
     * Calculates total item units in the cart (sum of quantities).
     */
    public int getTotalCartQuantity(int userId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(quantity), 0) FROM cart_items WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    /**
     * Computes the cart subtotal in memory from a list of cart items.
     * Eliminates extra database roundtrips during frequent UI quantity adjustments.
     */
    public double calculateSubtotal(List<CartItem> items) {
        if (items == null) {
            return 0.0;
        }
        double sum = 0.0;
        for (CartItem item : items) {
            sum += item.getLineTotal();
        }
        return sum;
    }

    /**
     * Maps a joined ResultSet row into a CartItem entity with nested Product.
     */
    private CartItem mapResultSetToCartItem(ResultSet rs) throws SQLException {
        Product product = new Product(
            rs.getInt("product_id"),
            rs.getInt("category_id"),
            rs.getString("category_name"),
            rs.getString("product_name"),
            rs.getString("description"),
            rs.getDouble("price"),
            rs.getDouble("discount_percent"),
            rs.getInt("stock_quantity"),
            rs.getBoolean("is_active")
        );

        return new CartItem(
            rs.getInt("cart_item_id"),
            rs.getInt("user_id"),
            product,
            rs.getInt("quantity")
        );
    }
}
