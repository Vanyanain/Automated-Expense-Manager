# Phase 5 — Smart Features & Polish

**Status: complete (185 checks passing)**
**Estimated effort: ~1 week**

The differentiating features — widgets, voice input, SMS auto-parse,
geofencing, anomaly detection, gamification, and the UX polish pass.

---

## Deliverables

### Home-screen widget
- `widgets/QuickAddWidgetProvider.java` — full implementation
- `res/xml/quick_add_widget_info.xml` — widget metadata
- `res/layout/widget_quick_add.xml` — 2x1 widget with last-expense
  summary and an "Add" button
- Tapping the button launches a transparent Activity that immediately
  invokes the scan flow

### Voice input
- `ui/dashboard/VoiceAddActivity.java`
- Wraps `android.speech.SpeechRecognizer` for hands-free expense entry
- Parser (`ml/VoiceCommandParser.java`) extracts amount, merchant,
  and category from utterances like
  *"add 500 rupees for coffee at Starbucks"*
- Pure Java + JVM-testable, mirrors the ReceiptParser approach

### SMS transaction auto-parse
- `receivers/SmsTransactionReceiver.java` — full implementation
  (Phase 1 has the stub)
- Bank/UPI SMS pattern library — handles SBI, HDFC, ICICI, Axis, Kotak,
  GPay, PhonePe, Paytm formats
- Creates draft expenses for user confirmation (not auto-confirmed)
- Permission flow with explicit consent in Settings
- Component enabled at runtime via `PackageManager.setComponentEnabledSetting`

### Geofencing — merchant prompts
- `services/GeofenceTransitionService.java`
- Tracks frequent merchants (≥3 visits) and registers geofences for them
- When user leaves a geofence, post a notification: "Log expense at
  Starbucks?"
- Background location permission required, prompted with rationale

### Calendar & Maps integration
- Calendar contract: option to show expenses as events on the device calendar
- Map view in expense detail: opens Google Maps at stored lat/lng

### Anomaly detection
- `ml/AnomalyDetector.java` — z-score based outlier detection over
  per-category history
- Surfaced as insight cards on dashboard
- Optional push notification when a high-magnitude anomaly is detected

### Smart Reply for descriptions
- ML Kit Smart Reply suggests notes for expenses based on merchant/category
- Inline chips in expense detail screen

### Gamification
- `ui/dashboard/StreakWidget.java` — login streak in dashboard header
- Achievement system — badges for "First scan", "30 days logged",
  "Under budget", "Saved ₹10k", etc.
- Monthly challenges — opt-in, surface a different challenge each month
- Financial health score (0–100) computed from:
  - Budget adherence
  - Savings rate
  - Category diversification
  - Income/expense ratio

### Notification preferences
- Per-channel toggles in Settings (uses `NotificationChannel` per type)
- Quiet hours configuration
- Daily summary, budget alerts, anomaly alerts, renewal reminders, streak
  reminders, goal milestones

### Smart features — duplicate detection
- Already supported by Phase 1 DAO query; this phase wires the UI prompt
  when a likely duplicate is detected on save

### UX polish pass
- Empty states for every list
- Skeleton loading states for charts
- Animations between dashboard ↔ detail (shared element transitions)
- Haptic feedback on key actions
- Quick filters on expense list (this week / this month / by category)
- Swipe-to-delete with undo snackbar
- Pull-to-refresh on dashboard

### Unit tests added
- `VoiceCommandParserTest`
- `AnomalyDetectorTest`
- `SmsParserTest` — 30+ real-world SMS samples
- `HealthScoreCalculatorTest`

---

## Dependencies

- Phase 1: ML core, repository
- Phase 2: dashboard, settings UI
- Phase 4: subscription detector (shared statistical helpers)

---

## Verification

- Add widget to home screen, tap "Add", confirm scan launches
- Voice command: *"add 250 for chai at chaayos"* — verify draft created
- Send self a test bank SMS, verify draft appears in app
- Stand near a frequent merchant, leave the area, verify geofence
  notification fires within 60 seconds
- Generate 30 days of synthetic spending data, verify anomaly detection
  flags the planted outliers
- Verify health score reflects user actions (overspend a category and
  see the score drop)
