package com.spfm.service;

import com.spfm.dao.BudgetDAO;
import com.spfm.dao.TransactionDAO;
import com.spfm.model.Budget;
import com.spfm.util.ValidationUtil;
import org.bson.types.ObjectId;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Module 4: Monthly Category Budgeting and Overspend Alert Service.
 */
public class BudgetService {

    public enum AlertLevel {
        OK,
        WARNING,
        EXCEEDED
    }

    public record BudgetStatus(
            Budget budget,
            BigDecimal spent,
            BigDecimal remaining,
            double utilizationPercent,
            AlertLevel alertLevel
    ) {
    }

    private final BudgetDAO budgetDAO;
    private final TransactionDAO transactionDAO;

    public BudgetService(BudgetDAO budgetDAO, TransactionDAO transactionDAO) {
        this.budgetDAO = budgetDAO;
        this.transactionDAO = transactionDAO;
    }

    public Budget setMonthlyBudget(ObjectId userId, String category, YearMonth month,
                                  BigDecimal limitAmount, int alertThresholdPercent) {
        if (limitAmount == null || limitAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Budget limit must be greater than zero.");
        }
        if (alertThresholdPercent < 1 || alertThresholdPercent > 100) {
            throw new IllegalArgumentException("Alert threshold must be between 1 and 100 percent.");
        }
        String normalizedCategory = ValidationUtil.normalizeCategory(category);
        Budget budget = new Budget(userId, normalizedCategory, month.toString(), limitAmount, alertThresholdPercent);
        return budgetDAO.upsert(budget);
    }

    public List<BudgetStatus> getBudgetStatuses(ObjectId userId, YearMonth month) {
        List<Budget> budgets = budgetDAO.findByUserIdAndMonth(userId, month.toString());
        Map<String, BigDecimal> categoryExpenses = transactionDAO.sumExpenseByCategoryForMonth(userId, month);

        List<BudgetStatus> statuses = new ArrayList<>();
        for (Budget budget : budgets) {
            BigDecimal spent = categoryExpenses.getOrDefault(budget.getCategory(), BigDecimal.ZERO);
            statuses.add(buildStatus(budget, spent));
        }
        return statuses;
    }

    public Optional<BudgetStatus> evaluateCategoryAlert(ObjectId userId, String category, LocalDate txDate) {
        YearMonth month = YearMonth.from(txDate != null ? txDate : LocalDate.now());
        String normalized = ValidationUtil.normalizeCategory(category);
        Optional<Budget> budgetOpt = budgetDAO.findByUserIdCategoryMonth(userId, normalized, month.toString());
        if (budgetOpt.isEmpty()) {
            return Optional.empty();
        }
        BigDecimal spent = transactionDAO.sumExpenseForCategoryAndMonth(userId, normalized, month);
        BudgetStatus status = buildStatus(budgetOpt.get(), spent);
        return status.alertLevel() == AlertLevel.OK ? Optional.empty() : Optional.of(status);
    }

    public void deleteBudget(ObjectId budgetId, ObjectId userId) {
        boolean deleted = budgetDAO.deleteByIdAndUserId(budgetId, userId);
        if (!deleted) {
            throw new IllegalArgumentException("Budget not found.");
        }
    }

    private BudgetStatus buildStatus(Budget budget, BigDecimal spent) {
        BigDecimal limit = budget.getLimitAmount();
        BigDecimal remaining = limit.subtract(spent);

        double utilization = 0.0;
        if (limit.compareTo(BigDecimal.ZERO) > 0) {
            utilization = spent.multiply(BigDecimal.valueOf(100))
                    .divide(limit, 2, RoundingMode.HALF_UP)
                    .doubleValue();
        }

        AlertLevel level;
        if (spent.compareTo(limit) > 0) {
            level = AlertLevel.EXCEEDED;
        } else if (utilization >= budget.getAlertThresholdPercent()) {
            level = AlertLevel.WARNING;
        } else {
            level = AlertLevel.OK;
        }

        return new BudgetStatus(budget, spent, remaining, utilization, level);
    }
}
