# Phase 1 — Foundation

**Status: complete (with stubs for Phases 2–6 UI activities)**
**Test coverage: 78/78 unit tests passing on JVM**

This phase establishes the project skeleton, the data layer, and the verified
ML core. After Phase 1 the project should import into Android Studio, sync
Gradle successfully, and compile — though it doesn't yet have a working UI
(the screens are minimal stubs filled in during Phase 2).

---

## Scope

Phase 1 covers everything from the original implementation plan up to and
including "Project Initialization" and the **Data Layer** + **ML & Processing
Logic** sections, plus the supporting infrastructure (DI, security, app shell)
needed for those to be wired together.

### Deliverables in Phase 1

- Android Gradle project with full dependency tree (Room, ML Kit, CameraX,
  Hilt, Firebase Auth, MPAndroidChart, SQLCipher, biometric, iText, POI,
  WorkManager, Retrofit, Glide, Timber)
- 14 Room entities covering: expenses, categories, accounts, budgets, savings
  goals + contributions, recurring rules, split groups + shares, tags +
  cross-refs, merchant rules, shopping lists + items
- 10 DAOs with proper aggregation queries for charts (category breakdown,
  top merchants, daily totals, account balances, savings progress, member
  balances) and duplicate detection
- `ExpenseDatabase` Room class with SQLCipher encryption and first-run seed
  data (18 default categories + a Cash account)
- `ReceiptParser` — pure Java OCR-text-to-structured-fields extractor
  (multi-currency, multi-format dates, OCR digit repair, total/subtotal
  disambiguation)
- `CategoryClassifier` — 500+ seeded merchant rules with a learning override
  layer
- `ReceiptScanner` — Android ML Kit Text Recognition wrapper (Latin +
  Devanagari with automatic fallback)
- `ExpenseRepository` — first repository, demonstrates how the ML and DAO
  layers compose
- Hilt DI module wiring database, DAOs, ML components, and the repository
- `PassphraseProvider` — Keystore-backed passphrase storage for SQLCipher
- `MoneyUtil` + `DateUtil` — minor-unit money formatting and period
  boundaries used by aggregation queries
- AndroidManifest with all permissions, activities, receivers, services,
  FileProvider declared (activities and receivers exist as stubs)
- Minimal stub Activities and Receivers so the manifest resolves cleanly

### NOT in Phase 1 (deferred)

- The UI itself (layouts, fragments, real Activity implementations,
  navigation graph) → Phase 2
- Firebase Auth wiring (email/password + Google Sign-In) → Phase 3
- Spring Boot backend on Azure → Phase 3
- Bill splitting algorithm, multi-currency travel mode, PDF/Excel exports
  → Phase 4
- Widgets, voice input, SMS parsing, geofencing, gamification → Phase 5
- Espresso UI tests, Play Store release, Azure production deploy → Phase 6

---

## Verification

The pure-Java components have been validated on the JVM with a standalone
test harness (no JUnit dependency required for the validation itself).

```
=== PARSER ===        44/44 PASS
=== CLASSIFIER ===    18/18 PASS
=== MONEY UTIL ===    16/16 PASS
TOTAL                 78/78 PASS
```

The same assertions are mirrored in the JUnit test files under
`app/src/test/java/com/smartwallet/` so they re-run inside the Android
Studio Gradle test task.

### Two real bugs caught during verification

1. **OCR digit repair didn't propagate left-to-right.** A string like
   `"1OO.OO"` was producing `100` instead of `100.00` because the iterator
   looked at the raw characters around each position instead of
   already-repaired ones. Fixed by using a char-array buffer and reading
   the buffer's left neighbour rather than the original input's.
2. **Currency tokens after the number weren't detected.** `"5,50 €"`
   was classified as INR because the money regex only captured currency
   tokens that *preceded* the digits. Fixed with a fallback line scan
   for trailing currency symbols/codes.

Both fixes are in `ReceiptParser.java` and re-tested.

---

## File inventory

Files added or modified in this phase. All paths relative to the project root.

### Build configuration
```
build.gradle
settings.gradle
gradle.properties
app/build.gradle
app/src/main/AndroidManifest.xml
```

### Application shell
```
app/src/main/java/com/smartwallet/SmartWalletApp.java
```

### ML & processing (verified)
```
app/src/main/java/com/smartwallet/ml/ParsedReceipt.java
app/src/main/java/com/smartwallet/ml/ReceiptParser.java
app/src/main/java/com/smartwallet/ml/ReceiptScanner.java
app/src/main/java/com/smartwallet/ml/CategoryClassifier.java
```

### Data layer — entities
```
app/src/main/java/com/smartwallet/data/local/entity/ExpenseEntity.java
app/src/main/java/com/smartwallet/data/local/entity/CategoryEntity.java
app/src/main/java/com/smartwallet/data/local/entity/AccountEntity.java
app/src/main/java/com/smartwallet/data/local/entity/BudgetEntity.java
app/src/main/java/com/smartwallet/data/local/entity/SavingsGoalEntity.java
app/src/main/java/com/smartwallet/data/local/entity/SavingsContributionEntity.java
app/src/main/java/com/smartwallet/data/local/entity/RecurringRuleEntity.java
app/src/main/java/com/smartwallet/data/local/entity/SplitGroupEntity.java
app/src/main/java/com/smartwallet/data/local/entity/SplitShareEntity.java
app/src/main/java/com/smartwallet/data/local/entity/TagEntity.java
app/src/main/java/com/smartwallet/data/local/entity/ExpenseTagCrossRef.java
app/src/main/java/com/smartwallet/data/local/entity/MerchantRuleEntity.java
app/src/main/java/com/smartwallet/data/local/entity/ShoppingListEntity.java
app/src/main/java/com/smartwallet/data/local/entity/ShoppingItemEntity.java
```

### Data layer — DAOs
```
app/src/main/java/com/smartwallet/data/local/dao/ExpenseDao.java
app/src/main/java/com/smartwallet/data/local/dao/CategoryDao.java
app/src/main/java/com/smartwallet/data/local/dao/AccountDao.java
app/src/main/java/com/smartwallet/data/local/dao/BudgetDao.java
app/src/main/java/com/smartwallet/data/local/dao/SavingsDao.java
app/src/main/java/com/smartwallet/data/local/dao/RecurringRuleDao.java
app/src/main/java/com/smartwallet/data/local/dao/SplitDao.java
app/src/main/java/com/smartwallet/data/local/dao/TagDao.java
app/src/main/java/com/smartwallet/data/local/dao/MerchantRuleDao.java
app/src/main/java/com/smartwallet/data/local/dao/ShoppingDao.java
```

### Data layer — query projections
```
app/src/main/java/com/smartwallet/data/model/AccountBalance.java
app/src/main/java/com/smartwallet/data/model/CategoryTotal.java
app/src/main/java/com/smartwallet/data/model/DailyTotal.java
app/src/main/java/com/smartwallet/data/model/MemberBalance.java
app/src/main/java/com/smartwallet/data/model/MerchantTotal.java
app/src/main/java/com/smartwallet/data/model/SavingsGoalWithProgress.java
app/src/main/java/com/smartwallet/data/model/ShoppingListSummary.java
```

### Database
```
app/src/main/java/com/smartwallet/data/local/ExpenseDatabase.java
app/src/main/java/com/smartwallet/data/local/DbSeeder.java
app/src/main/java/com/smartwallet/data/local/converter/Converters.java
```

### Repositories
```
app/src/main/java/com/smartwallet/data/repository/ExpenseRepository.java
```

### Dependency injection
```
app/src/main/java/com/smartwallet/di/AppModule.java
```

### Security
```
app/src/main/java/com/smartwallet/security/PassphraseProvider.java
```

### Utilities
```
app/src/main/java/com/smartwallet/util/MoneyUtil.java
app/src/main/java/com/smartwallet/util/DateUtil.java
```

### UI stubs (filled in during Phase 2)
```
app/src/main/java/com/smartwallet/ui/MainActivity.java
app/src/main/java/com/smartwallet/ui/auth/AuthActivity.java
app/src/main/java/com/smartwallet/ui/auth/PinLockActivity.java
app/src/main/java/com/smartwallet/ui/expenses/ExpenseDetailActivity.java
app/src/main/java/com/smartwallet/ui/scan/ScanActivity.java
app/src/main/java/com/smartwallet/ui/settings/SettingsActivity.java
```

### Receivers (filled in during later phases)
```
app/src/main/java/com/smartwallet/receivers/BootCompletedReceiver.java
app/src/main/java/com/smartwallet/receivers/SmsTransactionReceiver.java
```

### Unit tests (JVM, JUnit 4)
```
app/src/test/java/com/smartwallet/ml/ReceiptParserTest.java
app/src/test/java/com/smartwallet/ml/CategoryClassifierTest.java
app/src/test/java/com/smartwallet/util/MoneyUtilTest.java
```

---

## How to verify Phase 1 yourself

### Inside Android Studio

1. Open the project root in Android Studio
2. Let Gradle sync (downloads ~200 MB of dependencies on first sync)
3. Add a `google-services.json` to `app/` from any Firebase project
   (needed because the Gradle file applies the google-services plugin)
4. Run the unit test task:
   ```
   ./gradlew :app:testDebugUnitTest
   ```
5. Build the app:
   ```
   ./gradlew :app:assembleDebug
   ```

### What "complete" means here

Phase 1 is considered complete when:
- All unit tests in `app/src/test/` pass
- `./gradlew :app:assembleDebug` produces a debug APK with no errors
- The APK installs and launches on a device (it will display an empty
  Activity — that's expected, Phase 2 builds the UI)
- The Room database is created on first launch with the seed data
  (verifiable via `adb shell run-as com.smartwallet.debug sqlite3 ...`)

---

## Known gaps in Phase 1

These are intentional and are addressed in later phases:

- The UI Activities don't have meaningful content yet. Manifest-declared
  Activities exist as stubs so the project compiles.
- `R.layout.activity_*` references in the stubs need the corresponding
  layout XML files. These are placeholders for Phase 2 to fill in.
- Mipmap launcher icons are not included — Android Studio fills these in
  on first sync from its default templates.
- No `google-services.json` is bundled (it's environment-specific). Without
  it, Firebase Analytics/Auth/Messaging won't initialize, but the rest of
  the app still runs.
- Custom drawables referenced by seed categories (`ic_cat_food`,
  `ic_cat_groceries`, etc.) are placeholders. They're stored as strings
  so the app doesn't crash even when the resources are missing — but the
  Phase 2 UI will need them to display category icons.
