package com.smartcart.model;

import java.text.DecimalFormat;

/**
 * Represents an item in a customer's shopping cart.
 * Maps to the 'cart_items' table in MySQL and links to the Product model.
 */
public class CartItem {

    private static final DecimalFormat CURRENCY_FORMAT = new DecimalFormat("₹#,##0.00");

    private int id; // Corresponds to cart_items.id
    private int userId;
    private Product product;
    private int quantity;

    public CartItem() {
    }

    public CartItem(int id, int userId, Product product, int quantity) {
        this.id = id;
        this.userId = userId;
        this.product = product;
        this.quantity = quantity;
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

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    /**
     * Effective unit price of the product (reflecting any promotional discount).
     */
    public double getUnitPrice() {
        return product != null ? product.getEffectivePrice() : 0.0;
    }

    /**
     * Line total calculation: effective unit price * quantity.
     */
    public double getLineTotal() {
        return getUnitPrice() * quantity;
    }

    public String getFormattedUnitPrice() {
        return CURRENCY_FORMAT.format(getUnitPrice());
    }

    public String getFormattedLineTotal() {
        return CURRENCY_FORMAT.format(getLineTotal());
    }

    @Override
    public String toString() {
        return (product != null ? product.getName() : "Item") + " x " + quantity + " (" + getFormattedLineTotal() + ")";
    }
}
