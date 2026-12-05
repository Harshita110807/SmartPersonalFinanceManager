package com.spfm.ui;

import com.spfm.model.Account;
import com.spfm.model.Transaction;
import com.spfm.model.User;
import com.spfm.service.AccountService;
import com.spfm.service.BudgetService;
import com.spfm.service.TransactionService;
import com.spfm.util.ConsoleUtil;
import com.spfm.util.ValidationUtil;
import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Console UI for Module 3: Income & Expense Transactions.
 */
public class TransactionMenu {

    private final TransactionService transactionService;
    private final AccountService accountService;
    private final BudgetService budgetService;

    public TransactionMenu(TransactionService transactionService,
                           AccountService accountService,
                           BudgetService budgetService) {
        this.transactionService = transactionService;
        this.accountService = accountService;
        this.budgetService = budgetService;
    }

    public void showMenu(User user) {
        while (true) {
            ConsoleUtil.printSubHeader("INCOME & EXPENSE TRANSACTIONS");
            System.out.println("  1. Record Income");
            System.out.println("  2. Record Expense");
            System.out.println("  3. View Recent Transactions");
            System.out.println("  4. Search / Filter Transactions");
            System.out.println("  5. Edit Transaction");
            System.out.println("  6. Delete Transaction");
            System.out.println("  0. Back to Dashboard");

            int choice = ConsoleUtil.readInt("\nChoose an option: ", 0, 6);
            switch (choice) {
                case 1 -> recordTransaction(user, Transaction.TransactionType.INCOME);
                case 2 -> recordTransaction(user, Transaction.TransactionType.EXPENSE);
                case 3 -> viewRecent(user);
                case 4 -> filterTransactions(user);
                case 5 -> editTransaction(user);
                case 6 -> deleteTransaction(user);
                case 0 -> {
                    return;
                }
                default -> ConsoleUtil.printError("Invalid choice.");
            }
        }
    }

    private void recordTransaction(User user, Transaction.TransactionType type) {
        List<Account> accounts = accountService.getUserAccounts(user.getId());
        Account account = UiSelectionHelper.selectAccount(accounts, user.getCurrency(), "Select Account:");
        if (account == null) {
            return;
        }

        String defaultCats = (type == Transaction.TransactionType.INCOME)
                ? "Category (e.g., Salary, Freelance, Dividend): "
                : "Category (e.g., Groceries, Rent, Utilities, Dining, Transport): ";
        String category = ConsoleUtil.readNonEmpty(defaultCats);
        BigDecimal amount = ConsoleUtil.readPositiveAmount("Amount: ");
        LocalDate date = ConsoleUtil.readDate("Transaction Date", LocalDate.now());
        String description = ConsoleUtil.readOptional("Description (optional): ", "");

        try {
            Transaction saved = transactionService.recordTransaction(
                    user.getId(), account.getId(), type, category, amount, description, date);
            ConsoleUtil.printSuccess(type.name() + " recorded ("
                    + ConsoleUtil.formatMoney(saved.getAmount(), user.getCurrency()) + " in " + saved.getCategory() + ").");

            if (type == Transaction.TransactionType.EXPENSE) {
                checkAndDisplayBudgetAlert(user, saved.getCategory(), saved.getTransactionDate());
            }
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }

    private void viewRecent(User user) {
        List<Transaction> txs = transactionService.getRecentTransactions(user.getId(), 25);
        Map<ObjectId, String> accountNames = accountService.getAccountNameMap(user.getId());
        UiSelectionHelper.printTransactionsTable(txs, accountNames, user.getCurrency());
    }

    private void filterTransactions(User user) {
        ConsoleUtil.printSubHeader("FILTER TRANSACTIONS");
        System.out.println("  1. All Types");
        System.out.println("  2. INCOME only");
        System.out.println("  3. EXPENSE only");
        System.out.println("  4. TRANSFER only");
        int typeChoice = ConsoleUtil.readInt("Select type filter: ", 1, 4);
        Transaction.TransactionType type = switch (typeChoice) {
            case 2 -> Transaction.TransactionType.INCOME;
            case 3 -> Transaction.TransactionType.EXPENSE;
            case 4 -> Transaction.TransactionType.TRANSFER;
            default -> null;
        };

        String category = ConsoleUtil.readOptional("Category (Enter for all): ", "");
        String startRaw = ConsoleUtil.readOptional("Start Date YYYY-MM-DD (Enter for none): ", "");
        String endRaw = ConsoleUtil.readOptional("End Date YYYY-MM-DD (Enter for none): ", "");

        LocalDate start = startRaw.isEmpty() ? null : ValidationUtil.parseDate(startRaw).orElse(null);
        LocalDate end = endRaw.isEmpty() ? null : ValidationUtil.parseDate(endRaw).orElse(null);
        if ((!startRaw.isEmpty() && start == null) || (!endRaw.isEmpty() && end == null)) {
            ConsoleUtil.printError("Invalid date format entered. Filter aborted.");
            return;
        }

        List<Transaction> filtered = transactionService.filterTransactions(
                user.getId(), type, category.isEmpty() ? null : category, start, end);
        Map<ObjectId, String> accountNames = accountService.getAccountNameMap(user.getId());
        UiSelectionHelper.printTransactionsTable(filtered, accountNames, user.getCurrency());
    }

    private void editTransaction(User user) {
        List<Transaction> recent = transactionService.getRecentTransactions(user.getId(), 25);
        Map<ObjectId, String> accountNames = accountService.getAccountNameMap(user.getId());
        UiSelectionHelper.printTransactionsTable(recent, accountNames, user.getCurrency());
        if (recent.isEmpty()) {
            return;
        }

        int idx = ConsoleUtil.readInt("\nEnter transaction # to edit (0 to cancel): ", 0, recent.size());
        if (idx == 0) {
            return;
        }
        Transaction target = recent.get(idx - 1);
        if (target.getType() == Transaction.TransactionType.TRANSFER) {
            ConsoleUtil.printWarning("Transfer transactions cannot be edited here.");
            return;
        }

        List<Account> accounts = accountService.getUserAccounts(user.getId());
        Account newAccount = UiSelectionHelper.selectAccount(accounts, user.getCurrency(), "Select Account:");
        if (newAccount == null) {
            return;
        }

        System.out.println("Type: 1. INCOME  2. EXPENSE");
        int tChoice = ConsoleUtil.readInt("Choose type: ", 1, 2);
        Transaction.TransactionType newType = (tChoice == 1)
                ? Transaction.TransactionType.INCOME
                : Transaction.TransactionType.EXPENSE;

        String newCategory = ConsoleUtil.readOptional(
                "Category [" + target.getCategory() + "]: ", target.getCategory());
        BigDecimal newAmount = ConsoleUtil.readPositiveAmount("New Amount: ");
        LocalDate newDate = ConsoleUtil.readDate("Transaction Date", target.getTransactionDate());
        String newDesc = ConsoleUtil.readOptional(
                "Description [" + target.getDescription() + "]: ", target.getDescription());

        try {
            Transaction updated = transactionService.updateTransaction(
                    user.getId(), target.getId(), newAccount.getId(), newType, newCategory, newAmount, newDesc, newDate);
            ConsoleUtil.printSuccess("Transaction updated.");
            if (updated.getType() == Transaction.TransactionType.EXPENSE) {
                checkAndDisplayBudgetAlert(user, updated.getCategory(), updated.getTransactionDate());
            }
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }

    private void deleteTransaction(User user) {
        List<Transaction> recent = transactionService.getRecentTransactions(user.getId(), 25);
        Map<ObjectId, String> accountNames = accountService.getAccountNameMap(user.getId());
        UiSelectionHelper.printTransactionsTable(recent, accountNames, user.getCurrency());
        if (recent.isEmpty()) {
            return;
        }

        int idx = ConsoleUtil.readInt("\nEnter transaction # to delete (0 to cancel): ", 0, recent.size());
        if (idx == 0) {
            return;
        }
        Transaction target = recent.get(idx - 1);
        try {
            transactionService.deleteTransaction(user.getId(), target.getId());
            ConsoleUtil.printSuccess("Transaction deleted and account balance adjusted.");
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }

    private void checkAndDisplayBudgetAlert(User user, String category, LocalDate txDate) {
        Optional<BudgetService.BudgetStatus> alertOpt =
                budgetService.evaluateCategoryAlert(user.getId(), category, txDate);
        if (alertOpt.isEmpty()) {
            return;
        }
        BudgetService.BudgetStatus status = alertOpt.get();
        String msg = String.format("Budget %s for '%s': spent %s of %s (%.1f%%)",
                status.alertLevel().name(),
                status.budget().getCategory(),
                ConsoleUtil.formatMoney(status.spent(), user.getCurrency()),
                ConsoleUtil.formatMoney(status.budget().getLimitAmount(), user.getCurrency()),
                status.utilizationPercent());
        ConsoleUtil.printWarning(msg);
    }
}
