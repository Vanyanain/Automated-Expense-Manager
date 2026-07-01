package com.smartwallet.services;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

/**
 * Receives FCM push messages (budget alerts, renewal reminders, etc.).
 * Phase 5 builds notification channels and renders the messages.
 */
public class SmartWalletMessagingService extends FirebaseMessagingService {
    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        // Phase 5: route by message data["type"] to the right NotificationChannel.
    }

    @Override
    public void onNewToken(@NonNull String token) {
        // Phase 3/5: persist token for targeted pushes from the backend.
    }
}
