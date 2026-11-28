package com.smartcart.dao;

import com.smartcart.config.DatabaseConnection;
import com.smartcart.model.Category;
import com.smartcart.model.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object (DAO) for products and categories.
 * Encapsulates all SQL queries using PreparedStatements to ensure security
 * and maintain a clean separation of concerns.
 */
public class ProductDAO {

    /**
     * Retrieves all active products along with their category names.
     */
    public List<Product> getAllActiveProducts() throws SQLException {
        String sql = "SELECT p.id, p.category_id, c.name AS category_name, p.name, " +
                     "       p.description, p.price, p.discount_percent, p.stock_quantity, p.is_active " +
                     "FROM products p " +
                     "JOIN categories c ON p.category_id = c.id " +
                     "WHERE p.is_active = TRUE " +
                     "ORDER BY p.id ASC";

        List<Product> products = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                products.add(mapResultSetToProduct(rs));
            }
        }
        return products;
    }

    /**
     * Searches active products with keyword filtering (matches name or description)
     * and optional category filtering.
     * 
     * @param keyword User search query (can be null or empty)
     * @param categoryId Optional category filter (0 or null means all categories)
     */
    public List<Product> searchProducts(String keyword, Integer categoryId) throws SQLException {
        StringBuilder sql = new StringBuilder(
            "SELECT p.id, p.category_id, c.name AS category_name, p.name, " +
            "       p.description, p.price, p.discount_percent, p.stock_quantity, p.is_active " +
            "FROM products p " +
            "JOIN categories c ON p.category_id = c.id " +
            "WHERE p.is_active = TRUE "
        );

        boolean hasKeyword = keyword != null && !keyword.trim().isEmpty();
        boolean hasCategory = categoryId != null && categoryId > 0;

        if (hasKeyword) {
            sql.append("AND (LOWER(p.name) LIKE ? OR LOWER(p.description) LIKE ?) ");
        }
        if (hasCategory) {
            sql.append("AND p.category_id = ? ");
        }
        sql.append("ORDER BY p.id ASC");

        List<Product> products = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            int paramIndex = 1;
            if (hasKeyword) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                stmt.setString(paramIndex++, pattern);
                stmt.setString(paramIndex++, pattern);
            }
            if (hasCategory) {
                stmt.setInt(paramIndex++, categoryId);
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    products.add(mapResultSetToProduct(rs));
                }
            }
        }
        return products;
    }

    /**
     * Retrieves a single product by its unique ID.
     */
    public Product getProductById(int productId) throws SQLException {
        String sql = "SELECT p.id, p.category_id, c.name AS category_name, p.name, " +
                     "       p.description, p.price, p.discount_percent, p.stock_quantity, p.is_active " +
                     "FROM products p " +
                     "JOIN categories c ON p.category_id = c.id " +
                     "WHERE p.id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToProduct(rs);
                }
            }
        }
        return null;
    }

    /**
     * Finds cheaper in-stock alternatives for a given product from persistent storage.
     * Searches for active products with a lower effective discounted price and stock > 0.
     * Prefers items within the same category first, and falls back to other categories
     * if additional recommendations are needed.
     *
     * @param originalProduct The product currently in cart
     * @param limit Maximum number of alternatives to return
     * @return List of cheaper, in-stock Product alternatives
     */
    public List<Product> findCheaperAlternatives(Product originalProduct, int limit) throws SQLException {
        List<Product> alternatives = new ArrayList<>();
        double targetPrice = originalProduct.getEffectivePrice();

        // 1. Same category, lower effective price, in stock, active, different product
        String sqlSameCategory =
            "SELECT p.id, p.category_id, c.name AS category_name, p.name, " +
            "       p.description, p.price, p.discount_percent, p.stock_quantity, p.is_active " +
            "FROM products p " +
            "JOIN categories c ON p.category_id = c.id " +
            "WHERE p.is_active = TRUE " +
            "  AND p.stock_quantity > 0 " +
            "  AND p.id != ? " +
            "  AND p.category_id = ? " +
            "  AND (p.price - (p.price * p.discount_percent / 100.0)) < ? " +
            "ORDER BY (p.price - (p.price * p.discount_percent / 100.0)) ASC " +
            "LIMIT ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sqlSameCategory)) {
            stmt.setInt(1, originalProduct.getId());
            stmt.setInt(2, originalProduct.getCategoryId());
            stmt.setDouble(3, targetPrice);
            stmt.setInt(4, limit);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    alternatives.add(mapResultSetToProduct(rs));
                }
            }
        }

        // 2. If fewer than limit found in same category, search across other categories
        if (alternatives.size() < limit) {
            int remaining = limit - alternatives.size();
            String sqlOtherCategories =
                "SELECT p.id, p.category_id, c.name AS category_name, p.name, " +
                "       p.description, p.price, p.discount_percent, p.stock_quantity, p.is_active " +
                "FROM products p " +
                "JOIN categories c ON p.category_id = c.id " +
                "WHERE p.is_active = TRUE " +
                "  AND p.stock_quantity > 0 " +
                "  AND p.id != ? " +
                "  AND p.category_id != ? " +
                "  AND (p.price - (p.price * p.discount_percent / 100.0)) < ? " +
                "ORDER BY (p.price - (p.price * p.discount_percent / 100.0)) ASC " +
                "LIMIT ?";

            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sqlOtherCategories)) {
                stmt.setInt(1, originalProduct.getId());
                stmt.setInt(2, originalProduct.getCategoryId());
                stmt.setDouble(3, targetPrice);
                stmt.setInt(4, remaining);

                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        alternatives.add(mapResultSetToProduct(rs));
                    }
                }
            }
        }

        return alternatives;
    }

    /**
     * Retrieves all categories for the filter dropdown.
     */
    public List<Category> getAllCategories() throws SQLException {
        String sql = "SELECT id, name, description FROM categories ORDER BY name ASC";
        List<Category> categories = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Category cat = new Category(
                    rs.getInt("id"),
                    rs.getString("name"),
                    rs.getString("description")
                );
                categories.add(cat);
            }
        }
        return categories;
    }

    /**
     * Maps a single SQL ResultSet row to a Product entity.
     */
    private Product mapResultSetToProduct(ResultSet rs) throws SQLException {
        return new Product(
            rs.getInt("id"),
            rs.getInt("category_id"),
            rs.getString("category_name"),
            rs.getString("name"),
            rs.getString("description"),
            rs.getDouble("price"),
            rs.getDouble("discount_percent"),
            rs.getInt("stock_quantity"),
            rs.getBoolean("is_active")
        );
    }
}
