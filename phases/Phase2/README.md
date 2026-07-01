# Phase 2 — Core Features

**Status: complete (78/78 tests passing)**
**Estimated effort: ~1 week**

This phase turns the compiling-but-empty shell from Phase 1 into a usable
expense tracker with a working dashboard, real receipt scanning flow, and
budget management.

---

## Goals

By the end of Phase 2:

- User can capture a receipt, see the OCR-parsed fields, correct any
  low-confidence ones, and save the expense
- User can manually add an expense without scanning
- Dashboard shows total spending, top categories (pie chart), and daily
  spending trend (line chart)
- User can set monthly budgets per category and see progress bars
- User can switch between multiple accounts and see per-account balance

---

## Deliverables

### UI — Layouts and resources
- `res/layout/activity_main.xml` — bottom-nav scaffold
- `res/layout/activity_scan.xml` — CameraX preview + capture button
- `res/layout/activity_expense_detail.xml` — review/edit form
- `res/layout/activity_settings.xml`
- `res/layout/fragment_dashboard.xml` — summary cards + charts
- `res/layout/fragment_expenses.xml` — recycler list with date headers
- `res/layout/fragment_budgets.xml` — budget cards with progress bars
- `res/layout/fragment_analytics.xml` — charts host
- `res/layout/item_expense.xml`, `item_category.xml`, `item_budget.xml`
- `res/values/strings.xml` — all user-facing strings (i18n-ready)
- `res/values/colors.xml` — Material 3 palette
- `res/values/themes.xml` — Theme.SmartWallet (light + dark)
- `res/drawable/ic_cat_*.xml` — category icons (vector)
- `res/menu/bottom_nav.xml`
- `res/navigation/main_nav_graph.xml`

### UI — Fragments and ViewModels
- `ui/dashboard/DashboardFragment.java` + `DashboardViewModel.java`
- `ui/expenses/ExpensesFragment.java` + `ExpensesViewModel.java`
- `ui/expenses/ExpensesAdapter.java`
- `ui/budget/BudgetsFragment.java` + `BudgetsViewModel.java`
- `ui/analytics/AnalyticsFragment.java` + `AnalyticsViewModel.java`
- Full bodies for `MainActivity`, `ScanActivity`, `ExpenseDetailActivity`,
  `SettingsActivity` (replacing the Phase 1 stubs)

### Scan flow — wires Phase 1 ML into the UI
- CameraX preview + ImageCapture in `ScanActivity`
- Gallery picker fallback
- Routes captured Bitmap through `ReceiptScanner` (Phase 1)
- Forwards `ParsedReceipt` to `ExpenseDetailActivity`
- Low-confidence fields highlighted with edit affordance

### Repositories (in addition to Phase 1's `ExpenseRepository`)
- `CategoryRepository`
- `AccountRepository`
- `BudgetRepository`
- `RecurringRuleRepository`

### Hilt — `ViewModelModule`
- Provides `ViewModelProvider.Factory` for Hilt-injected ViewModels

### Charts (MPAndroidChart)
- Pie chart adapter for category breakdown
- Line chart adapter for daily totals
- Bar chart adapter for month-over-month
- Custom value formatter using `MoneyUtil.format()`

### Unit tests added
- `BudgetCalculatorTest` — rollover, alert thresholds, period boundary edge cases
- `DateUtilTest` — week/month/year boundary correctness across timezones

---

## Dependencies on Phase 1

This phase only consumes Phase 1 artefacts; it doesn't modify the data layer
or ML components. Everything new lives under:
- `app/src/main/java/com/smartwallet/ui/**`
- `app/src/main/res/**`
- `app/src/main/java/com/smartwallet/data/repository/*Repository.java` (new files)

If any change to Phase 1 is needed (e.g. a missing DAO query), it's
treated as a Phase 1 fix and documented in this folder's `CHANGELOG.md`
when generated.

---

## Verification

- Manual: scan 5 real receipts (grocery, restaurant, fuel, online order
  printout, handwritten); verify ≥4/5 produce a useable parse without
  manual correction
- Manual: add a monthly budget, log an expense in that category, verify
  the dashboard progress bar updates
- Manual: switch theme between light/dark — no contrast issues
- Espresso (deferred to Phase 6): add-expense end-to-end test
- JUnit: budget calculator, date utility — full coverage
