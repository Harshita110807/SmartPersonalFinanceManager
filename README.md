# Smart Personal Finance Manager

A layered Java 21 console application backed by **MongoDB (Sync Driver 5.2.1)** and **jBCrypt 0.4**, built without Maven, Gradle, Spring Boot, JDBC, or JUnit.

## Project Structure

```text
SmartPersonalFinanceManager/
├── .vscode/
│   └── settings.json          # JDK 21, src/, out/, lib/**/*.jar config
├── config/
│   └── app.properties         # MongoDB URI & database configuration
├── lib/                       # MongoDB Sync Driver 5.2.1 + jBCrypt 0.4 + SLF4J
├── src/
│   └── com/spfm/
│       ├── Main.java          # Application entry point
│       ├── config/            # MongoDB connection & configuration
│       ├── model/             # Domain models (User, Account, Transaction, Budget, SavingsGoal, RecurringTransaction)
│       ├── dao/               # MongoDB persistence & aggregation layer
│       ├── service/           # Business logic for all 7 modules
│       ├── ui/                # Interactive console menus & dashboard
│       └── util/              # BCrypt, validation, console UI & CSV export utilities
├── compile.sh                 # Compiles src/ into out/ with JDK 21
├── run.sh                     # Launches com.spfm.Main with out:lib/*
└── .gitignore
```

## Functional Modules

1. **User Authentication & Profile Management** — Register, BCrypt-hashed login, profile & monthly target updates, password change.
2. **Account & Wallet Management** — Create/manage Cash, Bank, Credit Card, Savings, and Investment accounts; inter-account transfers; net worth calculation.
3. **Income & Expense Transaction Tracking** — Record, filter, edit (with balance delta adjustment), and delete transactions with automatic account balance updates.
4. **Budgeting & Overspend Alerts** — Monthly category budgets with real-time MongoDB aggregation spending calculation and OK / WARNING / EXCEEDED status alerts.
5. **Savings Goals & Progress Tracking** — Target goals with account-linked contributions, visual progress bars, and automatic completion tracking.
6. **Recurring Bills & Income Automation** — Daily/Weekly/Monthly/Yearly rules with automated processing of all due items up to today.
7. **Financial Analytics & CSV Export** — Net worth, monthly cash-flow summary, category spending breakdown, savings rate, and CSV exports to `exports/`.

## Prerequisites (macOS)

- **JDK 21** (e.g., `brew install openjdk@21`)
- **MongoDB** running locally (`brew services start mongodb-community@7.0`) or configured via `MONGODB_URI` / `config/app.properties`

## Compile & Run

```zsh
chmod +x compile.sh run.sh
./compile.sh
./run.sh
```
