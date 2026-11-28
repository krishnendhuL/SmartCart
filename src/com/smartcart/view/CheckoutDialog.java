package com.smartcart.view;

import com.smartcart.dao.OrderDAO;
import com.smartcart.model.CartItem;
import com.smartcart.model.Order;
import com.smartcart.util.SessionManager;
import com.smartcart.util.UITheme;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/**
 * Checkout dialog — the final step before an order is placed.
 *
 * Flow:
 *   1. Left panel: Scrollable order summary (item name, qty, unit price, line total)
 *      followed by the Price Transparency breakdown (subtotal → discounts → delivery → tax → total).
 *   2. Right panel: Customer details form (name, phone, delivery address) + Cash on Delivery notice.
 *   3. "Place Order" button → validates fields → calls OrderDAO.placeOrder() in a JDBC transaction.
 *   4. On success: shows confirmation dialog with order ID and total, then closes both this
 *      dialog and the CartDialog.
 *   5. On failure: shows the exact error (e.g., stock exhausted) — the transaction was rolled back
 *      so the database remains consistent.
 *
 * Duplicate submission prevention:
 *   The Place Order button is disabled immediately on first click and re-enabled only on failure.
 *
 * Pricing rules applied here (Cash on Delivery, no coupon in this flow):
 *   - Delivery charge: ₹0 for subtotal >= ₹500, otherwise ₹50 flat
 *   - Tax: 5% of subtotal
 *   - Product discount: difference between original and effective prices across all items
 *   - No coupon in this basic flow (coupon fields are wired in the DB but left at 0)
 */
public class CheckoutDialog extends JDialog {

    // Fixed pricing rules
    private static final double TAX_RATE          = 0.05;  // 5% GST
    private static final double DELIVERY_CHARGE   = 50.0;  // ₹50 flat
    private static final double FREE_DELIVERY_MIN = 500.0; // Free above ₹500 subtotal

    private final List<CartItem> cartItems;
    private final Runnable       onOrderPlaced;  // callback → refreshes cart badge, closes CartDialog

    // Pre-computed price breakdown (set in computePricing, used throughout)
    private double subtotal;
    private double productDiscount;
    private double deliveryCharge;
    private double taxAmount;
    private double finalPayable;

    // Form fields
    private JTextField nameField;
    private JTextField phoneField;
    private JTextArea  addressArea;

    // Place Order button — kept as field so we can disable it during submission
    private JButton placeOrderBtn;

    private final OrderDAO orderDAO = new OrderDAO();

    /**
     * @param owner        parent dialog (CartDialog)
     * @param cartItems    snapshot of current cart items — must not be empty
     * @param onOrderPlaced callback invoked after a successful order (used to refresh
     *                      the main window's cart badge and close the CartDialog)
     */
    public CheckoutDialog(JDialog owner, List<CartItem> cartItems, Runnable onOrderPlaced) {
        super(owner, "SmartCart — Checkout", true);
        this.cartItems    = cartItems;
        this.onOrderPlaced = onOrderPlaced;
        computePricing();
        initUI();
    }

    // -------------------------------------------------------------------------
    // Pricing Computation
    // -------------------------------------------------------------------------

    /**
     * Computes all price components from the cart items.
     * Called once during construction — values are then displayed read-only.
     */
    private void computePricing() {
        double originalTotal  = 0.0;
        double effectiveTotal = 0.0;

        for (CartItem item : cartItems) {
            originalTotal  += item.getProduct().getPrice()         * item.getQuantity();
            effectiveTotal += item.getProduct().getEffectivePrice() * item.getQuantity();
        }

        subtotal        = effectiveTotal;  // sum of (effective price × qty)
        productDiscount = originalTotal - effectiveTotal;  // total saving from product discounts
        deliveryCharge  = (subtotal >= FREE_DELIVERY_MIN) ? 0.0 : DELIVERY_CHARGE;
        taxAmount       = subtotal * TAX_RATE;
        finalPayable    = subtotal - 0 /* no coupon */ + deliveryCharge + taxAmount;
    }

    // -------------------------------------------------------------------------
    // UI Construction
    // -------------------------------------------------------------------------

    private void initUI() {
        setSize(860, 640);
        setMinimumSize(new Dimension(720, 520));
        setLocationRelativeTo(getOwner());
        setResizable(true);

        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(UITheme.BG_LIGHT);

        root.add(buildHeader(), BorderLayout.NORTH);

        // Main body: left = order summary, right = customer form
        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setBackground(UITheme.BG_LIGHT);
        body.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        body.add(buildOrderSummaryPanel(), BorderLayout.CENTER);
        body.add(buildCustomerFormPanel(), BorderLayout.EAST);

        root.add(body, BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);

        setContentPane(root);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UITheme.PRIMARY_NAV);
        header.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setOpaque(false);

        JLabel title = new JLabel("Checkout");
        title.setFont(UITheme.FONT_HEADER_TITLE);
        title.setForeground(Color.WHITE);

        JLabel sub = new JLabel("Review your order and enter delivery details");
        sub.setFont(UITheme.FONT_HEADER_SUB);
        sub.setForeground(new Color(167, 243, 208));

        left.add(title);
        left.add(Box.createVerticalStrut(2));
        left.add(sub);
        header.add(left, BorderLayout.WEST);

        JButton cancelBtn = new JButton("Cancel");
        cancelBtn.setFont(UITheme.FONT_BUTTON);
        cancelBtn.setBackground(new Color(6, 78, 59));
        cancelBtn.setForeground(Color.WHITE);
        cancelBtn.setOpaque(true);
        cancelBtn.setBorderPainted(false);
        cancelBtn.setFocusPainted(false);
        cancelBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        cancelBtn.setBorder(BorderFactory.createEmptyBorder(7, 16, 7, 16));
        cancelBtn.addActionListener(e -> dispose());
        header.add(cancelBtn, BorderLayout.EAST);

        return header;
    }

    // -------------------------------------------------------------------------
    // Left panel: Order Summary + Price Breakdown
    // -------------------------------------------------------------------------

    private JScrollPane buildOrderSummaryPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(UITheme.BG_LIGHT);

        // Section title
        panel.add(sectionTitle("Order Summary (" + cartItems.size() + " item"
            + (cartItems.size() == 1 ? "" : "s") + ")"));
        panel.add(Box.createVerticalStrut(10));

        // Item rows
        for (CartItem item : cartItems) {
            panel.add(buildItemRow(item));
            panel.add(Box.createVerticalStrut(6));
        }

        panel.add(Box.createVerticalStrut(16));
        panel.add(new JSeparator());
        panel.add(Box.createVerticalStrut(12));

        // Price Transparency breakdown
        panel.add(sectionTitle("Price Transparency"));
        panel.add(Box.createVerticalStrut(10));
        panel.add(buildPriceBreakdown());

        JScrollPane scroll = new JScrollPane(panel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setBackground(UITheme.BG_LIGHT);
        scroll.getViewport().setBackground(UITheme.BG_LIGHT);
        return scroll;
    }

    private JPanel buildItemRow(CartItem item) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setBackground(UITheme.CARD_BG);
        row.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.BORDER_COLOR, 1, true),
            BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));

        // Left: product name + category
        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);

        JLabel nameLabel = new JLabel(item.getProduct().getName());
        nameLabel.setFont(UITheme.FONT_CARD_TITLE);
        nameLabel.setForeground(UITheme.TEXT_PRIMARY);

        JLabel metaLabel = new JLabel(
            item.getProduct().getCategoryName() + "  •  Unit: " + item.getFormattedUnitPrice()
            + "  ×  Qty: " + item.getQuantity());
        metaLabel.setFont(UITheme.FONT_CARD_DESC);
        metaLabel.setForeground(UITheme.TEXT_MUTED);

        info.add(nameLabel);
        info.add(Box.createVerticalStrut(3));
        info.add(metaLabel);

        row.add(info, BorderLayout.CENTER);

        // Right: line total
        JLabel totalLabel = new JLabel(item.getFormattedLineTotal());
        totalLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        totalLabel.setForeground(UITheme.ACCENT_GREEN);
        totalLabel.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        row.add(totalLabel, BorderLayout.EAST);

        return row;
    }

    /**
     * Builds the Price Transparency section — shows every component of the final bill.
     * This implements Unique Feature 4: Price Transparency Checker.
     */
    private JPanel buildPriceBreakdown() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(UITheme.CARD_BG);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.BORDER_COLOR, 1, true),
            BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));

        GridBagConstraints left  = new GridBagConstraints();
        left.gridx = 0; left.anchor = GridBagConstraints.WEST;
        left.insets = new Insets(4, 0, 4, 24); left.fill = GridBagConstraints.HORIZONTAL;
        left.weightx = 1.0;

        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1; right.anchor = GridBagConstraints.EAST;
        right.insets = new Insets(4, 0, 4, 0);

        int row = 0;

        // Cart Subtotal
        addBreakdownRow(panel, left, right, row++, "Cart Subtotal (after product discounts):",
            UITheme.formatRupees(subtotal), UITheme.TEXT_PRIMARY, false);

        // Product discounts saved
        if (productDiscount > 0.01) {
            addBreakdownRow(panel, left, right, row++,
                "Product Discounts Saved:",
                "- " + UITheme.formatRupees(productDiscount),
                UITheme.STOCK_IN, false);
        }

        // Delivery
        addBreakdownRow(panel, left, right, row++,
            deliveryCharge == 0
                ? "Delivery Charge (FREE — order above " + UITheme.formatRupees(FREE_DELIVERY_MIN) + "):"
                : "Delivery Charge (Cash on Delivery):",
            deliveryCharge == 0 ? "FREE" : UITheme.formatRupees(deliveryCharge),
            deliveryCharge == 0 ? UITheme.STOCK_IN : UITheme.TEXT_PRIMARY, false);

        // Tax
        addBreakdownRow(panel, left, right, row++,
            "GST / Tax (5%):", UITheme.formatRupees(taxAmount), UITheme.TEXT_MUTED, false);

        // Separator before total
        GridBagConstraints sepGbc = new GridBagConstraints();
        sepGbc.gridx = 0; sepGbc.gridy = row++; sepGbc.gridwidth = 2;
        sepGbc.fill = GridBagConstraints.HORIZONTAL;
        sepGbc.insets = new Insets(6, 0, 6, 0);
        panel.add(new JSeparator(), sepGbc);

        // Final Payable (large, bold, emerald)
        addBreakdownRow(panel, left, right, row,
            "Total Payable (Cash on Delivery):",
            UITheme.formatRupees(finalPayable),
            UITheme.ACCENT_GREEN, true);

        return panel;
    }

    private void addBreakdownRow(JPanel panel, GridBagConstraints leftGbc,
                                 GridBagConstraints rightGbc, int row,
                                 String labelText, String valueText,
                                 Color valueColor, boolean bold) {
        leftGbc.gridy  = row;
        rightGbc.gridy = row;

        JLabel label = new JLabel(labelText);
        label.setFont(bold
            ? new Font(Font.SANS_SERIF, Font.BOLD, 13)
            : UITheme.FONT_CARD_DESC);
        label.setForeground(UITheme.TEXT_PRIMARY);
        panel.add(label, leftGbc);

        JLabel value = new JLabel(valueText);
        value.setFont(bold
            ? new Font(Font.SANS_SERIF, Font.BOLD, 16)
            : UITheme.FONT_BUTTON);
        value.setForeground(valueColor);
        panel.add(value, rightGbc);
    }

    // -------------------------------------------------------------------------
    // Right panel: Customer Details Form
    // -------------------------------------------------------------------------

    private JPanel buildCustomerFormPanel() {
        JPanel outer = new JPanel();
        outer.setLayout(new BoxLayout(outer, BoxLayout.Y_AXIS));
        outer.setPreferredSize(new Dimension(300, 0));
        outer.setBackground(UITheme.BG_LIGHT);

        outer.add(sectionTitle("Delivery Details"));
        outer.add(Box.createVerticalStrut(10));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(UITheme.CARD_BG);
        form.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.BORDER_COLOR, 1, true),
            BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));

        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new Insets(6, 0, 6, 0);
        gc.weightx = 1.0;

        int frow = 0;

        // Full Name (pre-filled from session)
        gc.gridy = frow++; gc.gridx = 0;
        form.add(formLabel("Full Name *"), gc);
        gc.gridy = frow++;
        nameField = new JTextField(SessionManager.getCurrentUserName());
        nameField.setFont(UITheme.FONT_CARD_TITLE);
        nameField.setBorder(UITheme.INPUT_BORDER);
        form.add(nameField, gc);

        // Phone
        gc.gridy = frow++;
        form.add(formLabel("Phone Number *"), gc);
        gc.gridy = frow++;
        phoneField = new JTextField();
        phoneField.setFont(UITheme.FONT_CARD_TITLE);
        phoneField.setBorder(UITheme.INPUT_BORDER);
        phoneField.setToolTipText("10-digit mobile number (e.g. 9876543210)");
        form.add(phoneField, gc);

        // Delivery Address
        gc.gridy = frow++;
        form.add(formLabel("Delivery Address *"), gc);
        gc.gridy = frow++;
        gc.weighty = 1.0; gc.fill = GridBagConstraints.BOTH;
        addressArea = new JTextArea(4, 20);
        addressArea.setFont(UITheme.FONT_CARD_DESC);
        addressArea.setLineWrap(true);
        addressArea.setWrapStyleWord(true);
        addressArea.setBorder(UITheme.INPUT_BORDER);
        addressArea.setToolTipText("Enter your full delivery address");
        JScrollPane addressScroll = new JScrollPane(addressArea);
        addressScroll.setBorder(UITheme.INPUT_BORDER);
        form.add(addressScroll, gc);
        gc.weighty = 0; gc.fill = GridBagConstraints.HORIZONTAL;

        outer.add(form);
        outer.add(Box.createVerticalStrut(12));

        // Payment method notice
        outer.add(buildPaymentNotice());

        return outer;
    }

    private JPanel buildPaymentNotice() {
        JPanel notice = new JPanel();
        notice.setLayout(new BoxLayout(notice, BoxLayout.Y_AXIS));
        notice.setBackground(new Color(240, 253, 244)); // Emerald-50
        notice.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(167, 243, 208), 1, true),
            BorderFactory.createEmptyBorder(12, 14, 12, 14)
        ));

        JLabel icon = new JLabel("Cash on Delivery");
        icon.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        icon.setForeground(new Color(4, 120, 87));

        JLabel desc = new JLabel("Pay with cash when your order arrives.");
        desc.setFont(UITheme.FONT_CARD_DESC);
        desc.setForeground(UITheme.TEXT_MUTED);

        JLabel amount = new JLabel("Amount to pay: " + UITheme.formatRupees(finalPayable));
        amount.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        amount.setForeground(UITheme.ACCENT_GREEN);

        notice.add(icon);
        notice.add(Box.createVerticalStrut(4));
        notice.add(desc);
        notice.add(Box.createVerticalStrut(6));
        notice.add(amount);

        return notice;
    }

    // -------------------------------------------------------------------------
    // Footer: Place Order button
    // -------------------------------------------------------------------------

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_COLOR),
            BorderFactory.createEmptyBorder(14, 24, 14, 24)
        ));

        JLabel hint = new JLabel("All amounts include applicable taxes and delivery charges.");
        hint.setFont(UITheme.FONT_HEADER_SUB);
        hint.setForeground(UITheme.TEXT_MUTED);
        footer.add(hint, BorderLayout.WEST);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnPanel.setOpaque(false);

        JButton viewHistoryBtn = new JButton("Order History");
        viewHistoryBtn.setFont(UITheme.FONT_BUTTON);
        viewHistoryBtn.setBackground(UITheme.BG_LIGHT);
        viewHistoryBtn.setForeground(UITheme.TEXT_PRIMARY);
        viewHistoryBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        viewHistoryBtn.addActionListener(e -> openOrderHistory());
        btnPanel.add(viewHistoryBtn);

        placeOrderBtn = new JButton("Place Order (Cash on Delivery)");
        placeOrderBtn.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        placeOrderBtn.setBackground(UITheme.ACCENT_GREEN);
        placeOrderBtn.setForeground(Color.WHITE);
        placeOrderBtn.setOpaque(true);
        placeOrderBtn.setBorderPainted(false);
        placeOrderBtn.setFocusPainted(false);
        placeOrderBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        placeOrderBtn.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        placeOrderBtn.addActionListener(e -> handlePlaceOrder());
        btnPanel.add(placeOrderBtn);

        footer.add(btnPanel, BorderLayout.EAST);
        return footer;
    }

    // -------------------------------------------------------------------------
    // Order Placement Logic
    // -------------------------------------------------------------------------

    /**
     * Validates form fields, builds an Order object, and calls OrderDAO.placeOrder().
     * The Place Order button is disabled immediately to prevent double-submission.
     */
    private void handlePlaceOrder() {
        // --- Validation ---
        String name    = nameField.getText().trim();
        String phone   = phoneField.getText().trim();
        String address = addressArea.getText().trim();

        if (name.isEmpty()) {
            showValidationError("Please enter your full name.");
            nameField.requestFocus();
            return;
        }
        if (phone.isEmpty()) {
            showValidationError("Please enter your phone number.");
            phoneField.requestFocus();
            return;
        }
        if (!phone.matches("\\d{10}")) {
            showValidationError("Phone number must be exactly 10 digits (e.g. 9876543210).");
            phoneField.requestFocus();
            return;
        }
        if (address.isEmpty()) {
            showValidationError("Please enter your delivery address.");
            addressArea.requestFocus();
            return;
        }
        if (address.length() < 10) {
            showValidationError("Please enter a complete delivery address (at least 10 characters).");
            addressArea.requestFocus();
            return;
        }

        // --- Prevent duplicate submission ---
        placeOrderBtn.setEnabled(false);
        placeOrderBtn.setText("Placing Order...");

        // --- Build Order object from computed pricing ---
        Order order = new Order();
        order.setUserId(SessionManager.getCurrentUserId());
        order.setSubtotal(subtotal);
        order.setProductDiscount(productDiscount);
        order.setCouponCode(null);       // No coupon in this flow
        order.setCouponDiscount(0.0);
        order.setTaxAmount(taxAmount);
        order.setDeliveryCharge(deliveryCharge);
        order.setFinalPayable(finalPayable);
        order.setCustomerName(name);
        order.setPhone(phone);
        order.setDeliveryAddress(address);

        // --- Attempt to place the order ---
        try {
            int orderId = orderDAO.placeOrder(order, cartItems);
            showOrderConfirmation(orderId);

        } catch (SQLException e) {
            // Transaction was rolled back inside OrderDAO — safe to retry
            placeOrderBtn.setEnabled(true);
            placeOrderBtn.setText("Place Order (Cash on Delivery)");

            JOptionPane.showMessageDialog(this,
                "Order could not be placed:\n\n" + e.getMessage() +
                "\n\nYour cart has not been changed. Please review and try again.",
                "Order Failed — No Charge Made",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Shows a success confirmation with the order ID and final amount,
     * then closes this dialog and triggers the onOrderPlaced callback
     * (which closes the CartDialog and refreshes the main window header).
     */
    private void showOrderConfirmation(int orderId) {
        String message =
            "Order Placed Successfully!\n\n" +
            "Order ID:        #" + orderId + "\n" +
            "Customer:        " + nameField.getText().trim() + "\n" +
            "Total Payable:   " + UITheme.formatRupees(finalPayable) + "\n" +
            "Payment Method:  Cash on Delivery\n\n" +
            "Your order will be delivered to your provided address.\n" +
            "Thank you for shopping with SmartCart!";

        JOptionPane.showMessageDialog(this,
            message,
            "Order Confirmed — #" + orderId,
            JOptionPane.INFORMATION_MESSAGE);

        dispose(); // Close CheckoutDialog

        if (onOrderPlaced != null) {
            onOrderPlaced.run(); // Closes CartDialog + refreshes main window badge
        }
    }

    private void showValidationError(String message) {
        JOptionPane.showMessageDialog(this, message, "Validation Error", JOptionPane.WARNING_MESSAGE);
    }

    private void openOrderHistory() {
        OrderHistoryDialog historyDialog = new OrderHistoryDialog(this);
        historyDialog.setVisible(true);
    }

    // -------------------------------------------------------------------------
    // UI helpers
    // -------------------------------------------------------------------------

    private JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        label.setForeground(UITheme.TEXT_PRIMARY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JLabel formLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UITheme.FONT_BUTTON);
        label.setForeground(UITheme.TEXT_MUTED);
        return label;
    }
}
