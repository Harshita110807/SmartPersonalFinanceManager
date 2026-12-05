package com.spfm.ui;

import com.spfm.model.Transaction;
import com.spfm.model.User;
import com.spfm.service.AnalyticsReportService;
import com.spfm.service.BudgetService;
import com.spfm.service.RecurringTransactionService;
import com.spfm.util.ConsoleUtil;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Main authenticated dashboard integrating all 7 functional modules.
 */
public class DashboardUI {

    private final AuthMenu authMenu;
    private final AccountMenu accountMenu;
    private final TransactionMenu transactionMenu;
    private final BudgetMenu budgetMenu;
    private final SavingsGoalMenu savingsGoalMenu;
    private final RecurringMenu recurringMenu;
    private final AnalyticsMenu analyticsMenu;
    private final AnalyticsReportService analyticsService;
    private final RecurringTransactionService recurringService;

    public DashboardUI(AuthMenu authMenu,
                       AccountMenu accountMenu,
                       TransactionMenu transactionMenu,
                       BudgetMenu budgetMenu,
                       SavingsGoalMenu savingsGoalMenu,
                       RecurringMenu recurringMenu,
                       AnalyticsMenu analyticsMenu,
                       AnalyticsReportService analyticsService,
                       RecurringTransactionService recurringService) {
        this.authMenu = authMenu;
        this.accountMenu = accountMenu;
        this.transactionMenu = transactionMenu;
        this.budgetMenu = budgetMenu;
        this.savingsGoalMenu = savingsGoalMenu;
        this.recurringMenu = recurringMenu;
        this.analyticsMenu = analyticsMenu;
        this.analyticsService = analyticsService;
        this.recurringService = recurringService;
    }

    public void startSession(User user) {
        // Automatically process any due recurring transactions on sign-in
        List<Transaction> autoProcessed = recurringService.processDueRules(user.getId(), LocalDate.now());
        if (!autoProcessed.isEmpty()) {
            ConsoleUtil.printInfo("Auto-processed " + autoProcessed.size()
                    + " due recurring transaction(s) for today.");
        }

        while (true) {
            AnalyticsReportService.MonthlySummary snapshot =
                    analyticsService.generateMonthlySummary(user.getId(), YearMonth.now());

            ConsoleUtil.printHeader("DASHBOARD - " + user.getFullName() + " (" + YearMonth.now() + ")");
            System.out.println("  Net Worth       : "
                    + ConsoleUtil.formatMoney(snapshot.netWorth(), user.getCurrency()));
            System.out.println("  Month Income    : "
                    + ConsoleUtil.formatMoney(snapshot.totalIncome(), user.getCurrency()));
            System.out.println("  Month Expense   : "
                    + ConsoleUtil.formatMoney(snapshot.totalExpense(), user.getCurrency()));
            System.out.println("  Month Savings   : "
                    + ConsoleUtil.formatMoney(snapshot.netSavings(), user.getCurrency()));

            long alertCount = snapshot.budgetStatuses().stream()
                    .filter(bs -> bs.alertLevel() != BudgetService.AlertLevel.OK)
                    .count();
            if (alertCount > 0) {
                ConsoleUtil.printWarning(alertCount + " budget category alert(s) active this month!");
            }

            ConsoleUtil.printDivider();
            System.out.println("  1. Accounts & Wallets");
            System.out.println("  2. Income & Expense Transactions");
            System.out.println("  3. Monthly Budgets & Alerts");
            System.out.println("  4. Savings Goals");
            System.out.println("  5. Recurring Bills & Income");
            System.out.println("  6. Financial Analytics & CSV Reports");
            System.out.println("  7. Profile & Security Settings");
            System.out.println("  0. Logout");

            int choice = ConsoleUtil.readInt("\nSelect module: ", 0, 7);
            switch (choice) {
                case 1 -> accountMenu.showMenu(user);
                case 2 -> transactionMenu.showMenu(user);
                case 3 -> budgetMenu.showMenu(user);
                case 4 -> savingsGoalMenu.showMenu(user);
                case 5 -> recurringMenu.showMenu(user);
                case 6 -> analyticsMenu.showMenu(user);
                case 7 -> authMenu.showProfileMenu(user);
                case 0 -> {
                    ConsoleUtil.printInfo("Logged out successfully.");
                    return;
                }
                default -> ConsoleUtil.printError("Invalid choice.");
            }
        }
    }
}
