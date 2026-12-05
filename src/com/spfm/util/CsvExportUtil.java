package com.spfm.util;

import com.spfm.model.Transaction;
import org.bson.types.ObjectId;

import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Exports transactions and financial analytics reports to CSV files under exports/.
 */
public final class CsvExportUtil {

    private static final DateTimeFormatter FILE_TS = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private CsvExportUtil() {
    }

    public static Path exportTransactions(List<Transaction> transactions,
                                          Map<ObjectId, String> accountNames,
                                          String prefix) throws IOException {
        Path exportDir = ensureExportDir();
        String filename = prefix + "_" + LocalDateTime.now().format(FILE_TS) + ".csv";
        Path outFile = exportDir.resolve(filename);

        try (BufferedWriter writer = Files.newBufferedWriter(outFile, StandardCharsets.UTF_8)) {
            writer.write("TransactionId,Date,Type,Category,Account,Amount,Description");
            writer.newLine();
            for (Transaction tx : transactions) {
                String accountName = accountNames.getOrDefault(tx.getAccountId(), "Unknown");
                writer.write(String.join(",",
                        escapeCsv(tx.getId() != null ? tx.getId().toHexString() : ""),
                        escapeCsv(tx.getTransactionDate() != null ? tx.getTransactionDate().toString() : ""),
                        escapeCsv(tx.getType() != null ? tx.getType().name() : ""),
                        escapeCsv(tx.getCategory()),
                        escapeCsv(accountName),
                        escapeCsv(tx.getAmount() != null ? tx.getAmount().toPlainString() : "0.00"),
                        escapeCsv(tx.getDescription())
                ));
                writer.newLine();
            }
        }
        return outFile;
    }

    public static Path exportMonthlySummary(String monthYear,
                                            String currency,
                                            BigDecimal totalIncome,
                                            BigDecimal totalExpense,
                                            BigDecimal netSavings,
                                            Map<String, BigDecimal> categoryExpenses,
                                            List<String[]> budgetRows) throws IOException {
        Path exportDir = ensureExportDir();
        String filename = "monthly_report_" + monthYear + "_" + LocalDateTime.now().format(FILE_TS) + ".csv";
        Path outFile = exportDir.resolve(filename);

        try (BufferedWriter writer = Files.newBufferedWriter(outFile, StandardCharsets.UTF_8)) {
            writer.write("Section,Key,Value1,Value2,Value3,Value4");
            writer.newLine();
            writer.write("SUMMARY,Month," + escapeCsv(monthYear) + ",,,");
            writer.newLine();
            writer.write("SUMMARY,Currency," + escapeCsv(currency) + ",,,");
            writer.newLine();
            writer.write("SUMMARY,Total Income," + totalIncome.toPlainString() + ",,,");
            writer.newLine();
            writer.write("SUMMARY,Total Expense," + totalExpense.toPlainString() + ",,,");
            writer.newLine();
            writer.write("SUMMARY,Net Savings," + netSavings.toPlainString() + ",,,");
            writer.newLine();

            for (Map.Entry<String, BigDecimal> entry : categoryExpenses.entrySet()) {
                writer.write("EXPENSE_BY_CATEGORY," + escapeCsv(entry.getKey()) + ","
                        + entry.getValue().toPlainString() + ",,,");
                writer.newLine();
            }

            for (String[] row : budgetRows) {
                writer.write("BUDGET,"
                        + escapeCsv(row.length > 0 ? row[0] : "") + ","
                        + escapeCsv(row.length > 1 ? row[1] : "") + ","
                        + escapeCsv(row.length > 2 ? row[2] : "") + ","
                        + escapeCsv(row.length > 3 ? row[3] : "") + ","
                        + escapeCsv(row.length > 4 ? row[4] : ""));
                writer.newLine();
            }
        }
        return outFile;
    }

    private static Path ensureExportDir() throws IOException {
        Path dir = Path.of("exports");
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
        }
        return dir;
    }

    private static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
