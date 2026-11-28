package com.smartcart.model;

import java.sql.Timestamp;

/**
 * Represents an item in a customer's saved wishlist.
 * Maps to the 'wishlist' table in MySQL and associates with a Product entity.
 */
public class WishlistItem {

    private int id; // Corresponds to wishlist.id
    private int userId;
    private Product product;
    private Timestamp addedAt;

    public WishlistItem() {
    }

    public WishlistItem(int id, int userId, Product product, Timestamp addedAt) {
        this.id = id;
        this.userId = userId;
        this.product = product;
        this.addedAt = addedAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public Timestamp getAddedAt() {
        return addedAt;
    }

    public void setAddedAt(Timestamp addedAt) {
        this.addedAt = addedAt;
    }

    @Override
    public String toString() {
        return (product != null ? product.getName() : "Product") + " (Wishlist ID: " + id + ")";
    }
}
