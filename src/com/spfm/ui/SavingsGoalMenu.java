package com.spfm.ui;

import com.spfm.model.Account;
import com.spfm.model.SavingsGoal;
import com.spfm.model.User;
import com.spfm.service.AccountService;
import com.spfm.service.SavingsGoalService;
import com.spfm.util.ConsoleUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * Console UI for Module 5: Savings Goals & Progress Tracking.
 */
public class SavingsGoalMenu {

    private final SavingsGoalService savingsGoalService;
    private final AccountService accountService;

    public SavingsGoalMenu(SavingsGoalService savingsGoalService, AccountService accountService) {
        this.savingsGoalService = savingsGoalService;
        this.accountService = accountService;
    }

    public void showMenu(User user) {
        while (true) {
            ConsoleUtil.printSubHeader("SAVINGS GOALS");
            System.out.println("  1. View Savings Goals");
            System.out.println("  2. Create New Savings Goal");
            System.out.println("  3. Contribute to Goal (from Account)");
            System.out.println("  4. Pause / Resume Goal");
            System.out.println("  5. Delete Goal");
            System.out.println("  0. Back to Dashboard");

            int choice = ConsoleUtil.readInt("\nChoose an option: ", 0, 5);
            switch (choice) {
                case 1 -> listGoals(user);
                case 2 -> createGoal(user);
                case 3 -> contributeToGoal(user);
                case 4 -> togglePauseGoal(user);
                case 5 -> deleteGoal(user);
                case 0 -> {
                    return;
                }
                default -> ConsoleUtil.printError("Invalid choice.");
            }
        }
    }

    private List<SavingsGoal> listGoals(User user) {
        List<SavingsGoal> goals = savingsGoalService.getUserGoals(user.getId());
        if (goals.isEmpty()) {
            ConsoleUtil.printInfo("No savings goals found.");
            return goals;
        }
        System.out.println();
        System.out.printf("%-4s %-20s %-14s %-14s %-10s %-10s %s%n",
                "#", "Goal Name", "Saved", "Target", "Due Date", "Status", "Progress");
        ConsoleUtil.printDivider();
        for (int i = 0; i < goals.size(); i++) {
            SavingsGoal g = goals.get(i);
            double pct = 0.0;
            if (g.getTargetAmount().compareTo(BigDecimal.ZERO) > 0) {
                pct = g.getCurrentAmount().multiply(BigDecimal.valueOf(100))
                        .divide(g.getTargetAmount(), 2, RoundingMode.HALF_UP)
                        .doubleValue();
            }
            System.out.printf("%-4d %-20s %-14s %-14s %-10s %-10s %s%n",
                    i + 1,
                    ConsoleUtil.truncate(g.getGoalName(), 20),
                    ConsoleUtil.formatMoney(g.getCurrentAmount(), user.getCurrency()),
                    ConsoleUtil.formatMoney(g.getTargetAmount(), user.getCurrency()),
                    g.getTargetDate() != null ? g.getTargetDate().toString() : "-",
                    g.getStatus().name(),
                    ConsoleUtil.progressBar(pct, 16));
        }
        return goals;
    }

    private void createGoal(User user) {
        String name = ConsoleUtil.readNonEmpty("Goal Name (e.g., Emergency Fund, MacBook): ");
        BigDecimal target = ConsoleUtil.readPositiveAmount("Target Amount: ");
        BigDecimal initial = ConsoleUtil.readNonNegativeAmount("Initial Saved Amount (0 if starting fresh): ");
        LocalDate targetDate = ConsoleUtil.readDate("Target Date", LocalDate.now().plusMonths(6));

        try {
            SavingsGoal goal = savingsGoalService.createGoal(user.getId(), name, target, initial, targetDate);
            ConsoleUtil.printSuccess("Created savings goal '" + goal.getGoalName() + "'.");
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }

    private void contributeToGoal(User user) {
        List<SavingsGoal> goals = listGoals(user);
        if (goals.isEmpty()) {
            return;
        }
        int idx = ConsoleUtil.readInt("\nSelect goal # to contribute to (0 to cancel): ", 0, goals.size());
        if (idx == 0) {
            return;
        }
        SavingsGoal goal = goals.get(idx - 1);

        List<Account> accounts = accountService.getUserAccounts(user.getId());
        Account source = UiSelectionHelper.selectAccount(accounts, user.getCurrency(), "Select source account:");
        if (source == null) {
            return;
        }
        BigDecimal amount = ConsoleUtil.readPositiveAmount("Contribution Amount: ");
        LocalDate date = ConsoleUtil.readDate("Contribution Date", LocalDate.now());

        try {
            SavingsGoal updated = savingsGoalService.contributeToGoal(
                    user.getId(), goal.getId(), source.getId(), amount, date);
            ConsoleUtil.printSuccess("Contributed " + ConsoleUtil.formatMoney(amount, user.getCurrency())
                    + " to '" + updated.getGoalName() + "'. Status: " + updated.getStatus().name());
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }

    private void togglePauseGoal(User user) {
        List<SavingsGoal> goals = listGoals(user);
        if (goals.isEmpty()) {
            return;
        }
        int idx = ConsoleUtil.readInt("\nSelect goal # to toggle PAUSED/ACTIVE (0 to cancel): ", 0, goals.size());
        if (idx == 0) {
            return;
        }
        SavingsGoal goal = goals.get(idx - 1);
        if (goal.getStatus() == SavingsGoal.GoalStatus.COMPLETED) {
            ConsoleUtil.printInfo("Goal is already COMPLETED.");
            return;
        }
        SavingsGoal.GoalStatus next = (goal.getStatus() == SavingsGoal.GoalStatus.PAUSED)
                ? SavingsGoal.GoalStatus.ACTIVE
                : SavingsGoal.GoalStatus.PAUSED;
        try {
            savingsGoalService.updateGoalStatus(user.getId(), goal.getId(), next);
            ConsoleUtil.printSuccess("Goal status updated to " + next.name() + ".");
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }

    private void deleteGoal(User user) {
        List<SavingsGoal> goals = listGoals(user);
        if (goals.isEmpty()) {
            return;
        }
        int idx = ConsoleUtil.readInt("\nSelect goal # to delete (0 to cancel): ", 0, goals.size());
        if (idx == 0) {
            return;
        }
        try {
            savingsGoalService.deleteGoal(user.getId(), goals.get(idx - 1).getId());
            ConsoleUtil.printSuccess("Savings goal deleted.");
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }
}
