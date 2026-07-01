package com.smartwallet.util;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.smartwallet.R;

/**
 * Centralizes notification channels and common builders. One channel per
 * notification type so users can tune them individually in system settings (and
 * we honor in-app quiet-hours before posting).
 */
public final class NotificationHelper {

    public static final String CH_DAILY_SUMMARY = "daily_summary";
    public static final String CH_BUDGET_ALERTS = "budget_alerts";
    public static final String CH_ANOMALY_ALERTS = "anomaly_alerts";
    public static final String CH_RENEWAL_REMINDERS = "renewal_reminders";
    public static final String CH_SMS_DRAFTS = "sms_drafts";
    public static final String CH_GEOFENCE = "geofence_prompts";
    public static final String CH_STREAK = "streak_reminders";

    private NotificationHelper() {}

    public static void createChannels(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null) return;

        nm.createNotificationChannel(channel(CH_DAILY_SUMMARY, "Daily summary",
                NotificationManager.IMPORTANCE_LOW));
        nm.createNotificationChannel(channel(CH_BUDGET_ALERTS, "Budget alerts",
                NotificationManager.IMPORTANCE_DEFAULT));
        nm.createNotificationChannel(channel(CH_ANOMALY_ALERTS, "Unusual spending",
                NotificationManager.IMPORTANCE_DEFAULT));
        nm.createNotificationChannel(channel(CH_RENEWAL_REMINDERS, "Renewal reminders",
                NotificationManager.IMPORTANCE_DEFAULT));
        nm.createNotificationChannel(channel(CH_SMS_DRAFTS, "Imported transactions",
                NotificationManager.IMPORTANCE_DEFAULT));
        nm.createNotificationChannel(channel(CH_GEOFENCE, "Location prompts",
                NotificationManager.IMPORTANCE_DEFAULT));
        nm.createNotificationChannel(channel(CH_STREAK, "Streak reminders",
                NotificationManager.IMPORTANCE_LOW));
    }

    private static NotificationChannel channel(String id, String name, int importance) {
        return new NotificationChannel(id, name, importance);
    }

    /** Build a simple notification that opens the app's launcher entry when tapped. */
    public static void notify(@NonNull Context context, String channelId, int notificationId,
                              String title, String text) {
        Intent launch = context.getPackageManager()
                .getLaunchIntentForPackage(context.getPackageName());
        PendingIntent pi = null;
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT
                    | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0);
            pi = PendingIntent.getActivity(context, notificationId, launch, flags);
        }

        NotificationCompat.Builder b = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);
        if (pi != null) b.setContentIntent(pi);

        try {
            NotificationManagerCompat.from(context).notify(notificationId, b.build());
        } catch (SecurityException ignored) {
            // POST_NOTIFICATIONS not granted (API 33+); silently skip.
        }
    }
}
