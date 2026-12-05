package com.spfm.service;

import com.spfm.dao.UserDAO;
import com.spfm.model.User;
import com.spfm.util.PasswordUtil;
import com.spfm.util.ValidationUtil;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Module 1: User Authentication and Profile Management Service.
 */
public class AuthService {

    private final UserDAO userDAO;

    public AuthService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public User register(String username, String email, String fullName, String plainPassword,
                         String currency, BigDecimal monthlyIncomeTarget) {
        if (!ValidationUtil.isValidUsername(username)) {
            throw new IllegalArgumentException(
                    "Username must be 3-30 characters (letters, numbers, _, ., -).");
        }
        if (!ValidationUtil.isValidEmail(email)) {
            throw new IllegalArgumentException("Please provide a valid email address.");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        if (!ValidationUtil.isStrongPassword(plainPassword)) {
            throw new IllegalArgumentException("Password must be at least 6 characters long.");
        }
        if (userDAO.findByUsername(username).isPresent()) {
            throw new IllegalArgumentException("Username is already taken.");
        }
        if (userDAO.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }

        String hash = PasswordUtil.hashPassword(plainPassword);
        String resolvedCurrency = (currency == null || currency.isBlank()) ? "INR" : currency.trim().toUpperCase();
        BigDecimal target = (monthlyIncomeTarget != null && monthlyIncomeTarget.compareTo(BigDecimal.ZERO) >= 0)
                ? monthlyIncomeTarget
                : BigDecimal.ZERO;

        User user = new User(username.trim(), email.trim(), fullName.trim(), hash, resolvedCurrency, target);
        return userDAO.create(user);
    }

    public User login(String usernameOrEmail, String plainPassword) {
        if (usernameOrEmail == null || usernameOrEmail.isBlank() || plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Username/email and password are required.");
        }

        Optional<User> userOpt = userDAO.findByUsernameOrEmail(usernameOrEmail);
        if (userOpt.isEmpty() || !PasswordUtil.verifyPassword(plainPassword, userOpt.get().getPasswordHash())) {
            throw new IllegalArgumentException("Invalid username/email or password.");
        }
        return userOpt.get();
    }

    public void updateProfile(User user, String fullName, String currency, BigDecimal monthlyIncomeTarget) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name cannot be blank.");
        }
        String resolvedCurrency = (currency == null || currency.isBlank())
                ? user.getCurrency()
                : currency.trim().toUpperCase();
        BigDecimal target = (monthlyIncomeTarget != null && monthlyIncomeTarget.compareTo(BigDecimal.ZERO) >= 0)
                ? monthlyIncomeTarget
                : BigDecimal.ZERO;

        boolean updated = userDAO.updateProfile(user.getId(), fullName.trim(), resolvedCurrency, target);
        if (!updated) {
            throw new IllegalStateException("Failed to update user profile in database.");
        }
        user.setFullName(fullName.trim());
        user.setCurrency(resolvedCurrency);
        user.setMonthlyIncomeTarget(target);
    }

    public void changePassword(User user, String currentPassword, String newPassword) {
        if (!PasswordUtil.verifyPassword(currentPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        if (!ValidationUtil.isStrongPassword(newPassword)) {
            throw new IllegalArgumentException("New password must be at least 6 characters long.");
        }
        String newHash = PasswordUtil.hashPassword(newPassword);
        boolean updated = userDAO.updatePasswordHash(user.getId(), newHash);
        if (!updated) {
            throw new IllegalStateException("Failed to update password in database.");
        }
        user.setPasswordHash(newHash);
    }
}
