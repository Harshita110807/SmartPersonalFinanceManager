package com.spfm.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Input validation and parsing helpers for user data, amounts, dates, and categories.
 */
public final class ValidationUtil {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern USERNAME_PATTERN =
            Pattern.compile("^[a-zA-Z0-9_.-]{3,30}$");

    private ValidationUtil() {
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static boolean isValidUsername(String username) {
        return username != null && USERNAME_PATTERN.matcher(username.trim()).matches();
    }

    public static boolean isStrongPassword(String password) {
        return password != null && password.length() >= 6;
    }

    public static Optional<BigDecimal> parsePositiveAmount(String input) {
        return parseAmount(input).filter(val -> val.compareTo(BigDecimal.ZERO) > 0);
    }

    public static Optional<BigDecimal> parseNonNegativeAmount(String input) {
        return parseAmount(input).filter(val -> val.compareTo(BigDecimal.ZERO) >= 0);
    }

    public static Optional<BigDecimal> parseAmount(String input) {
        if (input == null || input.isBlank()) {
            return Optional.empty();
        }
        try {
            BigDecimal amount = new BigDecimal(input.trim().replace(",", ""));
            return Optional.of(amount.setScale(2, RoundingMode.HALF_UP));
        } catch (NumberFormatException | ArithmeticException e) {
            return Optional.empty();
        }
    }

    public static Optional<LocalDate> parseDate(String input) {
        if (input == null || input.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalDate.parse(input.trim()));
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }

    public static Optional<YearMonth> parseMonthYear(String input) {
        if (input == null || input.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(YearMonth.parse(input.trim()));
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }

    /**
     * Normalizes a category name (trimmed, collapsed spaces, Title Case) for consistent grouping.
     */
    public static String normalizeCategory(String category) {
        if (category == null || category.isBlank()) {
            return "Uncategorized";
        }
        String[] parts = category.trim().replaceAll("\\s+", " ").split(" ");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            if (part.isEmpty()) {
                continue;
            }
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                sb.append(part.substring(1).toLowerCase());
            }
        }
        return sb.toString();
    }
}
