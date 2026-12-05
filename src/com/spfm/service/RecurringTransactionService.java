package com.spfm.service;

import com.spfm.dao.AccountDAO;
import com.spfm.dao.RecurringTransactionDAO;
import com.spfm.dao.TransactionDAO;
import com.spfm.model.RecurringTransaction;
import com.spfm.model.Transaction;
import com.spfm.util.ValidationUtil;
import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Module 6: Recurring Bills and Scheduled Income Automation Service.
 */
public class RecurringTransactionService {

    private static final int MAX_CATCHUP_OCCURRENCES = 60;

    private final RecurringTransactionDAO recurringDAO;
    private final AccountDAO accountDAO;
    private final TransactionDAO transactionDAO;

    public RecurringTransactionService(RecurringTransactionDAO recurringDAO,
                                       AccountDAO accountDAO,
                                       TransactionDAO transactionDAO) {
        this.recurringDAO = recurringDAO;
        this.accountDAO = accountDAO;
        this.transactionDAO = transactionDAO;
    }

    public RecurringTransaction createRule(ObjectId userId,
                                           ObjectId accountId,
                                           String title,
                                           Transaction.TransactionType type,
                                           String category,
                                           BigDecimal amount,
                                           RecurringTransaction.Frequency frequency,
                                           LocalDate nextDueDate) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title is required.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        if (type == Transaction.TransactionType.TRANSFER) {
            throw new IllegalArgumentException("Recurring rules support INCOME or EXPENSE only.");
        }
        accountDAO.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Linked account not found."));

        RecurringTransaction rule = new RecurringTransaction(
                userId,
                accountId,
                title.trim(),
                type,
                ValidationUtil.normalizeCategory(category),
                amount,
                frequency,
                nextDueDate != null ? nextDueDate : LocalDate.now()
        );
        return recurringDAO.create(rule);
    }

    public List<RecurringTransaction> getUserRules(ObjectId userId) {
        return recurringDAO.findByUserId(userId);
    }

    /**
     * Processes all active recurring rules whose nextDueDate is on or before upToDate.
     */
    public List<Transaction> processDueRules(ObjectId userId, LocalDate upToDate) {
        LocalDate cutoff = (upToDate != null) ? upToDate : LocalDate.now();
        List<RecurringTransaction> dueRules = recurringDAO.findDueRules(userId, cutoff);
        List<Transaction> createdTransactions = new ArrayList<>();

        for (RecurringTransaction rule : dueRules) {
            if (accountDAO.findByIdAndUserId(rule.getAccountId(), userId).isEmpty()) {
                continue;
            }

            LocalDate dueDate = rule.getNextDueDate();
            LocalDate lastProcessed = rule.getLastProcessedDate();
            int count = 0;

            while (dueDate != null && !dueDate.isAfter(cutoff) && count < MAX_CATCHUP_OCCURRENCES) {
                Transaction tx = new Transaction(
                        userId,
                        rule.getAccountId(),
                        rule.getType(),
                        rule.getCategory(),
                        rule.getAmount(),
                        "[Recurring] " + rule.getTitle(),
                        dueDate
                );
                transactionDAO.create(tx);

                BigDecimal delta = (rule.getType() == Transaction.TransactionType.INCOME)
                        ? rule.getAmount()
                        : rule.getAmount().negate();
                accountDAO.adjustBalance(rule.getAccountId(), userId, delta);

                createdTransactions.add(tx);
                lastProcessed = dueDate;
                dueDate = advanceDate(dueDate, rule.getFrequency());
                count++;
            }

            if (count > 0) {
                recurringDAO.updateScheduleAfterRun(rule.getId(), userId, lastProcessed, dueDate);
            }
        }
        return createdTransactions;
    }

    public boolean toggleRuleActive(ObjectId userId, ObjectId ruleId) {
        RecurringTransaction rule = recurringDAO.findByIdAndUserId(ruleId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Recurring rule not found."));
        boolean nextState = !rule.isActive();
        recurringDAO.setActive(ruleId, userId, nextState);
        return nextState;
    }

    public void deleteRule(ObjectId userId, ObjectId ruleId) {
        boolean deleted = recurringDAO.deleteByIdAndUserId(ruleId, userId);
        if (!deleted) {
            throw new IllegalArgumentException("Recurring rule not found.");
        }
    }

    private LocalDate advanceDate(LocalDate date, RecurringTransaction.Frequency frequency) {
        return switch (frequency) {
            case DAILY -> date.plusDays(1);
            case WEEKLY -> date.plusWeeks(1);
            case MONTHLY -> date.plusMonths(1);
            case YEARLY -> date.plusYears(1);
        };
    }
}
