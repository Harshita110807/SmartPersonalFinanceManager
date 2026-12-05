package com.spfm.ui;

import com.spfm.model.User;
import com.spfm.service.BudgetService;
import com.spfm.util.ConsoleUtil;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

/**
 * Console UI for Module 4: Monthly Category Budgets & Overspend Alerts.
 */
public class BudgetMenu {

    private final BudgetService budgetService;

    public BudgetMenu(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    public void showMenu(User user) {
        while (true) {
            ConsoleUtil.printSubHeader("MONTHLY BUDGETS & ALERTS");
            System.out.println("  1. View Monthly Budget Status");
            System.out.println("  2. Set / Update Category Budget");
            System.out.println("  3. Delete Category Budget");
            System.out.println("  0. Back to Dashboard");

            int choice = ConsoleUtil.readInt("\nChoose an option: ", 0, 3);
            switch (choice) {
                case 1 -> viewBudgets(user);
                case 2 -> setBudget(user);
                case 3 -> deleteBudget(user);
                case 0 -> {
                    return;
                }
                default -> ConsoleUtil.printError("Invalid choice.");
            }
        }
    }

    private void viewBudgets(User user) {
        YearMonth month = ConsoleUtil.readMonthYear("Select Month", YearMonth.now());
        List<BudgetService.BudgetStatus> statuses = budgetService.getBudgetStatuses(user.getId(), month);
        if (statuses.isEmpty()) {
            ConsoleUtil.printInfo("No budgets configured for " + month + ".");
            return;
        }

        System.out.println();
        System.out.printf("%-4s %-18s %-14s %-14s %-14s %-10s %s%n",
                "#", "Category", "Limit", "Spent", "Remaining", "Status", "Progress");
        ConsoleUtil.printDivider();
        for (int i = 0; i < statuses.size(); i++) {
            BudgetService.BudgetStatus bs = statuses.get(i);
            System.out.printf("%-4d %-18s %-14s %-14s %-14s %-10s %s%n",
                    i + 1,
                    ConsoleUtil.truncate(bs.budget().getCategory(), 18),
                    ConsoleUtil.formatMoney(bs.budget().getLimitAmount(), user.getCurrency()),
                    ConsoleUtil.formatMoney(bs.spent(), user.getCurrency()),
                    ConsoleUtil.formatMoney(bs.remaining(), user.getCurrency()),
                    bs.alertLevel().name(),
                    ConsoleUtil.progressBar(bs.utilizationPercent(), 16));
        }
    }

    private void setBudget(User user) {
        String category = ConsoleUtil.readNonEmpty("Category (e.g., Groceries, Dining, Rent): ");
        YearMonth month = ConsoleUtil.readMonthYear("Month", YearMonth.now());
        BigDecimal limit = ConsoleUtil.readPositiveAmount("Monthly Spending Limit: ");
        int threshold = ConsoleUtil.readInt("Alert Threshold % (e.g., 80): ", 1, 100);

        try {
            budgetService.setMonthlyBudget(user.getId(), category, month, limit, threshold);
            ConsoleUtil.printSuccess("Budget saved for " + category + " (" + month + ").");
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }

    private void deleteBudget(User user) {
        YearMonth month = ConsoleUtil.readMonthYear("Month", YearMonth.now());
        List<BudgetService.BudgetStatus> statuses = budgetService.getBudgetStatuses(user.getId(), month);
        if (statuses.isEmpty()) {
            ConsoleUtil.printInfo("No budgets found for " + month + ".");
            return;
        }
        for (int i = 0; i < statuses.size(); i++) {
            BudgetService.BudgetStatus bs = statuses.get(i);
            System.out.printf("  %d. %s (Limit: %s)%n",
                    i + 1,
                    bs.budget().getCategory(),
                    ConsoleUtil.formatMoney(bs.budget().getLimitAmount(), user.getCurrency()));
        }
        int idx = ConsoleUtil.readInt("Select budget # to delete (0 to cancel): ", 0, statuses.size());
        if (idx == 0) {
            return;
        }
        try {
            budgetService.deleteBudget(statuses.get(idx - 1).budget().getId(), user.getId());
            ConsoleUtil.printSuccess("Budget deleted.");
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }
}
