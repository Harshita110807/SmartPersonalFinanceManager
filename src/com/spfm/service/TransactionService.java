package com.spfm.service;

import com.spfm.dao.AccountDAO;
import com.spfm.dao.TransactionDAO;
import com.spfm.model.Transaction;
import com.spfm.util.ValidationUtil;
import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Module 3: Income and Expense Transaction Tracking Service.
 */
public class TransactionService {

    private final TransactionDAO transactionDAO;
    private final AccountDAO accountDAO;

    public TransactionService(TransactionDAO transactionDAO, AccountDAO accountDAO) {
        this.transactionDAO = transactionDAO;
        this.accountDAO = accountDAO;
    }

    public Transaction recordTransaction(ObjectId userId,
                                         ObjectId accountId,
                                         Transaction.TransactionType type,
                                         String category,
                                         BigDecimal amount,
                                         String description,
                                         LocalDate transactionDate) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Transaction amount must be positive.");
        }
        if (type == Transaction.TransactionType.TRANSFER) {
            throw new IllegalArgumentException("Use Account Transfers for transferring funds between accounts.");
        }
        accountDAO.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Selected account was not found."));

        String normalizedCategory = ValidationUtil.normalizeCategory(category);
        LocalDate date = (transactionDate != null) ? transactionDate : LocalDate.now();
        String desc = (description != null) ? description.trim() : "";

        Transaction tx = new Transaction(userId, accountId, type, normalizedCategory, amount, desc, date);
        Transaction saved = transactionDAO.create(tx);
        accountDAO.adjustBalance(accountId, userId, computeBalanceDelta(type, amount));
        return saved;
    }

    public List<Transaction> getRecentTransactions(ObjectId userId, int limit) {
        return transactionDAO.findByUserId(userId, limit);
    }

    public List<Transaction> filterTransactions(ObjectId userId,
                                                Transaction.TransactionType type,
                                                String category,
                                                LocalDate startDate,
                                                LocalDate endDate) {
        String normalizedCategory = (category != null && !category.isBlank())
                ? ValidationUtil.normalizeCategory(category)
                : null;
        return transactionDAO.findFiltered(userId, type, normalizedCategory, startDate, endDate);
    }

    public Transaction updateTransaction(ObjectId userId,
                                         ObjectId txId,
                                         ObjectId newAccountId,
                                         Transaction.TransactionType newType,
                                         String newCategory,
                                         BigDecimal newAmount,
                                         String newDescription,
                                         LocalDate newDate) {
        if (newAmount == null || newAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        Transaction existing = transactionDAO.findByIdAndUserId(txId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Transaction not found."));
        if (existing.getType() == Transaction.TransactionType.TRANSFER || newType == Transaction.TransactionType.TRANSFER) {
            throw new IllegalArgumentException("Transfer entries cannot be edited as regular income/expense.");
        }
        accountDAO.findByIdAndUserId(newAccountId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Selected account was not found."));

        // Reverse previous balance effect, apply new balance effect
        accountDAO.adjustBalance(existing.getAccountId(), userId,
                computeBalanceDelta(existing.getType(), existing.getAmount()).negate());
        accountDAO.adjustBalance(newAccountId, userId, computeBalanceDelta(newType, newAmount));

        existing.setAccountId(newAccountId);
        existing.setType(newType);
        existing.setCategory(ValidationUtil.normalizeCategory(newCategory));
        existing.setAmount(newAmount);
        existing.setDescription(newDescription != null ? newDescription.trim() : "");
        existing.setTransactionDate(newDate != null ? newDate : existing.getTransactionDate());

        transactionDAO.update(existing);
        return existing;
    }

    public void deleteTransaction(ObjectId userId, ObjectId txId) {
        Transaction existing = transactionDAO.findByIdAndUserId(txId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Transaction not found."));

        if (existing.getType() == Transaction.TransactionType.INCOME
                || existing.getType() == Transaction.TransactionType.EXPENSE) {
            accountDAO.adjustBalance(
                    existing.getAccountId(),
                    userId,
                    computeBalanceDelta(existing.getType(), existing.getAmount()).negate()
            );
        }

        boolean deleted = transactionDAO.deleteByIdAndUserId(txId, userId);
        if (!deleted) {
            throw new IllegalStateException("Failed to delete transaction.");
        }
    }

    private BigDecimal computeBalanceDelta(Transaction.TransactionType type, BigDecimal amount) {
        return switch (type) {
            case INCOME -> amount;
            case EXPENSE -> amount.negate();
            case TRANSFER -> BigDecimal.ZERO;
        };
    }
}
