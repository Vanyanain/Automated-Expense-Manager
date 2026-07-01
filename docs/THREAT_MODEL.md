# Threat Model (STRIDE)

Scope: the Android app, its local data, and the stateless backend helpers.

## Assets
- User's financial data (expenses, budgets, balances) — primary, on-device.
- Encrypted cloud backups (ciphertext only).
- Firebase auth credentials / session.

## Trust boundaries
1. Device ↔ app process (other apps, physical access).
2. App ↔ backend (network).
3. Backend ↔ Azure Blob / Firebase.

## STRIDE analysis (major flows)

### Spoofing
- **Risk:** attacker impersonates a user to the backend.
- **Mitigation:** every backend request requires a valid Firebase ID token,
  verified server-side by `FirebaseAuthFilter`. No custom session tokens.

### Tampering
- **Risk:** modifying local DB or backups.
- **Mitigation:** Room DB encrypted with SQLCipher; passphrase in Android
  Keystore (hardware-backed where available). Backups are uploaded as SQLCipher
  ciphertext — the backend never sees plaintext.

### Repudiation
- **Risk:** disputed actions.
- **Mitigation:** server logs auth'd request metadata (uid, endpoint, time) with
  no financial content. Client keeps `createdAt`/`updatedAt` on rows.

### Information disclosure
- **Risk:** PII leaking via logs/analytics/crash reports, or at rest.
- **Mitigation:** strict no-PII rule in `CrashReporter`/`AnalyticsTracker`
  (screen names + numeric latencies only). Local data encrypted. SMS parsing
  happens entirely on-device; only user-confirmed drafts persist. Geofencing is
  opt-in and stores no raw location history.

### Denial of service
- **Risk:** backend overwhelmed.
- **Mitigation:** app is offline-first, so backend outage only degrades
  rates/backup/PDF. App Service auto-restarts; cost alerts cap runaway usage.

### Elevation of privilege
- **Risk:** one user reading another's backups.
- **Mitigation:** Blob access is namespaced by the verified Firebase uid prefix;
  the backend derives the uid from the token, never from client input.

## Notable residual risks
- A rooted device can extract the Keystore-protected passphrase; out of scope
  for a consumer app, mitigated by biometric/PIN app-lock.
- SMS parsing patterns may misclassify exotic bank formats — drafts always
  require explicit user confirmation, so the failure mode is a discarded draft,
  never silent bad data.
