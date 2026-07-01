package com.smartwallet.util;

import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;

import com.google.firebase.analytics.FirebaseAnalytics;

/**
 * Funnel/latency analytics. Logs only event names and numeric measurements —
 * never amounts, merchants, or any user content. Mirrors the backend's
 * Application Insights custom events so the funnel can be correlated.
 */
public final class AnalyticsTracker {

    public static final String EV_SCAN_STARTED = "scan_started";
    public static final String EV_SCAN_COMPLETED = "scan_completed";
    public static final String EV_SAVE_SUCCEEDED = "save_succeeded";
    public static final String EV_BUDGET_BREACHED = "budget_breached";
    public static final String EV_BACKUP_SUCCEEDED = "backup_succeeded";
    public static final String EV_VOICE_USED = "voice_used";
    public static final String EV_SMS_DRAFT_CREATED = "sms_draft_created";

    private final FirebaseAnalytics analytics;

    public AnalyticsTracker(@NonNull Context context) {
        this.analytics = FirebaseAnalytics.getInstance(context);
    }

    public void log(@NonNull String event) {
        analytics.logEvent(event, null);
    }

    /** Record OCR latency in milliseconds for p50/p95/p99 dashboards. */
    public void logOcrLatency(long latencyMs) {
        Bundle b = new Bundle();
        b.putLong("latency_ms", latencyMs);
        analytics.logEvent(EV_SCAN_COMPLETED, b);
    }

    /** Record a save with a coarse source bucket (manual/scan/voice/sms). */
    public void logSave(@NonNull String sourceBucket) {
        Bundle b = new Bundle();
        b.putString("source", sourceBucket);
        analytics.logEvent(EV_SAVE_SUCCEEDED, b);
    }
}
