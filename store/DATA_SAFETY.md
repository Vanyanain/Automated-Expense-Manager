# Play Store Data Safety form — answers

Filled out to match actual app behavior (offline-first, opt-in cloud).

## Data collection & sharing summary
- **Does your app collect or share any of the required user data types?** Yes (limited).
- **Is all user data encrypted in transit?** Yes (HTTPS/TLS for all backend calls).
- **Do you provide a way to request data deletion?** Yes — in-app
  Settings → Delete account, which wipes local data, cloud backups, and the
  sign-in account.

## Data types

| Data type | Collected | Shared | Optional? | Purpose | Notes |
|-----------|-----------|--------|-----------|---------|-------|
| Email address | Yes | No | Required for account | App functionality (auth) | Via Firebase Auth |
| App crash logs | Yes | No | No | Diagnostics | No PII; screen names + metrics only |
| Diagnostics (performance) | Yes | No | No | Analytics | Numeric latencies only |
| Financial info (expenses) | No (stays on device) | No | — | App functionality | Encrypted local DB; encrypted backup is ciphertext we can't read |
| Location | No | No | Opt-in feature only | Geofence reminders run on-device | No location stored or transmitted |
| SMS | No | No | Opt-in feature only | On-device parsing only | Messages never leave the device |
| Contacts | No | No | — | — | Not accessed |

## Security practices
- Data encrypted in transit: **Yes**.
- Data encrypted at rest on device: **Yes** (SQLCipher + Keystore).
- Users can request deletion: **Yes** (in-app, immediate).
- Committed to Play Families policy: app is not directed at children.

## Permissions rationale (for the listing)
- `RECEIVE_SMS` — optional auto-import of bank/UPI transaction messages; parsed
  on-device, off by default.
- `RECORD_AUDIO` — optional voice expense entry.
- `CAMERA` — receipt scanning (on-device OCR).
- `ACCESS_FINE_LOCATION` / `ACCESS_BACKGROUND_LOCATION` — optional geofence
  spending reminders; no location stored.
- `POST_NOTIFICATIONS` — budget/renewal/summary notifications.
