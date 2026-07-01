package com.smartwallet.services;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingClient;
import com.google.android.gms.location.GeofencingRequest;
import com.google.android.gms.location.LocationServices;

import java.util.ArrayList;
import java.util.List;

/**
 * Registers geofences for frequent merchants (those visited >= 3 times that have
 * a stored location). Kept thin and decoupled from the DB: the caller supplies
 * the candidate merchants. Requires fine + background location, which the caller
 * is responsible for having obtained.
 */
public final class GeofenceRegistrar {

    private static final float RADIUS_METERS = 120f;
    private static final int VISIT_THRESHOLD = 3;

    private GeofenceRegistrar() {}

    public static final class MerchantSpot {
        public final String merchant;
        public final double lat;
        public final double lng;
        public final int visitCount;

        public MerchantSpot(String merchant, double lat, double lng, int visitCount) {
            this.merchant = merchant;
            this.lat = lat;
            this.lng = lng;
            this.visitCount = visitCount;
        }
    }

    @SuppressLint("MissingPermission")
    public static void register(@NonNull Context context, @NonNull List<MerchantSpot> spots) {
        if (!hasLocationPermission(context)) return;

        List<Geofence> fences = new ArrayList<>();
        for (MerchantSpot s : spots) {
            if (s.visitCount < VISIT_THRESHOLD) continue;
            fences.add(new Geofence.Builder()
                    .setRequestId(GeofenceTransitionReceiver.ID_PREFIX + s.merchant)
                    .setCircularRegion(s.lat, s.lng, RADIUS_METERS)
                    .setExpirationDuration(Geofence.NEVER_EXPIRE)
                    .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_EXIT)
                    .build());
        }
        if (fences.isEmpty()) return;

        GeofencingRequest request = new GeofencingRequest.Builder()
                .setInitialTrigger(0)
                .addGeofences(fences)
                .build();

        GeofencingClient client = LocationServices.getGeofencingClient(context);
        client.addGeofences(request, buildPendingIntent(context));
    }

    public static void clear(@NonNull Context context) {
        LocationServices.getGeofencingClient(context).removeGeofences(buildPendingIntent(context));
    }

    private static PendingIntent buildPendingIntent(Context context) {
        Intent intent = new Intent(context, GeofenceTransitionReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT
                | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_MUTABLE : 0);
        return PendingIntent.getBroadcast(context, 0, intent, flags);
    }

    private static boolean hasLocationPermission(Context context) {
        boolean fine = ContextCompat.checkSelfPermission(context,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean background = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                || ContextCompat.checkSelfPermission(context,
                        Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED;
        return fine && background;
    }
}
