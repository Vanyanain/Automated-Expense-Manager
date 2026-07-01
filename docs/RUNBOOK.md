# Runbook

Operational guide for the backend (Azure App Service) and release ops.

## Service map
- **App Service**: `smartwallet-api` (F1/B1). Hosts the Spring Boot jar.
- **Blob Storage**: encrypted backup blobs, one container, per-user prefix.
- **Firebase**: Auth (token issuer), Crashlytics, Analytics, Messaging.

## Health checks
- `GET /api/rates` should return 200 with a JSON rate map (no auth required if
  configured public; otherwise expects a valid Bearer token).
- App Service → Metrics: watch HTTP 5xx rate and response time p95.

## Common incidents

### Backend 5xx spike
1. Check App Service → Log stream for stack traces.
2. If Blob/Firebase credential expiry: rotate the secret in App Settings,
   restart the app.
3. Roll back: redeploy the previous jar (see Rollback).

### Auth failures (401 everywhere)
- Verify the Firebase service-account JSON in App Settings is current and the
  project id matches the app's `google-services.json`.

### Backups failing
- Confirm the Blob connection string in App Settings; check container exists and
  the managed identity / key has write access.

## Rollback
1. `git revert` the bad commit or check out the last good tag.
2. CI redeploys on merge to `main`; or manually:
   `az webapp deploy --name smartwallet-api --src-path backend/target/app.jar`.
3. For the app: halt the Play rollout in Play Console, resume the prior release.

## Cost guardrails
- Budget alerts at $25 / $40 / $50 monthly. At $40, investigate Blob egress and
  App Service tier. The app works fully offline, so the backend can be paused in
  an emergency without breaking core features (only rates/backup/PDF degrade).

## Key rotation
- Signing key: annually; stored in GitHub Secrets (`KEYSTORE_BASE64`).
- Firebase service account: on suspicion of compromise; update App Settings.
