
package com.smartcart;

import com.smartcart.config.DatabaseConnection;
import com.smartcart.view.LoginFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {

    public static void main(String[] args) {

        // macOS application settings
        System.setProperty("apple.laf.useScreenMenuBar", "true");
        System.setProperty("apple.awt.application.name", "SmartCart");

        // Set native macOS appearance
        try {
            UIManager.setLookAndFeel(
                    UIManager.getSystemLookAndFeelClassName()
            );

            UIManager.put(
                    "ProgressBarUI",
                    "javax.swing.plaf.basic.BasicProgressBarUI"
            );

        } catch (Exception e) {
            System.err.println(
                    "Could not set system appearance: " + e.getMessage()
            );
        }

        // Startup information
        printStartupBanner();

        // Launch login screen
        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
        });
    }

    private static void printStartupBanner() {

        System.out.println("==============================================");
        System.out.println("             SMARTCART APPLICATION            ");
        System.out.println("==============================================");

        System.out.println(
                "Database Target : " + DatabaseConnection.getJdbcUrl()
        );

        System.out.println(
                "Database User   : " + DatabaseConnection.getUser()
        );

        if (DatabaseConnection.getPassword().isEmpty()) {
            System.out.println("DB Password     : Not configured");
        } else {
            System.out.println("DB Password     : Configured");
        }

        System.out.println("Starting login screen...");
        System.out.println("==============================================");
    }
}
