package com.smartcart.model;

import java.text.DecimalFormat;

/**
 * Represents a catalog item in the SmartCart store.
 * Corresponds to the 'products' table in MySQL.
 */
public class Product {

    private static final DecimalFormat CURRENCY_FORMAT = new DecimalFormat("₹#,##0.00");

    private int id;
    private int categoryId;
    private String categoryName;
    private String name;
    private String description;
    private double price;
    private double discountPercent;
    private int stockQuantity;
    private boolean active;

    public Product() {
    }

    public Product(int id, int categoryId, String categoryName, String name,
                   String description, double price, double discountPercent,
                   int stockQuantity, boolean active) {
        this.id = id;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.name = name;
        this.description = description;
        this.price = price;
        this.discountPercent = discountPercent;
        this.stockQuantity = stockQuantity;
        this.active = active;
    }

    // --- Business Logic Helpers for UI and Viva ---

    /**
     * Calculates the discounted price: Base Price - (Base Price * Discount%).
     */
    public double getEffectivePrice() {
        if (discountPercent > 0) {
            return price - (price * (discountPercent / 100.0));
        }
        return price;
    }

    public boolean hasDiscount() {
        return discountPercent > 0;
    }

    public boolean isOutOfStock() {
        return stockQuantity <= 0;
    }

    public boolean isLowStock() {
        return stockQuantity > 0 && stockQuantity <= 10;
    }

    public String getFormattedPrice() {
        return CURRENCY_FORMAT.format(getEffectivePrice());
    }

    public String getFormattedOriginalPrice() {
        return CURRENCY_FORMAT.format(price);
    }

    // --- Standard Getters and Setters ---

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public double getDiscountPercent() {
        return discountPercent;
    }

    public void setDiscountPercent(double discountPercent) {
        this.discountPercent = discountPercent;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return name + " (" + getFormattedPrice() + ")";
    }
}
