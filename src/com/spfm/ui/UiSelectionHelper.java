package com.spfm.ui;

import com.spfm.model.Account;
import com.spfm.model.Transaction;
import com.spfm.util.ConsoleUtil;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Map;

/**
 * Shared UI selection and table rendering helpers across console menus.
 */
final class UiSelectionHelper {

    private UiSelectionHelper() {
    }

    static Account selectAccount(List<Account> accounts, String currency, String promptTitle) {
        if (accounts.isEmpty()) {
            ConsoleUtil.printWarning("No accounts found. Please create an account first.");
            return null;
        }
        System.out.println("\n" + promptTitle);
        for (int i = 0; i < accounts.size(); i++) {
            Account a = accounts.get(i);
            System.out.printf("  %d. %-20s [%-11s]  Balance: %s%n",
                    i + 1,
                    ConsoleUtil.truncate(a.getAccountName(), 20),
                    a.getAccountType().name(),
                    ConsoleUtil.formatMoney(a.getBalance(), currency));
        }
        System.out.println("  0. Cancel");
        int choice = ConsoleUtil.readInt("Select account: ", 0, accounts.size());
        return choice == 0 ? null : accounts.get(choice - 1);
    }

    static Account.AccountType selectAccountType() {
        Account.AccountType[] types = Account.AccountType.values();
        System.out.println("\nAccount Types:");
        for (int i = 0; i < types.length; i++) {
            System.out.printf("  %d. %s%n", i + 1, types[i].name());
        }
        int choice = ConsoleUtil.readInt("Choose account type: ", 1, types.length);
        return types[choice - 1];
    }

    static void printTransactionsTable(List<Transaction> transactions,
                                       Map<ObjectId, String> accountNames,
                                       String currency) {
        if (transactions.isEmpty()) {
            ConsoleUtil.printInfo("No transactions found.");
            return;
        }
        System.out.println();
        System.out.printf("%-4s %-10s %-9s %-18s %-16s %-15s %s%n",
                "#", "Date", "Type", "Category", "Account", "Amount", "Description");
        ConsoleUtil.printDivider();
        for (int i = 0; i < transactions.size(); i++) {
            Transaction tx = transactions.get(i);
            String accName = accountNames.getOrDefault(tx.getAccountId(), "Unknown");
            System.out.printf("%-4d %-10s %-9s %-18s %-16s %-15s %s%n",
                    i + 1,
                    tx.getTransactionDate() != null ? tx.getTransactionDate().toString() : "-",
                    tx.getType().name(),
                    ConsoleUtil.truncate(tx.getCategory(), 18),
                    ConsoleUtil.truncate(accName, 16),
                    ConsoleUtil.formatMoney(tx.getAmount(), currency),
                    ConsoleUtil.truncate(tx.getDescription(), 28));
        }
    }
}
