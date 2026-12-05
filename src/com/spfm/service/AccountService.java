package com.spfm.service;

import com.spfm.dao.AccountDAO;
import com.spfm.dao.TransactionDAO;
import com.spfm.model.Account;
import com.spfm.model.Transaction;
import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Module 2: Account and Wallet Management Service.
 */
public class AccountService {

    private final AccountDAO accountDAO;
    private final TransactionDAO transactionDAO;

    public AccountService(AccountDAO accountDAO, TransactionDAO transactionDAO) {
        this.accountDAO = accountDAO;
        this.transactionDAO = transactionDAO;
    }

    public Account createAccount(ObjectId userId, String accountName, Account.AccountType accountType,
                                 String institution, BigDecimal initialBalance) {
        if (accountName == null || accountName.isBlank()) {
            throw new IllegalArgumentException("Account name is required.");
        }
        Account account = new Account(
                userId,
                accountName.trim(),
                accountType != null ? accountType : Account.AccountType.BANK,
                institution != null ? institution.trim() : "",
                initialBalance != null ? initialBalance : BigDecimal.ZERO
        );
        return accountDAO.create(account);
    }

    public List<Account> getUserAccounts(ObjectId userId) {
        return accountDAO.findByUserId(userId);
    }

    public Map<ObjectId, String> getAccountNameMap(ObjectId userId) {
        Map<ObjectId, String> map = new LinkedHashMap<>();
        for (Account account : accountDAO.findByUserId(userId)) {
            map.put(account.getId(), account.getAccountName());
        }
        return map;
    }

    public void updateAccount(ObjectId accountId, ObjectId userId, String accountName,
                              Account.AccountType accountType, String institution) {
        if (accountName == null || accountName.isBlank()) {
            throw new IllegalArgumentException("Account name cannot be blank.");
        }
        boolean updated = accountDAO.updateDetails(
                accountId,
                userId,
                accountName.trim(),
                accountType,
                institution != null ? institution.trim() : ""
        );
        if (!updated) {
            throw new IllegalArgumentException("Account not found.");
        }
    }

    public void transferFunds(ObjectId userId, ObjectId fromAccountId, ObjectId toAccountId,
                              BigDecimal amount, LocalDate date, String note) {
        if (fromAccountId.equals(toAccountId)) {
            throw new IllegalArgumentException("Source and destination accounts must be different.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Transfer amount must be greater than zero.");
        }

        Account source = accountDAO.findByIdAndUserId(fromAccountId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Source account not found."));
        Account destination = accountDAO.findByIdAndUserId(toAccountId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Destination account not found."));

        if (source.getAccountType() != Account.AccountType.CREDIT_CARD
                && source.getBalance().compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient balance in source account: " + source.getAccountName());
        }

        accountDAO.adjustBalance(source.getId(), userId, amount.negate());
        accountDAO.adjustBalance(destination.getId(), userId, amount);

        LocalDate txDate = (date != null) ? date : LocalDate.now();
        String suffix = (note != null && !note.isBlank()) ? " - " + note.trim() : "";

        transactionDAO.create(new Transaction(
                userId,
                source.getId(),
                Transaction.TransactionType.TRANSFER,
                "Transfer Out",
                amount,
                "Transfer to " + destination.getAccountName() + suffix,
                txDate
        ));

        transactionDAO.create(new Transaction(
                userId,
                destination.getId(),
                Transaction.TransactionType.TRANSFER,
                "Transfer In",
                amount,
                "Transfer from " + source.getAccountName() + suffix,
                txDate
        ));
    }

    public void deleteAccount(ObjectId accountId, ObjectId userId) {
        long txCount = transactionDAO.countByAccountId(accountId, userId);
        if (txCount > 0) {
            throw new IllegalStateException(
                    "Cannot delete account with " + txCount + " linked transaction(s). Delete those transactions first.");
        }
        boolean deleted = accountDAO.deleteByIdAndUserId(accountId, userId);
        if (!deleted) {
            throw new IllegalArgumentException("Account not found.");
        }
    }

    public BigDecimal calculateNetWorth(ObjectId userId) {
        BigDecimal total = BigDecimal.ZERO;
        for (Account account : accountDAO.findByUserId(userId)) {
            total = total.add(account.getBalance());
        }
        return total;
    }
}
