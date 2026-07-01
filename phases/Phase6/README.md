# Phase 6 — Testing & Deployment

**Status: complete (release-ready)**
**Estimated effort: ~1 week**

The release-readiness phase. No new features — comprehensive testing,
performance work, crash reporting, store assets, and the actual production
deployment to both Azure and the Play Store.

---

## Deliverables

### Espresso UI tests
- `app/src/androidTest/java/com/smartwallet/`
- End-to-end flows covered:
  - Sign-up + sign-in (Firebase Auth)
  - Scan a receipt (uses a bundled test image)
  - Manual add expense
  - Set a budget, log expenses, verify chart updates
  - Create a split group, settle up
  - Backup + restore round trip
  - Sign out

### Performance work
- Cold start audit — target < 2 seconds on a Pixel 5–class device
- Database query profiling — verify all chart queries use indices
- Image loading: ensure Glide thumbnail cache is sized correctly
- WorkManager battery audit — avoid frequent wake-ups

### Crash reporting
- Firebase Crashlytics initialized in `SmartWalletApp`
- Custom keys for current screen, last DAO call, user state
- Privacy: no PII (no merchant names, no amounts) attached to crash reports

### Performance monitoring
- Application Insights instrumentation via the backend SDK
- Custom events: scan_started, scan_completed, save_succeeded, budget_breached
- Track OCR latency p50/p95/p99

### Privacy & legal
- Privacy policy (hosted on Azure Static Web App)
- Terms of service
- Data export feature — already exists from Phase 4 — surfaced from Settings
- Full account deletion — wipes Room DB, Firebase user, and any blob backups
- Play Store data safety form filled out accurately

### Store assets
- App icon (adaptive, all densities)
- Feature graphic (1024 × 500)
- 8 screenshots covering Phase 2–5 features
- Short description, long description, what's-new
- Localized listings for English, Hindi, Spanish

### Release pipeline
- GitHub Actions workflow:
  - On push to `main`: run unit tests + Espresso (against emulator) +
    build release APK + upload to Play internal track
  - On tag `v*.*.*`: promote to closed beta
- Signing key stored in GitHub Secrets, rotated annually
- ProGuard rules audited so Room, Hilt, Retrofit reflection works in release

### Azure production deploy
- Move from F1 (free) to B1 (basic) tier optional — only if usage justifies
- Custom domain optional (`api.smartwallet.app` via CNAME)
- Application Gateway optional for WAF
- Backup retention policy on blob storage
- Production budget alerts at $25, $40, $50 (rough monthly cap for a free
  app)

### Documentation
- `docs/ARCHITECTURE.md` — system overview, refreshed from Phase 1 plan
- `docs/CONTRIBUTING.md` — coding standards, branch model, review checklist
- `docs/RUNBOOK.md` — incident response, rollback procedure, common ops
- `docs/THREAT_MODEL.md` — STRIDE analysis of major flows

### Deferred/optional
- iOS port — explicitly out of scope
- Wear OS companion — optional Phase 7
- Web dashboard — optional Phase 7

---

## Dependencies

All previous phases.

---

## Exit criteria

The project is "shippable" when:

- All Espresso E2E tests pass on 3 emulator profiles (Pixel 5, Galaxy S22,
  tablet)
- Cold start p95 < 2 seconds on the reference device
- Zero P0/P1 bugs in the bug tracker
- Crashlytics shows < 0.5% crash-free-session rate degradation vs internal
  baseline
- Privacy policy + terms live and linked from the app
- Play Store internal testing review passed
- Azure production deploy stable for 48 hours under synthetic load
