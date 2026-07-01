# Phase 3 — Authentication & Cloud Helpers

**Status: complete (90 checks passing)**
**Estimated effort: ~1 week**

This phase adds Firebase Auth (the decision from the original questionnaire),
biometric/PIN locking, and the optional Azure-hosted helper services.

---

## Goals

- User signs in with email/password or Google Sign-In before the app shell
  loads
- App can be locked behind biometric (fingerprint/face) or PIN
- User's Firebase UID is available throughout the session for opt-in cloud
  features
- A Spring Boot REST API is live on Azure App Service (F1 free tier)
- Exchange rates refresh from an external API on a schedule
- Encrypted Room DB can optionally be backed up to Azure Blob Storage

---

## Deliverables

### Auth UI and logic
- `ui/auth/AuthActivity.java` — real implementation (replaces Phase 1 stub)
- `ui/auth/SignInFragment.java`, `SignUpFragment.java`,
  `ForgotPasswordFragment.java`
- Email/password flow with Firebase Auth
- Google Sign-In via Google Play Services
- Password reset emails (sent by Firebase)
- Session resume — if user is already signed in, skip straight to MainActivity
- Sign-out from Settings

### Biometric + PIN
- `ui/auth/PinLockActivity.java` — real implementation (replaces stub)
- BiometricPrompt integration via `androidx.biometric`
- PIN fallback (4 or 6 digit, stored hashed in EncryptedSharedPreferences)
- Auto-lock after configurable timeout (default 5 minutes)
- Privacy mode — blur the app preview in the recents screen
- Re-lock on `onUserLeaveHint`

### Backend — Spring Boot on Azure
- `backend/pom.xml` — Spring Boot 3.x with Azure App Service plugin
- `backend/src/main/java/com/smartwallet/api/`
  - `Application.java` — entry point
  - `controller/BackupController.java` — POST/GET encrypted blob backup
  - `controller/RatesController.java` — exchange-rate proxy with caching
  - `controller/PdfReportController.java` — server-side PDF rendering
  - `service/BlobStorageService.java` — Azure SDK wrapper
  - `service/ExchangeRateService.java`
  - `security/FirebaseAuthFilter.java` — verifies Firebase ID tokens
- `backend/azure-webapp.yml` — deployment manifest

### Android-side networking
- `data/remote/SmartWalletApi.java` — Retrofit interface
- `data/remote/AuthInterceptor.java` — injects Firebase ID token as
  `Authorization: Bearer ...`
- `data/repository/BackupRepository.java`
- `data/repository/ExchangeRateRepository.java`
- Hilt `NetworkModule`

### Workers
- `workers/ExchangeRateRefreshWorker.java` — daily, replaces stale rates
- `workers/BackupWorker.java` — weekly, encrypts and uploads DB snapshot

### Settings screen additions
- Backup section: opt-in toggle, last backup timestamp, manual backup button,
  restore from backup
- Security section: biometric toggle, set PIN, auto-lock timeout
- Account section: signed-in identity, sign out

### Azure setup documentation
- `phases/Phase3/AZURE_SETUP.md` — step-by-step student-credit activation,
  resource group creation, App Service provisioning, Blob Storage setup,
  Key Vault, App Insights, budget alerts

### Unit tests added
- `AuthInterceptorTest`
- `ExchangeRateConverterTest`

---

## Cost guardrails

All Azure resources sized for the student free tier:
- App Service: F1 (60 CPU minutes/day, 1 GB RAM)
- Blob Storage: under 5 GB free quota
- App Insights: basic ingestion under free 5 GB/month
- Budget alerts: 50%, 80%, 95% of credit

---

## Dependencies on earlier phases

- Phase 1: ML core, data layer, repository
- Phase 2: UI shell, Settings screen, MainActivity navigation

---

## Verification

- Sign-up new account, sign out, sign in again
- Sign in with Google account
- Trigger biometric prompt, fail it, fall back to PIN
- Manually trigger backup — see blob appear in Azure portal
- Restore on a fresh install — data comes back
- Force an exchange rate refresh; see rates update in app
