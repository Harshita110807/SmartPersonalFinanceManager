package com.spfm.util;

import java.io.Console;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Locale;
import java.util.Optional;
import java.util.Scanner;

/**
 * Console I/O and formatting helper for clean interactive menus and prompts.
 */
public final class ConsoleUtil {

    private static final Scanner SCANNER = new Scanner(System.in);
    private static final String LINE = "================================================================================";
    private static final String SUB_LINE = "--------------------------------------------------------------------------------";

    private ConsoleUtil() {
    }

    public static void printHeader(String title) {
        System.out.println();
        System.out.println(LINE);
        System.out.println("  " + title);
        System.out.println(LINE);
    }

    public static void printSubHeader(String title) {
        System.out.println();
        System.out.println(SUB_LINE);
        System.out.println("  " + title);
        System.out.println(SUB_LINE);
    }

    public static void printDivider() {
        System.out.println(SUB_LINE);
    }

    public static void printSuccess(String message) {
        System.out.println("[OK] " + message);
    }

    public static void printError(String message) {
        System.out.println("[ERROR] " + message);
    }

    public static void printWarning(String message) {
        System.out.println("[ALERT] " + message);
    }

    public static void printInfo(String message) {
        System.out.println("[INFO] " + message);
    }

    public static String readLine(String prompt) {
        System.out.print(prompt);
        if (!SCANNER.hasNextLine()) {
            return "";
        }
        return SCANNER.nextLine().trim();
    }

    public static String readNonEmpty(String prompt) {
        while (true) {
            String input = readLine(prompt);
            if (!input.isEmpty()) {
                return input;
            }
            printError("Input cannot be empty. Please try again.");
        }
    }

    public static String readOptional(String prompt, String defaultValue) {
        String input = readLine(prompt);
        return input.isEmpty() ? defaultValue : input;
    }

    public static String readPassword(String prompt) {
        Console console = System.console();
        if (console != null) {
            char[] chars = console.readPassword("%s", prompt);
            return chars == null ? "" : new String(chars);
        }
        return readLine(prompt);
    }

    public static int readInt(String prompt, int min, int max) {
        while (true) {
            String raw = readLine(prompt);
            try {
                int val = Integer.parseInt(raw);
                if (val >= min && val <= max) {
                    return val;
                }
            } catch (NumberFormatException ignored) {
            }
            printError("Please enter a valid number between " + min + " and " + max + ".");
        }
    }

    public static BigDecimal readPositiveAmount(String prompt) {
        while (true) {
            String raw = readLine(prompt);
            Optional<BigDecimal> parsed = ValidationUtil.parsePositiveAmount(raw);
            if (parsed.isPresent()) {
                return parsed.get();
            }
            printError("Please enter a valid positive amount (e.g., 1250.50).");
        }
    }

    public static BigDecimal readNonNegativeAmount(String prompt) {
        while (true) {
            String raw = readLine(prompt);
            Optional<BigDecimal> parsed = ValidationUtil.parseNonNegativeAmount(raw);
            if (parsed.isPresent()) {
                return parsed.get();
            }
            printError("Please enter a valid amount >= 0 (e.g., 0 or 500.00).");
        }
    }

    public static LocalDate readDate(String prompt, LocalDate defaultDate) {
        while (true) {
            String raw = readLine(prompt + " [YYYY-MM-DD, Enter for " + defaultDate + "]: ");
            if (raw.isEmpty()) {
                return defaultDate;
            }
            Optional<LocalDate> parsed = ValidationUtil.parseDate(raw);
            if (parsed.isPresent()) {
                return parsed.get();
            }
            printError("Invalid date format. Expected YYYY-MM-DD (e.g., 2026-12-05).");
        }
    }

    public static YearMonth readMonthYear(String prompt, YearMonth defaultYm) {
        while (true) {
            String raw = readLine(prompt + " [YYYY-MM, Enter for " + defaultYm + "]: ");
            if (raw.isEmpty()) {
                return defaultYm;
            }
            Optional<YearMonth> parsed = ValidationUtil.parseMonthYear(raw);
            if (parsed.isPresent()) {
                return parsed.get();
            }
            printError("Invalid month format. Expected YYYY-MM (e.g., 2026-12).");
        }
    }

    public static String formatMoney(BigDecimal amount, String currency) {
        BigDecimal safe = (amount != null) ? amount : BigDecimal.ZERO;
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        String code = (currency != null && !currency.isBlank()) ? currency.toUpperCase() : "INR";
        return code + " " + nf.format(safe);
    }

    public static String progressBar(double percentage, int width) {
        double clamped = Math.max(0.0, Math.min(100.0, percentage));
        int filled = (int) Math.round((clamped / 100.0) * width);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < width; i++) {
            sb.append(i < filled ? '#' : '-');
        }
        sb.append("] ").append(String.format(Locale.US, "%.1f%%", percentage));
        return sb.toString();
    }

    public static String truncate(String text, int maxLen) {
        if (text == null) {
            return "";
        }
        if (text.length() <= maxLen) {
            return text;
        }
        if (maxLen <= 3) {
            return text.substring(0, maxLen);
        }
        return text.substring(0, maxLen - 3) + "...";
    }

    public static void pause() {
        readLine("\nPress Enter to continue...");
    }
}
