# Disabled workflow

`ci.yml` is the project's CI/CD pipeline (JVM tests, Espresso, signed
release + Play upload, Azure backend deploy). It lives here (outside
`.github/workflows/`) so the repo could be pushed with a GitHub token
that lacks the `workflow` scope.

## To enable CI
1. Create/refresh a GitHub Personal Access Token that includes the
   **`workflow`** scope (Settings -> Developer settings -> Tokens).
2. Move the file back and push:
   ```bash
   git mv .github/workflows-disabled/ci.yml .github/workflows/ci.yml
   git commit -m "Enable CI workflow"
   git push
   ```
3. Add the referenced repo secrets (GOOGLE_SERVICES_JSON, KEYSTORE_*,
   PLAY_SERVICE_ACCOUNT_JSON, AZURE_PUBLISH_PROFILE) under
   Settings -> Secrets and variables -> Actions.
