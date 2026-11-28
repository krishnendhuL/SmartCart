package com.smartcart.view;

import com.smartcart.service.BudgetGuardianService;
import com.smartcart.service.BudgetGuardianService.BudgetReport;
import com.smartcart.service.BudgetGuardianService.ValidationResult;
import com.smartcart.util.UITheme;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicProgressBarUI;

/**
 * Visual dashboard component for the Budget Guardian feature in the shopping cart.
 * Displays total budget, cart subtotal, remaining budget, percentage used,
 * a dynamic colored progress bar, spending alert banners, and a budget edit action.
 */
public class BudgetGuardianPanel extends JPanel {

    public interface BudgetUpdateListener {
        void onBudgetUpdated(double newBudget);
    }

    private final BudgetGuardianService budgetService;
    private final BudgetUpdateListener updateListener;

    private double currentBudget;
    private double currentSubtotal;

    // UI Labels
    private JLabel statusPillLabel;
    private JLabel budgetValueLabel;
    private JLabel subtotalValueLabel;
    private JLabel remainingTitleLabel;
    private JLabel remainingValueLabel;
    private JLabel percentageValueLabel;
    private JProgressBar budgetProgressBar;
    private JPanel alertBannerPanel;
    private JLabel alertMessageLabel;

    public BudgetGuardianPanel(double initialBudget, double initialSubtotal,
                               BudgetGuardianService budgetService,
                               BudgetUpdateListener updateListener) {
        this.currentBudget = initialBudget;
        this.currentSubtotal = initialSubtotal;
        this.budgetService = budgetService;
        this.updateListener = updateListener;

        initUI();
        updateDisplay(initialBudget, initialSubtotal);
    }

    private void initUI() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.BORDER_COLOR, 1, true),
            BorderFactory.createEmptyBorder(14, 18, 14, 18)
        ));

        // 1. TOP HEADER: Title, Subtitle, and Status Pill Badge
        JPanel topHeader = new JPanel(new BorderLayout());
        topHeader.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel titleLabel = new JLabel("🛡️ Budget Guardian");
        titleLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        titleLabel.setForeground(UITheme.TEXT_PRIMARY);

        JLabel subtitleLabel = new JLabel("Personal spending protector & threshold monitoring in Indian Rupees (₹)");
        subtitleLabel.setFont(UITheme.FONT_HEADER_SUB);
        subtitleLabel.setForeground(UITheme.TEXT_MUTED);

        titleBox.add(titleLabel);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(subtitleLabel);

        topHeader.add(titleBox, BorderLayout.WEST);

        statusPillLabel = new JLabel("🟢 Within Budget");
        statusPillLabel.setFont(UITheme.FONT_BADGE);
        statusPillLabel.setOpaque(true);
        statusPillLabel.setBackground(UITheme.STOCK_IN_BG);
        statusPillLabel.setForeground(UITheme.STOCK_IN);
        statusPillLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(187, 247, 208), 1, true),
            BorderFactory.createEmptyBorder(4, 10, 4, 10)
        ));
        topHeader.add(statusPillLabel, BorderLayout.EAST);

        add(topHeader);
        add(Box.createVerticalStrut(14));

        // 2. METRIC CARDS (4 Columns)
        JPanel metricsGrid = new JPanel(new GridLayout(1, 4, 12, 0));
        metricsGrid.setOpaque(false);

        // Metric 1: Total Budget (with Edit Button)
        metricsGrid.add(createBudgetCard());

        // Metric 2: Cart Subtotal
        subtotalValueLabel = new JLabel("₹0.00");
        metricsGrid.add(createMetricCard("CART SUBTOTAL", subtotalValueLabel, UITheme.TEXT_PRIMARY, null));

        // Metric 3: Remaining / Overspent
        remainingTitleLabel = new JLabel("REMAINING BUDGET");
        remainingValueLabel = new JLabel("₹0.00");
        metricsGrid.add(createMetricCardWithTitleLabel(remainingTitleLabel, remainingValueLabel, UITheme.STOCK_IN));

        // Metric 4: Percentage Used
        percentageValueLabel = new JLabel("0.0%");
        metricsGrid.add(createMetricCard("BUDGET USED", percentageValueLabel, UITheme.TEXT_PRIMARY, null));

        add(metricsGrid);
        add(Box.createVerticalStrut(14));

        // 3. PROGRESS BAR (Guarded against macOS Aqua NegativeArraySizeException)
        budgetProgressBar = new JProgressBar(0, 100) {
            @Override
            protected void paintComponent(Graphics g) {
                // Prevent rendering if bounds are zero or negative
                if (getWidth() <= 0 || getHeight() <= 0) {
                    return;
                }
                super.paintComponent(g);
            }
        };

        // Explicitly set BasicProgressBarUI to prevent macOS AquaPainter negative dimension crashes
        // and allow reliable foreground color changes (Green, Amber, Red) on Apple Silicon
        budgetProgressBar.setUI(new BasicProgressBarUI() {
            @Override
            protected Color getSelectionBackground() {
                return Color.WHITE;
            }

            @Override
            protected Color getSelectionForeground() {
                return Color.WHITE;
            }
        });

        budgetProgressBar.setStringPainted(true);
        budgetProgressBar.setFont(UITheme.FONT_BADGE);
        budgetProgressBar.setForeground(UITheme.STOCK_IN);
        budgetProgressBar.setBackground(new Color(241, 245, 249));
        budgetProgressBar.setPreferredSize(new Dimension(650, 22));
        budgetProgressBar.setMinimumSize(new Dimension(100, 20));
        budgetProgressBar.setMaximumSize(new Dimension(2000, 24));
        budgetProgressBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        budgetProgressBar.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240), 1, true));

        add(budgetProgressBar);
        add(Box.createVerticalStrut(10));

        // 4. ALERT BANNER PANEL
        alertBannerPanel = new JPanel(new BorderLayout());
        alertBannerPanel.setOpaque(true);
        alertBannerPanel.setBackground(UITheme.STOCK_IN_BG);
        alertBannerPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(187, 247, 208), 1, true),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));

        alertMessageLabel = new JLabel("Loading budget status...");
        alertMessageLabel.setFont(UITheme.FONT_CARD_DESC);
        alertMessageLabel.setForeground(UITheme.STOCK_IN);
        alertBannerPanel.add(alertMessageLabel, BorderLayout.CENTER);

        add(alertBannerPanel);
    }

    /**
     * Card for Total Budget including the "✏️ Edit" button.
     */
    private JPanel createBudgetCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(UITheme.BG_LIGHT);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.BORDER_COLOR, 1, true),
            BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));

        JLabel title = new JLabel("TOTAL BUDGET");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        title.setForeground(UITheme.TEXT_MUTED);

        JPanel valueRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        valueRow.setOpaque(false);

        budgetValueLabel = new JLabel("₹0.00");
        budgetValueLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        budgetValueLabel.setForeground(UITheme.TEXT_PRIMARY);
        valueRow.add(budgetValueLabel);

        JButton editBtn = new JButton("✏️ Edit");
        editBtn.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
        editBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        editBtn.setToolTipText("Change your shopping budget in Indian Rupees");
        editBtn.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        editBtn.addActionListener(e -> promptBudgetUpdate());
        valueRow.add(editBtn);

        card.add(title);
        card.add(Box.createVerticalStrut(4));
        card.add(valueRow);

        return card;
    }

    private JPanel createMetricCard(String titleText, JLabel valueLabel, Color valueColor, JComponent accessory) {
        JLabel title = new JLabel(titleText);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        title.setForeground(UITheme.TEXT_MUTED);

        return createMetricCardWithTitleLabel(title, valueLabel, valueColor);
    }

    private JPanel createMetricCardWithTitleLabel(JLabel titleLabel, JLabel valueLabel, Color valueColor) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(UITheme.BG_LIGHT);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.BORDER_COLOR, 1, true),
            BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));

        titleLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        titleLabel.setForeground(UITheme.TEXT_MUTED);

        valueLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        valueLabel.setForeground(valueColor);

        card.add(titleLabel);
        card.add(Box.createVerticalStrut(4));
        card.add(valueLabel);

        return card;
    }

    /**
     * Prompts the user to update their shopping budget with comprehensive validation.
     */
    private void promptBudgetUpdate() {
        String input = JOptionPane.showInputDialog(
            this,
            "Enter your shopping budget in Indian Rupees (₹):\n(e.g., 200.00, 500, 1000)",
            String.format("%.2f", currentBudget)
        );

        if (input == null) {
            return; // User cancelled
        }

        ValidationResult result = budgetService.validateBudgetInput(input);
        if (!result.isValid()) {
            JOptionPane.showMessageDialog(
                this,
                result.getMessage(),
                "Invalid Budget Amount",
                JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        // Inform user if zero budget was set
        if (result.getAmount() == 0) {
            JOptionPane.showMessageDialog(
                this,
                result.getMessage(),
                "Zero Budget Set",
                JOptionPane.INFORMATION_MESSAGE
            );
        }

        double newBudget = result.getAmount();
        this.currentBudget = newBudget;

        if (updateListener != null) {
            updateListener.onBudgetUpdated(newBudget);
        }
    }

    /**
     * Refreshes the Budget Guardian display metrics, progress bar, and status banners.
     */
    public void updateDisplay(double budget, double subtotal) {
        this.currentBudget = budget;
        this.currentSubtotal = subtotal;

        BudgetReport report = budgetService.generateReport(budget, subtotal);

        // 1. Metric values
        budgetValueLabel.setText(UITheme.formatRupees(report.getBudget()));
        subtotalValueLabel.setText(UITheme.formatRupees(report.getSubtotal()));

        if (report.isOverBudget()) {
            remainingTitleLabel.setText("EXCEEDED BY");
            remainingValueLabel.setText(UITheme.formatRupees(report.getOverspent()));
            remainingValueLabel.setForeground(UITheme.STOCK_OUT); // Red
        } else {
            remainingTitleLabel.setText("REMAINING BUDGET");
            remainingValueLabel.setText(UITheme.formatRupees(report.getRemaining()));
            remainingValueLabel.setForeground(report.isWarningThreshold() ? UITheme.STOCK_LOW : UITheme.STOCK_IN);
        }

        percentageValueLabel.setText(String.format("%.1f%%", report.getPercentage()));
        percentageValueLabel.setForeground(report.getStatusColor());

        // 2. Status Pill Badge
        statusPillLabel.setText(report.getStatusTitle());
        statusPillLabel.setForeground(report.getStatusColor());
        statusPillLabel.setBackground(report.getStatusBgColor());
        statusPillLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(report.getStatusColor(), 1, true),
            BorderFactory.createEmptyBorder(4, 10, 4, 10)
        ));

        // 3. Progress Bar (safely clamped between 0 and 100)
        int progressVal = (int) Math.max(0, Math.min(100, Math.round(report.getPercentage())));
        budgetProgressBar.setValue(progressVal);
        budgetProgressBar.setForeground(report.getStatusColor());
        budgetProgressBar.setString(String.format("%.1f%% used", report.getPercentage()));

        // 4. Alert Banner
        alertBannerPanel.setBackground(report.getStatusBgColor());
        alertBannerPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(report.getStatusColor(), 1, true),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        alertMessageLabel.setText(report.getStatusMessage());
        alertMessageLabel.setForeground(report.getStatusColor());

        revalidate();
        repaint();
    }
}
