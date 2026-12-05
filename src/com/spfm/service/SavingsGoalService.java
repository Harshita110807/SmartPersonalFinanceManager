package com.spfm.service;

import com.spfm.dao.AccountDAO;
import com.spfm.dao.SavingsGoalDAO;
import com.spfm.dao.TransactionDAO;
import com.spfm.model.Account;
import com.spfm.model.SavingsGoal;
import com.spfm.model.Transaction;
import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Module 5: Savings Goals and Progress Tracking Service.
 */
public class SavingsGoalService {

    private final SavingsGoalDAO savingsGoalDAO;
    private final AccountDAO accountDAO;
    private final TransactionDAO transactionDAO;

    public SavingsGoalService(SavingsGoalDAO savingsGoalDAO, AccountDAO accountDAO, TransactionDAO transactionDAO) {
        this.savingsGoalDAO = savingsGoalDAO;
        this.accountDAO = accountDAO;
        this.transactionDAO = transactionDAO;
    }

    public SavingsGoal createGoal(ObjectId userId, String goalName, BigDecimal targetAmount,
                                  BigDecimal initialAmount, LocalDate targetDate) {
        if (goalName == null || goalName.isBlank()) {
            throw new IllegalArgumentException("Goal name is required.");
        }
        if (targetAmount == null || targetAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Target amount must be greater than zero.");
        }
        BigDecimal current = (initialAmount != null && initialAmount.compareTo(BigDecimal.ZERO) >= 0)
                ? initialAmount
                : BigDecimal.ZERO;

        SavingsGoal goal = new SavingsGoal(userId, goalName.trim(), targetAmount, current, targetDate);
        return savingsGoalDAO.create(goal);
    }

    public List<SavingsGoal> getUserGoals(ObjectId userId) {
        return savingsGoalDAO.findByUserId(userId);
    }

    public SavingsGoal contributeToGoal(ObjectId userId, ObjectId goalId, ObjectId sourceAccountId,
                                        BigDecimal amount, LocalDate date) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Contribution amount must be positive.");
        }
        SavingsGoal goal = savingsGoalDAO.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Savings goal not found."));
        Account account = accountDAO.findByIdAndUserId(sourceAccountId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Source account not found."));

        if (account.getAccountType() != Account.AccountType.CREDIT_CARD
                && account.getBalance().compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient balance in " + account.getAccountName());
        }

        // Deduct from source account and record transaction
        accountDAO.adjustBalance(sourceAccountId, userId, amount.negate());
        transactionDAO.create(new Transaction(
                userId,
                sourceAccountId,
                Transaction.TransactionType.EXPENSE,
                "Savings Goal",
                amount,
                "Contribution to goal: " + goal.getGoalName(),
                date != null ? date : LocalDate.now()
        ));

        BigDecimal newCurrent = goal.getCurrentAmount().add(amount);
        SavingsGoal.GoalStatus newStatus = (newCurrent.compareTo(goal.getTargetAmount()) >= 0)
                ? SavingsGoal.GoalStatus.COMPLETED
                : SavingsGoal.GoalStatus.ACTIVE;

        savingsGoalDAO.updateProgress(goalId, userId, newCurrent, newStatus);
        goal.setCurrentAmount(newCurrent);
        goal.setStatus(newStatus);
        return goal;
    }

    public void updateGoalStatus(ObjectId userId, ObjectId goalId, SavingsGoal.GoalStatus status) {
        boolean updated = savingsGoalDAO.updateStatus(goalId, userId, status);
        if (!updated) {
            throw new IllegalArgumentException("Savings goal not found.");
        }
    }

    public void deleteGoal(ObjectId userId, ObjectId goalId) {
        boolean deleted = savingsGoalDAO.deleteByIdAndUserId(goalId, userId);
        if (!deleted) {
            throw new IllegalArgumentException("Savings goal not found.");
        }
    }
}
