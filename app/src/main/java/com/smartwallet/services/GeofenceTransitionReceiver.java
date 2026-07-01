package com.smartwallet.services;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingEvent;
import com.smartwallet.data.local.FeaturePrefs;
import com.smartwallet.util.NotificationHelper;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Handles geofence transitions registered by {@link GeofenceRegistrar}. When the
 * user leaves a frequent-merchant geofence, prompts them to log an expense.
 * Opt-in (gated by {@link FeaturePrefs#isGeofenceEnabled()}).
 */
@AndroidEntryPoint
public class GeofenceTransitionReceiver extends BroadcastReceiver {

    /** The geofence request id encodes the merchant name. */
    public static final String ID_PREFIX = "merchant:";

    @Inject FeaturePrefs featurePrefs;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (featurePrefs == null || !featurePrefs.isGeofenceEnabled()) return;

        GeofencingEvent event = GeofencingEvent.fromIntent(intent);
        if (event == null || event.hasError()) return;

        int transition = event.getGeofenceTransition();
        if (transition != Geofence.GEOFENCE_TRANSITION_EXIT) return;

        List<Geofence> triggering = event.getTriggeringGeofences();
        if (triggering == null) return;

        for (Geofence g : triggering) {
            String merchant = decodeMerchant(g.getRequestId());
            NotificationHelper.notify(context, NotificationHelper.CH_GEOFENCE,
                    g.getRequestId().hashCode(),
                    "Log an expense?",
                    "Did you spend something at " + merchant + "?");
        }
    }

    private String decodeMerchant(String requestId) {
        if (requestId != null && requestId.startsWith(ID_PREFIX)) {
            return requestId.substring(ID_PREFIX.length());
        }
        return "this place";
    }
}
