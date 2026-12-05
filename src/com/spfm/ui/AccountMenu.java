package com.spfm.ui;

import com.spfm.model.Account;
import com.spfm.model.User;
import com.spfm.service.AccountService;
import com.spfm.util.ConsoleUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Console UI for Module 2: Accounts & Wallets.
 */
public class AccountMenu {

    private final AccountService accountService;

    public AccountMenu(AccountService accountService) {
        this.accountService = accountService;
    }

    public void showMenu(User user) {
        while (true) {
            ConsoleUtil.printSubHeader("ACCOUNTS & WALLETS");
            System.out.println("  1. View All Accounts & Net Worth");
            System.out.println("  2. Create New Account");
            System.out.println("  3. Update Account Details");
            System.out.println("  4. Transfer Funds Between Accounts");
            System.out.println("  5. Delete Account");
            System.out.println("  0. Back to Dashboard");

            int choice = ConsoleUtil.readInt("\nChoose an option: ", 0, 5);
            switch (choice) {
                case 1 -> listAccounts(user);
                case 2 -> createAccount(user);
                case 3 -> updateAccount(user);
                case 4 -> transferFunds(user);
                case 5 -> deleteAccount(user);
                case 0 -> {
                    return;
                }
                default -> ConsoleUtil.printError("Invalid choice.");
            }
        }
    }

    private void listAccounts(User user) {
        List<Account> accounts = accountService.getUserAccounts(user.getId());
        if (accounts.isEmpty()) {
            ConsoleUtil.printInfo("No accounts yet. Create one to begin tracking balances.");
            return;
        }
        System.out.println();
        System.out.printf("%-4s %-22s %-13s %-20s %s%n",
                "#", "Account Name", "Type", "Institution", "Balance");
        ConsoleUtil.printDivider();
        for (int i = 0; i < accounts.size(); i++) {
            Account a = accounts.get(i);
            System.out.printf("%-4d %-22s %-13s %-20s %s%n",
                    i + 1,
                    ConsoleUtil.truncate(a.getAccountName(), 22),
                    a.getAccountType().name(),
                    ConsoleUtil.truncate(a.getInstitution(), 20),
                    ConsoleUtil.formatMoney(a.getBalance(), user.getCurrency()));
        }
        ConsoleUtil.printDivider();
        BigDecimal netWorth = accountService.calculateNetWorth(user.getId());
        System.out.println("Total Net Worth: " + ConsoleUtil.formatMoney(netWorth, user.getCurrency()));
    }

    private void createAccount(User user) {
        String name = ConsoleUtil.readNonEmpty("Account Name (e.g., Main Checking, Cash Wallet): ");
        Account.AccountType type = UiSelectionHelper.selectAccountType();
        String institution = ConsoleUtil.readOptional("Bank / Institution (optional): ", "");
        BigDecimal initialBalance = ConsoleUtil.readNonNegativeAmount("Initial Balance: ");

        try {
            Account created = accountService.createAccount(user.getId(), name, type, institution, initialBalance);
            ConsoleUtil.printSuccess("Created account '" + created.getAccountName() + "' with balance "
                    + ConsoleUtil.formatMoney(created.getBalance(), user.getCurrency()));
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }

    private void updateAccount(User user) {
        List<Account> accounts = accountService.getUserAccounts(user.getId());
        Account selected = UiSelectionHelper.selectAccount(accounts, user.getCurrency(), "Select account to update:");
        if (selected == null) {
            return;
        }
        String name = ConsoleUtil.readOptional(
                "Account Name [" + selected.getAccountName() + "]: ", selected.getAccountName());
        Account.AccountType type = UiSelectionHelper.selectAccountType();
        String inst = ConsoleUtil.readOptional(
                "Institution [" + selected.getInstitution() + "]: ", selected.getInstitution());

        try {
            accountService.updateAccount(selected.getId(), user.getId(), name, type, inst);
            ConsoleUtil.printSuccess("Account updated.");
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }

    private void transferFunds(User user) {
        List<Account> accounts = accountService.getUserAccounts(user.getId());
        if (accounts.size() < 2) {
            ConsoleUtil.printWarning("You need at least two accounts to perform a transfer.");
            return;
        }
        Account from = UiSelectionHelper.selectAccount(accounts, user.getCurrency(), "Select SOURCE account:");
        if (from == null) {
            return;
        }
        Account to = UiSelectionHelper.selectAccount(accounts, user.getCurrency(), "Select DESTINATION account:");
        if (to == null) {
            return;
        }
        BigDecimal amount = ConsoleUtil.readPositiveAmount("Transfer Amount: ");
        LocalDate date = ConsoleUtil.readDate("Transfer Date", LocalDate.now());
        String note = ConsoleUtil.readOptional("Note (optional): ", "");

        try {
            accountService.transferFunds(user.getId(), from.getId(), to.getId(), amount, date, note);
            ConsoleUtil.printSuccess("Transferred " + ConsoleUtil.formatMoney(amount, user.getCurrency())
                    + " from " + from.getAccountName() + " to " + to.getAccountName() + ".");
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }

    private void deleteAccount(User user) {
        List<Account> accounts = accountService.getUserAccounts(user.getId());
        Account selected = UiSelectionHelper.selectAccount(accounts, user.getCurrency(), "Select account to delete:");
        if (selected == null) {
            return;
        }
        String confirm = ConsoleUtil.readLine("Type YES to delete '" + selected.getAccountName() + "': ");
        if (!"YES".equalsIgnoreCase(confirm)) {
            ConsoleUtil.printInfo("Deletion cancelled.");
            return;
        }
        try {
            accountService.deleteAccount(selected.getId(), user.getId());
            ConsoleUtil.printSuccess("Account deleted.");
        } catch (Exception e) {
            ConsoleUtil.printError(e.getMessage());
        }
    }
}
