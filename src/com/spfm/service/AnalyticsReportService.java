package com.spfm.service;

import com.spfm.dao.SavingsGoalDAO;
import com.spfm.dao.TransactionDAO;
import com.spfm.model.SavingsGoal;
import com.spfm.model.Transaction;
import com.spfm.model.User;
import com.spfm.util.CsvExportUtil;
import org.bson.types.ObjectId;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Module 7: Financial Analytics, Summary Reports, and CSV Export Service.
 */
public class AnalyticsReportService {

    public record MonthlySummary(
            YearMonth month,
            BigDecimal netWorth,
            BigDecimal totalIncome,
            BigDecimal totalExpense,
            BigDecimal netSavings,
            double savingsRatePercent,
            Map<String, BigDecimal> expenseByCategory,
            List<BudgetService.BudgetStatus> budgetStatuses,
            List<SavingsGoal> savingsGoals
    ) {
    }

    private final AccountService accountService;
    private final TransactionDAO transactionDAO;
    private final BudgetService budgetService;
    private final SavingsGoalDAO savingsGoalDAO;

    public AnalyticsReportService(AccountService accountService,
                                  TransactionDAO transactionDAO,
                                  BudgetService budgetService,
                                  SavingsGoalDAO savingsGoalDAO) {
        this.accountService = accountService;
        this.transactionDAO = transactionDAO;
        this.budgetService = budgetService;
        this.savingsGoalDAO = savingsGoalDAO;
    }

    public MonthlySummary generateMonthlySummary(ObjectId userId, YearMonth month) {
        BigDecimal netWorth = accountService.calculateNetWorth(userId);
        BigDecimal totalIncome = transactionDAO.sumByTypeForMonth(userId, Transaction.TransactionType.INCOME, month);
        BigDecimal totalExpense = transactionDAO.sumByTypeForMonth(userId, Transaction.TransactionType.EXPENSE, month);
        BigDecimal netSavings = totalIncome.subtract(totalExpense);

        double savingsRate = 0.0;
        if (totalIncome.compareTo(BigDecimal.ZERO) > 0) {
            savingsRate = netSavings.multiply(BigDecimal.valueOf(100))
                    .divide(totalIncome, 2, RoundingMode.HALF_UP)
                    .doubleValue();
        }

        Map<String, BigDecimal> expenseByCategory = transactionDAO.sumExpenseByCategoryForMonth(userId, month);
        List<BudgetService.BudgetStatus> budgetStatuses = budgetService.getBudgetStatuses(userId, month);
        List<SavingsGoal> goals = savingsGoalDAO.findByUserId(userId);

        return new MonthlySummary(
                month,
                netWorth,
                totalIncome,
                totalExpense,
                netSavings,
                savingsRate,
                expenseByCategory,
                budgetStatuses,
                goals
        );
    }

    public Path exportTransactionsCsv(ObjectId userId,
                                      Transaction.TransactionType type,
                                      String category,
                                      LocalDate startDate,
                                      LocalDate endDate) throws IOException {
        List<Transaction> txs = transactionDAO.findFiltered(userId, type, category, startDate, endDate);
        Map<ObjectId, String> accountNames = accountService.getAccountNameMap(userId);
        return CsvExportUtil.exportTransactions(txs, accountNames, "transactions");
    }

    public Path exportMonthlyReportCsv(User user, YearMonth month) throws IOException {
        MonthlySummary summary = generateMonthlySummary(user.getId(), month);
        List<String[]> budgetRows = new ArrayList<>();
        for (BudgetService.BudgetStatus bs : summary.budgetStatuses()) {
            budgetRows.add(new String[]{
                    bs.budget().getCategory(),
                    bs.budget().getLimitAmount().toPlainString(),
                    bs.spent().toPlainString(),
                    String.format(Locale.US, "%.1f%%", bs.utilizationPercent()),
                    bs.alertLevel().name()
            });
        }
        return CsvExportUtil.exportMonthlySummary(
                month.toString(),
                user.getCurrency(),
                summary.totalIncome(),
                summary.totalExpense(),
                summary.netSavings(),
                summary.expenseByCategory(),
                budgetRows
        );
    }
}
