package com.smartcart.view;

import com.smartcart.dao.CartDAO;
import com.smartcart.dao.WishlistDAO;
import com.smartcart.model.Product;
import com.smartcart.model.WishlistItem;
import com.smartcart.util.SessionManager;
import com.smartcart.util.UITheme;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.SwingConstants;

/**
 * A modal dialog that displays the current user's saved wishlist.
 *
 * Features:
 *   - Lists all wishlisted products with name, category, price, and stock status
 *   - Remove button removes the item from the wishlist (persisted to MySQL)
 *   - "Add to Cart" button moves the item to the cart
 *   - Empty state message when wishlist has no items
 *   - All database calls use WishlistDAO (JDBC PreparedStatements)
 */
public class WishlistDialog extends JDialog {

    // Emerald green accent used in wishlist dialog to distinguish from cart (blue)
    private static final Color EMERALD      = new Color(5, 150, 105);
    private static final Color EMERALD_DARK = new Color(4, 120, 87);
    private static final Color HEART_RED    = new Color(239, 68, 68);

    private final WishlistDAO wishlistDAO = new WishlistDAO();
    private final CartDAO     cartDAO     = new CartDAO();
    private final Runnable    onCartChanged; // callback to refresh catalogue cart badge

    private JPanel itemsPanel;
    private JLabel countLabel;

    /**
     * @param owner         the parent JFrame (ProductCatalogueFrame)
     * @param onCartChanged callback invoked whenever an item is moved to the cart,
     *                      so the main window's cart header badge can update
     */
    public WishlistDialog(JFrame owner, Runnable onCartChanged) {
        super(owner, "My Wishlist", true); // true = modal
        this.onCartChanged = onCartChanged;
        initUI();
        loadWishlist();
    }

    // -------------------------------------------------------------------------
    // UI Initialisation
    // -------------------------------------------------------------------------

    private void initUI() {
        setSize(680, 560);
        setMinimumSize(new Dimension(520, 400));
        setLocationRelativeTo(getOwner());
        setResizable(true);

        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(UITheme.BG_LIGHT);

        root.add(buildHeader(), BorderLayout.NORTH);

        // Scrollable list of wishlist items
        itemsPanel = new JPanel();
        itemsPanel.setLayout(new BoxLayout(itemsPanel, BoxLayout.Y_AXIS));
        itemsPanel.setBackground(UITheme.BG_LIGHT);
        itemsPanel.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JScrollPane scroll = new JScrollPane(itemsPanel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setBackground(UITheme.BG_LIGHT);
        scroll.getViewport().setBackground(UITheme.BG_LIGHT);
        root.add(scroll, BorderLayout.CENTER);

        root.add(buildFooter(), BorderLayout.SOUTH);

        setContentPane(root);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(4, 120, 87)); // deep emerald
        header.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setOpaque(false);

        JLabel title = new JLabel("  My Wishlist");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        title.setForeground(Color.WHITE);

        countLabel = new JLabel("Loading...");
        countLabel.setFont(UITheme.FONT_HEADER_SUB);
        countLabel.setForeground(new Color(167, 243, 208)); // light mint

        left.add(title);
        left.add(Box.createVerticalStrut(2));
        left.add(countLabel);

        header.add(left, BorderLayout.WEST);

        // Close button in header
        JButton closeBtn = new JButton("Close");
        closeBtn.setFont(UITheme.FONT_BUTTON);
        closeBtn.setBackground(new Color(6, 95, 70));
        closeBtn.setForeground(Color.WHITE);
        closeBtn.setOpaque(true);
        closeBtn.setBorderPainted(false);
        closeBtn.setFocusPainted(false);
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.setBorder(BorderFactory.createEmptyBorder(7, 16, 7, 16));
        closeBtn.addActionListener(e -> dispose());
        header.add(closeBtn, BorderLayout.EAST);

        return header;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_COLOR),
            BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));

        JLabel hint = new JLabel("Items saved to your wishlist persist in MySQL across sessions.");
        hint.setFont(UITheme.FONT_HEADER_SUB);
        hint.setForeground(UITheme.TEXT_MUTED);
        footer.add(hint, BorderLayout.WEST);

        return footer;
    }

    // -------------------------------------------------------------------------
    // Data Loading
    // -------------------------------------------------------------------------

    /**
     * Fetches wishlist items from MySQL via WishlistDAO and renders them.
     * Called on dialog open and after any add/remove action.
     */
    private void loadWishlist() {
        itemsPanel.removeAll();

        int userId = SessionManager.getCurrentUserId();
        try {
            List<WishlistItem> items = wishlistDAO.getWishlistByUserId(userId);

            if (items.isEmpty()) {
                itemsPanel.add(buildEmptyState());
                countLabel.setText("Your wishlist is empty");
            } else {
                countLabel.setText(items.size() + " saved item" + (items.size() == 1 ? "" : "s"));
                for (WishlistItem item : items) {
                    itemsPanel.add(buildWishlistRow(item));
                    itemsPanel.add(Box.createVerticalStrut(10));
                }
            }

        } catch (SQLException e) {
            countLabel.setText("Could not load wishlist");
            JLabel errLabel = new JLabel("Database error: " + e.getMessage());
            errLabel.setFont(UITheme.FONT_CARD_DESC);
            errLabel.setForeground(UITheme.STOCK_OUT);
            errLabel.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
            itemsPanel.add(errLabel);
        }

        itemsPanel.revalidate();
        itemsPanel.repaint();
    }

    // -------------------------------------------------------------------------
    // Row Builder
    // -------------------------------------------------------------------------

    /**
     * Builds a single wishlist row card for one WishlistItem.
     * Each row shows: product name, category pill, price, stock status,
     * and action buttons (Add to Cart / Remove).
     */
    private JPanel buildWishlistRow(WishlistItem item) {
        Product p = item.getProduct();

        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setBackground(UITheme.CARD_BG);
        row.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.BORDER_COLOR, 1, true),
            BorderFactory.createEmptyBorder(12, 16, 12, 16)
        ));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));

        // LEFT: Product info
        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);

        // Name
        JLabel nameLabel = new JLabel(p.getName());
        nameLabel.setFont(UITheme.FONT_CARD_TITLE);
        nameLabel.setForeground(UITheme.TEXT_PRIMARY);

        // Category + Stock row
        JPanel tagRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        tagRow.setOpaque(false);

        JLabel catLabel = new JLabel(" " + p.getCategoryName() + " ");
        catLabel.setFont(UITheme.FONT_BADGE);
        catLabel.setForeground(UITheme.CATEGORY_PILL_TEXT);
        catLabel.setBackground(UITheme.CATEGORY_PILL_BG);
        catLabel.setOpaque(true);
        catLabel.setBorder(BorderFactory.createEmptyBorder(2, 5, 2, 5));
        tagRow.add(catLabel);

        JLabel stockLabel = new JLabel();
        stockLabel.setFont(UITheme.FONT_BADGE);
        stockLabel.setOpaque(true);
        stockLabel.setBorder(BorderFactory.createEmptyBorder(2, 5, 2, 5));
        if (p.isOutOfStock()) {
            stockLabel.setText("Out of Stock");
            stockLabel.setForeground(UITheme.STOCK_OUT);
            stockLabel.setBackground(UITheme.STOCK_OUT_BG);
        } else if (p.isLowStock()) {
            stockLabel.setText("Low Stock (" + p.getStockQuantity() + ")");
            stockLabel.setForeground(UITheme.STOCK_LOW);
            stockLabel.setBackground(UITheme.STOCK_LOW_BG);
        } else {
            stockLabel.setText("In Stock");
            stockLabel.setForeground(UITheme.STOCK_IN);
            stockLabel.setBackground(UITheme.STOCK_IN_BG);
        }
        tagRow.add(stockLabel);

        // Price
        JPanel priceRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        priceRow.setOpaque(false);
        JLabel priceLabel = new JLabel(p.getFormattedPrice());
        priceLabel.setFont(UITheme.FONT_PRICE);
        priceLabel.setForeground(new Color(5, 150, 105)); // emerald price
        priceRow.add(priceLabel);

        if (p.hasDiscount()) {
            JLabel origLabel = new JLabel("was " + p.getFormattedOriginalPrice());
            origLabel.setFont(UITheme.FONT_ORIGINAL_PRICE);
            origLabel.setForeground(UITheme.TEXT_MUTED);
            priceRow.add(origLabel);

            JLabel discBadge = new JLabel(String.format(" -%.0f%% ", p.getDiscountPercent()));
            discBadge.setFont(UITheme.FONT_BADGE);
            discBadge.setForeground(UITheme.DISCOUNT_TEXT);
            discBadge.setBackground(UITheme.DISCOUNT_BG);
            discBadge.setOpaque(true);
            discBadge.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
            priceRow.add(discBadge);
        }

        info.add(nameLabel);
        info.add(Box.createVerticalStrut(4));
        info.add(tagRow);
        info.add(Box.createVerticalStrut(2));
        info.add(priceRow);

        row.add(info, BorderLayout.CENTER);

        // RIGHT: Action Buttons
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);

        // Add to Cart button (disabled if out of stock)
        JButton addToCartBtn = new JButton("🛒 Add to Cart");
        addToCartBtn.setFont(UITheme.FONT_BUTTON);
        addToCartBtn.setOpaque(true);
        addToCartBtn.setBorderPainted(false);
        addToCartBtn.setFocusPainted(false);
        addToCartBtn.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        addToCartBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        if (p.isOutOfStock()) {
            addToCartBtn.setEnabled(false);
            addToCartBtn.setBackground(new Color(241, 245, 249));
            addToCartBtn.setForeground(UITheme.TEXT_MUTED);
            addToCartBtn.setToolTipText("This product is out of stock");
        } else {
            addToCartBtn.setBackground(EMERALD);
            addToCartBtn.setForeground(Color.WHITE);
            addToCartBtn.addActionListener(e -> handleAddToCart(p));
        }
        buttons.add(addToCartBtn);

        // Remove (heart) button
        JButton removeBtn = new JButton("♥ Remove");
        removeBtn.setFont(UITheme.FONT_BUTTON);
        removeBtn.setBackground(new Color(254, 226, 226));
        removeBtn.setForeground(HEART_RED);
        removeBtn.setOpaque(true);
        removeBtn.setBorderPainted(false);
        removeBtn.setFocusPainted(false);
        removeBtn.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        removeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        removeBtn.setToolTipText("Remove from Wishlist");
        removeBtn.addActionListener(e -> handleRemoveFromWishlist(p.getId()));
        buttons.add(removeBtn);

        row.add(buttons, BorderLayout.EAST);

        return row;
    }

    // -------------------------------------------------------------------------
    // Empty State
    // -------------------------------------------------------------------------

    private JPanel buildEmptyState() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(60, 20, 60, 20));

        JLabel icon = new JLabel("♡");
        icon.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 48));
        icon.setForeground(new Color(209, 213, 219));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Your wishlist is empty");
        title.setFont(UITheme.FONT_HEADER_TITLE);
        title.setForeground(UITheme.TEXT_PRIMARY);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel hint = new JLabel("Click the heart button on any product to save it here.");
        hint.setFont(UITheme.FONT_CARD_DESC);
        hint.setForeground(UITheme.TEXT_MUTED);
        hint.setAlignmentX(Component.CENTER_ALIGNMENT);

        panel.add(icon);
        panel.add(Box.createVerticalStrut(12));
        panel.add(title);
        panel.add(Box.createVerticalStrut(6));
        panel.add(hint);

        return panel;
    }

    // -------------------------------------------------------------------------
    // Actions
    // -------------------------------------------------------------------------

    /**
     * Removes the product from the wishlist in MySQL, then reloads the display.
     */
    private void handleRemoveFromWishlist(int productId) {
        try {
            wishlistDAO.removeFromWishlist(SessionManager.getCurrentUserId(), productId);
            loadWishlist(); // Refresh the dialog list
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Could not remove item from wishlist:\n" + e.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Adds the product to the shopping cart in MySQL.
     * Uses upsert logic — if already in cart, informs the user without duplicating.
     * Triggers the cart badge refresh callback in the main window.
     */
    private void handleAddToCart(Product product) {
        int userId = SessionManager.getCurrentUserId();
        try {
            // addToCart in CartDAO uses INSERT ... ON DUPLICATE KEY UPDATE (upsert)
            cartDAO.addToCart(userId, product.getId(), 1);
            if (onCartChanged != null) {
                onCartChanged.run(); // Refresh cart badge in ProductCatalogueFrame header
            }
            JOptionPane.showMessageDialog(this,
                "\"" + product.getName() + "\" has been added to your cart!",
                "Added to Cart",
                JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Could not add item to cart:\n" + e.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }
}
