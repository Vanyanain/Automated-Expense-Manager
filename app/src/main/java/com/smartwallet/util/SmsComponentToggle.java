package com.smartwallet.util;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

import androidx.annotation.NonNull;

import com.smartwallet.receivers.SmsTransactionReceiver;

/**
 * Enables or disables {@link SmsTransactionReceiver} at runtime. The receiver is
 * declared disabled in the manifest; it only becomes active after the user opts
 * in (and grants the SMS permission) from Settings.
 */
public final class SmsComponentToggle {

    private SmsComponentToggle() {}

    public static void setEnabled(@NonNull Context context, boolean enabled) {
        ComponentName component = new ComponentName(context, SmsTransactionReceiver.class);
        int state = enabled
                ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
        context.getPackageManager().setComponentEnabledSetting(
                component, state, PackageManager.DONT_KILL_APP);
    }
}
