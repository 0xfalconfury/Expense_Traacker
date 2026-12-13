
# 💳 Subscription & Recurring Expense Tracker

A modern **JavaFX desktop application** for managing recurring subscriptions, monitoring expenses, forecasting future payments, and staying ahead of upcoming renewals.

Built with **Java 21, JavaFX 21, SQLite, Jackson, and Apache Maven**, this application provides a centralized dashboard to track subscription expenses, analyze spending patterns, and manage recurring payments efficiently.

---

## 🚀 Key Features

### 📊 Dashboard & Financial Analytics
- **Monthly Burn Rate:** Calculates normalized monthly spending across active and trial subscriptions.
- **Yearly Burn Rate:** Projects annual recurring subscription expenses.
- **Upcoming Renewals:** Displays the number of upcoming payments and their total amount.
- **Configurable Lookahead:** Choose between 7, 14, or 30 days.
- **Paused & Cancelled Subscriptions:** Tracks inactive subscriptions and potential monthly savings.
- **Multi-Currency Support:** Detects multiple active currencies and provides isolated KPI calculations with per-currency monthly breakdowns.
- **Financial Precision:** Uses `BigDecimal` for accurate monetary calculations.

### 📈 Interactive Charts
- **Category Breakdown:** Visualizes monthly subscription expenses using a JavaFX `PieChart`.
- **Monthly vs. Yearly Comparison:** Compares recurring expenses using a JavaFX `BarChart`.
- **Six-Month Renewal Forecast:** Projects scheduled subscription renewals over the next six months.
- **Smart Forecasting:** Respects subscription start dates, end dates, billing frequencies, and renewal schedules.

### 📋 Subscription Management
- Create, edit, and delete subscriptions.
- Pause and resume recurring subscriptions.
- Mark subscriptions as paid to automatically advance their billing cycle.
- Search subscriptions by name.
- Filter by status, category, and billing cycle.
- Sort table columns for easier management.
- Confirmation prompts for destructive actions.

**Supported Billing Cycles:**

| Billing Cycle | Description |
|---|---|
| WEEKLY | Every 7 days |
| BIWEEKLY | Every 14 days |
| MONTHLY | Every month |
| QUARTERLY | Every 3 months |
| SEMI_ANNUAL | Every 6 months |
| ANNUAL | Every year |
| CUSTOM_DAYS | Custom interval from 1–3650 days |

### 🔔 Renewal Alerts & Notifications
- Prioritizes overdue subscriptions.
- Highlights subscriptions due today.
- Identifies trials approaching their end dates.
- Highlights upcoming renewals.
- Supports individual alert lead times through `alertLeadDays`.
- Displays alerts on both the dashboard and a dedicated Renewal Alerts tab.
- Combines individual alert preferences with the configurable dashboard lookahead window.

**Alert Priority:**

1. 🔴 OVERDUE
2. 🟠 DUE TODAY
3. 🟡 TRIAL ENDING
4. 🔵 DUE SOON

### 📁 Data Import & Export
- Export subscription records to CSV.
- Import subscription records from CSV.
- Export subscription records to JSON.
- Import subscription records from JSON.
- RFC 4180-compliant CSV handling.
- ISO-8601 `LocalDate` serialization for JSON.
- Row-level validation during imports.
- Automatically skips malformed records and reports validation errors.

### 🗄️ Local Database Persistence
- SQLite-based local storage.
- Automatic database initialization.
- Indexed database tables for efficient queries.
- Parameterized SQL queries.
- Background database operations to keep the JavaFX Application Thread responsive.
- Persistent storage across application restarts.

### 🧪 Sample Data & Utilities
- Load Sample Data for testing and demonstration.
- Clear Data with confirmation.
- Input validation for subscription details.
- Date and billing-cycle validation utilities.

---

## 🛠️ Technology Stack

| Technology | Version | Purpose |
|---|---|---|
| Java | 21 | Core programming language |
| JavaFX | 21.0.5 | Desktop user interface |
| SQLite | 3.47.1.0 | Local database |
| Jackson | 2.18.1 | JSON serialization |
| JUnit | 5.11.3 | Unit testing |
| Apache Maven | 3.9+ | Build and dependency management |
| JavaFX Maven Plugin | 0.0.8 | Application execution |

### Core Dependencies

- `javafx-controls`
- `javafx-fxml`
- `javafx-graphics`
- `sqlite-jdbc`
- `jackson-databind`
- `jackson-datatype-jsr310`
- `junit-jupiter`

---

## 📂 Project Structure

```text
subscription-recurring-expense-tracker/
│
├── pom.xml
│
└── src/
    │
    ├── main/
    │   │
    │   ├── java/com/subtracker/
    │   │   │
    │   │   ├── app/
    │   │   │   ├── Launcher.java
    │   │   │   └── SubscriptionTrackerApp.java
    │   │   │
    │   │   ├── model/
    │   │   │   ├── BillingCycle.java
    │   │   │   ├── BurnRateSummary.java
    │   │   │   ├── Category.java
    │   │   │   ├── PaymentMethod.java
    │   │   │   ├── RenewalAlert.java
    │   │   │   ├── Subscription.java
    │   │   │   └── SubscriptionStatus.java
    │   │   │
    │   │   ├── repository/
    │   │   │   └── SubscriptionRepository.java
    │   │   │
    │   │   ├── service/
    │   │   │   ├── BillingCalculatorService.java
    │   │   │   ├── DataPortabilityService.java
    │   │   │   ├── DatabaseService.java
    │   │   │   └── RenewalAlertService.java
    │   │   │
    │   │   ├── ui/
    │   │   │   ├── AnimationHelper.java
    │   │   │   ├── BadgeHelper.java
    │   │   │   ├── MainDashboardView.java
    │   │   │   ├── SampleDataFactory.java
    │   │   │   └── SubscriptionDialog.java
    │   │   │
    │   │   └── util/
    │   │       ├── AppPaths.java
    │   │       ├── CurrencyFormatter.java
    │   │       ├── DateUtils.java
    │   │       └── ValidationUtils.java
    │   │
    │   └── resources/
    │       └── com/subtracker/ui/
    │           └── styles.css
    │
    └── test/
        └── java/com/subtracker/
            │
            ├── service/
            │   ├── BillingCalculatorServiceTest.java
            │   ├── DataPortabilityAndRepositoryTest.java
            │   └── RenewalAlertServiceTest.java
            │
            └── util/
                ├── DateUtilsTest.java
                └── ValidationUtilsTest.java
```

---

## ⚙️ Getting Started

### Prerequisites

Make sure the following tools are installed:

- **JDK 21** or newer
- **Apache Maven 3.9** or newer
- Git (optional, for cloning the repository)

Verify your Java installation:

```bash
java -version
```

Verify Maven:

```bash
mvn -version
```

### 1. Clone the Repository

```bash
git clone https://github.com/your-username/subscription-recurring-expense-tracker.git
```

### 2. Navigate to the Project Directory

```bash
cd subscription-recurring-expense-tracker
```

### 3. Run the Application

```bash
mvn clean javafx:run
```

Maven will resolve the project dependencies, compile the source code, and launch the JavaFX desktop application.

---

## 🧪 Running Tests

Execute the complete JUnit 5 test suite:

```bash
mvn clean test
```

### Test Coverage

The test suite validates the application's core business logic and persistence functionality.

| Test Area | What Is Tested |
|---|---|
| Billing Calculations | BigDecimal normalization across all seven billing cycles |
| Date Calculations | Month-end clamping and leap-year renewals |
| Renewal Alerts | Overdue, due-today, trial-ending, and upcoming renewal detection |
| Validation | Amounts, date ranges, and custom billing intervals |
| SQLite Repository | Create, read, update, and delete operations |
| Data Portability | CSV and JSON import/export |
| Error Handling | Malformed import records and row-level validation |

**Important date scenarios include:**
- January 31 → February 28 → March 31.
- February 29 annual renewal handling.
- Expired subscription end dates.
- Trial expiration dates.
- Overdue renewal detection.

---

## 🗄️ Database & Storage

The application uses SQLite for local and persistent subscription storage.

**Default database location:**

Linux / macOS:

```text
~/.subscription-tracker/subscriptions.db
```

Windows:

```text
%USERPROFILE%\.subscription-tracker\subscriptions.db
```

### Database Highlights

- Automatically creates the application data directory.
- Initializes the SQLite database on first launch.
- Uses indexed tables for efficient data retrieval.
- Executes parameterized SQL queries.
- Performs database operations outside the JavaFX Application Thread.
- Stores subscription information locally.

No external database server is required.

---

## 💱 Financial Calculation Logic

The application normalizes recurring subscription amounts into monthly and yearly equivalents.

For example:

| Billing Cycle | Monthly Equivalent |
|---|---|
| Weekly | Amount × 52 ÷ 12 |
| Biweekly | Amount × 26 ÷ 12 |
| Monthly | Amount |
| Quarterly | Amount ÷ 3 |
| Semi-Annual | Amount ÷ 6 |
| Annual | Amount ÷ 12 |
| Custom Days | Amount × 365 ÷ (Custom Days × 12) |

Yearly burn rate is calculated using the normalized monthly amount multiplied by 12.

All monetary calculations use Java's `BigDecimal` to minimize floating-point precision errors.

**Currency handling:** Different currencies are not combined into a misleading single financial total. KPI and chart calculations isolate the primary currency, while additional currencies are presented through a separate monthly breakdown.

---

## 🏗️ Application Architecture

The project follows a layered architecture to maintain separation of concerns and improve maintainability.

```text
           JavaFX Presentation Layer
                     |
                     ▼
              Service Layer
                     |
          ┌──────────┴──────────┐
          ▼                     ▼
   Repository Layer      Business Logic
          |
          ▼
      SQLite Database
```

### Layer Responsibilities

| Layer | Responsibility |
|---|---|
| App | Application startup and JavaFX lifecycle |
| Model | Subscription entities, enums, and financial data structures |
| UI | Dashboard, dialogs, charts, and user interactions |
| Service | Billing calculations, alerts, database operations, and data portability |
| Repository | Subscription persistence and SQL operations |
| Util | Validation, formatting, date calculations, and application paths |

---

## 📌 Future Improvements

Potential enhancements for future releases:

- [ ] Desktop notifications for upcoming renewals.
- [ ] Automatic recurring payment reminders.
- [ ] Dark and light theme switching.
- [ ] Advanced spending analytics and historical reports.
- [ ] PDF financial report generation.
- [ ] Subscription spending trends and comparisons.
- [ ] Custom dashboard widgets.
- [ ] Encrypted database backups.
- [ ] Multi-profile support.
- [ ] Native application packaging for Windows, macOS, and Linux.

---

## 🔒 Privacy & Security

- Subscription records are stored locally using SQLite.
- No external database server is required.
- Financial calculations are performed locally.
- CSV and JSON exports allow users to manage their own data.

---

## 🤝 Contributing

Contributions, suggestions, and bug reports are welcome!

To contribute:

1. Fork the repository.
2. Create a feature branch.
3. Implement your changes.
4. Run the test suite.
5. Submit a pull request.

```bash
git checkout -b feature/your-feature-name
git commit -m "Add: your feature description"
git push origin feature/your-feature-name
```

---

## 📄 License

This project is currently distributed without a specified license.

If you intend to make it open source, consider adding an appropriate license file, such as the MIT License.

---

## 👨‍💻 Author

**Your Name**

Java Developer | Desktop Application Development

- GitHub: [@your-username](https://github.com/your-username)

---

<p align="center">
  <b>Subscription & Recurring Expense Tracker</b>
  <br>
  Take control of your subscriptions. Track smarter. Spend better.
</p>
