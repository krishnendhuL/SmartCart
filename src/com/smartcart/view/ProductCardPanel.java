package com.smartcart.view;

import com.smartcart.model.Product;
import com.smartcart.util.UITheme;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;

/**
 * An individual product card component built entirely using standard Java Swing and AWT.
 * Displays category, stock level, product name, description, price breakdown,
 * an "Add to Cart" button, and a heart "Add to Wishlist" button.
 *
 * Uses two listener interfaces so ProductCatalogueFrame can respond to
 * cart and wishlist actions independently.
 */
public class ProductCardPanel extends JPanel {

    // Listener interface for cart actions
    public interface AddToCartListener {
        void onAddToCart(Product product);
    }

    // Listener interface for wishlist toggle actions
    public interface WishlistListener {
        void onWishlistToggle(Product product, boolean currentlyInWishlist);
    }

    // Emerald green (consistent with wishlist dialog accent)
    private static final Color EMERALD      = new Color(5, 150, 105);
    private static final Color HEART_RED    = new Color(239, 68, 68);
    private static final Color HEART_RED_BG = new Color(254, 226, 226);

    private final Product          product;
    private final AddToCartListener cartListener;
    private final WishlistListener  wishlistListener;

    // Whether this product is currently in the user's wishlist
    // (passed in by ProductCatalogueFrame after a DB lookup)
    private boolean inWishlist;

    // The heart button — kept as a field so we can update its label dynamically
    private JButton heartBtn;

    /**
     * Full constructor — used by ProductCatalogueFrame.
     *
     * @param product          the product to display
     * @param cartListener     called when user clicks "Add to Cart"
     * @param wishlistListener called when user clicks the heart button
     * @param inWishlist       whether this product is already in the user's wishlist
     */
    public ProductCardPanel(Product product,
                            AddToCartListener cartListener,
                            WishlistListener wishlistListener,
                            boolean inWishlist) {
        this.product          = product;
        this.cartListener     = cartListener;
        this.wishlistListener = wishlistListener;
        this.inWishlist       = inWishlist;
        initCard();
    }

    /**
     * Convenience constructor for places that only need cart functionality
     * (e.g., BudgetGuardianPanel alternatives list).
     */
    public ProductCardPanel(Product product, AddToCartListener cartListener) {
        this(product, cartListener, null, false);
    }

    /**
     * Minimal constructor — used in read-only contexts (e.g., order history preview).
     */
    public ProductCardPanel(Product product) {
        this(product, null, null, false);
    }

    // -------------------------------------------------------------------------
    // Card Layout
    // -------------------------------------------------------------------------

    private void initCard() {
        setLayout(new BorderLayout(8, 10));
        setBackground(UITheme.CARD_BG);
        setBorder(UITheme.CARD_BORDER);
        setPreferredSize(new Dimension(310, 260)); // slightly taller to fit heart button

        // 1. TOP BAR: Category badge (left) + Stock badge (right)
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);

        JLabel categoryLabel = new JLabel(" " + product.getCategoryName() + " ");
        categoryLabel.setFont(UITheme.FONT_BADGE);
        categoryLabel.setForeground(UITheme.CATEGORY_PILL_TEXT);
        categoryLabel.setBackground(UITheme.CATEGORY_PILL_BG);
        categoryLabel.setOpaque(true);
        categoryLabel.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        topBar.add(categoryLabel, BorderLayout.WEST);

        JLabel stockLabel = new JLabel();
        stockLabel.setFont(UITheme.FONT_BADGE);
        stockLabel.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        stockLabel.setOpaque(true);

        if (product.isOutOfStock()) {
            stockLabel.setText("Out of Stock");
            stockLabel.setForeground(UITheme.STOCK_OUT);
            stockLabel.setBackground(UITheme.STOCK_OUT_BG);
        } else if (product.isLowStock()) {
            stockLabel.setText("Low Stock (" + product.getStockQuantity() + " left)");
            stockLabel.setForeground(UITheme.STOCK_LOW);
            stockLabel.setBackground(UITheme.STOCK_LOW_BG);
        } else {
            stockLabel.setText("In Stock (" + product.getStockQuantity() + ")");
            stockLabel.setForeground(UITheme.STOCK_IN);
            stockLabel.setBackground(UITheme.STOCK_IN_BG);
        }
        topBar.add(stockLabel, BorderLayout.EAST);

        add(topBar, BorderLayout.NORTH);

        // 2. CENTER: Product Name and Description
        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setOpaque(false);

        JLabel nameLabel = new JLabel(product.getName());
        nameLabel.setFont(UITheme.FONT_CARD_TITLE);
        nameLabel.setForeground(UITheme.TEXT_PRIMARY);
        centerPanel.add(nameLabel);
        centerPanel.add(Box.createVerticalStrut(6));

        JTextArea descArea = new JTextArea(product.getDescription());
        descArea.setFont(UITheme.FONT_CARD_DESC);
        descArea.setForeground(UITheme.TEXT_MUTED);
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        descArea.setEditable(false);
        descArea.setFocusable(false);
        descArea.setOpaque(false);
        descArea.setRows(3);
        centerPanel.add(descArea);

        add(centerPanel, BorderLayout.CENTER);

        // 3. BOTTOM: Price row + two buttons (Add to Cart + Heart)
        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));
        bottomPanel.setOpaque(false);

        // Price row
        JPanel pricePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pricePanel.setOpaque(false);

        JLabel priceLabel = new JLabel(product.getFormattedPrice());
        priceLabel.setFont(UITheme.FONT_PRICE);
        priceLabel.setForeground(UITheme.TEXT_PRIMARY);
        pricePanel.add(priceLabel);

        if (product.hasDiscount()) {
            JLabel originalPriceLabel = new JLabel("was " + product.getFormattedOriginalPrice());
            originalPriceLabel.setFont(UITheme.FONT_ORIGINAL_PRICE);
            originalPriceLabel.setForeground(UITheme.TEXT_MUTED);
            pricePanel.add(originalPriceLabel);

            JLabel discountBadge = new JLabel(String.format(" -%.0f%% ", product.getDiscountPercent()));
            discountBadge.setFont(UITheme.FONT_BADGE);
            discountBadge.setForeground(UITheme.DISCOUNT_TEXT);
            discountBadge.setBackground(UITheme.DISCOUNT_BG);
            discountBadge.setOpaque(true);
            discountBadge.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
            pricePanel.add(discountBadge);
        }

        pricePanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        bottomPanel.add(pricePanel);
        bottomPanel.add(Box.createVerticalStrut(8));

        // Button row: [Add to Cart] [♡]
        JPanel btnRow = new JPanel(new BorderLayout(6, 0));
        btnRow.setOpaque(false);
        btnRow.setMaximumSize(new Dimension(3000, 36));
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Add to Cart button
        JButton addToCartBtn = new JButton();
        if (product.isOutOfStock()) {
            addToCartBtn.setText("Out of Stock");
            addToCartBtn.setEnabled(false);
            addToCartBtn.setBackground(new Color(241, 245, 249));
            addToCartBtn.setForeground(UITheme.TEXT_MUTED);
        } else {
            addToCartBtn.setText("🛒 Add to Cart");
            addToCartBtn.setBackground(UITheme.ACCENT_BLUE);
            addToCartBtn.setForeground(Color.WHITE);
            addToCartBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            addToCartBtn.addActionListener(e -> {
                if (cartListener != null) {
                    cartListener.onAddToCart(product);
                }
            });
        }
        addToCartBtn.setFont(UITheme.FONT_BUTTON);
        addToCartBtn.setOpaque(true);
        addToCartBtn.setBorderPainted(false);
        addToCartBtn.setFocusPainted(false);
        addToCartBtn.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));

        // Heart (Wishlist) button
        heartBtn = buildHeartButton();

        btnRow.add(addToCartBtn, BorderLayout.CENTER);
        btnRow.add(heartBtn, BorderLayout.EAST);

        bottomPanel.add(btnRow);

        add(bottomPanel, BorderLayout.SOUTH);
    }

    /**
     * Builds the wishlist heart button with the correct filled/empty state.
     */
    private JButton buildHeartButton() {
        JButton btn = new JButton(inWishlist ? "♥" : "♡");
        btn.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 16));
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        btn.setPreferredSize(new Dimension(42, 36));

        updateHeartButtonStyle(btn, inWishlist);

        if (wishlistListener != null) {
            btn.addActionListener(e -> {
                // Toggle local state immediately for responsive feel
                inWishlist = !inWishlist;
                updateHeartButtonStyle(btn, inWishlist);
                btn.setText(inWishlist ? "♥" : "♡");
                // Notify listener — it will handle the DB call and badge refresh
                wishlistListener.onWishlistToggle(product, !inWishlist); // pass OLD state
            });
        } else {
            btn.setEnabled(false);
            btn.setToolTipText("Wishlist not available");
        }

        return btn;
    }

    /**
     * Applies filled (red) or empty (grey) styling to the heart button.
     */
    private void updateHeartButtonStyle(JButton btn, boolean wishlisted) {
        if (wishlisted) {
            btn.setBackground(HEART_RED_BG);
            btn.setForeground(HEART_RED);
            btn.setToolTipText("Remove from Wishlist");
        } else {
            btn.setBackground(new Color(241, 245, 249));
            btn.setForeground(UITheme.TEXT_MUTED);
            btn.setToolTipText("Add to Wishlist");
        }
    }

    // -------------------------------------------------------------------------
    // Smooth Rounded Card Paint
    // -------------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        // Anti-aliased rendering for crisp borders on Apple Silicon Retina displays
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(getBackground());
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
        g2.dispose();
        super.paintComponent(g);
    }
}
