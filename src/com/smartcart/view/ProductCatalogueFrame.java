package com.smartcart.view;

import com.smartcart.config.DatabaseConnection;
import com.smartcart.dao.CartDAO;
import com.smartcart.dao.ProductDAO;
import com.smartcart.dao.UserDAO;
import com.smartcart.dao.WishlistDAO;
import com.smartcart.model.CartItem;
import com.smartcart.model.Category;
import com.smartcart.model.Product;
import com.smartcart.util.SessionManager;
import com.smartcart.util.UITheme;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

/**
 * Main application window for the SmartCart product catalogue.
 *
 * Responsibilities:
 *   - Displays the product grid loaded from MySQL (via ProductDAO)
 *   - Provides live search by keyword and category filter
 *   - Header shows cart badge (item count + subtotal) and wishlist badge (count)
 *   - Handles "Add to Cart" (with Duplicate Purchase Detector) via handleAddToCart()
 *   - Handles "Add/Remove Wishlist" via handleWishlistToggle()
 *   - Opens CartDialog (modal) and WishlistDialog (modal)
 */
public class ProductCatalogueFrame extends JFrame {

    // DAOs — one each for products, cart, wishlist, user budget
    private final ProductDAO  productDAO  = new ProductDAO();
    private final CartDAO     cartDAO     = new CartDAO();
    private final WishlistDAO wishlistDAO = new WishlistDAO();
    private final UserDAO     userDAO     = new UserDAO();

    // UI Components referenced after construction
    private JTextField                searchField;
    private JComboBox<CategoryFilterItem> categoryComboBox;
    private JButton                   cartButton;
    private JButton                   wishlistButton;
    private JPanel                    gridContainer;
    private JLabel                    statusLeftLabel;
    private JLabel                    connectionStatusLabel;

    public ProductCatalogueFrame() {
        super("SmartCart — Product Catalogue");
        loadUserBudgetFromDatabase();
        initUI();
        loadCategories();
        loadProducts(null, null);
        updateCartHeader();
        updateWishlistHeader();
    }

    // -------------------------------------------------------------------------
    // Startup helpers
    // -------------------------------------------------------------------------

    /** Loads the user's saved budget from MySQL into SessionManager at startup. */
    private void loadUserBudgetFromDatabase() {
        try {
            double budget = userDAO.getUserBudget(SessionManager.getCurrentUserId());
            SessionManager.setCurrentUserBudget(budget);
        } catch (SQLException e) {
            System.err.println("Notice: Could not load user budget from MySQL: " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Top-level UI construction
    // -------------------------------------------------------------------------

    private void initUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 750);
        setMinimumSize(new Dimension(850, 600));
        setLocationRelativeTo(null);

        JPanel rootPanel = new JPanel(new BorderLayout());
        rootPanel.setBackground(UITheme.BG_LIGHT);

        JPanel headerSection = new JPanel();
        headerSection.setLayout(new BoxLayout(headerSection, BoxLayout.Y_AXIS));
        headerSection.add(createBrandHeader());
        headerSection.add(createFilterToolbar());
        rootPanel.add(headerSection, BorderLayout.NORTH);

        // Scrollable product grid
        gridContainer = new JPanel();
        gridContainer.setBackground(UITheme.BG_LIGHT);
        gridContainer.setLayout(new BoxLayout(gridContainer, BoxLayout.Y_AXIS));
        gridContainer.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JScrollPane scrollPane = new JScrollPane(gridContainer);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setBackground(UITheme.BG_LIGHT);
        scrollPane.getViewport().setBackground(UITheme.BG_LIGHT);
        rootPanel.add(scrollPane, BorderLayout.CENTER);

        rootPanel.add(createStatusBar(), BorderLayout.SOUTH);
        setContentPane(rootPanel);
    }

    // -------------------------------------------------------------------------
    // Header components
    // -------------------------------------------------------------------------

    /**
     * Deep emerald green brand header with title, subtitle,
     * database status indicator, Wishlist button, and Cart button.
     */
    private JPanel createBrandHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UITheme.PRIMARY_NAV);  // Deep emerald #065F46
        header.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));

        // Brand info (left side)
        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);

        JLabel titleLabel = new JLabel("SmartCart");
        titleLabel.setFont(UITheme.FONT_HEADER_TITLE);
        titleLabel.setForeground(Color.WHITE);

        JLabel subtitleLabel = new JLabel("College Microproject — Desktop Shopping Application");
        subtitleLabel.setFont(UITheme.FONT_HEADER_SUB);
        subtitleLabel.setForeground(new Color(167, 243, 208)); // Light mint

        titlePanel.add(titleLabel);
        titlePanel.add(Box.createVerticalStrut(2));
        titlePanel.add(subtitleLabel);
        header.add(titlePanel, BorderLayout.WEST);

        // Right side: DB status + Wishlist + Cart buttons
        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightPanel.setOpaque(false);

        // Database connection status indicator (clickable to refresh)
        connectionStatusLabel = new JLabel("Checking MySQL...");
        connectionStatusLabel.setFont(UITheme.FONT_BADGE);
        connectionStatusLabel.setForeground(Color.WHITE);
        connectionStatusLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        connectionStatusLabel.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        connectionStatusLabel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                refreshData();
            }
        });
        rightPanel.add(connectionStatusLabel);

        // Wishlist button — emerald accent, distinct from cart
        wishlistButton = new JButton("♡ Wishlist (0)");
        wishlistButton.setFont(UITheme.FONT_BUTTON);
        wishlistButton.setBackground(UITheme.ACCENT_GREEN);   // bright emerald
        wishlistButton.setForeground(Color.WHITE);
        wishlistButton.setOpaque(true);
        wishlistButton.setBorderPainted(false);
        wishlistButton.setFocusPainted(false);
        wishlistButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        wishlistButton.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
        wishlistButton.setToolTipText("View your saved wishlist");
        wishlistButton.addActionListener(e -> openWishlistDialog());
        rightPanel.add(wishlistButton);

        // Shopping Cart button — royal blue, distinguishes it from wishlist
        cartButton = new JButton("🛒 Cart (0) • " + UITheme.formatRupees(0)); // ₹0.00 on start
        cartButton.setFont(UITheme.FONT_BUTTON);
        cartButton.setBackground(UITheme.ACCENT_BLUE);
        cartButton.setForeground(Color.WHITE);
        cartButton.setOpaque(true);
        cartButton.setBorderPainted(false);
        cartButton.setFocusPainted(false);
        cartButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        cartButton.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
        cartButton.setToolTipText("Open Shopping Cart");
        cartButton.addActionListener(e -> openCartDialog());
        rightPanel.add(cartButton);

        header.add(rightPanel, BorderLayout.EAST);
        return header;
    }

    /**
     * Toolbar with search field, category dropdown, Search and Reset buttons.
     */
    private JPanel createFilterToolbar() {
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 12));
        toolbar.setBackground(Color.WHITE);
        toolbar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_COLOR));

        JLabel searchPrompt = new JLabel("Search:");
        searchPrompt.setFont(UITheme.FONT_BUTTON);
        searchPrompt.setForeground(UITheme.TEXT_PRIMARY);
        toolbar.add(searchPrompt);

        searchField = new JTextField(20);
        searchField.setFont(UITheme.FONT_CARD_TITLE);
        searchField.setBorder(UITheme.INPUT_BORDER);
        searchField.setToolTipText("Enter product name or keywords");
        searchField.addActionListener(e -> performSearch());
        toolbar.add(searchField);

        JLabel categoryPrompt = new JLabel("Category:");
        categoryPrompt.setFont(UITheme.FONT_BUTTON);
        categoryPrompt.setForeground(UITheme.TEXT_PRIMARY);
        toolbar.add(categoryPrompt);

        categoryComboBox = new JComboBox<>();
        categoryComboBox.setFont(UITheme.FONT_CARD_TITLE);
        categoryComboBox.addItem(new CategoryFilterItem(0, "All Categories"));
        categoryComboBox.addActionListener(e -> performSearch());
        toolbar.add(categoryComboBox);

        JButton searchButton = new JButton("Search");
        searchButton.setFont(UITheme.FONT_BUTTON);
        searchButton.setBackground(UITheme.ACCENT_GREEN);
        searchButton.setForeground(Color.WHITE);
        searchButton.setOpaque(true);
        searchButton.setBorderPainted(false);
        searchButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        searchButton.addActionListener(e -> performSearch());
        toolbar.add(searchButton);

        JButton resetButton = new JButton("Reset");
        resetButton.setFont(UITheme.FONT_BUTTON);
        resetButton.setBackground(UITheme.BG_LIGHT);
        resetButton.setForeground(UITheme.TEXT_PRIMARY);
        resetButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        resetButton.addActionListener(e -> {
            searchField.setText("");
            categoryComboBox.setSelectedIndex(0);
            loadProducts(null, null);
        });
        toolbar.add(resetButton);

        return toolbar;
    }

    /** Bottom status bar showing product count and app info. */
    private JPanel createStatusBar() {
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBackground(Color.WHITE);
        statusBar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_COLOR),
            BorderFactory.createEmptyBorder(8, 16, 8, 16)
        ));

        statusLeftLabel = new JLabel("Loading product catalogue...");
        statusLeftLabel.setFont(UITheme.FONT_HEADER_SUB);
        statusLeftLabel.setForeground(UITheme.TEXT_MUTED);
        statusBar.add(statusLeftLabel, BorderLayout.WEST);

        JLabel statusRightLabel = new JLabel("SmartCart College Microproject • Java Swing & JDBC");
        statusRightLabel.setFont(UITheme.FONT_HEADER_SUB);
        statusRightLabel.setForeground(UITheme.TEXT_MUTED);
        statusBar.add(statusRightLabel, BorderLayout.EAST);

        return statusBar;
    }

    // -------------------------------------------------------------------------
    // Data loading
    // -------------------------------------------------------------------------

    /** Loads categories from MySQL into the filter dropdown. */
    private void loadCategories() {
        try {
            List<Category> categories = productDAO.getAllCategories();
            categoryComboBox.removeAllItems();
            categoryComboBox.addItem(new CategoryFilterItem(0, "All Categories"));
            for (Category cat : categories) {
                categoryComboBox.addItem(new CategoryFilterItem(cat.getId(), cat.getName()));
            }
        } catch (SQLException e) {
            System.err.println("Notice: Could not load categories: " + e.getMessage());
        }
    }

    /** Applies keyword + category filters and reloads the product grid. */
    private void performSearch() {
        String keyword = searchField.getText().trim();
        CategoryFilterItem selected = (CategoryFilterItem) categoryComboBox.getSelectedItem();
        Integer categoryId = (selected != null && selected.id > 0) ? selected.id : null;
        loadProducts(keyword.isEmpty() ? null : keyword, categoryId);
    }

    /** Refreshes categories, products, cart badge, and wishlist badge. */
    public void refreshData() {
        loadCategories();
        performSearch();
        updateCartHeader();
        updateWishlistHeader();
    }

    /**
     * Queries MySQL for products matching the given filters, then rebuilds the card grid.
     * Each ProductCardPanel is built with both a cart listener AND a wishlist listener.
     * We check isInWishlist() per product so the heart button shows the correct filled/empty state.
     */
    public void loadProducts(String keyword, Integer categoryId) {
        gridContainer.removeAll();
        int userId = SessionManager.getCurrentUserId();

        try {
            List<Product> products = productDAO.searchProducts(keyword, categoryId);

            connectionStatusLabel.setText("● Connected: " + DatabaseConnection.getDatabaseName());
            connectionStatusLabel.setForeground(new Color(110, 231, 183)); // mint green

            if (products.isEmpty()) {
                gridContainer.add(createEmptyStatePanel(keyword));
                statusLeftLabel.setText("0 products found.");
            } else {
                JPanel cardsPanel = new JPanel(new GridLayout(0, 3, 16, 16));
                cardsPanel.setOpaque(false);

                for (Product p : products) {
                    // Check wishlist status per product (single fast query)
                    boolean wishlisted = false;
                    try {
                        wishlisted = wishlistDAO.isInWishlist(userId, p.getId());
                    } catch (SQLException ex) {
                        // Non-fatal: heart button just defaults to empty
                        System.err.println("Notice: Could not check wishlist for product " + p.getId());
                    }

                    cardsPanel.add(new ProductCardPanel(
                        p,
                        product -> handleAddToCart(product),
                        (product, wasInWishlist) -> handleWishlistToggle(product, wasInWishlist),
                        wishlisted
                    ));
                }

                JPanel wrapPanel = new JPanel(new BorderLayout());
                wrapPanel.setOpaque(false);
                wrapPanel.add(cardsPanel, BorderLayout.NORTH);
                gridContainer.add(wrapPanel);
                statusLeftLabel.setText("Showing " + products.size() + " product"
                    + (products.size() == 1 ? "" : "s") + " from database.");
            }

        } catch (SQLException e) {
            connectionStatusLabel.setText("● Database Disconnected");
            connectionStatusLabel.setForeground(new Color(248, 113, 113));
            statusLeftLabel.setText("Database error: Could not query products.");
            gridContainer.add(createErrorStatePanel(e.getMessage()));
        }

        gridContainer.revalidate();
        gridContainer.repaint();
    }

    // -------------------------------------------------------------------------
    // Header badge updates
    // -------------------------------------------------------------------------

    /**
     * Updates the Cart button text with live item count and rupee subtotal.
     * Called after every add/remove/quantity-change in the cart.
     */
    public void updateCartHeader() {
        try {
            int userId = SessionManager.getCurrentUserId();
            List<CartItem> items = cartDAO.getCartItemsByUserId(userId);
            int totalUnits = 0;
            double subtotal = 0.0;
            for (CartItem item : items) {
                totalUnits += item.getQuantity();
                subtotal   += item.getLineTotal();
            }
            cartButton.setText(String.format("🛒 Cart (%d) • %s",
                totalUnits, UITheme.formatRupees(subtotal)));
        } catch (SQLException e) {
            cartButton.setText("🛒 Cart (0) • " + UITheme.formatRupees(0));
        }
    }

    /**
     * Updates the Wishlist button text with the current item count.
     * Called after every wishlist add/remove.
     */
    public void updateWishlistHeader() {
        try {
            int count = wishlistDAO.getWishlistCount(SessionManager.getCurrentUserId());
            wishlistButton.setText(count > 0 ? "♥ Wishlist (" + count + ")" : "♡ Wishlist (0)");
        } catch (SQLException e) {
            wishlistButton.setText("♡ Wishlist");
        }
    }

    // -------------------------------------------------------------------------
    // Dialog launchers
    // -------------------------------------------------------------------------

    /** Opens the Shopping Cart modal dialog. */
    private void openCartDialog() {
        CartDialog dialog = new CartDialog(this, () -> updateCartHeader());
        dialog.setVisible(true);
    }

    /** Opens the Wishlist modal dialog. */
    private void openWishlistDialog() {
        WishlistDialog dialog = new WishlistDialog(this, () -> updateCartHeader());
        dialog.setVisible(true);
        // After dialog closes, refresh the wishlist badge (user may have removed items)
        updateWishlistHeader();
        // Also reload product cards to reflect updated heart button states
        loadProducts(
            searchField.getText().trim().isEmpty() ? null : searchField.getText().trim(),
            ((CategoryFilterItem) categoryComboBox.getSelectedItem()).id > 0
                ? ((CategoryFilterItem) categoryComboBox.getSelectedItem()).id
                : null
        );
    }

    // -------------------------------------------------------------------------
    // Business Logic: Cart
    // -------------------------------------------------------------------------

    /**
     * Handles "Add to Cart" from a product card.
     *
     * Unique Feature 3 — Duplicate Purchase Detector:
     *   If the product is already in the cart, warns the user and asks whether
     *   they want to increase the quantity. They can say No and not add it again.
     *   If they say Yes, the quantity is incremented (not duplicated as a new row).
     */
    private void handleAddToCart(Product product) {
        int userId = SessionManager.getCurrentUserId();

        if (product.isOutOfStock()) {
            JOptionPane.showMessageDialog(this,
                "\"" + product.getName() + "\" is currently out of stock.",
                "Out of Stock", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            CartItem existing = cartDAO.getCartItem(userId, product.getId());

            if (existing != null) {
                int currentQty    = existing.getQuantity();
                int availableStock = product.getStockQuantity();

                if (currentQty >= availableStock) {
                    JOptionPane.showMessageDialog(this,
                        "Cannot add more \"" + product.getName() + "\".\n" +
                        "You already have the maximum available stock (" + availableStock + ") in your cart.",
                        "Stock Limit Reached", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                // Duplicate Purchase Detector warning
                int choice = JOptionPane.showConfirmDialog(this,
                    "\"" + product.getName() + "\" is already in your cart (Qty: " + currentQty + ").\n\n" +
                    "Would you like to increase the quantity to " + (currentQty + 1) + "?",
                    "Duplicate Item Detected",
                    JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);

                if (choice == JOptionPane.YES_OPTION) {
                    cartDAO.updateQuantity(userId, product.getId(), currentQty + 1);
                    updateCartHeader();
                    statusLeftLabel.setText("Updated \"" + product.getName() + "\" quantity to " + (currentQty + 1) + ".");
                }
            } else {
                cartDAO.addToCart(userId, product.getId(), 1);
                updateCartHeader();
                statusLeftLabel.setText("Added \"" + product.getName() + "\" to cart!");
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Could not update cart:\n" + e.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // -------------------------------------------------------------------------
    // Business Logic: Wishlist
    // -------------------------------------------------------------------------

    /**
     * Handles the heart button toggle from a ProductCardPanel.
     *
     * @param product        the product that was toggled
     * @param wasInWishlist  the state BEFORE the click (passed from ProductCardPanel)
     *                       true  = product was wishlisted → user wants to remove
     *                       false = product was not wishlisted → user wants to add
     */
    private void handleWishlistToggle(Product product, boolean wasInWishlist) {
        int userId = SessionManager.getCurrentUserId();
        try {
            if (wasInWishlist) {
                // Was wishlisted → remove it
                wishlistDAO.removeFromWishlist(userId, product.getId());
                statusLeftLabel.setText("\"" + product.getName() + "\" removed from wishlist.");
            } else {
                // Was not wishlisted → add it
                wishlistDAO.addToWishlist(userId, product.getId());
                statusLeftLabel.setText("\"" + product.getName() + "\" saved to wishlist!");
            }
            updateWishlistHeader();

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Could not update wishlist:\n" + e.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // -------------------------------------------------------------------------
    // Empty / Error state panels
    // -------------------------------------------------------------------------

    private JPanel createEmptyStatePanel(String keyword) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(60, 20, 60, 20));

        JLabel title = new JLabel("No products found matching your search");
        title.setFont(UITheme.FONT_HEADER_TITLE);
        title.setForeground(UITheme.TEXT_PRIMARY);
        title.setAlignmentX(CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel(keyword != null
            ? "No results for \"" + keyword + "\". Try a different term or category."
            : "No active items in the catalogue.");
        subtitle.setFont(UITheme.FONT_CARD_TITLE);
        subtitle.setForeground(UITheme.TEXT_MUTED);
        subtitle.setAlignmentX(CENTER_ALIGNMENT);

        panel.add(title);
        panel.add(Box.createVerticalStrut(8));
        panel.add(subtitle);
        return panel;
    }

    private JPanel createErrorStatePanel(String errorMsg) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(254, 202, 202), 1),
            BorderFactory.createEmptyBorder(24, 24, 24, 24)
        ));

        JLabel title = new JLabel("Unable to Connect to MySQL Database");
        title.setFont(UITheme.FONT_HEADER_TITLE);
        title.setForeground(UITheme.STOCK_OUT);

        JLabel desc = new JLabel("SmartCart could not connect to MySQL at "
            + DatabaseConnection.getJdbcUrl());
        desc.setFont(UITheme.FONT_CARD_TITLE);
        desc.setForeground(UITheme.TEXT_PRIMARY);

        JLabel errorLabel = new JLabel("SQL Error: " + errorMsg);
        errorLabel.setFont(UITheme.FONT_CARD_DESC);
        errorLabel.setForeground(UITheme.TEXT_MUTED);

        JLabel tip1 = new JLabel("1. Start MySQL Server: run 'brew services start mysql' in Terminal.");
        tip1.setFont(UITheme.FONT_CARD_DESC);
        tip1.setForeground(UITheme.TEXT_PRIMARY);

        JLabel tip2 = new JLabel("2. export SMARTCART_DB_PASSWORD=\"your_password\" before running.");
        tip2.setFont(UITheme.FONT_CARD_DESC);
        tip2.setForeground(UITheme.TEXT_PRIMARY);

        JButton retryBtn = new JButton("Retry Connection");
        retryBtn.setFont(UITheme.FONT_BUTTON);
        retryBtn.setBackground(UITheme.ACCENT_GREEN);
        retryBtn.setForeground(Color.WHITE);
        retryBtn.setOpaque(true);
        retryBtn.setBorderPainted(false);
        retryBtn.addActionListener(e -> refreshData());

        panel.add(title);
        panel.add(Box.createVerticalStrut(10));
        panel.add(desc);
        panel.add(Box.createVerticalStrut(4));
        panel.add(errorLabel);
        panel.add(Box.createVerticalStrut(16));
        panel.add(tip1);
        panel.add(Box.createVerticalStrut(4));
        panel.add(tip2);
        panel.add(Box.createVerticalStrut(16));
        panel.add(retryBtn);

        return panel;
    }

    // -------------------------------------------------------------------------
    // Inner helper: category combo-box item
    // -------------------------------------------------------------------------

    private static class CategoryFilterItem {
        final int    id;
        final String name;

        CategoryFilterItem(int id, String name) {
            this.id   = id;
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }
}
