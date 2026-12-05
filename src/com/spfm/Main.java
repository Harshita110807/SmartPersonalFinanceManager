package com.spfm;

import com.spfm.config.MongoConfig;
import com.spfm.dao.AccountDAO;
import com.spfm.dao.BudgetDAO;
import com.spfm.dao.RecurringTransactionDAO;
import com.spfm.dao.SavingsGoalDAO;
import com.spfm.dao.TransactionDAO;
import com.spfm.dao.UserDAO;
import com.spfm.model.User;
import com.spfm.service.AccountService;
import com.spfm.service.AnalyticsReportService;
import com.spfm.service.AuthService;
import com.spfm.service.BudgetService;
import com.spfm.service.RecurringTransactionService;
import com.spfm.service.SavingsGoalService;
import com.spfm.service.TransactionService;
import com.spfm.ui.AccountMenu;
import com.spfm.ui.AnalyticsMenu;
import com.spfm.ui.AuthMenu;
import com.spfm.ui.BudgetMenu;
import com.spfm.ui.DashboardUI;
import com.spfm.ui.RecurringMenu;
import com.spfm.ui.SavingsGoalMenu;
import com.spfm.ui.TransactionMenu;
import com.spfm.util.ConsoleUtil;

/**
 * Entry point for the Smart Personal Finance Manager application.
 */
public class Main {

    public static void main(String[] args) {
        Runtime.getRuntime().addShutdownHook(new Thread(MongoConfig::close));

        ConsoleUtil.printInfo("Connecting to MongoDB (" + MongoConfig.getMaskedConnectionUri()
                + ", db=" + MongoConfig.getDatabaseName() + ")...");
        MongoConfig.initialize();

        if (!MongoConfig.testConnection()) {
            ConsoleUtil.printError("Could not connect to MongoDB at " + MongoConfig.getMaskedConnectionUri());
            ConsoleUtil.printInfo("Start local MongoDB on macOS with: brew services start mongodb-community@7.0");
            ConsoleUtil.printInfo("Or set MONGODB_URI / config/app.properties before running again.");
            MongoConfig.close();
            System.exit(1);
        }
        ConsoleUtil.printSuccess("Connected to MongoDB database: " + MongoConfig.getDatabaseName());

        // Initialize DAOs
        UserDAO userDAO = new UserDAO();
        AccountDAO accountDAO = new AccountDAO();
        TransactionDAO transactionDAO = new TransactionDAO();
        BudgetDAO budgetDAO = new BudgetDAO();
        SavingsGoalDAO savingsGoalDAO = new SavingsGoalDAO();
        RecurringTransactionDAO recurringDAO = new RecurringTransactionDAO();

        // Initialize Services (7 Modules)
        AuthService authService = new AuthService(userDAO);
        AccountService accountService = new AccountService(accountDAO, transactionDAO);
        TransactionService transactionService = new TransactionService(transactionDAO, accountDAO);
        BudgetService budgetService = new BudgetService(budgetDAO, transactionDAO);
        SavingsGoalService savingsGoalService = new SavingsGoalService(savingsGoalDAO, accountDAO, transactionDAO);
        RecurringTransactionService recurringService =
                new RecurringTransactionService(recurringDAO, accountDAO, transactionDAO);
        AnalyticsReportService analyticsService =
                new AnalyticsReportService(accountService, transactionDAO, budgetService, savingsGoalDAO);

        // Initialize UI Menus
        AuthMenu authMenu = new AuthMenu(authService);
        AccountMenu accountMenu = new AccountMenu(accountService);
        TransactionMenu transactionMenu = new TransactionMenu(transactionService, accountService, budgetService);
        BudgetMenu budgetMenu = new BudgetMenu(budgetService);
        SavingsGoalMenu savingsGoalMenu = new SavingsGoalMenu(savingsGoalService, accountService);
        RecurringMenu recurringMenu = new RecurringMenu(recurringService, accountService);
        AnalyticsMenu analyticsMenu = new AnalyticsMenu(analyticsService);

        DashboardUI dashboardUI = new DashboardUI(
                authMenu,
                accountMenu,
                transactionMenu,
                budgetMenu,
                savingsGoalMenu,
                recurringMenu,
                analyticsMenu,
                analyticsService,
                recurringService
        );

        while (true) {
            User currentUser = authMenu.showWelcomeMenu();
            if (currentUser == null) {
                ConsoleUtil.printInfo("Goodbye!");
                break;
            }
            dashboardUI.startSession(currentUser);
        }

        MongoConfig.close();
    }
}
