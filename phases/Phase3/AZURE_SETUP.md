# Azure Setup — Smart Wallet backend (student free tier)

This provisions everything the Phase 3 backend needs: an App Service to host the
Spring Boot API, Blob Storage for encrypted backups, Key Vault for secrets, and
App Insights for telemetry — all sized to stay inside **Azure for Students** free
credit. The Android app works fully offline without any of this; the cloud is
additive.

> Everything below is something **you** run on your own account. Nothing here
> stores a password or secret in the repo.

---

## 1. Activate Azure for Students

1. Go to <https://azure.microsoft.com/free/students> and sign in with your
   school email. No credit card required; you get free credit + always-free
   services.
2. Install the CLI and log in:
   ```bash
   brew install azure-cli      # macOS (M3): works natively
   az login
   ```

---

## 2. Resource group

```bash
az group create --name smartwallet-rg --location centralindia
```
Pick the region closest to you (`centralindia`, `southeastasia`, `eastus`, …).

---

## 3. App Service (hosts the Spring Boot jar)

```bash
az appservice plan create \
  --name swp-plan --resource-group smartwallet-rg \
  --sku F1 --is-linux

az webapp create \
  --resource-group smartwallet-rg --plan swp-plan \
  --name smartwallet-api-<unique> \
  --runtime "JAVA:17-java17"
```
`smartwallet-api-<unique>` must be globally unique (it becomes
`https://smartwallet-api-<unique>.azurewebsites.net`). Put that URL into
`app/build.gradle` → `release` → `API_BASE_URL`.

> **F1 limits:** 60 CPU-min/day, 1 GB RAM, sleeps when idle. Fine for a student
> project; expect a cold-start delay on the first request.

---

## 4. Blob Storage (encrypted backups)

```bash
az storage account create \
  --name swpstore<unique> --resource-group smartwallet-rg \
  --location centralindia --sku Standard_LRS

az storage container create \
  --account-name swpstore<unique> --name backups

# Grab the connection string (you'll store it in Key Vault next):
az storage account show-connection-string \
  --name swpstore<unique> --resource-group smartwallet-rg --query connectionString -o tsv
```

---

## 5. Firebase service account (for token verification)

The backend verifies Firebase ID tokens with the Admin SDK, which needs a
service-account key.

1. Firebase Console → Project Settings → **Service accounts** → **Generate new
   private key** → download the JSON.
2. **Do not commit it.** Upload it to the Web App and point
   `GOOGLE_APPLICATION_CREDENTIALS` at it (step 7), or store its contents in Key
   Vault and mount at runtime.

---

## 6. Key Vault + App Insights

```bash
az keyvault create --name swp-kv-<unique> --resource-group smartwallet-rg

# Store the blob connection string as a secret
az keyvault secret set --vault-name swp-kv-<unique> \
  --name AzureStorageConnectionString --value "<connection-string-from-step-4>"

az monitor app-insights component create \
  --app swp-insights --location centralindia --resource-group smartwallet-rg
```

---

## 7. Wire app settings on the Web App

These become environment variables the Spring Boot app reads (see
`application.yml`). Never bake them into the jar.

```bash
az webapp config appsettings set \
  --resource-group smartwallet-rg --name smartwallet-api-<unique> \
  --settings \
    AZURE_STORAGE_CONNECTION_STRING="<connection-string>" \
    GOOGLE_APPLICATION_CREDENTIALS="/home/site/firebase-sa.json"
```
Upload the Firebase JSON to `/home/site/` via the Kudu console
(`https://smartwallet-api-<unique>.scm.azurewebsites.net`).

---

## 8. Deploy the backend

From `backend/`:
```bash
mvn clean package
mvn azure-webapp:deploy        # uses the plugin config in pom.xml
```
Or push the jar directly:
```bash
az webapp deploy --resource-group smartwallet-rg \
  --name smartwallet-api-<unique> \
  --src-path target/smartwallet-0.0.1.jar --type jar
```

Verify:
```bash
curl https://smartwallet-api-<unique>.azurewebsites.net/actuator/health
curl "https://smartwallet-api-<unique>.azurewebsites.net/api/rates?base=USD"
```
The rates endpoint is public; `/api/backup` returns **401** without a Firebase
token (that's correct).

---

## 9. Budget alerts (stay inside the free credit)

```bash
az consumption budget create \
  --budget-name swp-budget --amount 100 --category cost \
  --resource-group smartwallet-rg \
  --time-grain Monthly \
  --start-date $(date +%Y-%m-01) --end-date 2030-01-01
```
Add 50% / 80% / 95% alert thresholds in the portal under **Cost Management →
Budgets** so you're emailed before credit runs out.

---

## 10. Tear down (when you're done)

One command removes everything so nothing keeps consuming credit:
```bash
az group delete --name smartwallet-rg --yes --no-wait
```

---

## What the app expects

| App setting | Where it goes |
|---|---|
| `API_BASE_URL` (release) | `app/build.gradle` → your `azurewebsites.net` URL |
| `API_BASE_URL` (debug) | `http://10.0.2.2:8080/` for the emulator → local backend |
| `google-services.json` | `app/` (from Firebase console) |
| Firebase service account | Web App `/home/site/`, referenced by `GOOGLE_APPLICATION_CREDENTIALS` |
| Blob connection string | Web App app setting / Key Vault |

Run the backend locally first (`mvn spring-boot:run`) and point the debug build
at `10.0.2.2:8080` before bothering with Azure — it's the fastest way to see the
whole loop work.
