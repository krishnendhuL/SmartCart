package com.smartcart.service;

import com.smartcart.dao.ProductDAO;
import com.smartcart.model.CartItem;
import com.smartcart.model.Product;
import com.smartcart.util.UITheme;

import java.awt.Color;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Service encapsulating the business logic for the Budget Guardian feature.
 * Calculates spending thresholds, generates warnings, validates user budget inputs,
 * and finds cheaper product alternatives when overspending occurs.
 */
public class BudgetGuardianService {

    private final ProductDAO productDAO;

    public BudgetGuardianService() {
        this.productDAO = new ProductDAO();
    }

    public BudgetGuardianService(ProductDAO productDAO) {
        this.productDAO = productDAO;
    }

    /**
     * Data transfer object representing the real-time financial assessment of a customer's cart.
     */
    public static class BudgetReport {
        private final double budget;
        private final double subtotal;
        private final double remaining;
        private final double overspent;
        private final double percentage;
        private final boolean overBudget;
        private final boolean warningThreshold;
        private final boolean safe;

        public BudgetReport(double budget, double subtotal) {
            this.budget = Math.max(0.0, budget);
            this.subtotal = Math.max(0.0, subtotal);

            if (this.budget <= 0.0) {
                this.remaining = 0.0;
                this.overspent = this.subtotal;
                this.percentage = this.subtotal > 0 ? 100.0 : 0.0;
                this.overBudget = this.subtotal > 0;
                this.warningThreshold = false;
                this.safe = this.subtotal == 0;
            } else {
                if (this.subtotal > this.budget) {
                    this.overBudget = true;
                    this.warningThreshold = false;
                    this.safe = false;
                    this.remaining = 0.0;
                    this.overspent = this.subtotal - this.budget;
                    this.percentage = (this.subtotal / this.budget) * 100.0;
                } else {
                    this.overBudget = false;
                    this.overspent = 0.0;
                    this.remaining = this.budget - this.subtotal;
                    this.percentage = (this.subtotal / this.budget) * 100.0;
                    this.warningThreshold = this.percentage >= 80.0;
                    this.safe = !this.warningThreshold;
                }
            }
        }

        public double getBudget() {
            return budget;
        }

        public double getSubtotal() {
            return subtotal;
        }

        public double getRemaining() {
            return remaining;
        }

        public double getOverspent() {
            return overspent;
        }

        public double getPercentage() {
            return percentage;
        }

        public boolean isOverBudget() {
            return overBudget;
        }

        public boolean isWarningThreshold() {
            return warningThreshold;
        }

        public boolean isSafe() {
            return safe;
        }

        public String getStatusTitle() {
            if (budget <= 0) {
                return "⚪ No Budget Set";
            }
            if (overBudget) {
                return "🚨 Over Budget";
            }
            if (warningThreshold) {
                return "⚠️ Approaching Limit";
            }
            return "🟢 Within Budget";
        }

        public String getStatusMessage() {
            if (budget <= 0) {
                return "No shopping budget set. Click 'Update Budget' to enter an amount in ₹ and activate Budget Guardian.";
            }
            if (overBudget) {
                return "🚨 Overspending Alert: Your cart subtotal (" + UITheme.formatRupees(subtotal) +
                       ") exceeds your budget (" + UITheme.formatRupees(budget) +
                       ") by " + UITheme.formatRupees(overspent) + "! Consider the cheaper alternatives below.";
            }
            if (warningThreshold) {
                return "⚠️ Budget Warning: You have used " + String.format("%.1f", percentage) +
                       "% of your budget! Only " + UITheme.formatRupees(remaining) + " remaining.";
            }
            return "🟢 Safe Spending: You have used " + String.format("%.1f", percentage) +
                   "% of your budget (" + UITheme.formatRupees(remaining) + " remaining).";
        }

        public Color getStatusColor() {
            if (budget <= 0) {
                return UITheme.TEXT_MUTED;
            }
            if (overBudget) {
                return UITheme.STOCK_OUT; // Red
            }
            if (warningThreshold) {
                return UITheme.STOCK_LOW; // Amber
            }
            return UITheme.STOCK_IN;     // Green
        }

        public Color getStatusBgColor() {
            if (budget <= 0) {
                return UITheme.BG_LIGHT;
            }
            if (overBudget) {
                return UITheme.STOCK_OUT_BG; // Soft Red
            }
            if (warningThreshold) {
                return UITheme.STOCK_LOW_BG; // Soft Amber
            }
            return UITheme.STOCK_IN_BG;     // Soft Green
        }
    }

    /**
     * DTO representing a suggested cheaper product alternative.
     */
    public static class AlternativeSuggestion {
        private final CartItem originalCartItem;
        private final Product alternativeProduct;
        private final double savings;

        public AlternativeSuggestion(CartItem originalCartItem, Product alternativeProduct) {
            this.originalCartItem = originalCartItem;
            this.alternativeProduct = alternativeProduct;
            this.savings = Math.max(0.0, originalCartItem.getProduct().getEffectivePrice() - alternativeProduct.getEffectivePrice());
        }

        public CartItem getOriginalCartItem() {
            return originalCartItem;
        }

        public Product getAlternativeProduct() {
            return alternativeProduct;
        }

        public double getSavings() {
            return savings;
        }

        public String getFormattedSavings() {
            return UITheme.formatRupees(savings);
        }
    }

    /**
     * DTO for user budget input validation result.
     */
    public static class ValidationResult {
        private final boolean valid;
        private final String message;
        private final double amount;

        public ValidationResult(boolean valid, String message, double amount) {
            this.valid = valid;
            this.message = message;
            this.amount = amount;
        }

        public boolean isValid() {
            return valid;
        }

        public String getMessage() {
            return message;
        }

        public double getAmount() {
            return amount;
        }
    }

    /**
     * Validates raw user input for budget updates.
     */
    public ValidationResult validateBudgetInput(String input) {
        if (input == null || input.trim().isEmpty()) {
            return new ValidationResult(false, "Budget cannot be empty. Please enter an amount in ₹ (e.g., 200.00).", 0.0);
        }

        String cleaned = input.trim().replace("₹", "").replace(",", "").trim();

        try {
            double parsed = Double.parseDouble(cleaned);
            if (parsed < 0) {
                return new ValidationResult(false, "Budget cannot be negative. Please enter an amount greater than or equal to ₹0.", 0.0);
            }
            if (parsed == 0) {
                return new ValidationResult(true, "A budget of ₹0.00 will mark any non-empty cart as over budget.", 0.0);
            }
            return new ValidationResult(true, "Budget is valid.", parsed);
        } catch (NumberFormatException e) {
            return new ValidationResult(false, "Invalid format. Please enter a valid numerical amount (e.g., 250.00).", 0.0);
        }
    }

    /**
     * Generates a BudgetReport given the total budget and cart subtotal.
     */
    public BudgetReport generateReport(double budget, double subtotal) {
        return new BudgetReport(budget, subtotal);
    }

    /**
     * Finds cheaper in-stock alternatives from MySQL for products currently in the cart.
     * Prioritizes the most expensive items in the cart to provide the highest potential savings.
     */
    public List<AlternativeSuggestion> findSuggestions(List<CartItem> cartItems, int maxTotalSuggestions) {
        if (cartItems == null || cartItems.isEmpty()) {
            return Collections.emptyList();
        }

        // 1. Sort cart items by effective unit price descending (highest cost first)
        List<CartItem> sortedItems = new ArrayList<>(cartItems);
        sortedItems.sort((a, b) -> Double.compare(b.getProduct().getEffectivePrice(), a.getProduct().getEffectivePrice()));

        // Keep track of products already in the cart and already suggested to avoid duplicates
        Set<Integer> existingProductIds = new HashSet<>();
        for (CartItem ci : cartItems) {
            existingProductIds.add(ci.getProduct().getId());
        }

        List<AlternativeSuggestion> suggestions = new ArrayList<>();

        for (CartItem item : sortedItems) {
            try {
                // Fetch up to 2 cheaper alternatives per product
                List<Product> cheaperProducts = productDAO.findCheaperAlternatives(item.getProduct(), 2);

                for (Product alt : cheaperProducts) {
                    if (!existingProductIds.contains(alt.getId())) {
                        suggestions.add(new AlternativeSuggestion(item, alt));
                        existingProductIds.add(alt.getId());

                        if (suggestions.size() >= maxTotalSuggestions) {
                            return suggestions;
                        }
                    }
                }
            } catch (SQLException e) {
                System.err.println("Notice: Could not load alternatives for " + item.getProduct().getName() + ": " + e.getMessage());
            }
        }

        return suggestions;
    }
}
