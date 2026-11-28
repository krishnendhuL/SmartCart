
package com.smartcart.dao;

import com.smartcart.config.DatabaseConnection;
import com.smartcart.util.SessionManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Data Access Object for user authentication and budget operations.
 */
public class UserDAO {

    /**
     * Checks login credentials against the users table.
     *
     * @return true if login is successful, false otherwise.
     */
    public boolean login(String email, String password) throws SQLException {

        String sql = "SELECT id, full_name, email, password, role, monthly_budget "
                   + "FROM users WHERE email = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email.trim());

            try (ResultSet rs = stmt.executeQuery()) {

                if (rs.next()) {

                    String storedPassword = rs.getString("password");

                    // Matches the current plain-text demo passwords.
                    if (storedPassword != null && storedPassword.equals(password)) {

                        SessionManager.setCurrentUser(
                            rs.getInt("id"),
                            rs.getString("full_name"),
                            rs.getString("email"),
                            rs.getString("role"),
                            rs.getDouble("monthly_budget")
                        );

                        return true;
                    }
                }
            }
        }

        return false;
    }

    /**
     * Retrieves the monthly budget for a specific user.
     */
    public double getUserBudget(int userId) throws SQLException {

        String sql = "SELECT monthly_budget FROM users WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("monthly_budget");
                }
            }
        }

        return 0.0;
    }

    /**
     * Updates the user's monthly budget.
     */
    public void updateUserBudget(int userId, double newBudget) throws SQLException {

        String sql = "UPDATE users SET monthly_budget = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setDouble(1, newBudget);
            stmt.setInt(2, userId);
            stmt.executeUpdate();
        }
    }
}
