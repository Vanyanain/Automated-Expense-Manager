# Smart Wallet — Deploy & Run Guide

This covers everything needed to build, run, test, and ship the app as it stands at the end of **Phase 2** (working offline core: scan → parse → categorize → dashboard/charts/budgets). Azure and Play Store steps are included so you have the full path, but note that the cloud helpers and release pipeline are *implemented* in Phases 3 and 6 — here they're the setup you do once and the commands you'll reuse.

Everything in Phase 2 runs **100% offline**. You do not need Firebase or Azure to build and use the app. Those sections are optional until later phases.

---

## 0. What you need

| Tool | Version | Notes |
|---|---|---|
| Android Studio | Ladybug (2024.2) or newer | Includes the right AGP + JDK |
| JDK | 17 (bundled with Studio) | Project targets Java 11 bytecode |
| Android SDK | API 34 (compileSdk), min API 24 | Install via Studio SDK Manager |
| A device or emulator | API 24+ | Camera works best on a real device |
| Git | any | to clone/move the project |

Your MacBook M3 (8 GB RAM) runs this fine. Use a **physical Android phone over USB** for testing the scanner — the emulator's fake camera can't read a real receipt. If you only have the emulator, use the **Gallery** button in the scan screen with a receipt photo instead.

---

## 1. Open the project

1. Unzip `SmartWalletPro.zip`.
2. Android Studio → **File ▸ Open** → select the `SmartWalletPro/` folder (the one containing `settings.gradle`).
3. Wait for **Gradle sync**. First sync downloads all dependencies (Hilt, CameraX, MPAndroidChart from JitPack, Material, Room, ML Kit). This needs internet and takes a few minutes.

If sync fails on `MPAndroidChart`, confirm `build.gradle` (project root) has the JitPack repo — it does by default:
```gradle
repositories {
    google()
    mavenCentral()
    maven { url 'https://jitpack.io' }
}
```

---

## 2. Run the app (offline core)

1. Plug in your phone (USB debugging on) or start an emulator.
2. Select the `app` configuration, press **Run ▶** (`Ctrl/Cmd+R`).
3. The app launches on the **Dashboard**. It's empty until you add expenses.

### Try the full loop
- Tap the **+** FAB → camera opens (grant the camera permission).
- Point at a receipt and tap the shutter, **or** tap **Gallery** and pick a receipt photo.
- The parser fills merchant / amount / date and suggests a category. Low-confidence fields show a review hint.
- Tap **Save**. You're back on the list; the **Dashboard** pie/line charts and **Analytics** bars now reflect it.
- Swipe a row in **Expenses** to delete (with Undo). Set targets in **Budgets** to see progress bars.

### Seeded data
On first launch the DB seeds 18 categories and a "Cash" account (see `DbSeeder`). Budgets start empty.

---

## 3. Run the tests

The pure-logic layer (receipt parsing, category classification, money math) has **78 unit tests**. They run on the JVM — no device needed.

```bash
# from the project root
./gradlew :app:testDebugUnitTest
```

HTML report: `app/build/reports/tests/testDebugUnitTest/index.html`.

To run one class from Studio: right-click `app/src/test/java/com/smartwallet/ml/ReceiptParserTest` ▸ **Run**.

> Espresso UI tests arrive in Phase 6. Phase 2 ships unit tests only.

---

## 4. Build a debug APK

```bash
./gradlew :app:assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`. Install on a connected device:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## 5. Build a release APK / AAB (for Play Store)

### 5.1 Create a keystore (once)
```bash
keytool -genkey -v -keystore smartwallet-release.jks \
  -keyalg RSA -keysize 2048 -validity 10000 -alias smartwallet
```
Keep this file and its passwords safe — losing it means you can't update the app later.

### 5.2 Wire it in without committing secrets
Create `~/.gradle/gradle.properties` (or the project's, but **don't commit it**):
```properties
SWP_STORE_FILE=/absolute/path/smartwallet-release.jks
SWP_STORE_PASSWORD=********
SWP_KEY_ALIAS=smartwallet
SWP_KEY_PASSWORD=********
```
In `app/build.gradle`, the `signingConfigs.release` block reads these. (If it isn't there yet, add:)
```gradle
android {
    signingConfigs {
        release {
            storeFile file(project.findProperty("SWP_STORE_FILE") ?: "debug.keystore")
            storePassword project.findProperty("SWP_STORE_PASSWORD") ?: ""
            keyAlias project.findProperty("SWP_KEY_ALIAS") ?: ""
            keyPassword project.findProperty("SWP_KEY_PASSWORD") ?: ""
        }
    }
    buildTypes {
        release {
            minifyEnabled true
            shrinkResources true
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
            signingConfig signingConfigs.release
        }
    }
}
```

### 5.3 Build the bundle
```bash
./gradlew :app:bundleRelease   # -> app/build/outputs/bundle/release/app-release.aab
```
Upload the `.aab` to **Play Console** (see §8).

---

## 6. Firebase (needed for Auth in Phase 3, optional now)

The build references `google-services.json`. For Phase 2 you can run without real auth, but the plugin still wants the file. Two options:

**A. Add a real Firebase project (recommended, future-proof):**
1. <https://console.firebase.google.com> → **Add project**.
2. Add an Android app with package name `com.smartwallet` (check `applicationId` in `app/build.gradle`).
3. Download `google-services.json` → drop it in `app/`.
4. In Firebase **Authentication**, enable **Email/Password** and **Google** sign-in (used in Phase 3).

**B. Skip for now:** comment out the `com.google.gms.google-services` plugin line in `app/build.gradle` and the Firebase deps until you start Phase 3.

> `google-services.json` is gitignored — never commit it.

---

## 7. Azure (cloud helpers — Phase 3, optional)

The app is offline-first; Azure only hosts *stateless helpers* (PDF rendering, encrypted blob backup, scheduled jobs, telemetry). With a **student account** (Azure for Students, free tier) you get this far at no cost.

### 7.1 One-time setup
1. Sign up: <https://azure.microsoft.com/free/students> (no card needed with a valid student email).
2. Install the CLI and log in:
   ```bash
   brew install azure-cli      # macOS
   az login
   ```
3. Create a resource group:
   ```bash
   az group create --name smartwallet-rg --location centralindia
   ```

### 7.2 App Service (Spring Boot backend — built in Phase 3)
```bash
az appservice plan create --name swp-plan --resource-group smartwallet-rg --sku F1 --is-linux
az webapp create --resource-group smartwallet-rg --plan swp-plan \
  --name smartwallet-api-<unique> --runtime "JAVA:17-java17"
```
Deploy the jar (once the Phase 3 backend exists):
```bash
az webapp deploy --resource-group smartwallet-rg --name smartwallet-api-<unique> \
  --src-path backend/target/smartwallet-0.0.1.jar --type jar
```

### 7.3 Blob Storage (encrypted backups)
```bash
az storage account create --name swpstore<unique> --resource-group smartwallet-rg \
  --location centralindia --sku Standard_LRS
az storage container create --account-name swpstore<unique> --name backups
```

### 7.4 Functions + Key Vault + App Insights (Phases 3/5)
```bash
az keyvault create --name swp-kv-<unique> --resource-group smartwallet-rg
az monitor app-insights component create --app swp-insights \
  --location centralindia --resource-group smartwallet-rg
```
Store the connection strings in Key Vault; the app reads them at runtime — **never hard-code secrets in the APK.**

> On the F1 free tier the App Service sleeps when idle and has a daily quota. Fine for a student project; expect a cold-start delay on the first request.

---

## 8. Play Store release (Phase 6)

1. **Play Console** account: <https://play.google.com/console> (one-time \$25).
2. **Create app** → fill store listing, content rating, data-safety form (declare: camera for receipts, local storage; no data sold).
3. **Production ▸ Create release** → upload the `app-release.aab` from §5.3.
4. Add screenshots (dashboard, scan, budgets), a 512×512 icon, a feature graphic.
5. Submit for review. First review can take a few days.

> Because the app does on-device OCR and stores data locally (SQLCipher-encrypted), the data-safety form is simple: data stays on device unless the user enables cloud backup (Phase 3).

---

## 9. Phase 3 — Auth, lock & cloud (what's new)

Phase 3 adds the sign-in gate, app lock, and the optional Azure backend.

### Sign in / sign up
- The launcher is now `AuthActivity`. On first run you see a sign-in screen.
- **Email/password** and **Continue with Google** both work once Firebase is set up (§6). Google Sign-In also needs the SHA-1 of your signing key registered in Firebase:
  ```bash
  ./gradlew signingReport      # copy the SHA1, add it in Firebase console under your app
  ```
- Already signed in? The app skips straight to the dashboard (session resume).
- Sign out from the dashboard's **gear icon -> Settings -> Sign out**.

### App lock (biometric + PIN)
- Settings -> Security -> **App PIN** sets a 4-digit PIN (stored only as a salted SHA-256 hash in EncryptedSharedPreferences, never plaintext).
- Toggle **Unlock with biometric** (requires a PIN as fallback first).
- **Auto-lock** timeout: 0 / 1 / 5 / 15 min. After that long in the background, the lock screen returns on resume. The recents thumbnail is blurred (FLAG_SECURE) whenever a lock is set.

### Backend (optional, see AZURE_SETUP.md)
- Run it locally first:
  ```bash
  cd backend
  mvn spring-boot:run        # serves on :8080
  ```
  The **debug** build already points at `http://10.0.2.2:8080/` (the emulator's alias for your machine), so backup/rates work against your local server with no Azure needed.
- For a real deployment, follow `phases/Phase3/AZURE_SETUP.md`, then set the `release` `API_BASE_URL` in `app/build.gradle` to your azurewebsites.net URL.
- Settings -> **Back up now** uploads the SQLCipher-encrypted DB (ciphertext only; the server never sees your passphrase). **Restore** lists prior backups and overwrites the local DB.
- Exchange rates refresh daily in the background; **Refresh exchange rates** in Settings forces it.

### New tests
`./gradlew :app:testDebugUnitTest` now also runs `ExchangeRateConverterTest` and `AuthInterceptorTest`. The pure-logic suite is at 90 checks total (78 ML/money + 12 converter), plus the interceptor tests.

---

## 9b. Phase 4 — Advanced features (what's new)

Phase 4 adds bill splitting, savings goals, subscriptions, shopping lists, and report exports, all reachable from a new **More** button in the dashboard header (next to the settings gear).

### Bill splitting
Create a group, add members, and split expenses. Each split produces signed per-member shares (positive = owed, negative = owes). The group detail screen runs `SettleUpCalculator` to show the minimum set of "X pays Y" transfers and shares a plain-text summary via the system share sheet (WhatsApp/SMS/email).

### Savings goals
Goals show a progress bar and savings-to-target. The list header suggests a monthly contribution based on your recent income-minus-spending surplus. Tap a goal to add a contribution.

### Subscriptions
Add recurring charges manually, or tap **Detect from history** — `SubscriptionDetector` scans your expenses for a stable merchant + amount + interval and proposes candidates to accept. The daily `RecurringMaterializerWorker` turns due rules into real expenses.

### Shopping lists
Build a list, tick items as purchased with an estimated price, then **Convert to expense** to roll the purchased items into a single expense.

### Reports & exports
Pick CSV, Excel (XLSX with a SUM formula), or PDF (iText), optionally limited to tax-deductible expenses. Files are written to the app cache and shared through the existing FileProvider authority `${applicationId}.fileprovider`.

### New tests
The pure-logic suite is now **127 checks**: 78 prior + 16 `SettleUpCalculatorTest` + 14 `SubscriptionDetectorTest` + 12 `CurrencyConverterTest` + 7 `CsvExporterTest`. The XLSX/PDF/iText paths need the device/emulator and aren't part of the JVM unit suite.

---

## 9c. Phase 5 — Smart features & polish (what's new)

Phase 5 adds the differentiating features: a home-screen widget, voice entry, SMS auto-import, geofencing, anomaly insights, and a financial-health score.

### Home-screen widget
Long-press the home screen → Widgets → Smart Wallet → drop the "Quick add" widget. It shows your most recent expense; tapping it opens the scan flow through a transparent trampoline activity.

### Voice entry
Tap the mic button on the dashboard insight card. Say something like *"add 250 for chai at chaayos"* — `VoiceCommandParser` pulls out the amount, merchant, and a category hint and pre-fills the expense form. Numeric ("250") and spelled-out ("two hundred fifty") amounts both work.

### SMS auto-import (opt-in)
Turn on **Auto-import from SMS** in Settings (grant the SMS permission when asked). Incoming bank/UPI debit messages from SBI, HDFC, ICICI, Axis, Kotak, GPay, PhonePe, and Paytm are parsed into **pending draft** expenses — never auto-confirmed. A banner on the dashboard takes you to the Drafts screen to confirm or discard each one. OTPs, promos, balance alerts, and collect-requests are ignored.

### Geofencing (opt-in)
Turn on **Location reminders** in Settings (needs background-location permission). After visiting a merchant 3+ times with a stored location, the app registers a geofence; when you leave, it asks whether to log an expense there.

### Insights & gamification
The dashboard card shows a 0–100 financial-health score (weighted across budget adherence, savings rate, income/expense ratio, and category diversification), a logging streak, and a one-line "unusual spend" insight from the z-score anomaly detector.

### Notifications
Seven per-type channels (daily summary, budget alerts, unusual spending, renewal reminders, imported transactions, location prompts, streak reminders), created at startup so users can tune each one in system settings. Quiet hours are configurable.

### New tests
The pure-logic suite is now **185 checks**: 127 prior + 24 `SmsParserTest` + 18 `VoiceCommandParserTest` + 8 `AnomalyDetectorTest` + 8 `HealthScoreCalculatorTest`.

---

## 9d. Phase 6 — Testing & deployment (what's new)

The release-readiness phase. No new user features; this hardens the app for shipping.

### Running the tests
- JVM logic suite (fast, no device): `./gradlew :app:testDebugUnitTest` — 185 checks.
- Instrumented Espresso/Room tests (needs an emulator or device):
  `./gradlew :app:connectedDebugAndroidTest`. These use the custom `HiltTestRunner`
  (set as `testInstrumentationRunner`) so `@HiltAndroidTest` classes get an
  injectable component. Covered: manual add-expense, bottom-nav + FAB→Scan, and a
  real Room round-trip including the pending-draft flow.

### Release build & ProGuard
`app/proguard-rules.pro` now exists — the release build (`minifyEnabled true`,
`shrinkResources true`) was previously broken without it. The rules keep the
reflection-dependent surfaces (Room entities/DAOs, Hilt components, Retrofit
interface + Gson DTOs, Firebase, ML Kit, POI/iText, MPAndroidChart). Build a
signed bundle with `./gradlew :app:bundleRelease`.

### Crash reporting & analytics
Crashlytics is enabled in **release only** and carries **no PII** — only screen
name, last DAO call, and coarse auth state (`CrashReporter`). `AnalyticsTracker`
logs funnel events and OCR latency with numeric measurements only.

### Account deletion
Settings → **Delete account** runs `AccountDeletionManager`: deletes cloud
backups (`DELETE /api/backup`), clears the Room DB and all preferences, then
deletes the Firebase user. If Firebase needs a recent login it prompts to
re-authenticate and retry. This satisfies the Play data-deletion requirement.

### CI/CD
`.github/workflows/ci.yml`: on every push/PR runs the JVM unit tests; on `main`
also runs Espresso on an emulator matrix (API 29/33), builds a signed release
bundle, uploads to the Play **internal** track, and deploys the backend to Azure;
tags `v*.*.*` promote to closed **beta**. Secrets (keystore, `google-services.json`,
Play service account, Azure publish profile) live in GitHub Secrets.

### Docs, legal & store
- `docs/` — ARCHITECTURE, CONTRIBUTING, RUNBOOK, THREAT_MODEL (STRIDE).
- `legal/` — privacy policy + terms HTML, ready to host on an Azure Static Web App.
- `store/` — Play data-safety form answers and the listing (descriptions,
  localization plan, asset checklist).

### What still needs a device/console (not in the repo)
Cold-start/query/battery profiling, the store graphics (icon densities, feature
graphic, screenshots), the Azure prod tier bump / custom domain / WAF, and the
48-hour soak + Play review. Steps are in `docs/RUNBOOK.md`, `store/LISTING.md`,
and `phases/Phase3/AZURE_SETUP.md`.

---

## 10. Troubleshooting

| Symptom | Fix |
|---|---|
| Gradle sync fails on MPAndroidChart | Confirm JitPack repo (§1); **File ▸ Invalidate Caches ▸ Restart** |
| `google-services.json is missing` | Add the file (§6A) or disable the plugin (§6B) |
| Camera screen black on emulator | Use a real device, or use the **Gallery** button with a saved receipt photo |
| `Duplicate class` / Hilt errors | Build ▸ **Clean Project**, then **Rebuild** |
| OCR returns nothing | ML Kit model downloads on first use — needs internet once; then it's on-device |
| Charts empty | Add at least one expense; charts read the current month |
| Google Sign-In fails immediately | Register your signing SHA-1 in Firebase (`./gradlew signingReport`) and re-download google-services.json |
| `default_web_client_id` unresolved | You haven't added google-services.json yet (§6) |
| Backup returns 401 | Not signed in, or backend can't verify the Firebase token (check GOOGLE_APPLICATION_CREDENTIALS) |
| Backup/rates time out on emulator | Backend not running, or wrong API_BASE_URL — debug expects `10.0.2.2:8080` |
| WorkManager crash on launch | Confirm the InitializationProvider `tools:node="remove"` block is in the manifest |
| `FileProvider` crash on export share | The cache `exports/` path must be in `res/xml/file_paths.xml` (it is) and the authority must match `${applicationId}.fileprovider` |
| Excel/PDF export throws on a huge range | iText/POI run on a background thread; very large exports are memory-bound on low-end devices — prefer CSV or the server-rendered PDF |
| "Detect from history" finds nothing | Needs at least 3 charges from the same merchant at a stable interval/amount; one-off purchases are ignored by design |
| Convert-to-expense does nothing | Items must be ticked **purchased** and have an estimated price before they roll into an expense |
| SMS import not creating drafts | Toggle must be ON in Settings, SMS permission granted, and the message must be a recognized *debit* (credits/OTPs are ignored by design) |
| SMS toggle on but nothing happens | The receiver is `enabled="false"` in the manifest and flipped at runtime — confirm `SmsComponentToggle.setEnabled` ran (it's called from the Settings switch) |
| Widget shows "Tap to add an expense" forever | That's the empty state until the first confirmed expense exists; add one and the widget updates on next refresh |
| Voice button says recognition unavailable | The device has no `SpeechRecognizer` service (common on bare emulators) — use a real device |
| Geofence prompt never fires | Needs background-location permission, a merchant with 3+ visits and stored lat/lng, and ~60s after leaving the radius |
| Release build fails at R8/minify | Ensure `app/proguard-rules.pro` is present (it is) — without it the reflection libraries get stripped |
| Espresso tests fail to inject | Confirm `testInstrumentationRunner` is `com.smartwallet.HiltTestRunner` and the test class is annotated `@HiltAndroidTest` with a `HiltAndroidRule` |
| "Delete account" says re-auth needed | Firebase requires a recent login to delete a user — sign in again, then retry; local data is already wiped at that point |
| CI Espresso job can't find google-services.json | Add the base64 `GOOGLE_SERVICES_JSON` GitHub secret; the workflow decodes it before building |

---

## 11. Where things live

```
app/src/main/java/com/smartwallet/
├── ml/            ReceiptParser, CategoryClassifier, ReceiptScanner   (tested logic)
├── data/          Room entities, DAOs, repositories, projections
├── ui/dashboard/  DashboardFragment + ViewModel + charts
├── ui/expenses/   list, search, swipe-delete, add/edit (ExpenseDetailActivity)
├── ui/budget/     budget progress
├── ui/analytics/  month-comparison + category bars
├── ui/scan/       ScanActivity (CameraX → parser → detail)
└── ui/MainActivity  bottom-nav host + FAB
app/src/test/      78 unit tests (parser/classifier/money)
phases/            per-phase READMEs + manifests
```

Run `./gradlew :app:testDebugUnitTest` any time you touch the `ml/` or `util/` logic — that's the safety net.
