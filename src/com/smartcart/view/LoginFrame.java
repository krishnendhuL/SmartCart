
package com.smartcart.view;

import com.smartcart.dao.UserDAO;
import com.smartcart.util.SessionManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;

public class LoginFrame extends JFrame {

    private JTextField emailField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private JCheckBox showPassword;

    private final UserDAO userDAO = new UserDAO();

    private static final Color GREEN = new Color(12, 105, 70);
    private static final Color DARK_GREEN = new Color(5, 65, 48);
    private static final Color LIGHT_BG = new Color(245, 248, 246);
    private static final Color TEXT = new Color(35, 48, 42);
    private static final Color MUTED = new Color(125, 140, 132);

    public LoginFrame() {

        setTitle("SmartCart | Sign In");
        setSize(1000, 650);
        setMinimumSize(new Dimension(850, 580));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(true);

        createLoginUI();
    }

    private void createLoginUI() {

        JPanel root = new JPanel(new GridLayout(1, 2));
        root.setBackground(LIGHT_BG);

        // LEFT BRANDING PANEL
        GradientPanel brandingPanel = new GradientPanel();
        brandingPanel.setLayout(new BoxLayout(
                brandingPanel, BoxLayout.Y_AXIS
        ));
        brandingPanel.setBorder(new EmptyBorder(65, 55, 55, 45));

        JLabel logo = new JLabel("🛒 SmartCart");
        logo.setFont(new Font("Arial", Font.BOLD, 34));
        logo.setForeground(Color.WHITE);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel badge = new JLabel("SMART SHOPPING EXPERIENCE");
        badge.setFont(new Font("Arial", Font.BOLD, 11));
        badge.setForeground(new Color(205, 240, 220));
        badge.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel headline = new JLabel(
                "<html>Shop smarter.<br>Spend better.</html>"
        );
        headline.setFont(new Font("Arial", Font.BOLD, 38));
        headline.setForeground(Color.WHITE);
        headline.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel description = new JLabel(
                "<html>Discover products, manage your budget,<br>"
                + "and make every purchase count.</html>"
        );
        description.setFont(new Font("Arial", Font.PLAIN, 15));
        description.setForeground(new Color(220, 238, 228));
        description.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel feature1 = createFeature("✓  Smart budget tracking");
        JLabel feature2 = createFeature("✓  Better product alternatives");
        JLabel feature3 = createFeature("✓  Transparent checkout");

        brandingPanel.add(logo);
        brandingPanel.add(Box.createVerticalStrut(55));
        brandingPanel.add(badge);
        brandingPanel.add(Box.createVerticalStrut(18));
        brandingPanel.add(headline);
        brandingPanel.add(Box.createVerticalStrut(20));
        brandingPanel.add(description);
        brandingPanel.add(Box.createVerticalStrut(45));
        brandingPanel.add(feature1);
        brandingPanel.add(Box.createVerticalStrut(18));
        brandingPanel.add(feature2);
        brandingPanel.add(Box.createVerticalStrut(18));
        brandingPanel.add(feature3);
        brandingPanel.add(Box.createVerticalGlue());

        JLabel leftFooter = new JLabel(
                "A smarter way to shop, every day."
        );
        leftFooter.setForeground(new Color(190, 225, 205));
        leftFooter.setFont(new Font("Arial", Font.ITALIC, 12));
        leftFooter.setAlignmentX(Component.LEFT_ALIGNMENT);

        brandingPanel.add(leftFooter);

        // RIGHT LOGIN PANEL
        JPanel rightPanel = new JPanel(new GridBagLayout());
        rightPanel.setBackground(LIGHT_BG);
        rightPanel.setBorder(new EmptyBorder(35, 35, 35, 35));

        RoundedPanel loginCard = new RoundedPanel();
        loginCard.setLayout(new BoxLayout(
                loginCard, BoxLayout.Y_AXIS
        ));
        loginCard.setBackground(Color.WHITE);
        loginCard.setBorder(new EmptyBorder(40, 38, 38, 38));
        loginCard.setPreferredSize(new Dimension(390, 480));

        JLabel welcome = new JLabel("Welcome back!");
        welcome.setFont(new Font("Arial", Font.BOLD, 29));
        welcome.setForeground(TEXT);
        welcome.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel(
                "Sign in to continue to your SmartCart account."
        );
        subtitle.setFont(new Font("Arial", Font.PLAIN, 12));
        subtitle.setForeground(MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel emailLabel = createLabel("EMAIL ADDRESS");

        emailField = new JTextField();
        styleTextField(emailField);
        JPanel emailBox = createFieldBox(emailField);

        JLabel passwordLabel = createLabel("PASSWORD");

        passwordField = new JPasswordField();
        styleTextField(passwordField);
        JPanel passwordBox = createFieldBox(passwordField);

        showPassword = new JCheckBox("Show password");
        showPassword.setFont(new Font("Arial", Font.PLAIN, 12));
        showPassword.setForeground(MUTED);
        showPassword.setBackground(Color.WHITE);
        showPassword.setFocusPainted(false);
        showPassword.setAlignmentX(Component.LEFT_ALIGNMENT);

        char defaultEcho = passwordField.getEchoChar();

        showPassword.addActionListener(e -> {
            passwordField.setEchoChar(
                    showPassword.isSelected() ? (char) 0 : defaultEcho
            );
        });

        loginButton = new JButton("Sign In  →");
        loginButton.setFont(new Font("Arial", Font.BOLD, 15));
        loginButton.setForeground(Color.WHITE);
        loginButton.setBackground(GREEN);
        loginButton.setFocusPainted(false);
        loginButton.setBorderPainted(false);
        loginButton.setContentAreaFilled(false);
        loginButton.setOpaque(false);
        loginButton.setCursor(
                new Cursor(Cursor.HAND_CURSOR)
        );
        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginButton.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 48)
        );

        loginButton.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (loginButton.isEnabled()) {
                    loginButton.setBackground(DARK_GREEN);
                }
            }

            public void mouseExited(java.awt.event.MouseEvent e) {
                loginButton.setBackground(GREEN);
            }
        });

        loginButton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override
            public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                JButton button = (JButton) c;
                g2.setColor(button.getBackground());
                g2.fillRoundRect(
                        0, 0, button.getWidth(),
                        button.getHeight(), 14, 14
                );

                g2.dispose();
                super.paint(g, c);
            }
        });

        loginButton.addActionListener(e -> handleLogin());
        passwordField.addActionListener(e -> handleLogin());

        JLabel securityNote = new JLabel(
                "Your shopping experience starts here."
        );
        securityNote.setFont(new Font("Arial", Font.PLAIN, 11));
        securityNote.setForeground(MUTED);
        securityNote.setAlignmentX(Component.CENTER_ALIGNMENT);

        loginCard.add(welcome);
        loginCard.add(Box.createVerticalStrut(9));
        loginCard.add(subtitle);
        loginCard.add(Box.createVerticalStrut(35));

        loginCard.add(emailLabel);
        loginCard.add(Box.createVerticalStrut(9));
        loginCard.add(emailBox);
        loginCard.add(Box.createVerticalStrut(23));

        loginCard.add(passwordLabel);
        loginCard.add(Box.createVerticalStrut(9));
        loginCard.add(passwordBox);
        loginCard.add(Box.createVerticalStrut(8));

        loginCard.add(showPassword);
        loginCard.add(Box.createVerticalStrut(25));

        loginCard.add(loginButton);
        loginCard.add(Box.createVerticalStrut(25));
        loginCard.add(securityNote);

        rightPanel.add(loginCard);

        root.add(brandingPanel);
        root.add(rightPanel);

        setContentPane(root);
    }

    private JLabel createFeature(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.PLAIN, 14));
        label.setForeground(Color.WHITE);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.BOLD, 11));
        label.setForeground(MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private void styleTextField(JTextField field) {
        field.setFont(new Font("Arial", Font.PLAIN, 14));
        field.setForeground(TEXT);
        field.setCaretColor(GREEN);
        field.setBorder(null);
        field.setOpaque(false);
    }

    private JPanel createFieldBox(JTextField field) {

        JPanel box = new JPanel(new BorderLayout());
        box.setBackground(Color.WHITE);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        new Color(220, 230, 224), 1
                ),
                new EmptyBorder(0, 13, 0, 13)
        ));
        box.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 46)
        );
        box.setPreferredSize(new Dimension(300, 46));
        box.setAlignmentX(Component.LEFT_ALIGNMENT);

        box.add(field, BorderLayout.CENTER);

        return box;
    }

    private void handleLogin() {

        String email = emailField.getText().trim();
        String password = new String(
                passwordField.getPassword()
        );

        if (email.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please enter both your email and password.",
                    "Missing Details",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        loginButton.setEnabled(false);
        loginButton.setText("Signing in...");

        SwingWorker<Boolean, Void> worker =
                new SwingWorker<Boolean, Void>() {

            @Override
            protected Boolean doInBackground() throws Exception {
                return userDAO.login(email, password);
            }

            @Override
            protected void done() {

                try {
                    boolean success = get();

                    if (success) {

                        JOptionPane.showMessageDialog(
                                LoginFrame.this,
                                "Welcome, "
                                + SessionManager.getCurrentUserName()
                                + "!"
                        );

                        ProductCatalogueFrame catalogue =
                                new ProductCatalogueFrame();

                        catalogue.setVisible(true);
                        dispose();

                    } else {

                        JOptionPane.showMessageDialog(
                                LoginFrame.this,
                                "Invalid email or password. Please try again.",
                                "Login Failed",
                                JOptionPane.ERROR_MESSAGE
                        );

                        passwordField.setText("");
                        passwordField.requestFocus();
                    }

                } catch (InterruptedException ex) {

                    Thread.currentThread().interrupt();
                    showDatabaseError(ex);

                } catch (ExecutionException ex) {

                    showDatabaseError(ex.getCause());

                } finally {

                    loginButton.setEnabled(true);
                    loginButton.setText("Sign In  →");
                }
            }
        };

        worker.execute();
    }

    private void showDatabaseError(Throwable error) {

        JOptionPane.showMessageDialog(
                this,
                "Unable to sign in. Please check your database connection.\n"
                + error.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE
        );
    }

    // Rounded green gradient branding panel
    private static class GradientPanel extends JPanel {

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g2.setPaint(new GradientPaint(
                    0, 0, DARK_GREEN,
                    getWidth(), getHeight(), GREEN
            ));

            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }

    // White rounded login card
    private static class RoundedPanel extends JPanel {

        RoundedPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g2.setColor(getBackground());
            g2.fillRoundRect(
                    0, 0, getWidth(), getHeight(), 25, 25
            );

            g2.dispose();
            super.paintComponent(g);
        }
    }
}
