# Contributing

## Coding standards
- Java 11. 4-space indent, no tabs. One top-level class per file.
- Money is always `long` minor units. Never use `float`/`double` for amounts;
  route formatting/parsing through `MoneyUtil`.
- Keep non-trivial logic in dependency-free classes under `ml/` or `util/` so it
  is JVM-unit-testable. UI/DB classes stay thin.
- ViewModels expose `LiveData`; never leak `Context` into them beyond
  `AndroidViewModel`'s application.
- Background/IO work goes through `AppExecutors.disk()`; never touch Room on the
  main thread except in tests with `allowMainThreadQueries()`.
- No PII in logs, analytics, or crash reports (no amounts, merchants, notes,
  emails, locations).

## Branch model
- `main` is always releasable. Protected; requires green CI + 1 review.
- Feature branches: `feat/<short-name>`. Fixes: `fix/<short-name>`.
- Releases are cut by tagging `vMAJOR.MINOR.PATCH` on `main`.

## Review checklist
- [ ] Unit tests added/updated for any `ml/` or `util/` logic change.
- [ ] No new floating-point money math.
- [ ] No PII added to analytics/crash keys.
- [ ] Room schema change? Bumped version + wrote a migration (once shipped).
- [ ] New strings added to `strings.xml` (and localized files if user-facing).
- [ ] New Activity/Service/Receiver registered in the manifest.
- [ ] ProGuard keep rule added if the change relies on reflection.

## Tests
- JVM logic suite: `./gradlew :app:testDebugUnitTest` (185 checks).
- Instrumented: `./gradlew :app:connectedDebugAndroidTest` (needs emulator;
  uses the Hilt test runner).
