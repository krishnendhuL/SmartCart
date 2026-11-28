package com.smartcart.util;

import java.awt.Color;
import java.awt.Font;
import java.text.DecimalFormat;
import javax.swing.BorderFactory;
import javax.swing.border.Border;

/**
 * Centralised styling constants for SmartCart's Swing GUI.
 *
 * Design System — Deep Emerald Green Edition:
 *   Primary:    Deep emerald green  (#065F46 / Color(6, 95, 70))
 *   Accent:     Bright emerald      (#059669 / Color(5, 150, 105))
 *   Background: Soft off-white      (#F9FAFB / Color(249, 250, 251))
 *   Cards:      Pure white          (#FFFFFF)
 *   Typography: System sans-serif, slate text colours
 *
 * All currency values are formatted in Indian Rupees (₹) via formatRupees().
 */
public class UITheme {

    // -------------------------------------------------------------------------
    // Currency Formatting (Indian Rupee ₹)
    // -------------------------------------------------------------------------
    public static final String CURRENCY_SYMBOL = "₹";
    private static final DecimalFormat RUPEE_FORMAT = new DecimalFormat("₹#,##0.00");

    public static String formatRupees(double amount) {
        return RUPEE_FORMAT.format(amount);
    }

    // -------------------------------------------------------------------------
    // Primary & Accent Colors — Emerald Green Design System
    // -------------------------------------------------------------------------
    /** Deep emerald green — used for the main navigation header bar. */
    public static final Color PRIMARY_NAV   = new Color(6, 95, 70);         // Emerald-800
    /** Bright emerald — used for primary action buttons and accents. */
    public static final Color ACCENT_GREEN  = new Color(5, 150, 105);       // Emerald-600
    /** Darker emerald — used for hover states on primary buttons. */
    public static final Color ACCENT_GREEN_DARK = new Color(4, 120, 87);    // Emerald-700
    /** Royal blue — kept for the cart button to visually distinguish it from wishlist. */
    public static final Color ACCENT_BLUE  = new Color(37, 99, 235);        // Blue-600
    // Alias so existing code referencing ACCENT_BLUE still compiles
    public static final Color ACCENT_BLUE_HOVER = new Color(29, 78, 216);   // Blue-700

    // -------------------------------------------------------------------------
    // Background Colors
    // -------------------------------------------------------------------------
    /** Soft off-white page background (replaces Slate-50). */
    public static final Color BG_LIGHT  = new Color(249, 250, 251);         // Gray-50
    public static final Color CARD_BG   = Color.WHITE;
    public static final Color INPUT_BG  = Color.WHITE;

    // -------------------------------------------------------------------------
    // Text Colors
    // -------------------------------------------------------------------------
    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);         // Slate-900
    public static final Color TEXT_MUTED   = new Color(100, 116, 139);      // Slate-500
    public static final Color TEXT_LIGHT   = new Color(226, 232, 240);      // Slate-200

    // -------------------------------------------------------------------------
    // Stock & Badge Colors
    // -------------------------------------------------------------------------
    public static final Color STOCK_IN     = new Color(22, 163, 74);        // Emerald-600
    public static final Color STOCK_IN_BG  = new Color(240, 253, 244);      // Emerald-50
    public static final Color STOCK_LOW    = new Color(217, 119, 6);        // Amber-600
    public static final Color STOCK_LOW_BG = new Color(254, 243, 199);      // Amber-50
    public static final Color STOCK_OUT    = new Color(220, 38, 38);        // Red-600
    public static final Color STOCK_OUT_BG = new Color(254, 226, 226);      // Red-50

    public static final Color CATEGORY_PILL_BG   = new Color(209, 250, 229); // Emerald-100
    public static final Color CATEGORY_PILL_TEXT  = new Color(6, 78, 59);    // Emerald-900
    public static final Color DISCOUNT_BG          = new Color(254, 226, 226); // Red-100
    public static final Color DISCOUNT_TEXT        = new Color(185, 28, 28);   // Red-700

    // -------------------------------------------------------------------------
    // Borders
    // -------------------------------------------------------------------------
    public static final Color  BORDER_COLOR = new Color(229, 231, 235);      // Gray-200
    public static final Border CARD_BORDER  = BorderFactory.createCompoundBorder(
        BorderFactory.createLineBorder(BORDER_COLOR, 1, true),
        BorderFactory.createEmptyBorder(14, 16, 14, 16)
    );
    public static final Border INPUT_BORDER = BorderFactory.createCompoundBorder(
        BorderFactory.createLineBorder(BORDER_COLOR, 1),
        BorderFactory.createEmptyBorder(6, 10, 6, 10)
    );

    // -------------------------------------------------------------------------
    // Standard Fonts — System Sans-Serif for cross-platform consistency
    // -------------------------------------------------------------------------
    public static final Font FONT_HEADER_TITLE  = new Font(Font.SANS_SERIF, Font.BOLD,  18);
    public static final Font FONT_HEADER_SUB    = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    public static final Font FONT_CARD_TITLE    = new Font(Font.SANS_SERIF, Font.BOLD,  14);
    public static final Font FONT_CARD_DESC     = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    public static final Font FONT_PRICE         = new Font(Font.SANS_SERIF, Font.BOLD,  16);
    public static final Font FONT_ORIGINAL_PRICE= new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    public static final Font FONT_BADGE         = new Font(Font.SANS_SERIF, Font.BOLD,  11);
    public static final Font FONT_BUTTON        = new Font(Font.SANS_SERIF, Font.BOLD,  12);
}
