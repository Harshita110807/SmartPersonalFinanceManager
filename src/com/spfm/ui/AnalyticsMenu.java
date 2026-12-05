package com.spfm.ui;

import com.spfm.model.SavingsGoal;
import com.spfm.model.User;
import com.spfm.service.AnalyticsReportService;
import com.spfm.service.BudgetService;
import com.spfm.util.ConsoleUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.Locale;
import java.util.Map;

/**
 * Console UI for Module 7: Analytics, Financial Reports & CSV Exports.
 */
public class AnalyticsMenu {

    private final AnalyticsReportService analyticsService;

    public AnalyticsMenu(AnalyticsReportService analyticsService) {
        this.analyticsService = analyticsService;
    }

    public void showMenu(User user) {
        while (true) {
            ConsoleUtil.printSubHeader("FINANCIAL ANALYTICS & REPORTS");
            System.out.println("  1. View Monthly Financial Summary & Category Breakdown");
            System.out.println("  2. Export Monthly Summary Report to CSV");
            System.out.println("  3. Export All Transactions to CSV");
            System.out.println("  0. Back to Dashboard");

            int choice = ConsoleUtil.readInt("\nChoose an option: ", 0, 3);
            switch (choice) {
                case 1 -> showMonthlyReport(user);
                case 2 -> exportMonthlyCsv(user);
                case 3 -> exportTransactionsCsv(user);
                case 0 -> {
                    return;
                }
                default -> ConsoleUtil.printError("Invalid choice.");
            }
        }
    }

    private void showMonthlyReport(User user) {
        YearMonth month = ConsoleUtil.readMonthYear("Report Month", YearMonth.now());
        AnalyticsReportService.MonthlySummary summary =
                analyticsService.generateMonthlySummary(user.getId(), month);

        ConsoleUtil.printSubHeader("MONTHLY FINANCIAL REPORT: " + month);
        System.out.println("  Net Worth          : "
                + ConsoleUtil.formatMoney(summary.netWorth(), user.getCurrency()));
        System.out.println("  Total Income       : "
                + ConsoleUtil.formatMoney(summary.totalIncome(), user.getCurrency()));
        System.out.println("  Total Expense      : "
                + ConsoleUtil.formatMoney(summary.totalExpense(), user.getCurrency()));
        System.out.println("  Net Savings        : "
                + ConsoleUtil.formatMoney(summary.netSavings(), user.getCurrency()));
        System.out.printf(Locale.US, "  Savings Rate       : %.1f%%%n", summary.savingsRatePercent());

        if (user.getMonthlyIncomeTarget().compareTo(BigDecimal.ZERO) > 0) {
            double incomePct = summary.totalIncome().multiply(BigDecimal.valueOf(100))
                    .divide(user.getMonthlyIncomeTarget(), 2, RoundingMode.HALF_UP)
                    .doubleValue();
            System.out.println("  Income Target      : "
                    + ConsoleUtil.formatMoney(user.getMonthlyIncomeTarget(), user.getCurrency())
                    + " " + ConsoleUtil.progressBar(incomePct, 14));
        }

        ConsoleUtil.printDivider();
        System.out.println("  Expense Breakdown by Category:");
        if (summary.expenseByCategory().isEmpty()) {
            System.out.println("    (No expenses recorded in " + month + ")");
        } else {
            for (Map.Entry<String, BigDecimal> entry : summary.expenseByCategory().entrySet()) {
                double share = summary.totalExpense().compareTo(BigDecimal.ZERO) > 0
                        ? entry.getValue().multiply(BigDecimal.valueOf(100))
                                .divide(summary.totalExpense(), 1, RoundingMode.HALF_UP)
                                .doubleValue()
                        : 0.0;
                System.out.printf(Locale.US, "    - %-20s : %-16s (%.1f%%)%n",
                        ConsoleUtil.truncate(entry.getKey(), 20),
                        ConsoleUtil.formatMoney(entry.getValue(), user.getCurrency()),
                        share);
            }
        }

        ConsoleUtil.printDivider();
        System.out.println("  Budget Alerts (" + month + "):");
        if (summary.budgetStatuses().isEmpty()) {
            System.out.println("    (No budgets set for this month)");
        } else {
            for (BudgetService.BudgetStatus bs : summary.budgetStatuses()) {
                System.out.printf("    - %-18s : %s / %s [%s]%n",
                        ConsoleUtil.truncate(bs.budget().getCategory(), 18),
                        ConsoleUtil.formatMoney(bs.spent(), user.getCurrency()),
                        ConsoleUtil.formatMoney(bs.budget().getLimitAmount(), user.getCurrency()),
                        bs.alertLevel().name());
            }
        }

        ConsoleUtil.printDivider();
        System.out.println("  Savings Goals Snapshot:");
        if (summary.savingsGoals().isEmpty()) {
            System.out.println("    (No savings goals)");
        } else {
            for (SavingsGoal g : summary.savingsGoals()) {
                double pct = g.getTargetAmount().compareTo(BigDecimal.ZERO) > 0
                        ? g.getCurrentAmount().multiply(BigDecimal.valueOf(100))
                                .divide(g.getTargetAmount(), 1, RoundingMode.HALF_UP)
                                .doubleValue()
                        : 0.0;
                System.out.println("    - " + g.getGoalName() + " [" + g.getStatus().name() + "] "
                        + ConsoleUtil.progressBar(pct, 12));
            }
        }
    }

    private void exportMonthlyCsv(User user) {
        YearMonth month = ConsoleUtil.readMonthYear("Month to Export", YearMonth.now());
        try {
            Path path = analyticsService.exportMonthlyReportCsv(user, month);
            ConsoleUtil.printSuccess("Monthly summary exported to: " + path.toAbsolutePath());
        } catch (Exception e) {
            ConsoleUtil.printError("Export failed: " + e.getMessage());
        }
    }

    private void exportTransactionsCsv(User user) {
        try {
            Path path = analyticsService.exportTransactionsCsv(user.getId(), null, null, null, null);
            ConsoleUtil.printSuccess("Transactions exported to: " + path.toAbsolutePath());
        } catch (Exception e) {
            ConsoleUtil.printError("Export failed: " + e.getMessage());
        }
    }
}
