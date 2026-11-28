package com.smartcart.model;

import java.sql.Timestamp;
import java.text.DecimalFormat;
import java.util.List;

/**
 * Represents a completed order stored in the 'orders' table.
 *
 * Holds the full price breakdown used by the Price Transparency Checker:
 *   subtotal → product_discount → coupon_discount → delivery_charge → tax_amount → final_payable
 *
 * Also carries a transient list of OrderItem line items for display purposes.
 * These are populated by OrderDAO.getOrdersByUserId() via a separate query.
 */
public class Order {

    private static final DecimalFormat CURRENCY_FORMAT = new DecimalFormat("₹#,##0.00");

    // Matches orders table columns exactly
    private int    id;
    private int    userId;
    private double subtotal;
    private double productDiscount;   // column: product_discount
    private String couponCode;        // column: coupon_code  (nullable)
    private double couponDiscount;    // column: coupon_discount
    private double taxAmount;         // column: tax_amount
    private double deliveryCharge;    // column: delivery_charge
    private double finalPayable;      // column: final_payable
    private String orderStatus;       // ENUM: PLACED / SHIPPED / DELIVERED / CANCELLED
    private Timestamp createdAt;

    // Transient: not persisted here, loaded by DAO when displaying order history
    private List<OrderItem> items;

    // Delivery details — stored as part of the checkout flow.
    // NOTE: The existing orders table does not have address columns.
    // We store them in this model for in-session use and display only (not persisted to DB).
    // In a production system you would add an 'orders_delivery' side-table.
    private String customerName;
    private String phone;
    private String deliveryAddress;

    public Order() {}

    // --- Getters and Setters ---

    public int getId()                        { return id; }
    public void setId(int id)                 { this.id = id; }

    public int getUserId()                    { return userId; }
    public void setUserId(int userId)         { this.userId = userId; }

    public double getSubtotal()               { return subtotal; }
    public void setSubtotal(double subtotal)  { this.subtotal = subtotal; }

    public double getProductDiscount()                        { return productDiscount; }
    public void setProductDiscount(double productDiscount)    { this.productDiscount = productDiscount; }

    public String getCouponCode()                             { return couponCode; }
    public void setCouponCode(String couponCode)              { this.couponCode = couponCode; }

    public double getCouponDiscount()                         { return couponDiscount; }
    public void setCouponDiscount(double couponDiscount)      { this.couponDiscount = couponDiscount; }

    public double getTaxAmount()                              { return taxAmount; }
    public void setTaxAmount(double taxAmount)                { this.taxAmount = taxAmount; }

    public double getDeliveryCharge()                         { return deliveryCharge; }
    public void setDeliveryCharge(double deliveryCharge)      { this.deliveryCharge = deliveryCharge; }

    public double getFinalPayable()                           { return finalPayable; }
    public void setFinalPayable(double finalPayable)          { this.finalPayable = finalPayable; }

    public String getOrderStatus()                            { return orderStatus; }
    public void setOrderStatus(String orderStatus)            { this.orderStatus = orderStatus; }

    public Timestamp getCreatedAt()                           { return createdAt; }
    public void setCreatedAt(Timestamp createdAt)             { this.createdAt = createdAt; }

    public List<OrderItem> getItems()                         { return items; }
    public void setItems(List<OrderItem> items)               { this.items = items; }

    public String getCustomerName()                           { return customerName; }
    public void setCustomerName(String customerName)          { this.customerName = customerName; }

    public String getPhone()                                  { return phone; }
    public void setPhone(String phone)                        { this.phone = phone; }

    public String getDeliveryAddress()                        { return deliveryAddress; }
    public void setDeliveryAddress(String deliveryAddress)    { this.deliveryAddress = deliveryAddress; }

    // --- Formatted helpers used by the UI ---

    public String getFormattedSubtotal()       { return CURRENCY_FORMAT.format(subtotal); }
    public String getFormattedFinalPayable()   { return CURRENCY_FORMAT.format(finalPayable); }
    public String getFormattedProductDiscount(){ return CURRENCY_FORMAT.format(productDiscount); }
    public String getFormattedCouponDiscount() { return CURRENCY_FORMAT.format(couponDiscount); }
    public String getFormattedTax()            { return CURRENCY_FORMAT.format(taxAmount); }
    public String getFormattedDelivery()       { return CURRENCY_FORMAT.format(deliveryCharge); }

    @Override
    public String toString() {
        return "Order #" + id + " — " + getFormattedFinalPayable() + " [" + orderStatus + "]";
    }
}
