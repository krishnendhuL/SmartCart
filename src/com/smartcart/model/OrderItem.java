package com.smartcart.model;

import java.text.DecimalFormat;

/**
 * Represents a single line item inside an order.
 * Maps directly to the 'order_items' table in MySQL.
 *
 * The unit_price and line_total are captured at order time (price snapshot),
 * so they remain correct even if the product price changes later.
 *
 *   order_items columns: id, order_id, product_id, quantity, unit_price, line_total
 */
public class OrderItem {

    private static final DecimalFormat CURRENCY_FORMAT = new DecimalFormat("₹#,##0.00");

    private int    id;           // order_items.id
    private int    orderId;      // order_items.order_id
    private int    productId;    // order_items.product_id
    private String productName;  // Joined from products.name (for display)
    private int    quantity;     // order_items.quantity
    private double unitPrice;    // order_items.unit_price (snapshot at purchase)
    private double lineTotal;    // order_items.line_total (= quantity * unit_price)

    public OrderItem() {}

    // Full constructor used by OrderDAO when building from ResultSet
    public OrderItem(int id, int orderId, int productId, String productName,
                     int quantity, double unitPrice, double lineTotal) {
        this.id          = id;
        this.orderId     = orderId;
        this.productId   = productId;
        this.productName = productName;
        this.quantity    = quantity;
        this.unitPrice   = unitPrice;
        this.lineTotal   = lineTotal;
    }

    public int    getId()              { return id; }
    public void   setId(int id)        { this.id = id; }

    public int    getOrderId()                  { return orderId; }
    public void   setOrderId(int orderId)        { this.orderId = orderId; }

    public int    getProductId()                { return productId; }
    public void   setProductId(int productId)   { this.productId = productId; }

    public String getProductName()                   { return productName; }
    public void   setProductName(String productName) { this.productName = productName; }

    public int    getQuantity()                  { return quantity; }
    public void   setQuantity(int quantity)      { this.quantity = quantity; }

    public double getUnitPrice()                 { return unitPrice; }
    public void   setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }

    public double getLineTotal()                 { return lineTotal; }
    public void   setLineTotal(double lineTotal) { this.lineTotal = lineTotal; }

    public String getFormattedUnitPrice()  { return CURRENCY_FORMAT.format(unitPrice); }
    public String getFormattedLineTotal()  { return CURRENCY_FORMAT.format(lineTotal); }

    @Override
    public String toString() {
        return productName + " x" + quantity + " @ " + getFormattedUnitPrice()
               + " = " + getFormattedLineTotal();
    }
}
