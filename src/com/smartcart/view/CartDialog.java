package com.smartcart.view;

import com.smartcart.dao.CartDAO;
import com.smartcart.dao.UserDAO;
import com.smartcart.model.CartItem;
import com.smartcart.model.Product;
import com.smartcart.service.BudgetGuardianService;
import com.smartcart.service.BudgetGuardianService.AlternativeSuggestion;
import com.smartcart.service.BudgetGuardianService.BudgetReport;
import com.smartcart.util.SessionManager;
import com.smartcart.util.UITheme;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.text.DecimalFormat;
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
import javax.swing.SwingConstants;

/**
 * Dedicated Shopping Cart modal dialog for SmartCart.
 * Integrates the Budget Guardian dashboard, threshold alerts, overspending warnings,
 * cheaper alternative recommendations, and quantity adjustments with persistent MySQL storage.
 */
public class CartDialog extends JDialog {

    private static final DecimalFormat CURRENCY_FORMAT = new DecimalFormat("₹#,##0.00");

    public interface CartChangeListener {
        void onCartChanged();
    }

    private final CartDAO cartDAO = new CartDAO();
    private final UserDAO userDAO = new UserDAO();
    private final BudgetGuardianService budgetService = new BudgetGuardianService();
    private final CartChangeListener changeListener;

    private BudgetGuardianPanel budgetGuardianPanel;
    private JPanel itemsContainer;
    private JLabel subtotalValueLabel;
    private JLabel totalUnitsLabel;
    private JButton clearCartButton;

    public CartDialog(Frame owner, CartChangeListener changeListener) {
        super(owner, "SmartCart — Shopping Cart & Budget Guardian", true);
        this.changeListener = changeListener;
        loadUserBudgetFromDatabase();
        initUI();
        loadCartItems();
    }

    /**
     * Loads the customer's persisted monthly budget from MySQL on startup.
     */
    private void loadUserBudgetFromDatabase() {
        try {
            double savedBudget = userDAO.getUserBudget(SessionManager.getCurrentUserId());
            SessionManager.setCurrentUserBudget(savedBudget);
        } catch (SQLException e) {
            System.err.println("Notice: Could not load user budget from MySQL: " + e.getMessage());
        }
    }

    private void initUI() {
        setSize(880, 720);
        setMinimumSize(new Dimension(780, 560));
        setLocationRelativeTo(getOwner());

        JPanel rootPanel = new JPanel(new BorderLayout());
        rootPanel.setBackground(UITheme.BG_LIGHT);

        // 1. TOP BRAND HEADER
        rootPanel.add(createHeaderPanel(), BorderLayout.NORTH);

        // 2. CENTER SCROLLABLE ITEMS LIST (Holds Budget Guardian, Alternatives, and Cart Items)
        itemsContainer = new JPanel();
        itemsContainer.setLayout(new BoxLayout(itemsContainer, BoxLayout.Y_AXIS));
        itemsContainer.setBackground(UITheme.BG_LIGHT);
        itemsContainer.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        // Create Budget Guardian visual panel
        budgetGuardianPanel = new BudgetGuardianPanel(
            SessionManager.getCurrentUserBudget(),
            0.0,
            budgetService,
            newBudget -> handleBudgetUpdated(newBudget)
        );

        JScrollPane scrollPane = new JScrollPane(itemsContainer);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setBackground(UITheme.BG_LIGHT);
        scrollPane.getViewport().setBackground(UITheme.BG_LIGHT);

        rootPanel.add(scrollPane, BorderLayout.CENTER);

        // 3. BOTTOM SUMMARY & ACTIONS
        rootPanel.add(createSummaryPanel(), BorderLayout.SOUTH);

        setContentPane(rootPanel);
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UITheme.PRIMARY_NAV);
        header.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));

        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);

        JLabel titleLabel = new JLabel("🛒 Your Shopping Cart");
        titleLabel.setFont(UITheme.FONT_HEADER_TITLE);
        titleLabel.setForeground(Color.WHITE);

        JLabel subtitleLabel = new JLabel("Customer: " + SessionManager.getCurrentUserName() +
                                          " (" + SessionManager.getCurrentUserEmail() + ")");
        subtitleLabel.setFont(UITheme.FONT_HEADER_SUB);
        subtitleLabel.setForeground(UITheme.TEXT_MUTED);

        titlePanel.add(titleLabel);
        titlePanel.add(Box.createVerticalStrut(2));
        titlePanel.add(subtitleLabel);

        header.add(titlePanel, BorderLayout.WEST);

        return header;
    }

    private JPanel createSummaryPanel() {
        JPanel summaryPanel = new JPanel(new BorderLayout());
        summaryPanel.setBackground(Color.WHITE);
        summaryPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_COLOR),
            BorderFactory.createEmptyBorder(16, 24, 16, 24)
        ));

        // Left Side: Total units and Clear Cart button
        JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        leftPanel.setOpaque(false);

        totalUnitsLabel = new JLabel("Total Items: 0");
        totalUnitsLabel.setFont(UITheme.FONT_BUTTON);
        totalUnitsLabel.setForeground(UITheme.TEXT_MUTED);
        leftPanel.add(totalUnitsLabel);

        clearCartButton = new JButton("Clear Cart");
        clearCartButton.setFont(UITheme.FONT_BUTTON);
        clearCartButton.setForeground(UITheme.STOCK_OUT);
        clearCartButton.setBackground(UITheme.BG_LIGHT);
        clearCartButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        clearCartButton.addActionListener(e -> handleClearCart());
        leftPanel.add(clearCartButton);

        summaryPanel.add(leftPanel, BorderLayout.WEST);

        // Right Side: Subtotal and Action buttons
        JPanel rightPanel = new JPanel();
        rightPanel.setLayout(new BoxLayout(rightPanel, BoxLayout.Y_AXIS));
        rightPanel.setOpaque(false);

        // Subtotal row
        JPanel subtotalRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        subtotalRow.setOpaque(false);

        JLabel subtotalLabel = new JLabel("Subtotal:");
        subtotalLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        subtotalLabel.setForeground(UITheme.TEXT_PRIMARY);

        subtotalValueLabel = new JLabel("₹0.00");
        subtotalValueLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        subtotalValueLabel.setForeground(UITheme.ACCENT_BLUE);

        subtotalRow.add(subtotalLabel);
        subtotalRow.add(subtotalValueLabel);
        rightPanel.add(subtotalRow);
        rightPanel.add(Box.createVerticalStrut(10));

        // Action buttons row
        JPanel buttonsRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonsRow.setOpaque(false);

        JButton continueButton = new JButton("Continue Shopping");
        continueButton.setFont(UITheme.FONT_BUTTON);
        continueButton.setBackground(UITheme.BG_LIGHT);
        continueButton.setForeground(UITheme.TEXT_PRIMARY);
        continueButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        continueButton.addActionListener(e -> dispose());
        buttonsRow.add(continueButton);

        JButton checkoutButton = new JButton("Proceed to Checkout →");
        checkoutButton.setFont(UITheme.FONT_BUTTON);
        checkoutButton.setBackground(UITheme.ACCENT_BLUE);
        checkoutButton.setForeground(Color.WHITE);
        checkoutButton.setOpaque(true);
        checkoutButton.setBorderPainted(false);
        checkoutButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        checkoutButton.addActionListener(e -> {
    try {
        List<CartItem> currentItems =
            cartDAO.getCartItemsByUserId(SessionManager.getCurrentUserId());

        if (currentItems.isEmpty()) {
            JOptionPane.showMessageDialog(
                this,
                "Your cart is empty.",
                "Empty Cart",
                JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        CheckoutDialog checkoutDialog = new CheckoutDialog(
            this,
            currentItems,
            () -> {
                loadCartItems();
                if (changeListener != null) {
                    changeListener.onCartChanged();
                }
            }
        );

        checkoutDialog.setVisible(true);

    } catch (SQLException ex) {
        JOptionPane.showMessageDialog(
            this,
            "Could not open checkout:\n" + ex.getMessage(),
            "Database Error",
            JOptionPane.ERROR_MESSAGE
        );
    }
});
        buttonsRow.add(checkoutButton);

        rightPanel.add(buttonsRow);

        summaryPanel.add(rightPanel, BorderLayout.EAST);

        return summaryPanel;
    }

    /**
     * Handles budget update from the Budget Guardian panel.
     * Persists new budget to MySQL and updates all UI displays immediately.
     */
    private void handleBudgetUpdated(double newBudget) {
        int userId = SessionManager.getCurrentUserId();
        try {
            userDAO.updateUserBudget(userId, newBudget);
            SessionManager.setCurrentUserBudget(newBudget);
            loadCartItems();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(
                this,
                "Failed to update budget in database:\n" + e.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    /**
     * Loads cart items from MySQL via CartDAO, refreshes Budget Guardian metrics,
     * suggests cheaper alternatives if over budget, and updates line totals.
     */
    public void loadCartItems() {
        itemsContainer.removeAll();

        try {
            int userId = SessionManager.getCurrentUserId();
            List<CartItem> items = cartDAO.getCartItemsByUserId(userId);
            double currentBudget = SessionManager.getCurrentUserBudget();

            int totalUnits = 0;
            double subtotal = 0.0;
            for (CartItem item : items) {
                totalUnits += item.getQuantity();
                subtotal += item.getLineTotal();
            }

            // 1. Update and Add Budget Guardian Panel at the top
            budgetGuardianPanel.updateDisplay(currentBudget, subtotal);
            itemsContainer.add(budgetGuardianPanel);
            itemsContainer.add(Box.createVerticalStrut(16));

            BudgetReport report = budgetService.generateReport(currentBudget, subtotal);

            // 2. If Over Budget, generate and display Cheaper Alternatives section!
            if (report.isOverBudget() && !items.isEmpty()) {
                List<AlternativeSuggestion> suggestions = budgetService.findSuggestions(items, 3);
                if (!suggestions.isEmpty()) {
                    itemsContainer.add(createAlternativesSection(suggestions));
                    itemsContainer.add(Box.createVerticalStrut(16));
                }
            }

            // 3. Cart Items Section
            if (items.isEmpty()) {
                itemsContainer.add(createEmptyCartPanel());
                subtotalValueLabel.setText("₹0.00");
                totalUnitsLabel.setText("Total Items: 0");
                clearCartButton.setEnabled(false);
            } else {
                clearCartButton.setEnabled(true);
                totalUnitsLabel.setText("Total Items: " + totalUnits + " unit" + (totalUnits == 1 ? "" : "s"));
                subtotalValueLabel.setText(UITheme.formatRupees(subtotal));

                // Section Title
                JPanel sectionHeader = new JPanel(new BorderLayout());
                sectionHeader.setOpaque(false);
                JLabel sectionTitle = new JLabel("🛒 Current Items in Cart (" + totalUnits + ")");
                sectionTitle.setFont(UITheme.FONT_CARD_TITLE);
                sectionTitle.setForeground(UITheme.TEXT_PRIMARY);
                sectionHeader.add(sectionTitle, BorderLayout.WEST);

                itemsContainer.add(sectionHeader);
                itemsContainer.add(Box.createVerticalStrut(10));

                for (CartItem item : items) {
                    itemsContainer.add(new CartItemRowPanel(item));
                    itemsContainer.add(Box.createVerticalStrut(12));
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(
                this,
                "Could not load cart items from database:\n" + e.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE
            );
        }

        itemsContainer.revalidate();
        itemsContainer.repaint();

        // Notify parent frame (ProductCatalogueFrame) to update its cart badge
        if (changeListener != null) {
            changeListener.onCartChanged();
        }
    }

    /**
     * Builds the "Smart Alternative Finder" recommendation section when the budget is exceeded.
     */
    private JPanel createAlternativesSection(List<AlternativeSuggestion> suggestions) {
        JPanel section = new JPanel();
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setBackground(new Color(254, 252, 232)); // Warm Amber-50
        section.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(253, 224, 71), 1, true), // Amber border
            BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));

        // Section Title
        JLabel titleLabel = new JLabel("💡 Smart Alternative Finder — Cheaper Options to Stay Within Budget");
        titleLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        titleLabel.setForeground(new Color(133, 77, 14)); // Amber-800
        section.add(titleLabel);

        JLabel subtitleLabel = new JLabel("The following in-stock products offer lower prices to help reduce your cart subtotal:");
        subtitleLabel.setFont(UITheme.FONT_HEADER_SUB);
        subtitleLabel.setForeground(new Color(161, 98, 7));
        section.add(subtitleLabel);
        section.add(Box.createVerticalStrut(12));

        // Alternative Item Cards
        for (AlternativeSuggestion alt : suggestions) {
            section.add(createAlternativeRowCard(alt));
            section.add(Box.createVerticalStrut(8));
        }

        return section;
    }

    /**
     * Creates an individual suggestion card displaying original product, alternative, savings, and add button.
     */
    private JPanel createAlternativeRowCard(AlternativeSuggestion alt) {
        JPanel card = new JPanel(new BorderLayout(12, 6));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.BORDER_COLOR, 1, true),
            BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

        Product original = alt.getOriginalCartItem().getProduct();
        Product alternative = alt.getAlternativeProduct();

        // Left info
        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setOpaque(false);

        JLabel altNameLabel = new JLabel("👉 " + alternative.getName());
        altNameLabel.setFont(UITheme.FONT_CARD_TITLE);
        altNameLabel.setForeground(UITheme.TEXT_PRIMARY);
        infoPanel.add(altNameLabel);
        infoPanel.add(Box.createVerticalStrut(3));

        JPanel detailsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        detailsPanel.setOpaque(false);

        JLabel priceLabel = new JLabel("Price: " + alternative.getFormattedPrice());
        priceLabel.setFont(UITheme.FONT_BUTTON);
        priceLabel.setForeground(UITheme.TEXT_PRIMARY);
        detailsPanel.add(priceLabel);

        JLabel dot1 = new JLabel("•");
        dot1.setForeground(UITheme.TEXT_MUTED);
        detailsPanel.add(dot1);

        JLabel catLabel = new JLabel(alternative.getCategoryName());
        catLabel.setFont(UITheme.FONT_CARD_DESC);
        catLabel.setForeground(UITheme.TEXT_MUTED);
        detailsPanel.add(catLabel);

        JLabel dot2 = new JLabel("•");
        dot2.setForeground(UITheme.TEXT_MUTED);
        detailsPanel.add(dot2);

        JLabel stockLabel = new JLabel("In Stock (" + alternative.getStockQuantity() + ")");
        stockLabel.setFont(UITheme.FONT_BADGE);
        stockLabel.setForeground(UITheme.STOCK_IN);
        detailsPanel.add(stockLabel);

        detailsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        infoPanel.add(detailsPanel);
        infoPanel.add(Box.createVerticalStrut(3));

        JLabel replacesLabel = new JLabel("Cheaper alternative to: " + original.getName() + " (" + original.getFormattedPrice() + ")");
        replacesLabel.setFont(new Font(Font.SANS_SERIF, Font.ITALIC, 11));
        replacesLabel.setForeground(UITheme.TEXT_MUTED);
        replacesLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        infoPanel.add(replacesLabel);

        card.add(infoPanel, BorderLayout.CENTER);

        // Right Action: Savings Badge and Add Button
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        actionPanel.setOpaque(false);

        JLabel savingsBadge = new JLabel("Save " + alt.getFormattedSavings() + "!");
        savingsBadge.setFont(UITheme.FONT_BADGE);
        savingsBadge.setForeground(UITheme.STOCK_IN);
        savingsBadge.setBackground(UITheme.STOCK_IN_BG);
        savingsBadge.setOpaque(true);
        savingsBadge.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(187, 247, 208), 1, true),
            BorderFactory.createEmptyBorder(4, 8, 4, 8)
        ));
        actionPanel.add(savingsBadge);

        JButton addBtn = new JButton("+ Add Alternative");
        addBtn.setFont(UITheme.FONT_BUTTON);
        addBtn.setBackground(UITheme.ACCENT_BLUE);
        addBtn.setForeground(Color.WHITE);
        addBtn.setOpaque(true);
        addBtn.setBorderPainted(false);
        addBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        addBtn.addActionListener(e -> handleAddAlternative(alternative));
        actionPanel.add(addBtn);

        card.add(actionPanel, BorderLayout.EAST);

        return card;
    }

    /**
     * Adds the suggested alternative product to the customer's cart in MySQL.
     */
    private void handleAddAlternative(Product alternative) {
        int userId = SessionManager.getCurrentUserId();
        try {
            cartDAO.addToCart(userId, alternative.getId(), 1);
            JOptionPane.showMessageDialog(
                this,
                "Added \"" + alternative.getName() + "\" to your cart!\nCart subtotal and budget updated.",
                "Alternative Added",
                JOptionPane.INFORMATION_MESSAGE
            );
            loadCartItems();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(
                this,
                "Failed to add alternative product to database:\n" + e.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    /**
     * Handles quantity change (+ or -) with real-time stock boundary enforcement.
     */
    private void handleQuantityChange(CartItem item, int delta) {
        int newQuantity = item.getQuantity() + delta;
        Product product = item.getProduct();
        int availableStock = product.getStockQuantity();

        // Stock boundary check
        if (newQuantity > availableStock) {
            JOptionPane.showMessageDialog(
                this,
                "Cannot increase quantity.\nOnly " + availableStock + " unit(s) available in stock for \"" + product.getName() + "\".",
                "Stock Limit Reached",
                JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        // Lower boundary check: if reducing below 1, confirm removal
        if (newQuantity <= 0) {
            handleRemoveItem(item);
            return;
        }

        try {
            cartDAO.updateQuantity(item.getUserId(), product.getId(), newQuantity);
            loadCartItems();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(
                this,
                "Failed to update quantity in database:\n" + e.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    /**
     * Handles item removal with user confirmation.
     */
    private void handleRemoveItem(CartItem item) {
        int choice = JOptionPane.showConfirmDialog(
            this,
            "Are you sure you want to remove \"" + item.getProduct().getName() + "\" from your cart?",
            "Confirm Removal",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.QUESTION_MESSAGE
        );

        if (choice == JOptionPane.YES_OPTION) {
            try {
                cartDAO.removeFromCart(item.getUserId(), item.getProduct().getId());
                loadCartItems();
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(
                    this,
                    "Failed to remove item from database:\n" + e.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE
                );
            }
        }
    }

    /**
     * Handles clearing the entire cart.
     */
    private void handleClearCart() {
        int choice = JOptionPane.showConfirmDialog(
            this,
            "Are you sure you want to remove all items from your cart?",
            "Confirm Clear Cart",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );

        if (choice == JOptionPane.YES_OPTION) {
            try {
                cartDAO.clearCart(SessionManager.getCurrentUserId());
                loadCartItems();
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(
                    this,
                    "Failed to clear cart in database:\n" + e.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE
                );
            }
        }
    }

    private JPanel createEmptyCartPanel() {
        JPanel emptyPanel = new JPanel();
        emptyPanel.setLayout(new BoxLayout(emptyPanel, BoxLayout.Y_AXIS));
        emptyPanel.setOpaque(false);
        emptyPanel.setBorder(BorderFactory.createEmptyBorder(40, 20, 40, 20));

        JLabel title = new JLabel("Your shopping cart is empty");
        title.setFont(UITheme.FONT_HEADER_TITLE);
        title.setForeground(UITheme.TEXT_PRIMARY);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Add items from the product catalogue to get started.");
        subtitle.setFont(UITheme.FONT_CARD_TITLE);
        subtitle.setForeground(UITheme.TEXT_MUTED);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton startShopBtn = new JButton("Start Shopping");
        startShopBtn.setFont(UITheme.FONT_BUTTON);
        startShopBtn.setBackground(UITheme.ACCENT_BLUE);
        startShopBtn.setForeground(Color.WHITE);
        startShopBtn.setOpaque(true);
        startShopBtn.setBorderPainted(false);
        startShopBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        startShopBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        startShopBtn.addActionListener(e -> dispose());

        emptyPanel.add(title);
        emptyPanel.add(Box.createVerticalStrut(8));
        emptyPanel.add(subtitle);
        emptyPanel.add(Box.createVerticalStrut(20));
        emptyPanel.add(startShopBtn);

        return emptyPanel;
    }

    /**
     * Inner class representing a single cart item row in the shopping cart.
     */
    private class CartItemRowPanel extends JPanel {

        public CartItemRowPanel(CartItem item) {
            setLayout(new BorderLayout(16, 10));
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_COLOR, 1, true),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)
            ));

            Product product = item.getProduct();

            // LEFT SIDE: Product details (Name, Category, Unit Price, Stock Status)
            JPanel infoPanel = new JPanel();
            infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
            infoPanel.setOpaque(false);

            JLabel nameLabel = new JLabel(product.getName());
            nameLabel.setFont(UITheme.FONT_CARD_TITLE);
            nameLabel.setForeground(UITheme.TEXT_PRIMARY);
            infoPanel.add(nameLabel);
            infoPanel.add(Box.createVerticalStrut(4));

            JPanel metaPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            metaPanel.setOpaque(false);

            JLabel catLabel = new JLabel(product.getCategoryName());
            catLabel.setFont(UITheme.FONT_BADGE);
            catLabel.setForeground(UITheme.CATEGORY_PILL_TEXT);
            metaPanel.add(catLabel);

            JLabel dotLabel = new JLabel("•");
            dotLabel.setForeground(UITheme.TEXT_MUTED);
            metaPanel.add(dotLabel);

            JLabel unitPriceLabel = new JLabel("Unit Price: " + item.getFormattedUnitPrice());
            unitPriceLabel.setFont(UITheme.FONT_CARD_DESC);
            unitPriceLabel.setForeground(UITheme.TEXT_MUTED);
            metaPanel.add(unitPriceLabel);

            if (product.hasDiscount()) {
                JLabel discountTag = new JLabel(String.format(" (-%.0f%%)", product.getDiscountPercent()));
                discountTag.setFont(UITheme.FONT_BADGE);
                discountTag.setForeground(UITheme.DISCOUNT_TEXT);
                metaPanel.add(discountTag);
            }

            metaPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
            infoPanel.add(metaPanel);
            infoPanel.add(Box.createVerticalStrut(4));

            // Stock status indicator
            JLabel stockLabel = new JLabel();
            stockLabel.setFont(UITheme.FONT_BADGE);
            if (product.isLowStock()) {
                stockLabel.setText("⚠️ Only " + product.getStockQuantity() + " left in stock");
                stockLabel.setForeground(UITheme.STOCK_LOW);
            } else {
                stockLabel.setText("In Stock (" + product.getStockQuantity() + " available)");
                stockLabel.setForeground(UITheme.STOCK_IN);
            }
            stockLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            infoPanel.add(stockLabel);

            add(infoPanel, BorderLayout.CENTER);

            // RIGHT SIDE: Quantity Controls, Line Total, and Remove Button
            JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 8));
            actionPanel.setOpaque(false);

            // 1. Quantity Adjuster [-] [qty] [+]
            JPanel qtyPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
            qtyPanel.setOpaque(false);

            JButton minusBtn = new JButton("−");
            minusBtn.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            minusBtn.setPreferredSize(new Dimension(32, 30));
            minusBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            minusBtn.addActionListener(e -> handleQuantityChange(item, -1));
            qtyPanel.add(minusBtn);

            JLabel qtyDisplay = new JLabel(String.valueOf(item.getQuantity()), SwingConstants.CENTER);
            qtyDisplay.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            qtyDisplay.setPreferredSize(new Dimension(36, 30));
            qtyPanel.add(qtyDisplay);

            JButton plusBtn = new JButton("+");
            plusBtn.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            plusBtn.setPreferredSize(new Dimension(32, 30));
            plusBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            plusBtn.addActionListener(e -> handleQuantityChange(item, 1));
            qtyPanel.add(plusBtn);

            actionPanel.add(qtyPanel);

            // 2. Line Total Display
            JPanel lineTotalPanel = new JPanel();
            lineTotalPanel.setLayout(new BoxLayout(lineTotalPanel, BoxLayout.Y_AXIS));
            lineTotalPanel.setOpaque(false);

            JLabel lineTotalTitle = new JLabel("Line Total", SwingConstants.RIGHT);
            lineTotalTitle.setFont(UITheme.FONT_BADGE);
            lineTotalTitle.setForeground(UITheme.TEXT_MUTED);
            lineTotalTitle.setAlignmentX(Component.RIGHT_ALIGNMENT);

            JLabel lineTotalValue = new JLabel(item.getFormattedLineTotal(), SwingConstants.RIGHT);
            lineTotalValue.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
            lineTotalValue.setForeground(UITheme.TEXT_PRIMARY);
            lineTotalValue.setAlignmentX(Component.RIGHT_ALIGNMENT);

            lineTotalPanel.add(lineTotalTitle);
            lineTotalPanel.add(lineTotalValue);
            lineTotalPanel.setPreferredSize(new Dimension(100, 36));

            actionPanel.add(lineTotalPanel);

            // 3. Remove Button
            JButton removeBtn = new JButton("✕");
            removeBtn.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            removeBtn.setForeground(UITheme.STOCK_OUT);
            removeBtn.setToolTipText("Remove item from cart");
            removeBtn.setPreferredSize(new Dimension(34, 30));
            removeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            removeBtn.addActionListener(e -> handleRemoveItem(item));
            actionPanel.add(removeBtn);

            add(actionPanel, BorderLayout.EAST);
        }
    }
}
