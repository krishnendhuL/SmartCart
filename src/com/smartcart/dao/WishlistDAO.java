package com.smartcart.dao;

import com.smartcart.config.DatabaseConnection;
import com.smartcart.model.Product;
import com.smartcart.model.WishlistItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object (DAO) for the wishlist feature.
 * Performs all CRUD operations on the 'wishlist' table using PreparedStatements.
 * Isolated from Swing UI code — never imports AWT or Swing.
 *
 * Wishlist table schema:
 *   wishlist(id, user_id, product_id, added_at)
 *   UNIQUE constraint: (user_id, product_id)
 */
public class WishlistDAO {

    /**
     * Returns all wishlist entries for a given user, including full product details.
     * Uses a JOIN across wishlist → products → categories.
     *
     * @param userId the logged-in user's ID
     * @return list of WishlistItem objects (each wraps a Product)
     * @throws SQLException if a database error occurs
     */
    public List<WishlistItem> getWishlistByUserId(int userId) throws SQLException {
        String sql = "SELECT w.id AS wishlist_id, w.user_id, w.added_at, " +
                     "       p.id AS product_id, p.category_id, c.name AS category_name, " +
                     "       p.name AS product_name, p.description, p.price, " +
                     "       p.discount_percent, p.stock_quantity, p.is_active " +
                     "FROM wishlist w " +
                     "JOIN products p ON w.product_id = p.id " +
                     "JOIN categories c ON p.category_id = c.id " +
                     "WHERE w.user_id = ? " +
                     "ORDER BY w.added_at DESC";

        List<WishlistItem> items = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    items.add(mapResultSetToWishlistItem(rs));
                }
            }
        }
        return items;
    }

    /**
     * Checks whether a specific product is already in the user's wishlist.
     * Used to toggle the heart button state on product cards.
     *
     * @param userId    the logged-in user's ID
     * @param productId the product to check
     * @return true if the product is in the wishlist, false otherwise
     * @throws SQLException if a database error occurs
     */
    public boolean isInWishlist(int userId, int productId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM wishlist WHERE user_id = ? AND product_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            stmt.setInt(2, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }
        return false;
    }

    /**
     * Adds a product to the user's wishlist.
     * The database has a UNIQUE constraint on (user_id, product_id),
     * so we use INSERT IGNORE to safely skip duplicates.
     *
     * @param userId    the logged-in user's ID
     * @param productId the product to add
     * @throws SQLException if a database error occurs
     */
    public void addToWishlist(int userId, int productId) throws SQLException {
        // INSERT IGNORE silently skips the row if the unique constraint fires,
        // preventing a duplicate entry exception.
        String sql = "INSERT IGNORE INTO wishlist (user_id, product_id) VALUES (?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            stmt.setInt(2, productId);
            stmt.executeUpdate();
        }
    }

    /**
     * Removes a product from the user's wishlist.
     *
     * @param userId    the logged-in user's ID
     * @param productId the product to remove
     * @throws SQLException if a database error occurs
     */
    public void removeFromWishlist(int userId, int productId) throws SQLException {
        String sql = "DELETE FROM wishlist WHERE user_id = ? AND product_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            stmt.setInt(2, productId);
            stmt.executeUpdate();
        }
    }

    /**
     * Returns the total number of items currently saved in the user's wishlist.
     * Used to show the count badge on the Wishlist button in the header.
     *
     * @param userId the logged-in user's ID
     * @return count of wishlist items
     * @throws SQLException if a database error occurs
     */
    public int getWishlistCount(int userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM wishlist WHERE user_id = ?";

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

    // -------------------------------------------------------------------------
    // Private Helper: Map a ResultSet row to a WishlistItem + embedded Product
    // -------------------------------------------------------------------------

    private WishlistItem mapResultSetToWishlistItem(ResultSet rs) throws SQLException {
        // Build Product using flat fields (Product stores categoryId + categoryName directly)
        Product product = new Product();
        product.setId(rs.getInt("product_id"));
        product.setCategoryId(rs.getInt("category_id"));
        product.setCategoryName(rs.getString("category_name"));
        product.setName(rs.getString("product_name"));
        product.setDescription(rs.getString("description"));
        product.setPrice(rs.getDouble("price"));
        product.setDiscountPercent(rs.getDouble("discount_percent"));
        product.setStockQuantity(rs.getInt("stock_quantity"));
        product.setActive(rs.getBoolean("is_active"));

        // Build WishlistItem
        WishlistItem item = new WishlistItem();
        item.setId(rs.getInt("wishlist_id"));
        item.setUserId(rs.getInt("user_id"));
        item.setProduct(product);
        item.setAddedAt(rs.getTimestamp("added_at"));

        return item;
    }
}
