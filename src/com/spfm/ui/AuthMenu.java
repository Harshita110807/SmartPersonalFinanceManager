package com.spfm.ui;

import com.spfm.model.User;
import com.spfm.service.AuthService;
import com.spfm.util.ConsoleUtil;

import java.math.BigDecimal;

/**
 * Console UI for Module 1: Authentication, Registration, and Profile Settings.
 */
public class AuthMenu {

    private final AuthService authService;

    public AuthMenu(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Displays the welcome login/register menu until a user signs in or exits.
     */
    public User showWelcomeMenu() {
        while (true) {
            ConsoleUtil.printHeader("SMART PERSONAL FINANCE MANAGER");
            System.out.println("  1. Login");
            System.out.println("  2. Register New Account");
            System.out.println("  0. Exit");

            int choice = ConsoleUtil.readInt("\nChoose an option: ", 0, 2);
            switch (choice) {
                case 1 -> {
                    User loggedIn = handleLogin();
                    if (loggedIn != null) {
                        return loggedIn;
                    }
                }
                case 2 -> {
                    User registered = handleRegister();
                    if (registered != null) {
                        return registered;
                    }
                }
                case 0 -> {
                    return null;
                }
                default -> ConsoleUtil.printError("Invalid choice.");
            }
        }
    }

    /**
     * Displays profile management options for the logged-in user.
     */
    public void showProfileMenu(User user) {
        while (true) {
            ConsoleUtil.printSubHeader("USER PROFILE & SECURITY");
            System.out.println("  Username              : " + user.getUsername());
            System.out.println("  Email                 : " + user.getEmail());
            System.out.println("  Full Name             : " + user.getFullName());
            System.out.println("  Preferred Currency    : " + user.getCurrency());
            System.out.println("  Monthly Income Target : "
                    + ConsoleUtil.formatMoney(user.getMonthlyIncomeTarget(), user.getCurrency()));
            ConsoleUtil.printDivider();
            System.out.println("  1. Update Profile Details");
            System.out.println("  2. Change Password");
            System.out.println("  0. Back to Dashboard");

            int choice = ConsoleUtil.readInt("\nChoose an option: ", 0, 2);
            switch (choice) {
                case 1 -> handleUpdateProfile(user);
                case 2 -> handleChangePassword(user);
                case 0 -> {
                    return;
                }
                default -> ConsoleUtil.printError("Invalid choice.");
            }
        }
    }

    private User handleLogin() {
        ConsoleUtil.printSubHeader("LOGIN");
        String identifier = ConsoleUtil.readNonEmpty("Username or Email: ");
        String password = ConsoleUtil.readPassword("Password: ");
        try {
            User user = authService.login(identifier, password);
            ConsoleUtil.printSuccess("Welcome back, " + user.getFullName() + "!");
            return user;
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
            return null;
        }
    }

    private User handleRegister() {
        ConsoleUtil.printSubHeader("REGISTER NEW USER");
        String username = ConsoleUtil.readNonEmpty("Username (3-30 chars): ");
        String email = ConsoleUtil.readNonEmpty("Email: ");
        String fullName = ConsoleUtil.readNonEmpty("Full Name: ");
        String password = ConsoleUtil.readPassword("Password (min 6 chars): ");
        String confirm = ConsoleUtil.readPassword("Confirm Password: ");

        if (!password.equals(confirm)) {
            ConsoleUtil.printError("Passwords do not match.");
            return null;
        }

        String currency = ConsoleUtil.readOptional("Currency code [Enter for INR]: ", "INR");
        BigDecimal target = ConsoleUtil.readNonNegativeAmount("Monthly Income Target (0 if none): ");

        try {
            User created = authService.register(username, email, fullName, password, currency, target);
            ConsoleUtil.printSuccess("Registration successful! Signed in as " + created.getUsername() + ".");
            return created;
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
            return null;
        }
    }

    private void handleUpdateProfile(User user) {
        String fullName = ConsoleUtil.readOptional(
                "Full Name [" + user.getFullName() + "]: ", user.getFullName());
        String currency = ConsoleUtil.readOptional(
                "Currency [" + user.getCurrency() + "]: ", user.getCurrency());
        BigDecimal target = ConsoleUtil.readNonNegativeAmount("New Monthly Income Target: ");

        try {
            authService.updateProfile(user, fullName, currency, target);
            ConsoleUtil.printSuccess("Profile updated.");
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }

    private void handleChangePassword(User user) {
        String current = ConsoleUtil.readPassword("Current Password: ");
        String next = ConsoleUtil.readPassword("New Password (min 6 chars): ");
        String confirm = ConsoleUtil.readPassword("Confirm New Password: ");
        if (!next.equals(confirm)) {
            ConsoleUtil.printError("New passwords do not match.");
            return;
        }
        try {
            authService.changePassword(user, current, next);
            ConsoleUtil.printSuccess("Password changed successfully.");
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }
}
