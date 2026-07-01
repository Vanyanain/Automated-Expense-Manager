# Architecture

Smart Wallet Pro is an offline-first Android expense manager with optional
cloud helpers. This document is the refreshed system overview as built across
Phases 1–6.

## High-level

```
┌─────────────────────────── Android app (Java 11) ───────────────────────────┐
│  UI (Activities/Fragments, MVVM)                                             │
│    Dashboard · Expenses · Budgets · Analytics · Scan · Auth · Settings       │
│    More hub → Groups · Goals · Subscriptions · Shopping · Reports            │
│    Drafts · VoiceAdd · Widget                                                │
│      │ observes LiveData                                                     │
│  ViewModels (Hilt @HiltViewModel)                                            │
│      │ calls                                                                 │
│  Repositories (@Singleton)                                                   │
│    Expense · Category · Account · Budget · Split · Savings · Recurring ·     │
│    Shopping · Auth · Backup · ExchangeRate · Insights · AccountDeletion      │
│      │                         │                                             │
│  Room + SQLCipher          Retrofit/OkHttp ── Firebase ID token interceptor  │
│  (encrypted local DB)          │                                             │
│  Pure-Java logic (ml/, util/): ReceiptParser, CategoryClassifier, MoneyUtil, │
│    SettleUpCalculator, SubscriptionDetector, CurrencyConverter, SmsParser,   │
│    VoiceCommandParser, AnomalyDetector, HealthScoreCalculator, exporters     │
└──────────────────────────────────────────────────────────────────────────────┘
                                    │ HTTPS (Bearer Firebase ID token)
                          ┌─────────▼──────────┐
                          │ Spring Boot backend │  (Azure App Service)
                          │  RatesController     │
                          │  BackupController    │  → Azure Blob Storage
                          │  PdfReportController  │
                          │  FirebaseAuthFilter   │  verifies tokens
                          └──────────────────────┘
```

## Key decisions

- **Offline-first.** The app is fully functional with no network. Room +
  SQLCipher is the source of truth; the backend only provides stateless helpers
  (FX rates, encrypted blob backup, server-side PDF) and never holds primary
  data.
- **Money as integer minor units** (`long`), never floating point. `MoneyUtil`
  centralizes conversion/formatting with per-currency minor-unit factors.
- **Pure-Java core.** All non-trivial logic (parsing, classification,
  settle-up, anomaly detection, health score) lives in dependency-free classes
  so it is unit-tested on the JVM (185 checks) without an emulator.
- **MVVM + Hilt.** ViewModels expose LiveData; repositories are singletons;
  DAOs are provided from the Room database in `AppModule`.
- **Security.** PIN is salted-hashed in EncryptedSharedPreferences; the DB
  passphrase is stored in the Android Keystore; auth is Firebase; the backend
  verifies every request's Firebase ID token.

## Data model

14 Room entities: Expense, Category, Account, Budget, RecurringRule,
SplitGroup, SplitShare, SavingsGoal, SavingsContribution, ShoppingList,
ShoppingItem, plus projections (CategoryTotal, DailyTotal, MerchantTotal,
SavingsGoalWithProgress, ShoppingListSummary, MemberBalance). The schema is at
version 1; later phases added fields (`taxDeductible`, `pending`) before first
ship, so no migration was needed yet.

## Background work

WorkManager (Hilt-integrated): daily FX-rate refresh, weekly opt-in backup,
daily recurring-rule materialization. Notifications use seven per-type channels.

## Module/package map

- `ml/` — pure algorithms
- `util/` — MoneyUtil, DateUtil, exporters, NotificationHelper, CrashReporter, AnalyticsTracker
- `data/local/` — Room DB, DAOs, entities, prefs stores
- `data/remote/` — Retrofit API, DTOs, interceptor, converter
- `data/repository/` — repositories
- `ui/` — feature packages (dashboard, expenses, budgets, analytics, scan, auth, settings, more, groups, goals, subscriptions, shopping, reports, drafts)
- `widgets/`, `receivers/`, `services/`, `workers/`, `security/`, `di/`
- `backend/` — Spring Boot 3 service
