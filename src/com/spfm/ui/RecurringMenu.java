package com.spfm.ui;

import com.spfm.model.Account;
import com.spfm.model.RecurringTransaction;
import com.spfm.model.Transaction;
import com.spfm.model.User;
import com.spfm.service.AccountService;
import com.spfm.service.RecurringTransactionService;
import com.spfm.util.ConsoleUtil;
import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Console UI for Module 6: Recurring Bills & Income Automation.
 */
public class RecurringMenu {

    private final RecurringTransactionService recurringService;
    private final AccountService accountService;

    public RecurringMenu(RecurringTransactionService recurringService, AccountService accountService) {
        this.recurringService = recurringService;
        this.accountService = accountService;
    }

    public void showMenu(User user) {
        while (true) {
            ConsoleUtil.printSubHeader("RECURRING BILLS & INCOME");
            System.out.println("  1. View Recurring Rules");
            System.out.println("  2. Add Recurring Rule");
            System.out.println("  3. Process All Due Recurring Transactions Now");
            System.out.println("  4. Pause / Resume Rule");
            System.out.println("  5. Delete Rule");
            System.out.println("  0. Back to Dashboard");

            int choice = ConsoleUtil.readInt("\nChoose an option: ", 0, 5);
            switch (choice) {
                case 1 -> listRules(user);
                case 2 -> addRule(user);
                case 3 -> processDueNow(user);
                case 4 -> toggleRule(user);
                case 5 -> deleteRule(user);
                case 0 -> {
                    return;
                }
                default -> ConsoleUtil.printError("Invalid choice.");
            }
        }
    }

    private List<RecurringTransaction> listRules(User user) {
        List<RecurringTransaction> rules = recurringService.getUserRules(user.getId());
        if (rules.isEmpty()) {
            ConsoleUtil.printInfo("No recurring rules configured.");
            return rules;
        }
        Map<ObjectId, String> accountNames = accountService.getAccountNameMap(user.getId());
        System.out.println();
        System.out.printf("%-4s %-18s %-8s %-14s %-14s %-9s %-11s %s%n",
                "#", "Title", "Type", "Category", "Amount", "Freq", "Next Due", "State");
        ConsoleUtil.printDivider();
        for (int i = 0; i < rules.size(); i++) {
            RecurringTransaction r = rules.get(i);
            String acc = accountNames.getOrDefault(r.getAccountId(), "Unknown");
            System.out.printf("%-4d %-18s %-8s %-14s %-14s %-9s %-11s %s (%s)%n",
                    i + 1,
                    ConsoleUtil.truncate(r.getTitle(), 18),
                    r.getType().name(),
                    ConsoleUtil.truncate(r.getCategory(), 14),
                    ConsoleUtil.formatMoney(r.getAmount(), user.getCurrency()),
                    r.getFrequency().name(),
                    r.getNextDueDate() != null ? r.getNextDueDate().toString() : "-",
                    r.isActive() ? "ACTIVE" : "PAUSED",
                    ConsoleUtil.truncate(acc, 12));
        }
        return rules;
    }

    private void addRule(User user) {
        List<Account> accounts = accountService.getUserAccounts(user.getId());
        Account account = UiSelectionHelper.selectAccount(accounts, user.getCurrency(), "Select linked account:");
        if (account == null) {
            return;
        }
        String title = ConsoleUtil.readNonEmpty("Rule Title (e.g., Apartment Rent, Monthly Salary): ");
        System.out.println("Type: 1. INCOME  2. EXPENSE");
        int typeChoice = ConsoleUtil.readInt("Choose type: ", 1, 2);
        Transaction.TransactionType type = (typeChoice == 1)
                ? Transaction.TransactionType.INCOME
                : Transaction.TransactionType.EXPENSE;

        String category = ConsoleUtil.readNonEmpty("Category (e.g., Rent, Utilities, Salary): ");
        BigDecimal amount = ConsoleUtil.readPositiveAmount("Amount: ");

        RecurringTransaction.Frequency[] freqs = RecurringTransaction.Frequency.values();
        System.out.println("Frequency:");
        for (int i = 0; i < freqs.length; i++) {
            System.out.printf("  %d. %s%n", i + 1, freqs[i].name());
        }
        int fChoice = ConsoleUtil.readInt("Choose frequency: ", 1, freqs.length);
        RecurringTransaction.Frequency frequency = freqs[fChoice - 1];

        LocalDate nextDue = ConsoleUtil.readDate("Next Due Date", LocalDate.now());

        try {
            RecurringTransaction created = recurringService.createRule(
                    user.getId(), account.getId(), title, type, category, amount, frequency, nextDue);
            ConsoleUtil.printSuccess("Created recurring rule '" + created.getTitle() + "'.");
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }

    private void processDueNow(User user) {
        try {
            List<Transaction> created = recurringService.processDueRules(user.getId(), LocalDate.now());
            if (created.isEmpty()) {
                ConsoleUtil.printInfo("No recurring transactions are due as of " + LocalDate.now() + ".");
            } else {
                ConsoleUtil.printSuccess("Processed " + created.size() + " recurring transaction(s) and updated balances.");
            }
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }

    private void toggleRule(User user) {
        List<RecurringTransaction> rules = listRules(user);
        if (rules.isEmpty()) {
            return;
        }
        int idx = ConsoleUtil.readInt("\nSelect rule # to pause/resume (0 to cancel): ", 0, rules.size());
        if (idx == 0) {
            return;
        }
        try {
            boolean active = recurringService.toggleRuleActive(user.getId(), rules.get(idx - 1).getId());
            ConsoleUtil.printSuccess("Rule is now " + (active ? "ACTIVE" : "PAUSED") + ".");
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }

    private void deleteRule(User user) {
        List<RecurringTransaction> rules = listRules(user);
        if (rules.isEmpty()) {
            return;
        }
        int idx = ConsoleUtil.readInt("\nSelect rule # to delete (0 to cancel): ", 0, rules.size());
        if (idx == 0) {
            return;
        }
        try {
            recurringService.deleteRule(user.getId(), rules.get(idx - 1).getId());
            ConsoleUtil.printSuccess("Recurring rule deleted.");
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }
}
