package com.smartwallet.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;

/**
 * Plain (non-encrypted) preferences for Phase 5 feature opt-ins and lightweight
 * gamification state. Nothing here is sensitive; the encrypted store is reserved
 * for the PIN/secrets.
 */
@Singleton
public class FeaturePrefs {

    private static final String FILE = "swp_features";
    private static final String KEY_SMS = "sms_import_enabled";
    private static final String KEY_GEOFENCE = "geofence_enabled";
    private static final String KEY_DAILY_SUMMARY = "notif_daily_summary";
    private static final String KEY_BUDGET_ALERTS = "notif_budget_alerts";
    private static final String KEY_ANOMALY_ALERTS = "notif_anomaly_alerts";
    private static final String KEY_RENEWAL_REMINDERS = "notif_renewal_reminders";
    private static final String KEY_QUIET_START = "quiet_start_hour";
    private static final String KEY_QUIET_END = "quiet_end_hour";
    private static final String KEY_STREAK_COUNT = "streak_count";
    private static final String KEY_STREAK_LAST_DAY = "streak_last_day"; // epoch-day

    private final SharedPreferences prefs;

    @Inject
    public FeaturePrefs(@ApplicationContext Context context) {
        prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public boolean isSmsImportEnabled() { return prefs.getBoolean(KEY_SMS, false); }
    public void setSmsImportEnabled(boolean v) { prefs.edit().putBoolean(KEY_SMS, v).apply(); }

    public boolean isGeofenceEnabled() { return prefs.getBoolean(KEY_GEOFENCE, false); }
    public void setGeofenceEnabled(boolean v) { prefs.edit().putBoolean(KEY_GEOFENCE, v).apply(); }

    public boolean isDailySummaryEnabled() { return prefs.getBoolean(KEY_DAILY_SUMMARY, true); }
    public void setDailySummaryEnabled(boolean v) { prefs.edit().putBoolean(KEY_DAILY_SUMMARY, v).apply(); }

    public boolean isBudgetAlertsEnabled() { return prefs.getBoolean(KEY_BUDGET_ALERTS, true); }
    public void setBudgetAlertsEnabled(boolean v) { prefs.edit().putBoolean(KEY_BUDGET_ALERTS, v).apply(); }

    public boolean isAnomalyAlertsEnabled() { return prefs.getBoolean(KEY_ANOMALY_ALERTS, true); }
    public void setAnomalyAlertsEnabled(boolean v) { prefs.edit().putBoolean(KEY_ANOMALY_ALERTS, v).apply(); }

    public boolean isRenewalRemindersEnabled() { return prefs.getBoolean(KEY_RENEWAL_REMINDERS, true); }
    public void setRenewalRemindersEnabled(boolean v) { prefs.edit().putBoolean(KEY_RENEWAL_REMINDERS, v).apply(); }

    public int getQuietStartHour() { return prefs.getInt(KEY_QUIET_START, 22); }
    public int getQuietEndHour() { return prefs.getInt(KEY_QUIET_END, 7); }
    public void setQuietHours(int start, int end) {
        prefs.edit().putInt(KEY_QUIET_START, start).putInt(KEY_QUIET_END, end).apply();
    }

    /** True if the current local hour falls within configured quiet hours. */
    public boolean isQuietNow(int currentHour) {
        int start = getQuietStartHour(), end = getQuietEndHour();
        if (start == end) return false;
        if (start < end) return currentHour >= start && currentHour < end;
        // Wraps midnight (e.g. 22 -> 7).
        return currentHour >= start || currentHour < end;
    }

    public int getStreakCount() { return prefs.getInt(KEY_STREAK_COUNT, 0); }

    /**
     * Record activity for the given epoch-day; advances the streak if it's the
     * next day, resets it if a day was skipped, and is a no-op on the same day.
     * Returns the updated streak count.
     */
    public int recordActivityDay(long epochDay) {
        long last = prefs.getLong(KEY_STREAK_LAST_DAY, -1);
        int streak = getStreakCount();
        if (last == epochDay) return streak;
        if (last == epochDay - 1) streak += 1;
        else streak = 1;
        prefs.edit().putInt(KEY_STREAK_COUNT, streak)
                .putLong(KEY_STREAK_LAST_DAY, epochDay).apply();
        return streak;
    }
    /** Wipe all stored values (used by full account deletion). */
    public void clearAll() {
        prefs.edit().clear().apply();
    }
}
