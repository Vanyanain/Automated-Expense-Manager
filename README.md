# Smart Wallet Pro

Android receipt-scanning expense manager with ML Kit OCR, Room (SQLite + SQLCipher),
MPAndroidChart, Firebase Auth, and an optional Azure-hosted helper backend on
the student free tier.

The project is organized as **one buildable Android project** with the
implementation plan split across six phase folders under
[`phases/`](phases/README.md). Phase 1 is complete and verified; Phases 2–6
are planned and documented.

---

## Current status

| Phase | Status | Tests |
|-------|--------|-------|
| 1 — Foundation | **complete** | 78/78 passing |
| 2 — Core features | planned | — |
| 3 — Auth & cloud | planned | — |
| 4 — Advanced | planned | — |
| 5 — Smart & polish | planned | — |
| 6 — Test & deploy | planned | — |

See [`phases/README.md`](phases/README.md) for the full overview.

---

## What Phase 1 delivers

The project should import into Android Studio, sync Gradle, and compile
into a debug APK after Phase 1. The APK launches into an empty Activity
(Phase 2 builds the UI) but the underlying ML, data, and security layers
are real and tested.

### Verified on JVM (78 passing assertions)

- **`ReceiptParser`** — multi-currency (INR/USD/EUR/GBP/JPY), multi-format
  date extraction, OCR digit repair, total/subtotal disambiguation,
  Indian lakh formatting, European decimal commas. 44/44 tests.
- **`CategoryClassifier`** — 500+ seed merchant→category rules across
  10 categories with a learning override layer. 18/18 tests.
- **`MoneyUtil`** — minor-unit arithmetic, multi-currency formatting
  (handles JPY/KRW = 0 decimals, BHD/KWD = 3 decimals). 16/16 tests.

### Designed and scaffolded (compiles, awaits UI in Phase 2)

- 14 Room entities — expenses, categories, accounts, budgets, savings,
  recurring rules, split groups, tags, merchant rules, shopping lists
- 10 DAOs with aggregation queries for charts and duplicate detection
- `ExpenseDatabase` with SQLCipher encryption and first-run seed data
- `ReceiptScanner` — ML Kit Text Recognition wrapper (Latin + Devanagari)
- `ExpenseRepository`, Hilt `AppModule`
- `PassphraseProvider` — Keystore-backed SQLCipher passphrase
- AndroidManifest with all permissions, activities, receivers, services

Full Phase 1 file inventory is in
[`phases/Phase1/MANIFEST.txt`](phases/Phase1/MANIFEST.txt).

---

## Project structure

```
SmartWalletPro/
├── README.md                    ← you are here
├── build.gradle                 (project)
├── settings.gradle
├── gradle.properties
│
├── app/                         ← single Android module (all phases build into this)
│   ├── build.gradle
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/smartwallet/
│       │   │   ├── SmartWalletApp.java
│       │   │   ├── data/        (entities, DAOs, database, repository, models)
│       │   │   ├── ml/          (ReceiptParser, ReceiptScanner, CategoryClassifier)
│       │   │   ├── di/          (Hilt AppModule)
│       │   │   ├── security/    (PassphraseProvider)
│       │   │   ├── util/        (MoneyUtil, DateUtil)
│       │   │   ├── ui/          (stubs, filled by Phase 2)
│       │   │   └── receivers/   (stubs, filled by Phases 4–5)
│       │   └── res/             (added by Phase 2)
│       ├── test/                (JVM unit tests)
│       └── androidTest/         (Espresso, added by Phase 6)
│
├── backend/                     ← Spring Boot for Azure (added by Phase 3)
│
├── docs/                        ← architecture, runbook (added by Phase 6)
│
└── phases/                      ← documentation-only phase split
    ├── README.md                (overview, status table)
    ├── Phase1/                  (complete — README + MANIFEST)
    ├── Phase2/                  (planned — README)
    ├── Phase3/                  (planned — README)
    ├── Phase4/                  (planned — README)
    ├── Phase5/                  (planned — README)
    └── Phase6/                  (planned — README)
```

---

## How to use this

### Open in Android Studio

1. Unzip the project somewhere convenient
2. **File → Open** the `SmartWalletPro` folder
3. Let Gradle sync (downloads ~200 MB on first sync)
4. Drop a `google-services.json` from any Firebase project into `app/`
   (required because the Gradle config applies the google-services plugin
   for Phase 3 prep; without it the build fails at sync time)

### Run the Phase 1 unit tests

```bash
./gradlew :app:testDebugUnitTest
```

This runs all JUnit tests under `app/src/test/`.

### Build the APK

```bash
./gradlew :app:assembleDebug
```

### What to expect when you launch the APK

- Splash → empty Activity (this is correct, the UI is built in Phase 2)
- The Room database is created on first launch with seed data
  (18 default categories + a Cash account)
- The database file is encrypted with SQLCipher using a passphrase stored
  in EncryptedSharedPreferences (backed by Android Keystore)
- Logging is verbose in debug builds (via Timber)

---

## Continuing the work

To execute the next phase:

1. Read [`phases/Phase2/README.md`](phases/Phase2/README.md)
2. Add the files it describes under the standard Gradle layout
3. Append each new file path to a new `phases/Phase2/MANIFEST.txt`
4. Update the status table in `phases/README.md`

Each phase's README is self-contained — scope, deliverables, dependencies
on earlier phases, and verification criteria.

---

## Verification snapshot

Phase 1 was validated on OpenJDK 21 with a standalone test harness:

```
=== PARSER ===        44/44 PASS
=== CLASSIFIER ===    18/18 PASS
=== MONEY UTIL ===    16/16 PASS
TOTAL                 78/78 PASS
```

The standalone harness is independent of JUnit; the equivalent JUnit
test classes are committed under `app/src/test/` so the same assertions
re-run inside Android Studio's Gradle test task.

### Bugs caught during verification (and fixed)

1. OCR digit repair didn't propagate left-to-right — `"1OO.OO"` was
   yielding `100` instead of `10000` (minor units). Fixed.
2. Currency tokens after the number weren't detected — `"5,50 €"` was
   classified as INR. Fixed with a fallback line scan.

Both fixes are in `ReceiptParser.java` and covered by regression tests.
