package com.smartwallet;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.hilt.work.HiltWorkerFactory;
import androidx.work.Configuration;

import javax.inject.Inject;

import dagger.hilt.android.HiltAndroidApp;
import timber.log.Timber;

/**
 * Application entry point. Provides the Hilt WorkerFactory so WorkManager can
 * construct @HiltWorker-annotated workers (backup, exchange-rate refresh) with
 * injected dependencies.
 */
@HiltAndroidApp
public class SmartWalletApp extends Application implements Configuration.Provider {

    @Inject HiltWorkerFactory workerFactory;

    @Override
    public void onCreate() {
        super.onCreate();
        if (BuildConfig.DEBUG) {
            Timber.plant(new Timber.DebugTree());
        }
        // Production tree (Crashlytics-backed) would be planted here in release.
        com.smartwallet.util.NotificationHelper.createChannels(this);

        // Crash reporting: enabled only in release builds; no PII ever attached.
        com.google.firebase.crashlytics.FirebaseCrashlytics.getInstance()
                .setCrashlyticsCollectionEnabled(!BuildConfig.DEBUG);
        com.smartwallet.util.CrashReporter.setAuthState("signed_out");
    }

    @NonNull
    @Override
    public Configuration getWorkManagerConfiguration() {
        return new Configuration.Builder()
                .setWorkerFactory(workerFactory)
                .build();
    }
}
