# Phase 4 — Advanced Features

**Status: complete (127 checks passing)**
**Estimated effort: ~1 week**

This phase delivers the features that elevate the app from "expense tracker"
to "personal finance suite": bill splitting, multi-currency, exports,
savings goals, and subscription management.

---

## Deliverables

### Bill splitting (groups)
- `ui/groups/GroupsFragment.java` — list of active groups with balances
- `ui/groups/GroupDetailActivity.java` — group expenses, activity feed, balances
- `ui/splits/SplitEditorActivity.java` — equal / percentage / share / itemized splits
- `data/repository/SplitRepository.java`
- `ml/SettleUpCalculator.java` — pure-Java algorithm that minimizes the
  number of transactions needed to settle all balances
- Share via WhatsApp/SMS/email — `Intent.ACTION_SEND` with a textual summary
- Per-member balance computation across multiple expenses in a group

### Multi-currency + travel mode
- `util/CurrencyConverter.java` — wraps `ExchangeRateRepository` from Phase 3
- Travel mode toggle in Settings — when ON, scanned receipts in a foreign
  currency are stored with both `originalAmountMinor`/`originalCurrency` and
  converted home-currency `amountMinor`
- Dashboard always shows totals in home currency
- Expense detail shows both values when present

### Reports & exports
- `ui/reports/ReportsFragment.java`
- `util/PdfExporter.java` — iText-based PDF generation, server-rendered
  variant uses Phase 3 backend
- `util/ExcelExporter.java` — Apache POI XLSX with formulas
- `util/CsvExporter.java`
- Custom report builder: date range, accounts, categories, tags
- Receipt zip export — bundles selected expenses' receipt images
- Scheduled email reports (uses Phase 3 backend + Azure Function)

### Savings goals
- `ui/goals/GoalsFragment.java` — progress cards with target date
- `ui/goals/GoalDetailActivity.java` — contribution history, milestone markers
- `data/repository/SavingsRepository.java`
- Suggest auto-contributions based on income/expense delta

### Subscriptions & recurring expenses
- `ui/subscriptions/SubscriptionsFragment.java` — dashboard of recurring
  rules with total monthly/yearly cost
- `ui/subscriptions/RecurringRuleEditorActivity.java`
- `workers/RecurringMaterializerWorker.java` — runs daily, materializes
  due `RecurringRuleEntity` rows into real `ExpenseEntity` rows
- `ml/SubscriptionDetector.java` — analyzes expense history to suggest
  candidate subscriptions (same merchant + amount appearing at consistent
  intervals)
- Renewal reminders via AlarmManager
- Free-trial countdown widgets

### Shopping lists
- `ui/shopping/ShoppingListsFragment.java`
- `ui/shopping/ShoppingListDetailActivity.java`
- Convert completed list → expense
- Price history per item (uses a new `ItemPriceEntity` if added)

### Tax-ready exports
- Tag any expense as `tax-deductible`
- Generate a tax-year-bounded PDF + receipt-image zip

### Unit tests added
- `SettleUpCalculatorTest` — covers 2/3/4/5/6-member groups, asymmetric
  payments, partial settlements, edge cases (1 member, zero balances)
- `SubscriptionDetectorTest` — recurring pattern detection precision/recall
- `CurrencyConverterTest` — conversion with stale rates, missing rates

---

## Dependencies

- Phase 1: data layer + ML
- Phase 2: UI shell, navigation
- Phase 3: backend (for server-rendered PDFs, scheduled report Function)

---

## Verification

- Create a 4-person trip group, add 8 expenses with different payers and
  split methods, verify settle-up suggests minimum transactions
- Switch travel mode on, scan a USD receipt while INR is home currency,
  verify both values are stored and shown
- Generate a PDF report for last month, open it, verify it includes the
  expected receipts and totals
- Add a subscription manually, verify renewal notification fires at the
  correct time
- Mark 5 expenses as tax-deductible, generate the year-end tax report,
  verify only those 5 are in it
