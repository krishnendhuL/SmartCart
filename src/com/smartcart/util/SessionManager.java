
package com.smartcart.util;

/**
 * Stores information about the currently logged-in SmartCart user.
 */
public class SessionManager {

    private static int currentUserId = -1;
    private static String currentUserName = "";
    private static String currentUserEmail = "";
    private static String currentUserRole = "";
    private static double currentUserBudget = 0.0;

    public static int getCurrentUserId() {
        return currentUserId;
    }

    public static void setCurrentUserId(int userId) {
        currentUserId = userId;
    }

    public static String getCurrentUserName() {
        return currentUserName;
    }

    public static void setCurrentUserName(String name) {
        currentUserName = name;
    }

    public static String getCurrentUserEmail() {
        return currentUserEmail;
    }

    public static void setCurrentUserEmail(String email) {
        currentUserEmail = email;
    }

    public static String getCurrentUserRole() {
        return currentUserRole;
    }

    public static void setCurrentUserRole(String role) {
        currentUserRole = role;
    }

    public static double getCurrentUserBudget() {
        return currentUserBudget;
    }

    public static void setCurrentUserBudget(double budget) {
        currentUserBudget = budget;
    }

    /**
     * Stores all details after a successful login.
     */
    public static void setCurrentUser(
            int userId,
            String name,
            String email,
            String role,
            double budget) {

        currentUserId = userId;
        currentUserName = name;
        currentUserEmail = email;
        currentUserRole = role;
        currentUserBudget = budget;
    }

    /**
     * Clears the current session when the user logs out.
     */
    public static void clearSession() {
        currentUserId = -1;
        currentUserName = "";
        currentUserEmail = "";
        currentUserRole = "";
        currentUserBudget = 0.0;
    }
}
